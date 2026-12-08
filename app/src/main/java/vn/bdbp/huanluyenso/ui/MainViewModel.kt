package vn.bdbp.huanluyenso.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.data.AppConfig
import vn.bdbp.huanluyenso.data.AppPreferences
import vn.bdbp.huanluyenso.data.FileItem
import vn.bdbp.huanluyenso.data.NetworkInterfaceInfo
import vn.bdbp.huanluyenso.data.OtaCheckState
import vn.bdbp.huanluyenso.data.QrDialogData
import vn.bdbp.huanluyenso.data.ServerState
import vn.bdbp.huanluyenso.data.WifiSecurityType
import vn.bdbp.huanluyenso.network.NetworkUtils
import vn.bdbp.huanluyenso.network.OnlineSyncConfig
import vn.bdbp.huanluyenso.network.OnlineSyncManager
import vn.bdbp.huanluyenso.network.UnitAuthManager
import vn.bdbp.huanluyenso.ota.OtaUpdater
import vn.bdbp.huanluyenso.qr.QrUtils
import vn.bdbp.huanluyenso.server.HuanLuyenServerService
import vn.bdbp.huanluyenso.util.StorageUtils
import java.io.File
import java.text.Normalizer

data class MainUiState(
    val hasStoragePermission: Boolean = false,
    val showPermissionGuide: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val interfaces: List<NetworkInterfaceInfo> = emptyList(),
    val selectedInterface: NetworkInterfaceInfo? = null,
    val portText: String = "8080",
    val rootFolderPath: String = "",
    val folderCount: Int = 0,
    val fileCount: Int = 0,
    val currentBrowsePath: String = "",
    val searchQuery: String = "",
    val fileItems: List<FileItem> = emptyList(),
    val filteredFileItems: List<FileItem> = emptyList(),
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurityType = WifiSecurityType.WPA,
    val qrDialogData: QrDialogData? = null,
    val showOtaDialog: Boolean = false,
    val otaUrlText: String = AppConfig.DEFAULT_OTA_VERSION_URL,
    val otaCheckState: OtaCheckState = OtaCheckState.Idle,
    val onlineSyncConfig: OnlineSyncConfig = OnlineSyncConfig(),
    val isSyncingOnline: Boolean = false,
    val onlineSyncStatus: String = "",
    val statusBannerMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val _uiState = MutableStateFlow(MainUiState())

    val serverState: StateFlow<ServerState> = HuanLuyenServerService.serverState

    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val activeDisplayUrl: StateFlow<String> = combine(
        _uiState,
        serverState
    ) { ui, srv ->
        val ip = ui.selectedInterface?.ipAddress ?: "192.168.43.1"
        val port = if (srv.isRunning) srv.port else (ui.portText.toIntOrNull() ?: AppPreferences.DEFAULT_PORT)
        "http://$ip:$port"
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "http://192.168.43.1:8080"
    )

    init {
        OtaUpdater.cleanupOldOtaFiles(application)
        loadInitialState()
    }

    private fun loadInitialState() {
        val ctx = getApplication<Application>()
        val hasPermission = StorageUtils.hasStoragePermission(ctx)
        val savedRoot = prefs.rootFolderPath
        val savedPort = prefs.serverPort.toString()

        _uiState.update {
            it.copy(
                hasStoragePermission = hasPermission,
                showPermissionGuide = !hasPermission,
                isIgnoringBatteryOptimizations = checkIgnoringBatteryOptimizations(ctx),
                portText = savedPort,
                rootFolderPath = savedRoot,
                currentBrowsePath = savedRoot,
                wifiSsid = prefs.wifiSsid,
                wifiPassword = prefs.wifiPassword,
                wifiSecurity = prefs.wifiSecurity,
                otaUrlText = prefs.otaVersionUrl,
                onlineSyncConfig = OnlineSyncManager.loadConfig(ctx)
            )
        }

        refreshNetworkInterfaces()
        refreshFolderContents()
    }

    private fun checkIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun refreshBatteryOptimizationState() {
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(isIgnoringBatteryOptimizations = checkIgnoringBatteryOptimizations(ctx))
        }
    }

    fun refreshPermissionState() {
        val ctx = getApplication<Application>()
        val granted = StorageUtils.hasStoragePermission(ctx)
        _uiState.update {
            it.copy(
                hasStoragePermission = granted,
                showPermissionGuide = if (granted) false else it.showPermissionGuide
            )
        }
        if (granted) {
            refreshFolderContents()
        }
    }

    fun setPermissionGuideVisible(visible: Boolean) {
        _uiState.update { it.copy(showPermissionGuide = visible) }
    }

    fun refreshNetworkInterfaces() {
        val available = NetworkUtils.getAvailableIpv4Interfaces()
        val savedName = prefs.selectedInterfaceName
        val selected = available.firstOrNull { it.name == savedName } ?: available.firstOrNull()
        _uiState.update {
            it.copy(
                interfaces = available,
                selectedInterface = selected
            )
        }
    }

    fun selectNetworkInterface(info: NetworkInterfaceInfo) {
        prefs.selectedInterfaceName = info.name
        _uiState.update { it.copy(selectedInterface = info) }
    }

    fun updatePortText(newPort: String) {
        val filtered = newPort.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(portText = filtered) }
        val parsed = filtered.toIntOrNull()
        if (parsed != null && parsed in 1024..65535) {
            prefs.serverPort = parsed
        }
    }

    fun setRootFolderPath(path: String) {
        prefs.rootFolderPath = path
        _uiState.update {
            it.copy(
                rootFolderPath = path,
                currentBrowsePath = path
            )
        }
        refreshFolderContents()
    }

    fun refreshFolderContents() {
        val state = _uiState.value
        val rootPath = state.rootFolderPath
        if (rootPath.isBlank() || !state.hasStoragePermission) {
            _uiState.update {
                it.copy(
                    folderCount = 0,
                    fileCount = 0,
                    fileItems = emptyList()
                )
            }
            return
        }

        val rootDir = File(rootPath)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            _uiState.update {
                it.copy(
                    folderCount = 0,
                    fileCount = 0,
                    fileItems = emptyList()
                )
            }
            return
        }

        val (folders, files) = StorageUtils.countDirectChildren(rootPath)
        val browseDir = File(state.currentBrowsePath.ifBlank { rootPath })
        val validBrowseDir = if (browseDir.exists() && browseDir.isDirectory) browseDir else rootDir
        val items = StorageUtils.listDirectoryItems(rootDir, validBrowseDir)
        val query = state.searchQuery

        _uiState.update {
            it.copy(
                folderCount = folders,
                fileCount = files,
                currentBrowsePath = validBrowseDir.absolutePath,
                fileItems = items,
                filteredFileItems = filterItems(items, query)
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                filteredFileItems = filterItems(it.fileItems, query)
            )
        }
    }

    private fun filterItems(items: List<FileItem>, query: String): List<FileItem> {
        val q = normalizeVietnamese(query.trim())
        if (q.isEmpty()) return items
        return items.filter { normalizeVietnamese(it.name).contains(q) }
    }

    private fun normalizeVietnamese(input: String): String {
        val nfd = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return Regex("\\p{InCombiningDiacriticalMarks}+").replace(nfd, "").replace('đ', 'd')
    }

    fun openSubfolder(item: FileItem) {
        if (!item.isDirectory) return
        _uiState.update { it.copy(currentBrowsePath = item.file.absolutePath) }
        refreshFolderContents()
    }

    fun navigateUpInBrowser(): Boolean {
        val state = _uiState.value
        val root = File(state.rootFolderPath)
        val current = File(state.currentBrowsePath)
        if (state.rootFolderPath.isBlank() || current.canonicalPath == root.canonicalPath) {
            return false
        }
        val parent = current.parentFile ?: return false
        val nextPath = if (parent.canonicalPath.startsWith(root.canonicalPath)) {
            parent.absolutePath
        } else {
            root.absolutePath
        }
        _uiState.update { it.copy(currentBrowsePath = nextPath) }
        refreshFolderContents()
        return true
    }

    fun toggleServer() {
        val ctx = getApplication<Application>()
        if (serverState.value.isRunning) {
            HuanLuyenServerService.stopService(ctx)
            return
        }

        val state = _uiState.value
        if (!state.hasStoragePermission) {
            _uiState.update {
                it.copy(
                    showPermissionGuide = true,
                    statusBannerMessage = "Vui lòng cấp quyền truy cập bộ nhớ trước khi phát học liệu."
                )
            }
            return
        }

        if (state.rootFolderPath.isBlank()) {
            _uiState.update {
                it.copy(statusBannerMessage = "Vui lòng chọn thư mục gốc chứa học liệu.")
            }
            return
        }

        val rootDir = File(state.rootFolderPath)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            _uiState.update {
                it.copy(statusBannerMessage = "Thư mục học liệu không tồn tại: ${state.rootFolderPath}")
            }
            return
        }

        val port = state.portText.toIntOrNull()
        if (port == null || port !in 1024..65535) {
            _uiState.update {
                it.copy(statusBannerMessage = "Cổng Port phải nằm trong khoảng 1024 - 65535.")
            }
            return
        }

        prefs.serverPort = port
        refreshNetworkInterfaces()
        val ip = _uiState.value.selectedInterface?.ipAddress ?: "192.168.43.1"
        val displayUrl = "http://$ip:$port"

        HuanLuyenServerService.startService(ctx, state.rootFolderPath, port, displayUrl)
    }

    fun copyUrlToClipboard(url: String) {
        val ctx = getApplication<Application>()
        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("URL Học Liệu Số BĐBP", url))
        showBanner("Đã sao chép địa chỉ: $url")
    }

    fun showHomeQr() {
        val url = activeDisplayUrl.value
        _uiState.update {
            it.copy(
                qrDialogData = QrDialogData(
                    title = "Trang chủ Huấn Luyện Số BĐBP",
                    subtitle = url,
                    qrContent = url,
                    fileNamePrefix = "TrangChu_HuanLuyenSo"
                )
            )
        }
    }

    fun showSubUrlQr(title: String, path: String, fileNamePrefix: String) {
        val base = activeDisplayUrl.value.trimEnd('/')
        val fullUrl = if (path.isEmpty()) activeDisplayUrl.value else "$base$path"
        showCustomUrlQr(title, fullUrl, fileNamePrefix)
    }

    fun showCustomUrlQr(title: String, url: String, fileNamePrefix: String) {
        _uiState.update {
            it.copy(
                qrDialogData = QrDialogData(
                    title = title,
                    subtitle = url,
                    qrContent = url,
                    fileNamePrefix = fileNamePrefix
                )
            )
        }
    }

    fun showWeb3DQr() {
        val url = "${activeDisplayUrl.value.trimEnd('/')}/__3d"
        _uiState.update {
            it.copy(
                qrDialogData = QrDialogData(
                    title = "Phòng học Vũ khí 3D (15 loại)",
                    subtitle = url,
                    qrContent = url,
                    fileNamePrefix = "PhongHoc3D_BDBP"
                )
            )
        }
    }

    fun showItemQr(item: FileItem) {
        val baseUrl = activeDisplayUrl.value
        val fullUrl = NetworkUtils.buildFileUrl(baseUrl, item.relativePath, item.isDirectory)
        _uiState.update {
            it.copy(
                qrDialogData = QrDialogData(
                    title = item.name,
                    subtitle = fullUrl,
                    qrContent = fullUrl,
                    fileNamePrefix = item.name.substringBeforeLast('.')
                )
            )
        }
    }

    fun dismissQrDialog() {
        _uiState.update { it.copy(qrDialogData = null) }
    }

    fun saveQrDialogToGallery(data: QrDialogData) {
        val ctx = getApplication<Application>()
        val result = QrUtils.saveQrToGallery(
            context = ctx,
            content = data.qrContent,
            caption = data.title,
            subtitle = data.subtitle,
            fileNamePrefix = data.fileNamePrefix
        )
        result.onSuccess { savedPath ->
            showBanner("Đã lưu ảnh QR vào thư viện: $savedPath")
        }.onFailure { err ->
            showBanner("Lỗi lưu ảnh QR: ${err.message}")
        }
    }

    fun updateWifiSsid(ssid: String) {
        prefs.wifiSsid = ssid
        _uiState.update { it.copy(wifiSsid = ssid) }
    }

    fun updateWifiPassword(password: String) {
        prefs.wifiPassword = password
        _uiState.update { it.copy(wifiPassword = password) }
    }

    fun updateWifiSecurity(security: WifiSecurityType) {
        prefs.wifiSecurity = security
        _uiState.update { it.copy(wifiSecurity = security) }
    }

    fun saveWifiQrToGallery() {
        val state = _uiState.value
        if (state.wifiSsid.isBlank()) {
            showBanner("Vui lòng nhập tên Wi-Fi (SSID) trước khi lưu.")
            return
        }
        val payload = QrUtils.buildWifiQrPayload(
            ssid = state.wifiSsid,
            password = state.wifiPassword,
            security = state.wifiSecurity
        )
        val subtitle = if (state.wifiSecurity == WifiSecurityType.NONE) {
            "Wi-Fi không mật khẩu"
        } else {
            "Bảo mật: ${state.wifiSecurity.label}"
        }
        val result = QrUtils.saveQrToGallery(
            context = getApplication(),
            content = payload,
            caption = "Wi-Fi: ${state.wifiSsid.trim()}",
            subtitle = subtitle,
            fileNamePrefix = "WiFi_${state.wifiSsid.trim()}"
        )
        result.onSuccess { savedPath ->
            showBanner("Đã lưu ảnh QR Wi-Fi vào thư viện: $savedPath")
        }.onFailure { err ->
            showBanner("Lỗi lưu ảnh QR Wi-Fi: ${err.message}")
        }
    }

    fun openOtaDialog() {
        _uiState.update {
            it.copy(
                showOtaDialog = true,
                otaCheckState = OtaCheckState.Idle
            )
        }
    }

    fun dismissOtaDialog() {
        _uiState.update { it.copy(showOtaDialog = false) }
    }

    fun updateOtaUrl(url: String) {
        prefs.otaVersionUrl = url
        _uiState.update { it.copy(otaUrlText = url) }
    }

    fun checkOtaUpdate() {
        val url = _uiState.value.otaUrlText.trim()
        if (url.isBlank()) {
            _uiState.update { it.copy(otaCheckState = OtaCheckState.Error("Vui lòng nhập đường dẫn version.json.")) }
            return
        }
        prefs.otaVersionUrl = url
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Checking) }
        viewModelScope.launch {
            val result = OtaUpdater.checkForUpdate(url)
            result.onSuccess { release ->
                if (release == null) {
                    _uiState.update {
                        it.copy(otaCheckState = OtaCheckState.UpToDate(AppConfig.VERSION_NAME))
                    }
                } else {
                    _uiState.update {
                        it.copy(otaCheckState = OtaCheckState.UpdateAvailable(release))
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Không thể kết nối máy chủ cập nhật."))
                }
            }
        }
    }

    fun downloadAndInstallOta(apkUrl: String) {
        val ctx = getApplication<Application>()
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(0)) }
        viewModelScope.launch {
            val result = OtaUpdater.downloadApk(ctx, apkUrl) { pct ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(pct)) }
            }
            result.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(otaCheckState = OtaCheckState.ReadyToInstall(apkFile.absolutePath))
                }
                installReadyOtaApk(apkFile.absolutePath)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Lỗi tải gói cập nhật."))
                }
            }
        }
    }

    fun installReadyOtaApk(apkPath: String) {
        val ctx = getApplication<Application>()
        if (!OtaUpdater.canRequestPackageInstalls(ctx)) {
            showBanner("Vui lòng bật quyền cài đặt ứng dụng không rõ nguồn gốc để cập nhật.")
            OtaUpdater.openInstallPermissionSettings(ctx)
            return
        }
        try {
            OtaUpdater.installApk(ctx, File(apkPath))
        } catch (e: Exception) {
            _uiState.update {
                it.copy(otaCheckState = OtaCheckState.Error("Không thể mở trình cài đặt: ${e.message}"))
            }
        }
    }

    fun updateOnlineSyncConfig(cfg: OnlineSyncConfig) {
        OnlineSyncManager.saveConfig(getApplication(), cfg)
        _uiState.update { it.copy(onlineSyncConfig = cfg) }
    }

    fun syncOnlineNow() {
        val state = _uiState.value
        if (state.isSyncingOnline) return
        _uiState.update { it.copy(isSyncingOnline = true, onlineSyncStatus = "Đang bắt đầu đồng bộ...") }
        viewModelScope.launch {
            OnlineSyncManager.syncAllToSupabase(
                context = getApplication(),
                cfg = state.onlineSyncConfig,
                rootFolderPath = state.rootFolderPath
            ) { msg ->
                _uiState.update { it.copy(onlineSyncStatus = msg) }
            }.onSuccess { msg ->
                _uiState.update {
                    it.copy(
                        isSyncingOnline = false,
                        onlineSyncStatus = msg,
                        statusBannerMessage = msg
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncingOnline = false,
                        onlineSyncStatus = "Lỗi: ${err.message}",
                        statusBannerMessage = "Đồng bộ Online thất bại: ${err.message}"
                    )
                }
            }
        }
    }

    fun showOnlineWebQr() {
        val unitId = if (AppConfig.IS_MASTER_ADMIN) null else UnitAuthManager.getSession(getApplication())?.unitId
        val url = OnlineSyncManager.buildShareUrl(_uiState.value.onlineSyncConfig, unitId)
        showCustomUrlQr(
            title = "Web Online BĐBP (4G)",
            url = url,
            fileNamePrefix = "WebOnline_BDBP"
        )
    }

    fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }
}

