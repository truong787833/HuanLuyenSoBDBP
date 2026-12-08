package vn.bdbp.huanluyenso.saban.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.saban.audio.PhaseNarrationSpeaker
import vn.bdbp.huanluyenso.saban.data.SaBanConfig
import vn.bdbp.huanluyenso.saban.model.MapBackgroundType
import vn.bdbp.huanluyenso.saban.model.PlacedSymbol
import vn.bdbp.huanluyenso.saban.model.SymbolFaction
import vn.bdbp.huanluyenso.saban.model.SymbolGroup
import vn.bdbp.huanluyenso.saban.model.TacticalArrow
import vn.bdbp.huanluyenso.saban.model.TacticalCircle
import vn.bdbp.huanluyenso.saban.model.TacticalSymbolType
import vn.bdbp.huanluyenso.saban.model.ToolMode
import vn.bdbp.huanluyenso.saban.ui.canvas.MapRenderer
import vn.bdbp.huanluyenso.saban.ui.canvas.SymbolRenderer
import vn.bdbp.huanluyenso.saban.ui.components.MapSettingsDialog
import vn.bdbp.huanluyenso.saban.ui.components.OfflineMapDownloadDialog
import vn.bdbp.huanluyenso.saban.ui.components.OtaDialog
import vn.bdbp.huanluyenso.saban.ui.components.PhaseNarrationDialog
import vn.bdbp.huanluyenso.saban.ui.components.ScaleCalibrationDialog
import vn.bdbp.huanluyenso.saban.ui.components.ScenariosDialog
import vn.bdbp.huanluyenso.saban.ui.components.SymbolEditDialog
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreenDark
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreenLight
import vn.bdbp.huanluyenso.ui.theme.StarYellow
import vn.bdbp.huanluyenso.ui.theme.TacticalRed
import vn.bdbp.huanluyenso.ui.theme.TargetBlue
import vn.bdbp.huanluyenso.saban.viewmodel.SandTableViewModel
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaBanScreen(onFullscreenChanged: (Boolean) -> Unit = {}, vm: SandTableViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val scenario = uiState.currentScenario
    val phases = scenario?.phases ?: emptyList()
    val currentPhase = phases.getOrNull(uiState.currentPhaseIndex)
    val prevPhase = phases.getOrNull(uiState.currentPhaseIndex - 1)

    // Launchers for custom map image & scenario JSON import/export
    val pickMapLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { vm.importCustomMapImage(it) }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.importScenarioJson(it) }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { vm.exportCurrentScenario(it) }
    }

    // Banner snackbar
    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    // Viewport pan & zoom
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    // Interactive drawing temp states
    var activeArrowPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var circleCenterWorld by remember { mutableStateOf<Offset?>(null) }
    var circleEdgeWorld by remember { mutableStateOf<Offset?>(null) }
    var measureP1World by remember { mutableStateOf<Offset?>(null) }
    var measureP2World by remember { mutableStateOf<Offset?>(null) }
    var calibrationWorldDistForDialog by remember { mutableStateOf<Float?>(null) }

    var editingSymbol by remember { mutableStateOf<PlacedSymbol?>(null) }

    // Reset pan/zoom when scenario changes
    LaunchedEffect(scenario?.id) {
        zoom = 1f
        pan = Offset.Zero
        measureP1World = null
        measureP2World = null
    }

    // Play simulation loop synced with offline Vietnamese TTS narration
    val context = LocalContext.current
    val speaker = remember { PhaseNarrationSpeaker(context) }
    DisposableEffect(Unit) {
        onDispose { speaker.shutdown() }
    }

    val transitionAnim = remember { Animatable(0f) }
    LaunchedEffect(
        uiState.isPlaying,
        uiState.currentPhaseIndex,
        uiState.playbackSpeed,
        scenario?.id
    ) {
        if (!uiState.isPlaying || scenario == null) {
            speaker.stop()
            transitionAnim.snapTo(1f)
            return@LaunchedEffect
        }

        val activePhase = scenario.phases.getOrNull(uiState.currentPhaseIndex)
        val narrationText = if (!uiState.isQuizCheckMode && activePhase != null) {
            val body = activePhase.narration.trim()
            val title = activePhase.title.trim()
            when {
                body.isNotEmpty() && body.startsWith("Giai đoạn", ignoreCase = true) -> body
                body.isNotEmpty() && title.isNotEmpty() -> "$title. $body"
                body.isNotEmpty() -> body
                else -> title
            }
        } else {
            ""
        }

        coroutineScope {
            val speakJob = launch {
                if (narrationText.isNotBlank()) {
                    speaker.speakAndWait(narrationText, uiState.playbackSpeed)
                }
            }

            val hasPhase0Paths = currentPhase?.symbols?.any { it.pathWaypoints.isNotEmpty() } == true
            if (uiState.currentPhaseIndex > 0 || hasPhase0Paths) {
                transitionAnim.snapTo(0f)
                val durationMs = (2600f / uiState.playbackSpeed).toInt().coerceAtLeast(500)
                transitionAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                )
            } else {
                transitionAnim.snapTo(1f)
                delay((1200f / uiState.playbackSpeed).toLong().coerceAtLeast(400L))
            }

            speakJob.join()
            if (uiState.currentPhaseIndex >= scenario.phases.lastIndex) {
                delay(650L)
                vm.setPlaying(false)
            } else {
                delay((450f / uiState.playbackSpeed).toLong().coerceAtLeast(180L))
                vm.selectPhase(uiState.currentPhaseIndex + 1)
            }
        }
    }

    // Radar pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val radarPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarPulse"
    )

    val selectedSymbol = currentPhase?.symbols?.find { it.id == uiState.selectedSymbolId }

    LaunchedEffect(uiState.isFullscreen) { onFullscreenChanged(uiState.isFullscreen) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!uiState.isFullscreen) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MilitaryGreenDark,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = vn.bdbp.huanluyenso.R.drawable.bdbp_logo),
                                contentDescription = "Logo BĐBP",
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, StarYellow, CircleShape)
                            )
                            Column {
                                Text(
                                    text = "SA BÀN CHIẾN THUẬT SỐ",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = scenario?.name ?: "Chưa chọn phương án",
                                    fontSize = 11.sp,
                                    color = StarYellow,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        var showMoreMenu by remember { mutableStateOf(false) }
                        IconButton(onClick = { vm.setDialogVisibility(scenarios = true) }) {
                            Icon(Icons.Default.FolderOpen, contentDescription = "Phương án")
                        }
                        IconButton(onClick = { vm.setDialogVisibility(mapSettings = true) }) {
                            Icon(Icons.Default.Map, contentDescription = "Bản đồ & Tỷ lệ")
                        }
                        IconButton(onClick = { vm.toggleFullscreen() }) {
                            Icon(Icons.Default.Fullscreen, contentDescription = "Trình chiếu TV")
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Tùy chọn khác")
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.showGrid) "Tắt lưới tọa độ" else "Bật lưới tọa độ"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        vm.toggleGrid()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.isQuizCheckMode) "Tắt chế độ kiểm tra" else "Bật chế độ kiểm tra"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.School, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        vm.toggleQuizCheckMode()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Lưu ảnh sa bàn (PNG)") },
                                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        vm.saveSnapshotToGallery()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Cập nhật ứng dụng (OTA)") },
                                    leadingIcon = { Icon(Icons.Default.SystemUpdate, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        vm.setDialogVisibility(ota = true)
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Quiz Mode Banner
            AnimatedVisibility(visible = uiState.isQuizCheckMode && !uiState.isFullscreen) {
                Surface(
                    color = Color(0xFFFFF3E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CHẾ ĐỘ KIỂM TRA: Chiến sĩ kéo thả bố trí lực lượng xử lý tình huống (Đã ẩn thuyết minh)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE65100),
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = { vm.toggleQuizCheckMode() },
                            label = { Text("Tắt KT", fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Scale Calibration Banner
            AnimatedVisibility(visible = uiState.toolMode == ToolMode.CALIBRATE_SCALE && !uiState.isFullscreen) {
                Surface(
                    color = Color(0xFFE3F2FD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CHUẨN HÓA TỶ LỆ: Kéo 1 đường nối 2 điểm đã biết khoảng cách thực tế trên ảnh",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TargetBlue,
                            modifier = Modifier.weight(1f)
                        )
                        AssistChip(
                            onClick = {
                                measureP1World = null
                                measureP2World = null
                                vm.setToolMode(ToolMode.VIEW_PAN)
                            },
                            label = { Text("Hủy", fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Tool strip (hidden in Fullscreen or while Playing)
            if (!uiState.isFullscreen && !uiState.isPlaying) {
                Surface(
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ToolModeButton(
                                label = "Di chuyển",
                                icon = Icons.Default.PanTool,
                                selected = uiState.toolMode == ToolMode.VIEW_PAN,
                                onClick = { vm.setToolMode(ToolMode.VIEW_PAN) }
                            )
                            ToolModeButton(
                                label = "Đặt ký hiệu",
                                icon = Icons.Default.AddLocationAlt,
                                selected = uiState.toolMode == ToolMode.PLACE_SYMBOL,
                                onClick = { vm.setToolMode(ToolMode.PLACE_SYMBOL) }
                            )
                            ToolModeButton(
                                label = "Mũi tên",
                                icon = Icons.Default.NearMe,
                                selected = uiState.toolMode == ToolMode.DRAW_ARROW,
                                onClick = { vm.setToolMode(ToolMode.DRAW_ARROW) }
                            )
                            ToolModeButton(
                                label = "Vòng vây",
                                icon = Icons.Default.RadioButtonUnchecked,
                                selected = uiState.toolMode == ToolMode.DRAW_CIRCLE,
                                onClick = { vm.setToolMode(ToolMode.DRAW_CIRCLE) }
                            )
                            ToolModeButton(
                                label = "Đo (m)",
                                icon = Icons.Default.Straighten,
                                selected = uiState.toolMode == ToolMode.MEASURE,
                                onClick = { vm.setToolMode(ToolMode.MEASURE) }
                            )

                            Spacer(Modifier.width(4.dp))

                            if (uiState.toolMode == ToolMode.DRAW_ARROW || uiState.toolMode == ToolMode.DRAW_CIRCLE) {
                                FilterChip(
                                    selected = uiState.drawIsFriendly,
                                    onClick = {
                                        vm.setDrawStyle(
                                            isFriendly = !uiState.drawIsFriendly,
                                            isDashed = uiState.drawIsDashed
                                        )
                                    },
                                    label = {
                                        Text(
                                            if (uiState.drawIsFriendly) "Ta (Đỏ)" else "Địch/ĐT (Xanh)",
                                            fontSize = 11.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TacticalRed.copy(alpha = 0.15f),
                                        selectedLabelColor = TacticalRed,
                                        containerColor = TargetBlue.copy(alpha = 0.15f),
                                        labelColor = TargetBlue
                                    )
                                )
                                if (uiState.toolMode == ToolMode.DRAW_ARROW) {
                                    FilterChip(
                                        selected = uiState.drawIsDashed,
                                        onClick = {
                                            vm.setDrawStyle(
                                                isFriendly = uiState.drawIsFriendly,
                                                isDashed = !uiState.drawIsDashed
                                            )
                                        },
                                        label = {
                                            Text(
                                                if (uiState.drawIsDashed) "Nét đứt" else "Nét liền",
                                                fontSize = 11.sp
                                            )
                                        }
                                    )
                                }
                            }

                            IconButton(
                                onClick = { vm.undoLastDrawing() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = "Hoàn tác nét vẽ", tint = MilitaryGreenDark)
                            }
                            IconButton(
                                onClick = { vm.clearAllDrawings() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Xóa nét vẽ", tint = TacticalRed)
                            }
                            IconButton(
                                onClick = {
                                    zoom = 1f
                                    pan = Offset.Zero
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Đặt lại góc nhìn", tint = MilitaryGreenDark)
                            }
                        }

                        // Symbol Palette when PLACE_SYMBOL is active (phân nhóm chuẩn quân sự)
                        AnimatedVisibility(visible = uiState.toolMode == ToolMode.PLACE_SYMBOL) {
                            var selectedGroup by remember { mutableStateOf(uiState.selectedSymbolType.group) }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF3F6F4))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SymbolGroup.entries.forEach { grp ->
                                        FilterChip(
                                            selected = selectedGroup == grp,
                                            onClick = { selectedGroup = grp },
                                            label = { Text(grp.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TacticalSymbolType.entries
                                        .filter { it.group == selectedGroup }
                                        .forEach { symType ->
                                            val isSel = uiState.selectedSymbolType == symType
                                            val factionColor = if (symType.faction == SymbolFaction.FRIENDLY) TacticalRed else TargetBlue
                                            FilterChip(
                                                selected = isSel,
                                                onClick = { vm.setSelectedSymbolType(symType) },
                                                label = { Text(symType.label, fontSize = 11.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = factionColor,
                                                    selectedLabelColor = Color.White,
                                                    labelColor = factionColor
                                                )
                                            )
                                        }
                                }
                            }
                        }
                    }
                }
            }

            // MAIN SAND TABLE CANVAS
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(if (uiState.isFullscreen) 0.dp else 6.dp)
                    .clip(RoundedCornerShape(if (uiState.isFullscreen) 0.dp else 10.dp))
                    .border(
                        width = if (uiState.isFullscreen) 0.dp else 1.5.dp,
                        color = MilitaryGreenDark.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(if (uiState.isFullscreen) 0.dp else 10.dp)
                    )
                    .background(Color(0xFF102016))
                    .clipToBounds()
            ) {
                val baseScale = remember(canvasSize) {
                    if (canvasSize.width <= 0 || canvasSize.height <= 0) 1f
                    else min(
                        canvasSize.width / SaBanConfig.WORLD_WIDTH,
                        canvasSize.height / SaBanConfig.WORLD_HEIGHT
                    )
                }
                val totalScale = baseScale * zoom
                val worldOriginOnScreen = Offset(
                    canvasSize.width / 2f + pan.x - (SaBanConfig.WORLD_WIDTH * totalScale) / 2f,
                    canvasSize.height / 2f + pan.y - (SaBanConfig.WORLD_HEIGHT * totalScale) / 2f
                )

                val latestUiState by rememberUpdatedState(uiState)
                val latestCanvasSize by rememberUpdatedState(canvasSize)
                val latestZoom by rememberUpdatedState(zoom)
                val latestPan by rememberUpdatedState(pan)

                fun screenToWorldLatest(screen: Offset): Offset {
                    val cSize = latestCanvasSize
                    if (cSize.width <= 0 || cSize.height <= 0) return Offset.Zero
                    val bScale = min(
                        cSize.width / SaBanConfig.WORLD_WIDTH,
                        cSize.height / SaBanConfig.WORLD_HEIGHT
                    )
                    val tScale = bScale * latestZoom
                    if (tScale <= 0f) return Offset.Zero
                    val origin = Offset(
                        cSize.width / 2f + latestPan.x - (SaBanConfig.WORLD_WIDTH * tScale) / 2f,
                        cSize.height / 2f + latestPan.y - (SaBanConfig.WORLD_HEIGHT * tScale) / 2f
                    )
                    return (screen - origin) / tScale
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downScreenPos = firstDown.position
                                val downWorldPos = screenToWorldLatest(downScreenPos)

                                var draggingSymbolId: String? = null
                                var isMoved = false
                                var isMultiTouch = false

                                val stDown = latestUiState
                                val curPhase = stDown.currentScenario?.phases
                                    ?.getOrNull(stDown.currentPhaseIndex)

                                if (!stDown.isPlaying) {
                                    when (stDown.toolMode) {
                                        ToolMode.VIEW_PAN -> {
                                            val hitRadius = 48f / latestZoom.coerceAtLeast(0.7f)
                                            val hit = curPhase?.symbols?.minByOrNull { sym ->
                                                hypot(sym.x - downWorldPos.x, sym.y - downWorldPos.y)
                                            }?.takeIf { sym ->
                                                hypot(sym.x - downWorldPos.x, sym.y - downWorldPos.y) <= hitRadius
                                            }
                                            draggingSymbolId = hit?.id
                                        }
                                        ToolMode.DRAW_ARROW, ToolMode.DRAW_PATH -> {
                                            activeArrowPoints = listOf(
                                                downWorldPos.x.coerceIn(0f, SaBanConfig.WORLD_WIDTH) to
                                                    downWorldPos.y.coerceIn(0f, SaBanConfig.WORLD_HEIGHT)
                                            )
                                        }
                                        ToolMode.DRAW_CIRCLE -> {
                                            circleCenterWorld = downWorldPos
                                            circleEdgeWorld = downWorldPos
                                        }
                                        ToolMode.MEASURE, ToolMode.CALIBRATE_SCALE -> {
                                            measureP1World = downWorldPos
                                            measureP2World = downWorldPos
                                        }
                                        ToolMode.PLACE_SYMBOL -> Unit
                                    }
                                }

                                do {
                                    val event = awaitPointerEvent()
                                    val activePointers = event.changes.count { it.pressed }
                                    val stNow = latestUiState

                                    if (activePointers >= 2) {
                                        isMultiTouch = true
                                        activeArrowPoints = emptyList()
                                        circleCenterWorld = null
                                        circleEdgeWorld = null

                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()
                                        val centroid = event.calculateCentroid(useCurrent = false)

                                        val oldZoom = latestZoom
                                        val newZoom = (oldZoom * zoomChange).coerceIn(0.5f, 10.0f)
                                        val zoomFactor = newZoom / oldZoom

                                        val cSize = latestCanvasSize
                                        val centerOffset = centroid - Offset(
                                            cSize.width / 2f,
                                            cSize.height / 2f
                                        )
                                        pan = (latestPan - centerOffset) * zoomFactor + centerOffset + panChange
                                        zoom = newZoom

                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    } else if (!isMultiTouch && activePointers == 1) {
                                        val change = event.changes.first()
                                        val deltaScreen = change.position - change.previousPosition
                                        if (hypot(
                                                change.position.x - downScreenPos.x,
                                                change.position.y - downScreenPos.y
                                            ) > 10f
                                        ) {
                                            isMoved = true
                                        }
                                        val curWorld = screenToWorldLatest(change.position)

                                        if (stNow.isPlaying || stNow.toolMode == ToolMode.VIEW_PAN) {
                                            if (!stNow.isPlaying && draggingSymbolId != null) {
                                                if (isMoved) {
                                                    vm.moveSymbol(
                                                        draggingSymbolId!!,
                                                        curWorld.x.coerceIn(20f, SaBanConfig.WORLD_WIDTH - 20f),
                                                        curWorld.y.coerceIn(20f, SaBanConfig.WORLD_HEIGHT - 20f)
                                                    )
                                                }
                                            } else {
                                                pan = latestPan + deltaScreen
                                            }
                                            change.consume()
                                        } else {
                                            when (stNow.toolMode) {
                                                ToolMode.PLACE_SYMBOL -> {
                                                    if (isMoved) {
                                                        pan = latestPan + deltaScreen
                                                    }
                                                    change.consume()
                                                }
                                                ToolMode.DRAW_ARROW, ToolMode.DRAW_PATH -> {
                                                    val last = activeArrowPoints.lastOrNull()
                                                    val clampedX = curWorld.x.coerceIn(0f, SaBanConfig.WORLD_WIDTH)
                                                    val clampedY = curWorld.y.coerceIn(0f, SaBanConfig.WORLD_HEIGHT)
                                                    if (last == null || hypot(clampedX - last.first, clampedY - last.second) > 18f) {
                                                        activeArrowPoints = activeArrowPoints + (clampedX to clampedY)
                                                    }
                                                    change.consume()
                                                }
                                                ToolMode.DRAW_CIRCLE -> {
                                                    circleEdgeWorld = curWorld
                                                    change.consume()
                                                }
                                                ToolMode.MEASURE, ToolMode.CALIBRATE_SCALE -> {
                                                    measureP2World = curWorld
                                                    change.consume()
                                                }
                                                ToolMode.VIEW_PAN -> Unit
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                val stEnd = latestUiState
                                if (!isMultiTouch && !stEnd.isPlaying) {
                                    when (stEnd.toolMode) {
                                        ToolMode.VIEW_PAN -> {
                                            if (!isMoved) {
                                                vm.selectSymbol(draggingSymbolId)
                                            }
                                        }
                                        ToolMode.PLACE_SYMBOL -> {
                                            if (!isMoved) {
                                                val wx = downWorldPos.x.coerceIn(25f, SaBanConfig.WORLD_WIDTH - 25f)
                                                val wy = downWorldPos.y.coerceIn(25f, SaBanConfig.WORLD_HEIGHT - 25f)
                                                vm.addSymbolAt(wx, wy)
                                            }
                                        }
                                        ToolMode.DRAW_ARROW -> {
                                            if (activeArrowPoints.size >= 2) {
                                                vm.addArrow(activeArrowPoints)
                                            }
                                            activeArrowPoints = emptyList()
                                        }
                                        ToolMode.DRAW_PATH -> {
                                            val selId = stEnd.selectedSymbolId
                                            if (selId != null && activeArrowPoints.size >= 2) {
                                                vm.setSymbolPathWaypoints(selId, activeArrowPoints)
                                            }
                                            activeArrowPoints = emptyList()
                                        }
                                        ToolMode.DRAW_CIRCLE -> {
                                            val c = circleCenterWorld
                                            val e = circleEdgeWorld
                                            if (c != null && e != null) {
                                                val r = hypot(e.x - c.x, e.y - c.y)
                                                if (r > 15f) {
                                                    vm.addCircle(c.x, c.y, r)
                                                }
                                            }
                                            circleCenterWorld = null
                                            circleEdgeWorld = null
                                        }
                                        ToolMode.MEASURE -> Unit
                                        ToolMode.CALIBRATE_SCALE -> {
                                            val p1 = measureP1World
                                            val p2 = measureP2World
                                            if (p1 != null && p2 != null) {
                                                val dist = hypot(p2.x - p1.x, p2.y - p1.y)
                                                if (dist > 15f) {
                                                    calibrationWorldDistForDialog = dist
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    withTransform({
                        translate(left = worldOriginOnScreen.x, top = worldOriginOnScreen.y)
                        scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset.Zero)
                    }) {
                        // 1. Base map layer
                        MapRenderer.drawMapLayer(
                            scope = this,
                            mapType = scenario?.mapType ?: MapBackgroundType.SEA_ISLAND,
                            customBitmap = uiState.customMapBitmap,
                            showGrid = uiState.showGrid
                        )

                        // Sand table outer frame
                        drawRect(
                            color = StarYellow.copy(alpha = 0.6f),
                            topLeft = Offset.Zero,
                            size = Size(SaBanConfig.WORLD_WIDTH, SaBanConfig.WORLD_HEIGHT),
                            style = Stroke(width = 3f)
                        )

                        val mapRealWidth = scenario?.mapRealWidthMeters ?: 2000f
                        val smartSymbolScale = (1f / zoom.pow(0.65f)).coerceIn(0.22f, 1.15f)

                        if (currentPhase != null) {
                            // 2. Circles
                            currentPhase.circles.forEach { circle ->
                                SymbolRenderer.drawTacticalCircle(this, circle, mapRealWidth)
                            }

                            // 3. Arrows & Symbols: animate from prevPhase -> currentPhase (hoặc theo waypoints nếu ở GĐ 1)
                            val t = transitionAnim.value
                            if (uiState.isPlaying && t < 1f) {
                                val prevArrowIds = prevPhase?.arrows?.map { it.id }?.toSet() ?: emptySet()
                                currentPhase.arrows.forEach { arrow ->
                                    val prog = if (arrow.id in prevArrowIds) 1f else t
                                    SymbolRenderer.drawTacticalArrow(this, arrow, progress = prog)
                                }

                                val prevMap = prevPhase?.symbols?.associateBy { it.id } ?: emptyMap()
                                currentPhase.symbols.forEach { targetSym ->
                                    val startSym = prevMap[targetSym.id]
                                    if (startSym != null) {
                                        val poly = if (targetSym.pathWaypoints.isNotEmpty()) {
                                            listOf(startSym.x to startSym.y) + targetSym.pathWaypoints + listOf(targetSym.x to targetSym.y)
                                        } else {
                                            listOf(startSym.x to startSym.y, targetSym.x to targetSym.y)
                                        }
                                        val (ix, iy, pathAngle) = SymbolRenderer.interpolatePolyline(poly, t)
                                        val iRot = if (targetSym.pathWaypoints.isNotEmpty()) {
                                            pathAngle
                                        } else {
                                            lerpAngle(startSym.rotationDeg, targetSym.rotationDeg, t)
                                        }

                                        if (targetSym.pathWaypoints.isNotEmpty()) {
                                            SymbolRenderer.drawMotionPolyline(
                                                scope = this,
                                                points = poly,
                                                isFriendly = targetSym.type.faction == SymbolFaction.FRIENDLY
                                            )
                                        } else if (hypot(targetSym.x - startSym.x, targetSym.y - startSym.y) > 4f) {
                                            SymbolRenderer.drawMotionTrail(
                                                scope = this,
                                                start = Offset(startSym.x, startSym.y),
                                                current = Offset(ix, iy),
                                                isFriendly = targetSym.type.faction == SymbolFaction.FRIENDLY
                                            )
                                        }

                                        SymbolRenderer.drawSymbol(
                                            scope = this,
                                            symbol = targetSym.copy(x = ix, y = iy, rotationDeg = iRot),
                                            isSelected = false,
                                            radarPulse = radarPulse,
                                            symbolScale = smartSymbolScale
                                        )
                                    } else if (targetSym.pathWaypoints.isNotEmpty()) {
                                        val poly = listOf(targetSym.x to targetSym.y) + targetSym.pathWaypoints
                                        val (ix, iy, pathAngle) = SymbolRenderer.interpolatePolyline(poly, t)
                                        SymbolRenderer.drawMotionPolyline(
                                            scope = this,
                                            points = poly,
                                            isFriendly = targetSym.type.faction == SymbolFaction.FRIENDLY
                                        )
                                        SymbolRenderer.drawSymbol(
                                            scope = this,
                                            symbol = targetSym.copy(x = ix, y = iy, rotationDeg = pathAngle),
                                            isSelected = false,
                                            radarPulse = radarPulse,
                                            symbolScale = smartSymbolScale
                                        )
                                    } else {
                                        SymbolRenderer.drawSymbol(
                                            scope = this,
                                            symbol = targetSym,
                                            isSelected = false,
                                            radarPulse = radarPulse,
                                            symbolScale = smartSymbolScale
                                        )
                                    }
                                }
                            } else {
                                currentPhase.arrows.forEach { arrow ->
                                    SymbolRenderer.drawTacticalArrow(this, arrow, progress = 1f)
                                }
                                val prevMapEdit = prevPhase?.symbols?.associateBy { it.id }
                                currentPhase.symbols.forEach { sym ->
                                    if (sym.pathWaypoints.isNotEmpty()) {
                                        val sPrev = prevMapEdit?.get(sym.id)
                                        val polyPreview = if (sPrev != null) {
                                            listOf(sPrev.x to sPrev.y) + sym.pathWaypoints + listOf(sym.x to sym.y)
                                        } else {
                                            listOf(sym.x to sym.y) + sym.pathWaypoints
                                        }
                                        SymbolRenderer.drawMotionPolyline(
                                            scope = this,
                                            points = polyPreview,
                                            isFriendly = sym.type.faction == SymbolFaction.FRIENDLY,
                                            alpha = if (sym.id == uiState.selectedSymbolId) 0.9f else 0.5f
                                        )
                                    }
                                    SymbolRenderer.drawSymbol(
                                        scope = this,
                                        symbol = sym,
                                        isSelected = sym.id == uiState.selectedSymbolId,
                                        radarPulse = radarPulse,
                                        symbolScale = smartSymbolScale
                                    )
                                }
                            }
                        }

                        // 4. Active drawing previews
                        if (activeArrowPoints.size >= 2) {
                            SymbolRenderer.drawTacticalArrow(
                                scope = this,
                                arrow = TacticalArrow(
                                    id = "preview",
                                    points = activeArrowPoints,
                                    isFriendly = uiState.drawIsFriendly,
                                    isDashed = uiState.drawIsDashed
                                ),
                                progress = 1f
                            )
                        }

                        val cc = circleCenterWorld
                        val ce = circleEdgeWorld
                        if (cc != null && ce != null) {
                            val r = hypot(ce.x - cc.x, ce.y - cc.y)
                            if (r > 5f) {
                                SymbolRenderer.drawTacticalCircle(
                                    scope = this,
                                    circle = TacticalCircle(
                                        id = "preview",
                                        centerX = cc.x,
                                        centerY = cc.y,
                                        radiusWorld = r,
                                        isFriendly = uiState.drawIsFriendly
                                    ),
                                    mapRealWidthMeters = mapRealWidth
                                )
                            }
                        }

                        val mp1 = measureP1World
                        val mp2 = measureP2World
                        if (mp1 != null && mp2 != null && hypot(mp2.x - mp1.x, mp2.y - mp1.y) > 4f) {
                            SymbolRenderer.drawMeasureRuler(this, mp1, mp2, mapRealWidth)
                        }
                    }
                }

                // Floating Selected Symbol Quick Bar
                if (selectedSymbol != null && !uiState.isPlaying && !uiState.isFullscreen) {
                    Surface(
                        color = MilitaryGreenDark.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = selectedSymbol.label,
                                color = StarYellow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            AssistChip(
                                onClick = { editingSymbol = selectedSymbol },
                                label = { Text("Sửa / Xoay", fontSize = 11.sp) },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color.White,
                                    labelColor = MilitaryGreenDark
                                )
                            )
                            AssistChip(
                                onClick = { vm.setToolMode(ToolMode.DRAW_PATH) },
                                label = { Text(if (uiState.toolMode == ToolMode.DRAW_PATH) "Đang vẽ đường..." else "Vẽ đường đi", fontSize = 11.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (uiState.toolMode == ToolMode.DRAW_PATH) StarYellow else Color.White,
                                    labelColor = MilitaryGreenDark
                                )
                            )
                            if (selectedSymbol.pathWaypoints.isNotEmpty()) {
                                AssistChip(
                                    onClick = { vm.setSymbolPathWaypoints(selectedSymbol.id, emptyList()) },
                                    label = { Text("Xóa đường", fontSize = 11.sp) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = Color(0xFFFFEBEE),
                                        labelColor = Color(0xFFC62828)
                                    )
                                )
                            }
                            IconButton(
                                onClick = { vm.deleteSymbol(selectedSymbol.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFFFF8A80))
                            }
                            IconButton(
                                onClick = { vm.selectSymbol(null) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Bỏ chọn", tint = Color.White)
                            }
                        }
                    }
                }

                // Zoom indicator + quick zoom controls
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { zoom = (zoom / 1.35f).coerceIn(0.5f, 10.0f) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Thu nhỏ", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "${(zoom * 100).toInt()}% • ${scenario?.mapRealWidthMeters?.toInt() ?: 2000}m",
                            color = StarYellow,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable {
                                zoom = 1f
                                pan = Offset.Zero
                            }
                        )
                        IconButton(
                            onClick = { zoom = (zoom * 1.35f).coerceIn(0.5f, 10.0f) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Phóng to", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Fullscreen floating exit & playback overlay
                if (uiState.isFullscreen) {
                    Surface(
                        color = MilitaryGreenDark.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth(0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledIconButton(
                                onClick = {
                                    if (!uiState.isPlaying && uiState.currentPhaseIndex >= phases.lastIndex) {
                                        vm.selectPhase(0)
                                    }
                                    vm.setPlaying(!uiState.isPlaying)
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = StarYellow,
                                    contentColor = MilitaryGreenDark
                                )
                            ) {
                                Icon(
                                    if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Phát / Tạm dừng"
                                )
                            }
                            IconButton(
                                onClick = { vm.selectPhase((uiState.currentPhaseIndex - 1).coerceAtLeast(0)) }
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Trước", tint = Color.White)
                            }
                            IconButton(
                                onClick = { vm.selectPhase((uiState.currentPhaseIndex + 1).coerceAtMost(phases.lastIndex.coerceAtLeast(0))) }
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = "Sau", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentPhase?.title ?: "",
                                    color = StarYellow,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!uiState.isQuizCheckMode) {
                                    Text(
                                        text = currentPhase?.narration ?: "",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { vm.toggleFullscreen() }) {
                                Icon(Icons.Default.FullscreenExit, contentDescription = "Thoát toàn màn hình", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // BOTTOM TIMELINE & NARRATION BAR (Normal Mode)
            if (!uiState.isFullscreen) {
                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!uiState.isPlaying && uiState.currentPhaseIndex >= phases.lastIndex) {
                                        vm.selectPhase(0)
                                    }
                                    vm.setPlaying(!uiState.isPlaying)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.isPlaying) TacticalRed else MilitaryGreenDark,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Icon(
                                    if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (uiState.isPlaying) "Dừng" else "Phát", fontSize = 12.sp, color = Color.White)
                            }

                            AssistChip(
                                onClick = { vm.cyclePlaybackSpeed() },
                                label = { Text("${uiState.playbackSpeed}x", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFFE8F5E9),
                                    labelColor = MilitaryGreenDark
                                ),
                                modifier = Modifier.height(32.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                phases.forEachIndexed { idx, _ ->
                                    val isSel = idx == uiState.currentPhaseIndex
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { vm.selectPhase(idx) },
                                        label = { Text("GĐ ${idx + 1}", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MilitaryGreenLight,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.height(32.dp)
                                    )
                                }
                                AssistChip(
                                    onClick = { vm.addNextPhase() },
                                    label = { Text("+ GĐ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = Color(0xFFE8F5E9),
                                        labelColor = MilitaryGreenDark,
                                        leadingIconContentColor = MilitaryGreenDark
                                    ),
                                    modifier = Modifier.height(32.dp)
                                )
                            }

                            IconButton(
                                onClick = { vm.setDialogVisibility(phaseEdit = true) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Sửa thuyết minh", tint = MilitaryGreenDark)
                            }
                        }

                        if (!uiState.isQuizCheckMode && currentPhase != null) {
                            Surface(
                                color = Color(0xFFF1F8E9),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.setDialogVisibility(phaseEdit = true) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = currentPhase.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MilitaryGreenDark
                                    )
                                    if (currentPhase.narration.isNotBlank()) {
                                        Text(
                                            text = currentPhase.narration,
                                            fontSize = 12.sp,
                                            color = Color(0xFF263238),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // DIALOGS
    editingSymbol?.let { sym ->
        SymbolEditDialog(
            symbol = sym,
            onSave = { newLabel, newRot ->
                vm.updateSymbolDetails(sym.id, newLabel, newRot)
                editingSymbol = null
            },
            onDelete = {
                vm.deleteSymbol(sym.id)
                editingSymbol = null
            },
            onDismiss = { editingSymbol = null }
        )
    }

    if (uiState.showPhaseEditDialog && currentPhase != null) {
        PhaseNarrationDialog(
            phase = currentPhase,
            canDelete = phases.size > 1,
            onSave = { title, narration ->
                vm.updateCurrentPhaseNarration(title, narration)
                vm.setDialogVisibility(phaseEdit = false)
            },
            onDelete = {
                vm.deleteCurrentPhase()
                vm.setDialogVisibility(phaseEdit = false)
            },
            onDismiss = { vm.setDialogVisibility(phaseEdit = false) }
        )
    }

    if (uiState.showMapSettingsDialog && scenario != null) {
        MapSettingsDialog(
            currentType = scenario.mapType,
            currentWidthMeters = scenario.mapRealWidthMeters,
            onApply = { mapType, widthMeters ->
                vm.updateMapSettings(mapType, widthMeters)
                vm.setDialogVisibility(mapSettings = false)
            },
            onPickCustomImage = {
                vm.setDialogVisibility(mapSettings = false)
                pickMapLauncher.launch("image/*")
            },
            onOpenOfflineDownloader = {
                vm.setDialogVisibility(mapSettings = false, offlineMap = true)
            },
            onStartScaleCalibration = {
                vm.setDialogVisibility(mapSettings = false)
                measureP1World = null
                measureP2World = null
                vm.setToolMode(ToolMode.CALIBRATE_SCALE)
            },
            onDismiss = { vm.setDialogVisibility(mapSettings = false) }
        )
    }

    if (uiState.showOfflineMapDialog) {
        OfflineMapDownloadDialog(
            onSaveOfflineMap = { patchBmp, realWidthMeters ->
                vm.applyDownloadedMap(patchBmp, realWidthMeters)
            },
            onDismiss = { vm.setDialogVisibility(offlineMap = false) }
        )
    }

    calibrationWorldDistForDialog?.let { worldDist ->
        ScaleCalibrationDialog(
            worldDistance = worldDist,
            currentMapWidthMeters = scenario?.mapRealWidthMeters ?: 2000f,
            onApply = { realMeters ->
                vm.applyScaleCalibration(worldDist, realMeters)
                calibrationWorldDistForDialog = null
                measureP1World = null
                measureP2World = null
            },
            onDismiss = {
                calibrationWorldDistForDialog = null
                measureP1World = null
                measureP2World = null
            }
        )
    }

    if (uiState.showScenariosDialog) {
        ScenariosDialog(
            scenarios = uiState.scenarios,
            currentScenarioId = scenario?.id,
            onSelect = {
                vm.selectScenario(it)
                vm.setDialogVisibility(scenarios = false)
            },
            onCreateNew = { name, mapType ->
                vm.createNewScenario(name, mapType)
                vm.setDialogVisibility(scenarios = false)
            },
            onRenameCurrent = { newName ->
                vm.renameCurrentScenario(newName)
            },
            onDelete = { id ->
                vm.deleteScenario(id)
            },
            onImportJson = {
                vm.setDialogVisibility(scenarios = false)
                importJsonLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onExportJson = {
                val safeName = (scenario?.name ?: "phuong_an")
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                exportJsonLauncher.launch("$safeName.json")
            },
            onDismiss = { vm.setDialogVisibility(scenarios = false) }
        )
    }

    if (uiState.showOtaDialog) {
        OtaDialog(
            otaState = uiState.otaCheckState,
            otaUrlText = uiState.otaUrlText,
            onOtaUrlChange = { vm.updateOtaUrl(it) },
            onCheckNow = { vm.checkOtaUpdate() },
            onDownloadAndInstall = { apkUrl -> vm.downloadAndInstallOta(apkUrl) },
            onInstallReadyApk = { path -> vm.installReadyOtaApk(path) },
            onDismiss = { vm.setDialogVisibility(ota = false) }
        )
    }
}

@Composable
private fun ToolModeButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 11.sp) },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MilitaryGreenDark,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = StarYellow
        ),
        modifier = Modifier.height(34.dp)
    )
}

private fun lerpAngle(startDeg: Float, endDeg: Float, t: Float): Float {
    var diff = (endDeg - startDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return startDeg + diff * t
}
