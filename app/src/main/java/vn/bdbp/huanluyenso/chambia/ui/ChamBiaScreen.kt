package vn.bdbp.huanluyenso.chambia.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import vn.bdbp.huanluyenso.chambia.data.ChamBiaConfig
import vn.bdbp.huanluyenso.chambia.model.ScoringMode
import vn.bdbp.huanluyenso.chambia.model.ShootingGrade
import vn.bdbp.huanluyenso.chambia.model.SoldierProfile
import vn.bdbp.huanluyenso.chambia.model.TargetType
import vn.bdbp.huanluyenso.chambia.model.WeaponType
import vn.bdbp.huanluyenso.chambia.ui.canvas.ProgressChart
import vn.bdbp.huanluyenso.chambia.ui.canvas.TargetRenderer
import vn.bdbp.huanluyenso.chambia.ui.components.AddSoldierDialog
import vn.bdbp.huanluyenso.chambia.ui.components.EditSoldierDialog
import vn.bdbp.huanluyenso.chambia.ui.components.OtaDialog
import vn.bdbp.huanluyenso.ui.theme.GradeFail
import vn.bdbp.huanluyenso.ui.theme.GradeGold
import vn.bdbp.huanluyenso.ui.theme.GradePass
import vn.bdbp.huanluyenso.ui.theme.GradeSilver
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreenDark
import vn.bdbp.huanluyenso.ui.theme.StarYellow
import vn.bdbp.huanluyenso.ui.theme.TacticalRed
import vn.bdbp.huanluyenso.chambia.viewmodel.ChamBiaUiState
import vn.bdbp.huanluyenso.chambia.viewmodel.ShootingViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChamBiaScreen(vm: ShootingViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { vm.exportCsvReport(it) }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val msg = uiState.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearBanner()
    }

    val selectedSoldier = uiState.soldiers.find { it.id == uiState.selectedSoldierId }
    var editingSoldier by remember { mutableStateOf<SoldierProfile?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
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
                                text = "CHẤM BIA & SỬA LỖI BĐBP",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = selectedSoldier?.fullName ?: "Chưa chọn chiến sĩ",
                                fontSize = 11.sp,
                                color = StarYellow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    var showMenu by remember { mutableStateOf(false) }
                    IconButton(onClick = { vm.saveTargetSnapshotToGallery() }) {
                        Icon(Icons.Default.CameraAlt, contentDescription = "Lưu ảnh bia PNG")
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Tùy chọn")
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Thêm chiến sĩ mới") },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    vm.setAddSoldierDialogVisible(true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Xuất bảng điểm CSV (Excel)") },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    exportCsvLauncher.launch("BangDiemBan_BDBP.csv")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Cập nhật ứng dụng (OTA)") },
                                leadingIcon = { Icon(Icons.Default.SystemUpdate, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    vm.setOtaDialogVisible(true)
                                }
                            )
                        }
                    }
                }
            )
        },

    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = selectedTab, containerColor = Color.White) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Chấm bia & Sửa lỗi", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Tiến bộ & Lịch sử", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (selectedTab == 0) {
                ScoringScreen(
                    uiState = uiState,
                    vm = vm,
                    onEditSoldier = { editingSoldier = selectedSoldier }
                )
            } else {
                ProgressHistoryScreen(
                    uiState = uiState,
                    vm = vm,
                    onEditSoldier = { editingSoldier = selectedSoldier },
                    onReviewSession = { ses ->
                        vm.loadSessionForReview(ses)
                        selectedTab = 0
                    },
                    onExportCsv = { exportCsvLauncher.launch("BangDiemBan_BDBP.csv") }
                )
            }
            }
        }
    }

    if (uiState.showAddSoldierDialog) {
        AddSoldierDialog(
            onAdd = { name, unit -> vm.addSoldier(name, unit) },
            onDismiss = { vm.setAddSoldierDialogVisible(false) }
        )
    }

    editingSoldier?.let { sol ->
        EditSoldierDialog(
            soldier = sol,
            canDelete = uiState.soldiers.size > 1,
            onSave = { name, unit ->
                vm.renameSoldier(sol.id, name, unit)
                editingSoldier = null
            },
            onDelete = {
                vm.deleteSoldier(sol.id)
                editingSoldier = null
            },
            onDismiss = { editingSoldier = null }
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
            onDismiss = { vm.setOtaDialogVisible(false) }
        )
    }
}

@Composable
private fun ScoringScreen(
    uiState: ChamBiaUiState,
    vm: ShootingViewModel,
    onEditSoldier: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val latestZoom by rememberUpdatedState(zoom)
    val latestPan by rememberUpdatedState(pan)
    val latestCanvasSize by rememberUpdatedState(canvasSize)

    fun screenToWorldLatest(screen: Offset): Offset {
        val cSize = latestCanvasSize
        if (cSize.width <= 0 || cSize.height <= 0) return Offset.Zero
        val bScale = min(cSize.width / ChamBiaConfig.CANVAS_SIZE, cSize.height / ChamBiaConfig.CANVAS_SIZE)
        val tScale = bScale * latestZoom
        if (tScale <= 0f) return Offset.Zero
        val origin = Offset(
            cSize.width / 2f + latestPan.x - (ChamBiaConfig.CANVAS_SIZE * tScale) / 2f,
            cSize.height / 2f + latestPan.y - (ChamBiaConfig.CANVAS_SIZE * tScale) / 2f
        )
        return (screen - origin) / tScale
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // COMPACT TACTICAL SETUP CARD (replaces 3 cluttered chip rows)
        val curSoldier = uiState.soldiers.find { it.id == uiState.selectedSoldierId }
        var showSoldierMenu by remember { mutableStateOf(false) }
        var showTargetMenu by remember { mutableStateOf(false) }
        var showWeaponMenu by remember { mutableStateOf(false) }
        var showShotsMenu by remember { mutableStateOf(false) }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFD7E3D8), RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Soldier Dropdown + Add + Edit/Delete
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = Color(0xFFF3F8F4),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFC8DEC9), RoundedCornerShape(10.dp))
                                .clickable { showSoldierMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MilitaryGreenDark, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(
                                            text = curSoldier?.fullName ?: "Chọn chiến sĩ",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MilitaryGreenDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (curSoldier != null) {
                                            Text(
                                                text = curSoldier.unitName,
                                                fontSize = 10.sp,
                                                color = Color(0xFF546E5A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MilitaryGreenDark)
                            }
                        }
                        DropdownMenu(expanded = showSoldierMenu, onDismissRequest = { showSoldierMenu = false }) {
                            uiState.soldiers.forEach { sol ->
                                DropdownMenuItem(
                                    text = { Text("${sol.fullName} (${sol.unitName})", fontSize = 13.sp) },
                                    onClick = {
                                        showSoldierMenu = false
                                        vm.selectSoldier(sol.id)
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        color = MilitaryGreenDark,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { vm.setAddSoldierDialogVisible(true) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Add, contentDescription = "Thêm chiến sĩ", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        color = Color(0xFFE8F5E9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .size(40.dp)
                            .border(1.dp, Color(0xFFC8DEC9), RoundedCornerShape(10.dp))
                            .clickable { onEditSoldier() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Edit, contentDescription = "Sửa / Xóa chiến sĩ", tint = MilitaryGreenDark, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Row 2: 3 Compact Selectors (Target | Weapon | Shots)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.weight(1.15f)) {
                        SetupPill(
                            label = "Bia",
                            value = uiState.targetType.shortName,
                            onClick = { showTargetMenu = true }
                        )
                        DropdownMenu(expanded = showTargetMenu, onDismissRequest = { showTargetMenu = false }) {
                            TargetType.entries.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.label, fontSize = 13.sp) },
                                    onClick = {
                                        showTargetMenu = false
                                        vm.setTargetType(t)
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1.25f)) {
                        SetupPill(
                            label = "Súng",
                            value = uiState.weaponType.label,
                            onClick = { showWeaponMenu = true }
                        )
                        DropdownMenu(expanded = showWeaponMenu, onDismissRequest = { showWeaponMenu = false }) {
                            WeaponType.entries.forEach { w ->
                                DropdownMenuItem(
                                    text = { Text(w.label, fontSize = 13.sp) },
                                    onClick = {
                                        showWeaponMenu = false
                                        vm.setWeaponType(w)
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(0.75f)) {
                        SetupPill(
                            label = "Số viên",
                            value = "${uiState.plannedShots}v",
                            onClick = { showShotsMenu = true }
                        )
                        DropdownMenu(expanded = showShotsMenu, onDismissRequest = { showShotsMenu = false }) {
                            listOf(3, 5, 10).forEach { cnt ->
                                DropdownMenuItem(
                                    text = { Text("$cnt viên", fontSize = 13.sp) },
                                    onClick = {
                                        showShotsMenu = false
                                        vm.setPlannedShots(cnt)
                                    }
                                )
                            }
                        }
                    }
                }

                // Row 3: Scoring Mode (Theo tổng điểm / Theo điểm chạm)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Xếp loại:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF546E5A)
                    )
                    ScoringMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.scoringMode == mode,
                            onClick = { vm.setScoringMode(mode) },
                            label = { Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }

        // MULTI-TARGET SESSION STRIP (Chuyển qua lại các bia trong cùng 1 bài bắn)
        var showAddTargetMenu by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            uiState.targetEntries.forEachIndexed { idx, rec ->
                val isSelected = idx == uiState.activeTargetIndex
                val statText = if (rec.targetType.isSilhouetteTarget || uiState.scoringMode == ScoringMode.HIT_COUNT) {
                    "${rec.hitCount}/${rec.plannedShots} trúng"
                } else {
                    "${rec.totalScore}đ"
                }
                Surface(
                    color = if (isSelected) MilitaryGreenDark else Color.White,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MilitaryGreenDark else Color(0xFFC8DEC9),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { vm.selectTargetTab(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${idx + 1}. ${rec.targetType.shortName} ($statText)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color.White else MilitaryGreenDark
                        )
                        if (uiState.targetEntries.size > 1) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa bia",
                                tint = if (isSelected) StarYellow else Color(0xFF8D9E90),
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { vm.removeTargetFromSession(idx) }
                            )
                        }
                    }
                }
            }

            Box {
                AssistChip(
                    onClick = { showAddTargetMenu = true },
                    label = { Text("+ Thêm bia", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MilitaryGreenDark) }
                )
                DropdownMenu(expanded = showAddTargetMenu, onDismissRequest = { showAddTargetMenu = false }) {
                    TargetType.entries.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t.label, fontSize = 13.sp) },
                            onClick = {
                                showAddTargetMenu = false
                                vm.addTargetToSession(t)
                            }
                        )
                    }
                }
            }
        }

        // INTERACTIVE TARGET CANVAS
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, MilitaryGreenDark.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .background(Color(0xFF18261B))
                .clipToBounds()
        ) {
            val baseScale = remember(canvasSize) {
                if (canvasSize.width <= 0 || canvasSize.height <= 0) 1f
                else min(canvasSize.width / ChamBiaConfig.CANVAS_SIZE, canvasSize.height / ChamBiaConfig.CANVAS_SIZE)
            }
            val totalScale = baseScale * zoom
            val origin = Offset(
                canvasSize.width / 2f + pan.x - (ChamBiaConfig.CANVAS_SIZE * totalScale) / 2f,
                canvasSize.height / 2f + pan.y - (ChamBiaConfig.CANVAS_SIZE * totalScale) / 2f
            )
            val holeScale = (1f / zoom.pow(0.6f)).coerceIn(0.35f, 1.0f)

            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            var isMoved = false
                            var isMulti = false

                            do {
                                val event = awaitPointerEvent()
                                val count = event.changes.count { it.pressed }
                                if (count >= 2) {
                                    isMulti = true
                                    val zc = event.calculateZoom()
                                    val pc = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = false)
                                    val oldZ = latestZoom
                                    val newZ = (oldZ * zc).coerceIn(1f, 5f)
                                    val zFactor = newZ / oldZ
                                    val cSize = latestCanvasSize
                                    val cOff = centroid - Offset(cSize.width / 2f, cSize.height / 2f)
                                    val maxX = (cSize.width * (newZ - 1f)) / 2f
                                    val maxY = (cSize.height * (newZ - 1f)) / 2f
                                    val rawPan = (latestPan - cOff) * zFactor + cOff + pc
                                    pan = if (newZ <= 1.02f) {
                                        Offset.Zero
                                    } else {
                                        Offset(rawPan.x.coerceIn(-maxX, maxX), rawPan.y.coerceIn(-maxY, maxY))
                                    }
                                    zoom = newZ
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (!isMulti && count == 1) {
                                    val ch = event.changes.first()
                                    if (hypot(ch.position.x - downPos.x, ch.position.y - downPos.y) > 10f) {
                                        isMoved = true
                                    }
                                    // Khóa bia khi ở 100%, chỉ cho kéo nhẹ trong biên khi đã zoom > 1f
                                    if (isMoved && latestZoom > 1.02f) {
                                        val cSize = latestCanvasSize
                                        val maxX = (cSize.width * (latestZoom - 1f)) / 2f
                                        val maxY = (cSize.height * (latestZoom - 1f)) / 2f
                                        val nextPan = latestPan + (ch.position - ch.previousPosition)
                                        pan = Offset(nextPan.x.coerceIn(-maxX, maxX), nextPan.y.coerceIn(-maxY, maxY))
                                        ch.consume()
                                    } else if (!isMoved) {
                                        ch.consume()
                                    }
                                }
                            } while (event.changes.any { it.pressed })

                            if (!isMulti && !isMoved) {
                                val wPos = screenToWorldLatest(downPos)
                                vm.addShot(wPos.x, wPos.y)
                            }
                        }
                    }
            ) {
                withTransform({
                    translate(left = origin.x, top = origin.y)
                    scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset.Zero)
                }) {
                    TargetRenderer.drawTarget(
                        scope = this,
                        targetType = uiState.targetType,
                        shots = uiState.currentShots,
                        diagnosis = uiState.diagnosis,
                        holeScale = holeScale,
                        targetBitmaps = vm.targetBitmaps
                    )
                }
            }

            // Zoom pill
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = {
                            zoom = (zoom / 1.35f).coerceIn(1f, 5f)
                            if (zoom == 1f) pan = Offset.Zero
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ZoomOut, contentDescription = "Thu nhỏ", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${(zoom * 100).toInt()}%",
                        color = StarYellow,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { zoom = 1f; pan = Offset.Zero }
                    )
                    IconButton(
                        onClick = { zoom = (zoom * 1.35f).coerceIn(1f, 5f) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Default.ZoomIn, contentDescription = "Phóng to", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Hint pill
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Chạm lên bia để đánh dấu lỗ đạn (${uiState.currentShots.size}/${uiState.plannedShots})",
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Action buttons row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { vm.undoLastShot() },
                enabled = uiState.currentShots.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hoàn tác", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = { vm.clearShots() },
                enabled = uiState.currentShots.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TacticalRed),
                modifier = Modifier.weight(1f).height(44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Bắn lại", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = { vm.saveCurrentSession() },
                enabled = uiState.targetEntries.any { it.shots.isNotEmpty() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MilitaryGreenDark),
                modifier = Modifier.weight(1.35f).height(44.dp),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Lưu kết quả", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // KPI 3-COLUMN SCORE & GRADE CARD
        val gradeColor = when (uiState.grade) {
            ShootingGrade.GIOI -> GradeGold
            ShootingGrade.KHA -> GradeSilver
            ShootingGrade.DAT -> GradePass
            ShootingGrade.KHONG_DAT -> GradeFail
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFD7E3D8), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allSil = uiState.targetEntries.all { it.targetType.isSilhouetteTarget }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFFF3F8F4), RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (allSil) "ĐIỂM CHẠM (TRÚNG)" else "TỔNG ĐIỂM",
                            fontSize = 10.sp,
                            color = Color(0xFF546E5A),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (allSil) "${uiState.totalHitCount}/${uiState.totalPlannedShots}" else "${uiState.totalScore}/${uiState.maxScore}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MilitaryGreenDark
                        )
                    }
                    var showGradeMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(gradeColor.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                .border(1.dp, gradeColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { showGradeMenu = true }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (uiState.manualGradeOverride != null) "XẾP LOẠI (TỰ CHỌN) ▾" else "XẾP LOẠI (CHẠM SỬA) ▾",
                                fontSize = 9.5.sp,
                                color = gradeColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = uiState.grade.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = gradeColor,
                                maxLines = 1
                            )
                        }
                        DropdownMenu(expanded = showGradeMenu, onDismissRequest = { showGradeMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Tự động theo bài bắn", fontSize = 13.sp, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    showGradeMenu = false
                                    vm.setManualGrade(null)
                                }
                            )
                            ShootingGrade.entries.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text("Chọn: ${g.label}", fontSize = 13.sp) },
                                    onClick = {
                                        showGradeMenu = false
                                        vm.setManualGrade(g)
                                    }
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFFFFF8E1), RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("CHÙM ĐẠN", fontSize = 10.sp, color = Color(0xFF8D6E63), fontWeight = FontWeight.Bold)
                        Text(
                            text = if (uiState.diagnosis != null) "${"%.1f".format(uiState.diagnosis.clusterDiameterCm)} cm" else "--",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100)
                        )
                    }
                }

                if (uiState.targetEntries.size > 1) {
                    Text(
                        text = "Bài bắn ${uiState.targetEntries.size} bia (${uiState.totalHitCount}/${uiState.totalPlannedShots} trúng): " +
                            uiState.targetEntries.mapIndexed { idx, rec ->
                                val tag = if (rec.targetType.isSilhouetteTarget) "${rec.hitCount} trúng" else "${rec.totalScore}đ"
                                "${idx + 1}.${rec.targetType.shortName}:$tag"
                            }.joinToString(" • "),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MilitaryGreenDark
                    )
                }
                if (uiState.currentShots.isNotEmpty()) {
                    Text(
                        text = "Bia đang xem (${uiState.targetType.shortName}): " +
                            uiState.currentShots.mapIndexed { i, b ->
                                val res = if (uiState.targetType.isSilhouetteTarget) {
                                    if (b.score > 0) "Trúng" else "Trượt"
                                } else {
                                    "${b.score}đ"
                                }
                                "V${i + 1}:$res"
                            }.joinToString("  •  "),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF37474F)
                    )
                }
            }
        }

        // DIAGNOSIS CARD WITH ACCENT BAR
        uiState.diagnosis?.let { diag ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF2)),
                shape = RoundedCornerShape(14.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFFE0B2), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "CHẨN ĐOÁN KỸ THUẬT • ${uiState.weaponType.label.uppercase()}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100)
                    )
                    Text(
                        text = diag.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF212121)
                    )
                    Text(
                        text = diag.directionLabel,
                        fontSize = 12.sp,
                        color = Color(0xFF5D4037),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text("Nguyên nhân thường gặp:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    diag.causes.forEach { c ->
                        Text("• $c", fontSize = 12.sp, color = Color(0xFF37474F))
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("Cách khắc phục tại trường bắn:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MilitaryGreenDark)
                    diag.fixes.forEach { f ->
                        Text("✓ $f", fontSize = 12.sp, color = MilitaryGreenDark)
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupPill(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xFFF3F8F4),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFC8DEC9), RoundedCornerShape(10.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, fontSize = 9.sp, color = Color(0xFF546E5A), fontWeight = FontWeight.Bold)
                Text(
                    text = value,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MilitaryGreenDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MilitaryGreenDark, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ProgressHistoryScreen(
    uiState: ChamBiaUiState,
    vm: ShootingViewModel,
    onEditSoldier: () -> Unit,
    onReviewSession: (vn.bdbp.huanluyenso.chambia.model.ShootingSession) -> Unit,
    onExportCsv: () -> Unit
) {
    val selectedSoldier = uiState.soldiers.find { it.id == uiState.selectedSoldierId }
    var editingSoldier by remember { mutableStateOf<SoldierProfile?>(null) }
    val soldierSessions = uiState.sessions.filter { it.soldierId == uiState.selectedSoldierId }
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { vm.setAddSoldierDialogVisible(true) },
                    label = { Text("+ Chiến sĩ", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                )
                AssistChip(
                    onClick = onEditSoldier,
                    label = { Text("Sửa / Xóa", fontSize = 11.sp) }
                )
                uiState.soldiers.forEach { sol ->
                    FilterChip(
                        selected = sol.id == uiState.selectedSoldierId,
                        onClick = { vm.selectSoldier(sol.id) },
                        label = { Text(sol.fullName, fontSize = 11.sp) }
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "BIỂU ĐỒ TIẾN BỘ: ${selectedSoldier?.fullName ?: ""}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MilitaryGreenDark
                            )
                            Text(
                                text = "${selectedSoldier?.unitName ?: ""} • ${soldierSessions.size} lượt bắn",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                        OutlinedButton(
                            onClick = onExportCsv,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", fontSize = 11.sp)
                        }
                    }

                    ProgressChart(sessionsNewestFirst = soldierSessions)
                }
            }
        }

        item {
            Text(
                text = "LỊCH SỬ CÁC LẦN BẮN (Chạm để xem lại mặt bia)",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = MilitaryGreenDark
            )
        }

        items(soldierSessions, key = { it.id }) { ses ->
            val gColor = when (ses.grade) {
                ShootingGrade.GIOI -> GradeGold
                ShootingGrade.KHA -> GradeSilver
                ShootingGrade.DAT -> GradePass
                ShootingGrade.KHONG_DAT -> GradeFail
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onReviewSession(ses) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${ses.targetSummary} • ${ses.weaponType.label}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${ses.totalScore}/${ses.maxScore}đ • Trúng ${ses.totalHitCount}/${ses.totalPlannedShotsCount} (${ses.grade.label})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = gColor
                        )
                        Text(
                            text = ses.diagnosisTitle,
                            fontSize = 11.sp,
                            color = Color(0xFF455A64),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = sdf.format(Date(ses.timestampMillis)),
                            fontSize = 10.sp,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = { vm.deleteSession(ses.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = TacticalRed)
                    }
                }
            }
        }
    }
}
