package vn.bdbp.huanluyenso

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.bdbp.huanluyenso.data.AppConfig
import vn.bdbp.huanluyenso.data.WeaponInfo
import vn.bdbp.huanluyenso.data.WeaponRepository
import vn.bdbp.huanluyenso.chambia.ui.ChamBiaScreen
import vn.bdbp.huanluyenso.network.UnitAuthManager
import vn.bdbp.huanluyenso.ota.OtaUpdater
import vn.bdbp.huanluyenso.saban.ui.SaBanScreen
import vn.bdbp.huanluyenso.ui.MainViewModel
import vn.bdbp.huanluyenso.ui.components.OtaDialog
import vn.bdbp.huanluyenso.ui.components.PermissionDialog
import vn.bdbp.huanluyenso.ui.components.QrPreviewDialog
import vn.bdbp.huanluyenso.ui.screens.DashboardScreen
import vn.bdbp.huanluyenso.ui.screens.FileBrowserScreen
import vn.bdbp.huanluyenso.ui.screens.HomeScreen
import vn.bdbp.huanluyenso.ui.screens.UnitLoginScreen
import vn.bdbp.huanluyenso.ui.screens.WeaponDetailScreen
import vn.bdbp.huanluyenso.ui.screens.WifiQrScreen
import vn.bdbp.huanluyenso.ui.theme.HocLieuSoTheme
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreenDark
import vn.bdbp.huanluyenso.ui.theme.StarYellow
import vn.bdbp.huanluyenso.util.StorageUtils

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OtaUpdater.cleanupOldOtaFiles(applicationContext)
        setContent {
            HocLieuSoTheme {
                HuanLuyenSoApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuanLuyenSoApp(viewModel: MainViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val serverState by viewModel.serverState.collectAsState()
    val activeDisplayUrl by viewModel.activeDisplayUrl.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedWeapon by remember { mutableStateOf<WeaponInfo?>(null) }
    var is3DFullscreen by remember { mutableStateOf(false) }
    var isSaBanFullscreen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var unitSession by remember {
        mutableStateOf(if (AppConfig.IS_MASTER_ADMIN) null else UnitAuthManager.getSession(context))
    }
    if (!AppConfig.IS_MASTER_ADMIN && unitSession == null) {
        UnitLoginScreen(onLoggedIn = { unitSession = it })
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var customWeapons by remember { mutableStateOf(WeaponRepository.getCustomWeapons(context)) }
    val allWeapons = remember(customWeapons) {
        WeaponRepository.getBuiltInWeapons() + customWeapons
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState()
                viewModel.refreshNetworkInterfaces()
                viewModel.refreshBatteryOptimizationState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissionState()
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolvedPath = StorageUtils.resolveTreeUriToFilePath(uri)
            if (!resolvedPath.isNullOrBlank()) {
                viewModel.setRootFolderPath(resolvedPath)
                viewModel.showBanner("Đã chọn thư mục: $resolvedPath")
            } else {
                viewModel.showBanner("Không thể xác định đường dẫn thực của thư mục này.")
            }
        }
    }

    val glbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            WeaponRepository.importCustomGlb(context, uri).onSuccess { imported ->
                customWeapons = WeaponRepository.getCustomWeapons(context)
                selectedWeapon = imported
                viewModel.showBanner("Đã nạp mô hình 3D: ${imported.name}")
            }.onFailure { err ->
                viewModel.showBanner("Lỗi nạp file .glb: ${err.message}")
            }
        }
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } else {
            val perms = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            legacyStoragePermissionLauncher.launch(perms)
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = selectedWeapon != null || selectedTab == 1) {
        if (selectedWeapon != null) {
            if (is3DFullscreen) {
                is3DFullscreen = false
            } else {
                selectedWeapon = null
            }
        } else if (selectedTab == 1) {
            if (!viewModel.navigateUpInBrowser()) {
                selectedTab = 0
            }
        }
    }

    Scaffold(
        topBar = {
            if (!is3DFullscreen && selectedTab != 4 && selectedTab != 5) {
                TopAppBar(
                    navigationIcon = {
                        if (selectedWeapon != null) {
                            IconButton(onClick = { selectedWeapon = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Quay lại",
                                    tint = Color.White
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (selectedWeapon == null) {
                                Image(
                                    painter = painterResource(id = R.drawable.bdbp_logo),
                                    contentDescription = "Biểu trưng BĐBP",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, StarYellow, CircleShape)
                                        .background(Color.White, CircleShape)
                                )
                            }
                            Column {
                                Text(
                                    text = selectedWeapon?.name ?: "HUẤN LUYỆN SỐ BĐBP",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = selectedWeapon?.subtitle ?: if (serverState.isRunning) {
                                        "Đang phát: ${serverState.activeUrl}"
                                    } else {
                                        "Học liệu + Vũ khí 3D • v${AppConfig.VERSION_NAME}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StarYellow
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MilitaryGreenDark)
                )
            }
        },
        bottomBar = {
            if (selectedWeapon == null && !(selectedTab == 4 && isSaBanFullscreen)) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                        label = { Text("Điều khiển", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = {
                            viewModel.refreshFolderContents()
                            selectedTab = 1
                        },
                        icon = { Icon(Icons.Default.FolderCopy, contentDescription = null) },
                        label = { Text("Học liệu", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.ViewInAr, contentDescription = null) },
                        label = { Text("Vũ khí 3D", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Wifi, contentDescription = null) },
                        label = { Text("Wi-Fi", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Map, contentDescription = null) },
                        label = { Text("Sa bàn", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                    NavigationBarItem(
                        selected = selectedTab == 5,
                        onClick = { selectedTab = 5 },
                        icon = { Icon(Icons.Default.GpsFixed, contentDescription = null) },
                        label = { Text("Chấm bia", fontSize = 10.sp, maxLines = 1, softWrap = false) },
                        colors = navColors
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 2 && selectedWeapon == null) {
                ExtendedFloatingActionButton(
                    onClick = { glbPickerLauncher.launch(arrayOf("*/*")) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Thêm mô hình 3D (.glb)", fontWeight = FontWeight.Bold) }
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            val activeWeapon = selectedWeapon
            if (activeWeapon != null) {
                WeaponDetailScreen(
                    weapon = activeWeapon,
                    isFullscreen = is3DFullscreen,
                    onToggleFullscreen = { is3DFullscreen = it }
                )
            } else {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(220)) { w -> dir * w / 5 } + fadeIn(tween(220)))
                            .togetherWith(
                                slideOutHorizontally(tween(180)) { w -> -dir * w / 5 } + fadeOut(tween(180))
                            )
                    },
                    label = "mainTabTransition"
                ) { tab ->
                    when (tab) {
                        0 -> DashboardScreen(
                            uiState = uiState,
                            serverState = serverState,
                            activeDisplayUrl = activeDisplayUrl,
                            onToggleServer = { viewModel.toggleServer() },
                            onRefreshInterfaces = { viewModel.refreshNetworkInterfaces() },
                            onSelectInterface = { viewModel.selectNetworkInterface(it) },
                            onPortChange = { viewModel.updatePortText(it) },
                            onCopyUrl = { viewModel.copyUrlToClipboard(it) },
                            onShowHomeQr = { viewModel.showHomeQr() },
                            onShowFixedDomainQr = { fixedUrl ->
                                viewModel.showCustomUrlQr(
                                    title = "Trang chủ (Tên miền cố định)",
                                    url = fixedUrl,
                                    fileNamePrefix = "TrangChu_TenMienCoDinh"
                                )
                            },
                            onShowWeb3DQr = { viewModel.showWeb3DQr() },
                            onPickFolder = { folderPickerLauncher.launch(null) },
                            onOpenPermissionGuide = { viewModel.setPermissionGuideVisible(true) },
                            onRequestIgnoreBatteryOptimizations = {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    viewModel.showBanner("Không thể mở cài đặt tối ưu pin trên thiết bị này.")
                                }
                            },
                            onOpenOtaDialog = { viewModel.openOtaDialog() },
                            onUpdateOnlineConfig = { viewModel.updateOnlineSyncConfig(it) },
                            onSyncOnline = { viewModel.syncOnlineNow() },
                            onShowOnlineQr = { viewModel.showOnlineWebQr() },
                            unitSession = unitSession,
                            onUnitLoggedOut = { unitSession = null }
                        )

                        1 -> FileBrowserScreen(
                            uiState = uiState,
                            onOpenFolder = { viewModel.openSubfolder(it) },
                            onNavigateUp = { viewModel.navigateUpInBrowser() },
                            onRefresh = { viewModel.refreshFolderContents() },
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onShowItemQr = { viewModel.showItemQr(it) },
                            onPickFolder = { folderPickerLauncher.launch(null) }
                        )

                        2 -> HomeScreen(
                            weapons = allWeapons,
                            onSelectWeapon = {
                                is3DFullscreen = false
                                selectedWeapon = it
                            }
                        )

                        3 -> WifiQrScreen(
                            uiState = uiState,
                            activeDisplayUrl = activeDisplayUrl,
                            isServerRunning = serverState.isRunning,
                            onSsidChange = { viewModel.updateWifiSsid(it) },
                            onPasswordChange = { viewModel.updateWifiPassword(it) },
                            onSecurityChange = { viewModel.updateWifiSecurity(it) },
                            onSaveWifiQr = { viewModel.saveWifiQrToGallery() },
                            onCopyUrl = { viewModel.copyUrlToClipboard(it) },
                            onShowSubUrlQr = { title, path, prefix ->
                                viewModel.showSubUrlQr(title, path, prefix)
                            },
                            onShowCustomUrlQr = { title, url, prefix ->
                                viewModel.showCustomUrlQr(title, url, prefix)
                            }
                        )

                        4 -> SaBanScreen(
                            onFullscreenChanged = { isSaBanFullscreen = it }
                        )

                        else -> ChamBiaScreen()
                    }
                }
            }
        }
    }

    if (uiState.showPermissionGuide) {
        PermissionDialog(
            onRequestPermission = {
                viewModel.setPermissionGuideVisible(false)
                requestStorageAccess()
            },
            onDismiss = { viewModel.setPermissionGuideVisible(false) }
        )
    }

    val activeQr = uiState.qrDialogData
    if (activeQr != null) {
        QrPreviewDialog(
            data = activeQr,
            onSaveToGallery = { viewModel.saveQrDialogToGallery(it) },
            onDismiss = { viewModel.dismissQrDialog() }
        )
    }

    if (uiState.showOtaDialog) {
        OtaDialog(
            otaState = uiState.otaCheckState,
            otaUrlText = uiState.otaUrlText,
            onOtaUrlChange = { viewModel.updateOtaUrl(it) },
            onCheckNow = { viewModel.checkOtaUpdate() },
            onDownloadAndInstall = { viewModel.downloadAndInstallOta(it) },
            onInstallReadyApk = { viewModel.installReadyOtaApk(it) },
            onDismiss = { viewModel.dismissOtaDialog() }
        )
    }
}
