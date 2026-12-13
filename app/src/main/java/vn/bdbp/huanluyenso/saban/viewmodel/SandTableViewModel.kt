package vn.bdbp.huanluyenso.saban.viewmodel

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.network.OnlineSyncManager
import vn.bdbp.huanluyenso.saban.data.SaBanConfig
import vn.bdbp.huanluyenso.saban.data.MapTileDownloader
import vn.bdbp.huanluyenso.saban.data.ScenarioRepository
import vn.bdbp.huanluyenso.saban.model.MapBackgroundType
import vn.bdbp.huanluyenso.saban.model.OtaCheckState
import vn.bdbp.huanluyenso.saban.model.PlacedSymbol
import vn.bdbp.huanluyenso.saban.model.ScenarioPhase
import vn.bdbp.huanluyenso.saban.model.TacticalArrow
import vn.bdbp.huanluyenso.saban.model.TacticalCircle
import vn.bdbp.huanluyenso.saban.model.TacticalScenario
import vn.bdbp.huanluyenso.saban.model.TacticalSymbolType
import vn.bdbp.huanluyenso.saban.model.ToolMode
import vn.bdbp.huanluyenso.ota.OtaUpdater
import vn.bdbp.huanluyenso.saban.ui.canvas.MapRenderer
import vn.bdbp.huanluyenso.saban.ui.canvas.SymbolRenderer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SandTableUiState(
    val scenarios: List<TacticalScenario> = emptyList(),
    val currentScenario: TacticalScenario? = null,
    val currentPhaseIndex: Int = 0,
    val customMapBitmap: ImageBitmap? = null,
    val toolMode: ToolMode = ToolMode.VIEW_PAN,
    val selectedSymbolType: TacticalSymbolType = TacticalSymbolType.PATROL_FOOT,
    val drawIsFriendly: Boolean = true,
    val drawIsDashed: Boolean = false,
    val showGrid: Boolean = true,
    val selectedSymbolId: String? = null,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
    val isFullscreen: Boolean = false,
    val isQuizCheckMode: Boolean = false,
    val showScenariosDialog: Boolean = false,
    val showMapSettingsDialog: Boolean = false,
    val showOfflineMapDialog: Boolean = false,
    val showPhaseEditDialog: Boolean = false,
    val showOtaDialog: Boolean = false,
    val otaUrlText: String = vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL,
    val otaCheckState: OtaCheckState = OtaCheckState.Idle,
    val bannerMessage: String? = null
)

class SandTableViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SandTableUiState())
    val uiState: StateFlow<SandTableUiState> = _uiState.asStateFlow()

    private var quickSyncJob: Job? = null

    private fun scheduleQuickSaBanSync() {
        quickSyncJob?.cancel()
        quickSyncJob = viewModelScope.launch {
            delay(800)
            OnlineSyncManager.syncQuickSection(getApplication(), syncSaBan = true)
        }
    }

    init {
        OtaUpdater.cleanupOldOtaFiles(application)
        val list = ScenarioRepository.listScenarios(application)
        val first = list.firstOrNull()
        _uiState.update {
            it.copy(
                scenarios = list,
                currentScenario = first,
                currentPhaseIndex = 0,
                otaUrlText = ScenarioRepository.getOtaUrl(application)
            )
        }
        loadCustomMapBitmap(first?.customMapFileName)
    }

    private fun loadCustomMapBitmap(fileName: String?) {
        if (fileName.isNullOrBlank()) {
            _uiState.update { it.copy(customMapBitmap = null) }
            return
        }
        val file = File(ScenarioRepository.getCustomMapsDir(getApplication()), fileName)
        if (!file.exists()) {
            _uiState.update { it.copy(customMapBitmap = null) }
            return
        }
        val bmp = BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        _uiState.update { it.copy(customMapBitmap = bmp) }
    }

    fun selectScenario(scenario: TacticalScenario) {
        _uiState.update {
            it.copy(
                currentScenario = scenario,
                currentPhaseIndex = 0,
                selectedSymbolId = null,
                isPlaying = false,
                isQuizCheckMode = false,
                showScenariosDialog = false
            )
        }
        loadCustomMapBitmap(scenario.customMapFileName)
    }

    fun createNewScenario(name: String, mapType: MapBackgroundType) {
        val newScn = TacticalScenario(
            id = "scn_${System.currentTimeMillis()}",
            name = name.trim().ifBlank { "Phương án mới" },
            mapType = mapType,
            mapRealWidthMeters = 2000f,
            phases = listOf(
                ScenarioPhase(
                    id = "p_${System.currentTimeMillis()}",
                    title = "Giai đoạn 1: Tình huống ban đầu",
                    narration = "Giai đoạn 1: Bố trí lực lượng ban đầu trên địa bàn.",
                    symbols = emptyList()
                )
            )
        )
        ScenarioRepository.saveScenario(getApplication(), newScn)
        val updatedList = ScenarioRepository.listScenarios(getApplication())
        _uiState.update {
            it.copy(
                scenarios = updatedList,
                currentScenario = newScn,
                currentPhaseIndex = 0,
                showScenariosDialog = false,
                bannerMessage = "Đã tạo phương án: ${newScn.name}"
            )
        }
        loadCustomMapBitmap(null)
        scheduleQuickSaBanSync()
    }

    fun renameCurrentScenario(newName: String) {
        val scn = _uiState.value.currentScenario ?: return
        val updated = scn.copy(name = newName.trim().ifBlank { scn.name })
        saveAndUpdateScenario(updated)
    }

    fun deleteScenario(scenarioId: String) {
        ScenarioRepository.deleteScenario(getApplication(), scenarioId)
        val list = ScenarioRepository.listScenarios(getApplication())
        val nextCurrent = if (_uiState.value.currentScenario?.id == scenarioId) {
            list.firstOrNull()
        } else {
            _uiState.value.currentScenario
        }
        _uiState.update {
            it.copy(
                scenarios = list,
                currentScenario = nextCurrent,
                currentPhaseIndex = 0
            )
        }
        loadCustomMapBitmap(nextCurrent?.customMapFileName)
        scheduleQuickSaBanSync()
    }

    private fun saveAndUpdateScenario(updated: TacticalScenario) {
        ScenarioRepository.saveScenario(getApplication(), updated)
        val list = ScenarioRepository.listScenarios(getApplication())
        _uiState.update {
            it.copy(
                scenarios = list,
                currentScenario = updated
            )
        }
        scheduleQuickSaBanSync()
    }

    private fun updateCurrentPhase(transform: (ScenarioPhase) -> ScenarioPhase) {
        val state = _uiState.value
        val scn = state.currentScenario ?: return
        val idx = state.currentPhaseIndex.coerceIn(0, scn.phases.lastIndex)
        val newPhases = scn.phases.toMutableList()
        newPhases[idx] = transform(newPhases[idx])
        saveAndUpdateScenario(scn.copy(phases = newPhases))
    }

    fun setToolMode(mode: ToolMode) {
        _uiState.update { it.copy(toolMode = mode) }
    }

    fun setSelectedSymbolType(type: TacticalSymbolType) {
        _uiState.update {
            it.copy(
                selectedSymbolType = type,
                toolMode = ToolMode.PLACE_SYMBOL
            )
        }
    }

    fun setDrawStyle(isFriendly: Boolean, isDashed: Boolean) {
        _uiState.update { it.copy(drawIsFriendly = isFriendly, drawIsDashed = isDashed) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun toggleQuizCheckMode() {
        _uiState.update {
            val nextQuiz = !it.isQuizCheckMode
            it.copy(
                isQuizCheckMode = nextQuiz,
                isPlaying = false,
                currentPhaseIndex = 0,
                bannerMessage = if (nextQuiz) {
                    "Đã bật Chế độ Kiểm tra: Chiến sĩ kéo thả đội hình xử lý tình huống."
                } else {
                    "Đã hiện lại phương án chuẩn đầy đủ các giai đoạn."
                }
            )
        }
    }

    fun addSymbolAt(worldX: Float, worldY: Float) {
        val type = _uiState.value.selectedSymbolType
        val newSym = PlacedSymbol(
            id = "sym_${System.currentTimeMillis()}",
            type = type,
            label = type.label,
            x = worldX.coerceIn(30f, SaBanConfig.WORLD_WIDTH - 30f),
            y = worldY.coerceIn(30f, SaBanConfig.WORLD_HEIGHT - 30f),
            rotationDeg = 0f
        )
        updateCurrentPhase { phase ->
            phase.copy(symbols = phase.symbols + newSym)
        }
        _uiState.update { it.copy(selectedSymbolId = newSym.id) }
    }

    fun selectSymbol(symbolId: String?) {
        _uiState.update { it.copy(selectedSymbolId = symbolId) }
    }

    fun moveSymbol(symbolId: String, newX: Float, newY: Float) {
        updateCurrentPhase { phase ->
            phase.copy(
                symbols = phase.symbols.map { s ->
                    if (s.id == symbolId) {
                        s.copy(
                            x = newX.coerceIn(20f, SaBanConfig.WORLD_WIDTH - 20f),
                            y = newY.coerceIn(20f, SaBanConfig.WORLD_HEIGHT - 20f)
                        )
                    } else {
                        s
                    }
                }
            )
        }
    }

    fun updateSymbolDetails(symbolId: String, label: String, rotationDeg: Float) {
        updateCurrentPhase { phase ->
            phase.copy(
                symbols = phase.symbols.map { s ->
                    if (s.id == symbolId) s.copy(label = label, rotationDeg = rotationDeg) else s
                }
            )
        }
    }

    fun setSymbolPathWaypoints(symbolId: String, waypoints: List<Pair<Float, Float>>) {
        val state = _uiState.value
        val hasPrevPhase = state.currentPhaseIndex > 0
        updateCurrentPhase { phase ->
            phase.copy(
                symbols = phase.symbols.map { s ->
                    if (s.id == symbolId) {
                        if (waypoints.isEmpty()) {
                            s.copy(pathWaypoints = emptyList())
                        } else if (hasPrevPhase) {
                            // Ở GĐ 2+: điểm cuối nét vẽ chính là vị trí đích mới (không quay ngược về chỗ cũ)
                            val dest = waypoints.last()
                            s.copy(
                                x = dest.first,
                                y = dest.second,
                                pathWaypoints = waypoints.dropLast(1)
                            )
                        } else {
                            // Ở GĐ 1: giữ nguyên vị trí đầu s(x,y), lưu toàn bộ đường chạy tới cuối
                            s.copy(pathWaypoints = waypoints)
                        }
                    } else {
                        s
                    }
                }
            )
        }
        _uiState.update {
            it.copy(
                toolMode = ToolMode.VIEW_PAN,
                bannerMessage = if (waypoints.isNotEmpty()) "Đã lưu đường di chuyển (${waypoints.size} điểm) cho ký hiệu" else "Đã xóa đường di chuyển"
            )
        }
    }

    fun deleteSymbol(symbolId: String) {
        updateCurrentPhase { phase ->
            phase.copy(symbols = phase.symbols.filterNot { it.id == symbolId })
        }
        _uiState.update { it.copy(selectedSymbolId = null) }
    }

    fun addArrow(points: List<Pair<Float, Float>>) {
        if (points.size < 2) return
        val state = _uiState.value
        val arrow = TacticalArrow(
            id = "arr_${System.currentTimeMillis()}",
            points = points,
            isFriendly = state.drawIsFriendly,
            isDashed = state.drawIsDashed
        )
        updateCurrentPhase { phase -> phase.copy(arrows = phase.arrows + arrow) }
    }

    fun addCircle(centerX: Float, centerY: Float, radiusWorld: Float) {
        if (radiusWorld < 20f) return
        val state = _uiState.value
        val circle = TacticalCircle(
            id = "cir_${System.currentTimeMillis()}",
            centerX = centerX,
            centerY = centerY,
            radiusWorld = radiusWorld,
            isFriendly = state.drawIsFriendly,
            label = if (state.drawIsFriendly) "Khu vực kiểm soát" else "Vùng nguy hiểm"
        )
        updateCurrentPhase { phase -> phase.copy(circles = phase.circles + circle) }
    }

    fun undoLastDrawing() {
        updateCurrentPhase { phase ->
            when {
                phase.arrows.isNotEmpty() -> phase.copy(arrows = phase.arrows.dropLast(1))
                phase.circles.isNotEmpty() -> phase.copy(circles = phase.circles.dropLast(1))
                else -> phase
            }
        }
    }

    fun clearAllDrawings() {
        updateCurrentPhase { phase ->
            phase.copy(arrows = emptyList(), circles = emptyList())
        }
    }

    fun selectPhase(index: Int) {
        val scn = _uiState.value.currentScenario ?: return
        _uiState.update {
            it.copy(
                currentPhaseIndex = index.coerceIn(0, scn.phases.lastIndex),
                selectedSymbolId = null
            )
        }
    }

    fun addNextPhase() {
        val state = _uiState.value
        val scn = state.currentScenario ?: return
        val currPhase = scn.phases.getOrNull(state.currentPhaseIndex) ?: return
        val nextNum = scn.phases.size + 1
        val newPhase = ScenarioPhase(
            id = "p_${System.currentTimeMillis()}",
            title = "Giai đoạn $nextNum",
            narration = "Giai đoạn $nextNum: Diễn biến tiếp theo của phương án.",
            symbols = currPhase.symbols.map { it.copy() },
            arrows = emptyList(),
            circles = currPhase.circles.map { it.copy() }
        )
        val updated = scn.copy(phases = scn.phases + newPhase)
        saveAndUpdateScenario(updated)
        _uiState.update {
            it.copy(
                currentPhaseIndex = updated.phases.lastIndex,
                bannerMessage = "Đã thêm Giai đoạn $nextNum (giữ nguyên vị trí từ giai đoạn trước)."
            )
        }
    }

    fun updateCurrentPhaseNarration(title: String, narration: String) {
        updateCurrentPhase { phase ->
            phase.copy(title = title.trim().ifBlank { phase.title }, narration = narration.trim())
        }
    }

    fun deleteCurrentPhase() {
        val state = _uiState.value
        val scn = state.currentScenario ?: return
        if (scn.phases.size <= 1) {
            showBanner("Phương án phải có ít nhất 1 giai đoạn.")
            return
        }
        val idx = state.currentPhaseIndex.coerceIn(0, scn.phases.lastIndex)
        val newPhases = scn.phases.toMutableList().apply { removeAt(idx) }
        val updated = scn.copy(phases = newPhases)
        saveAndUpdateScenario(updated)
        val newIdx = idx.coerceAtMost(newPhases.lastIndex)
        _uiState.update {
            it.copy(
                currentPhaseIndex = newIdx,
                selectedSymbolId = null,
                bannerMessage = "Đã xóa giai đoạn ${idx + 1}."
            )
        }
    }

    fun setPlaying(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing, selectedSymbolId = null) }
    }

    fun cyclePlaybackSpeed() {
        _uiState.update {
            val next = when (it.playbackSpeed) {
                0.5f -> 1f
                1f -> 2f
                else -> 0.5f
            }
            it.copy(playbackSpeed = next)
        }
    }

    fun updateMapSettings(mapType: MapBackgroundType, realWidthMeters: Float) {
        val scn = _uiState.value.currentScenario ?: return
        val updated = scn.copy(
            mapType = mapType,
            mapRealWidthMeters = realWidthMeters.coerceIn(100f, 100000f)
        )
        saveAndUpdateScenario(updated)
    }

    fun applyDownloadedMap(patchBitmap: Bitmap, realWidthMeters: Float) {
        MapTileDownloader.savePatchToCustomMaps(getApplication(), patchBitmap).onSuccess { fileName ->
            val scn = _uiState.value.currentScenario ?: return@onSuccess
            val updated = scn.copy(
                mapType = MapBackgroundType.CUSTOM_IMAGE,
                customMapFileName = fileName,
                mapRealWidthMeters = realWidthMeters.coerceIn(100f, 100000f)
            )
            saveAndUpdateScenario(updated)
            loadCustomMapBitmap(fileName)
            _uiState.update { it.copy(showOfflineMapDialog = false) }
            showBanner("Đã lưu bản đồ địa hình Offline (rộng ${realWidthMeters.toInt()} m).")
        }.onFailure { err ->
            showBanner("Lỗi lưu bản đồ Offline: ${err.message}")
        }
    }

    fun applyScaleCalibration(worldDistance: Float, realMeters: Float) {
        if (worldDistance <= 5f || realMeters <= 0f) {
            showBanner("Khoảng cách chấm điểm hoặc số mét không hợp lệ.")
            return
        }
        val scn = _uiState.value.currentScenario ?: return
        val newWidth = (SaBanConfig.WORLD_WIDTH * realMeters / worldDistance).coerceIn(100f, 100000f)
        val updated = scn.copy(mapRealWidthMeters = newWidth)
        saveAndUpdateScenario(updated)
        _uiState.update { it.copy(toolMode = ToolMode.VIEW_PAN) }
        showBanner("Đã chuẩn hóa tỷ lệ bản đồ: chiều rộng = ${newWidth.toInt()} m")
    }

    fun importCustomMapImage(uri: Uri) {
        ScenarioRepository.importMapImage(getApplication(), uri).onSuccess { fileName ->
            val scn = _uiState.value.currentScenario ?: return@onSuccess
            val updated = scn.copy(mapType = MapBackgroundType.CUSTOM_IMAGE, customMapFileName = fileName)
            saveAndUpdateScenario(updated)
            loadCustomMapBitmap(fileName)
            showBanner("Đã nạp ảnh bản đồ địa bàn mới.")
        }.onFailure { err ->
            showBanner("Lỗi nạp ảnh bản đồ: ${err.message}")
        }
    }

    fun importScenarioJson(uri: Uri) {
        ScenarioRepository.importScenarioJson(getApplication(), uri).onSuccess { scn ->
            val list = ScenarioRepository.listScenarios(getApplication())
            _uiState.update {
                it.copy(
                    scenarios = list,
                    currentScenario = scn,
                    currentPhaseIndex = 0,
                    showScenariosDialog = false,
                    bannerMessage = "Đã nhập phương án: ${scn.name}"
                )
            }
        }.onFailure { err ->
            showBanner("Lỗi nhập kịch bản: ${err.message}")
        }
    }

    fun exportCurrentScenario(uri: Uri) {
        val scn = _uiState.value.currentScenario ?: return
        ScenarioRepository.exportScenarioToUri(getApplication(), scn, uri).onSuccess {
            showBanner("Đã xuất tệp kịch bản thành công.")
        }.onFailure { err ->
            showBanner("Lỗi xuất kịch bản: ${err.message}")
        }
    }

    fun saveSnapshotToGallery() {
        val state = _uiState.value
        val scn = state.currentScenario ?: return
        val phase = scn.phases.getOrNull(state.currentPhaseIndex) ?: return

        val width = SaBanConfig.WORLD_WIDTH.toInt()
        val height = SaBanConfig.WORLD_HEIGHT.toInt()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val composeCanvas = Canvas(bitmap.asImageBitmap())
        val drawScope = CanvasDrawScope()

        drawScope.draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = composeCanvas,
            size = androidx.compose.ui.geometry.Size(width.toFloat(), height.toFloat())
        ) {
            MapRenderer.drawMapLayer(this, scn.mapType, state.customMapBitmap, state.showGrid)
            phase.circles.forEach { SymbolRenderer.drawTacticalCircle(this, it, scn.mapRealWidthMeters) }
            phase.arrows.forEach { SymbolRenderer.drawTacticalArrow(this, it, 1f) }
            phase.symbols.forEach { SymbolRenderer.drawSymbol(this, it, isSelected = false, radarPulse = 0f) }
        }

        val ctx = getApplication<Application>()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "SaBan_${timestamp}.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SaBanSo_BDBP")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Không thể tạo tệp ảnh.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                showBanner("Đã lưu ảnh sa bàn: Pictures/SaBanSo_BDBP/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "SaBanSo_BDBP")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(ctx, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                showBanner("Đã lưu ảnh sa bàn: ${outFile.absolutePath}")
            }
        } catch (e: Exception) {
            showBanner("Lỗi lưu ảnh sa bàn: ${e.message}")
        } finally {
            bitmap.recycle()
        }
    }

    fun setDialogVisibility(
        scenarios: Boolean? = null,
        mapSettings: Boolean? = null,
        offlineMap: Boolean? = null,
        phaseEdit: Boolean? = null,
        ota: Boolean? = null
    ) {
        _uiState.update {
            it.copy(
                showScenariosDialog = scenarios ?: it.showScenariosDialog,
                showMapSettingsDialog = mapSettings ?: it.showMapSettingsDialog,
                showOfflineMapDialog = offlineMap ?: it.showOfflineMapDialog,
                showPhaseEditDialog = phaseEdit ?: it.showPhaseEditDialog,
                showOtaDialog = ota ?: it.showOtaDialog,
                otaCheckState = if (ota == true) OtaCheckState.Idle else it.otaCheckState
            )
        }
    }

    fun updateOtaUrl(url: String) {
        ScenarioRepository.saveOtaUrl(getApplication(), url)
        _uiState.update { it.copy(otaUrlText = url) }
    }

    fun checkOtaUpdate() {
        val url = _uiState.value.otaUrlText.trim()
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Checking) }
        viewModelScope.launch {
            OtaUpdater.checkForUpdate(url).onSuccess { rel ->
                _uiState.update {
                    it.copy(
                        otaCheckState = if (rel == null) {
                            OtaCheckState.UpToDate(vn.bdbp.huanluyenso.data.AppConfig.VERSION_NAME)
                        } else {
                            OtaCheckState.UpdateAvailable(
                                vn.bdbp.huanluyenso.saban.model.OtaReleaseInfo(
                                    version = rel.version,
                                    buildNumber = rel.buildNumber,
                                    apkUrl = rel.apkUrl,
                                    releaseNotes = rel.releaseNotes
                                )
                            )
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Lỗi kiểm tra OTA")) }
            }
        }
    }

    fun downloadAndInstallOta(apkUrl: String) {
        val ctx = getApplication<Application>()
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(0)) }
        viewModelScope.launch {
            OtaUpdater.downloadApk(ctx, apkUrl) { pct ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(pct)) }
            }.onSuccess { file ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.ReadyToInstall(file.absolutePath)) }
                installReadyOtaApk(file.absolutePath)
            }.onFailure { err ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Lỗi tải OTA")) }
            }
        }
    }

    fun installReadyOtaApk(apkPath: String) {
        val ctx = getApplication<Application>()
        if (!OtaUpdater.canRequestPackageInstalls(ctx)) {
            showBanner("Vui lòng bật quyền cài đặt từ nguồn này để cập nhật.")
            OtaUpdater.openInstallPermissionSettings(ctx)
            return
        }
        OtaUpdater.installApk(ctx, File(apkPath))
    }

    fun showBanner(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}
