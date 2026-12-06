package vn.bdbp.huanluyenso.saban.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.saban.data.SaBanConfig
import vn.bdbp.huanluyenso.saban.data.MapTileDownloader
import vn.bdbp.huanluyenso.saban.data.OnlineMapLayer
import vn.bdbp.huanluyenso.saban.data.PlaceSearchResult
import vn.bdbp.huanluyenso.saban.data.RenderedMapPatch
import vn.bdbp.huanluyenso.saban.model.MapBackgroundType
import vn.bdbp.huanluyenso.saban.model.OtaCheckState
import vn.bdbp.huanluyenso.saban.model.PlacedSymbol
import vn.bdbp.huanluyenso.saban.model.ScenarioPhase
import vn.bdbp.huanluyenso.saban.model.TacticalScenario
import kotlin.math.cos
import kotlin.math.pow

@Composable
fun SymbolEditDialog(
    symbol: PlacedSymbol,
    onSave: (String, Float) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(symbol.id) { mutableStateOf(symbol.label) }
    var rotation by remember(symbol.id) { mutableFloatStateOf(symbol.rotationDeg) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chỉnh sửa ký hiệu", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(symbol.type.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Nhãn hiển thị") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Góc xoay: ${rotation.toInt()}°", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = rotation,
                    onValueChange = { rotation = it },
                    valueRange = 0f..360f
                )
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Xóa ký hiệu này")
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label, rotation) }) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun PhaseNarrationDialog(
    phase: ScenarioPhase,
    canDelete: Boolean,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(phase.id) { mutableStateOf(phase.title) }
    var narration by remember(phase.id) { mutableStateOf(phase.narration) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chỉnh sửa thuyết minh giai đoạn", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên giai đoạn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = narration,
                    onValueChange = { narration = it },
                    label = { Text("Lời thuyết minh hiển thị & đọc tự động") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (canDelete) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xóa giai đoạn này")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, narration) }) { Text("Lưu") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
fun MapSettingsDialog(
    currentType: MapBackgroundType,
    currentWidthMeters: Float,
    onApply: (MapBackgroundType, Float) -> Unit,
    onPickCustomImage: () -> Unit,
    onOpenOfflineDownloader: () -> Unit,
    onStartScaleCalibration: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedType by remember { mutableStateOf(currentType) }
    var widthText by remember { mutableStateOf(currentWidthMeters.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cài đặt nền bản đồ & Tỷ lệ", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Chọn nền bản đồ:", style = MaterialTheme.typography.labelLarge)
                MapBackgroundType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t.label) }
                    )
                }
                Button(
                    onClick = onOpenOfflineDownloader,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tải bản đồ địa hình / vệ tinh Offline")
                }
                OutlinedButton(
                    onClick = onPickCustomImage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nạp ảnh bản đồ có sẵn từ máy")
                }
                OutlinedButton(
                    onClick = onStartScaleCalibration,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Straighten, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chuẩn hóa tỷ lệ bằng 2 điểm trên ảnh")
                }
                OutlinedTextField(
                    value = widthText,
                    onValueChange = { widthText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Chiều rộng thực tế bản đồ (mét)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val meters = widthText.toFloatOrNull() ?: currentWidthMeters
                onApply(selectedType, meters)
                onDismiss()
            }) { Text("Áp dụng") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun ScenariosDialog(
    scenarios: List<TacticalScenario>,
    currentScenarioId: String?,
    onSelect: (TacticalScenario) -> Unit,
    onCreateNew: (String, MapBackgroundType) -> Unit,
    onRenameCurrent: (String) -> Unit,
    onDelete: (String) -> Unit,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newMapType by remember { mutableStateOf(MapBackgroundType.LAND_BORDER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quản lý Phương án Sa bàn", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 210.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(scenarios, key = { it.id }) { scn ->
                        val isCurr = scn.id == currentScenarioId
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurr) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(scn) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scn.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${scn.mapType.label} • ${scn.phases.size} giai đoạn",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (scenarios.size > 1) {
                                    IconButton(onClick = { onDelete(scn.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color(0xFFC62828))
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Tên phương án mới (hoặc đổi tên)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = newMapType == MapBackgroundType.SEA_ISLAND,
                        onClick = { newMapType = MapBackgroundType.SEA_ISLAND },
                        label = { Text("Biển đảo") }
                    )
                    FilterChip(
                        selected = newMapType == MapBackgroundType.LAND_BORDER,
                        onClick = { newMapType = MapBackgroundType.LAND_BORDER },
                        label = { Text("Đất liền") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onCreateNew(newName, newMapType)
                            newName = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Tạo mới") }
                    OutlinedButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onRenameCurrent(newName)
                                newName = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Đổi tên hiện tại") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                        Text("Nhập .json")
                    }
                    OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                        Text("Xuất .json")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun OtaDialog(
    otaState: OtaCheckState,
    otaUrlText: String,
    onOtaUrlChange: (String) -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: (String) -> Unit,
    onInstallReadyApk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (otaState !is OtaCheckState.Downloading) onDismiss() },
        title = { Text("Cập nhật OTA (${vn.bdbp.huanluyenso.data.AppConfig.VERSION_NAME})", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Phiên bản hiện tại: v${vn.bdbp.huanluyenso.data.AppConfig.VERSION_NAME} (Build ${vn.bdbp.huanluyenso.data.AppConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = otaUrlText,
                    onValueChange = onOtaUrlChange,
                    label = { Text("Địa chỉ tệp version.json") },
                    singleLine = true,
                    enabled = otaState !is OtaCheckState.Checking && otaState !is OtaCheckState.Downloading,
                    modifier = Modifier.fillMaxWidth()
                )
                when (otaState) {
                    is OtaCheckState.Idle -> Text("Kiểm tra bản cập nhật mới từ GitHub.", style = MaterialTheme.typography.bodySmall)
                    is OtaCheckState.Checking -> {
                        Text("Đang kiểm tra...")
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    is OtaCheckState.UpToDate -> Text(
                        "Ứng dụng đang ở phiên bản mới nhất (v${otaState.currentVersion}).",
                        color = MaterialTheme.colorScheme.primary
                    )
                    is OtaCheckState.UpdateAvailable -> {
                        Text("Có bản mới: v${otaState.release.version}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        if (otaState.release.releaseNotes.isNotBlank()) {
                            Text(otaState.release.releaseNotes, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is OtaCheckState.Downloading -> {
                        Text("Đang tải: ${otaState.progressPercent}%")
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(progress = { otaState.progressPercent / 100f }, modifier = Modifier.fillMaxWidth())
                    }
                    is OtaCheckState.ReadyToInstall -> Text("Đã tải xong. Bấm Cài đặt ngay.")
                    is OtaCheckState.Error -> Text("Lỗi: ${otaState.message}", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            when (otaState) {
                is OtaCheckState.UpdateAvailable -> Button(onClick = { onDownloadAndInstall(otaState.release.apkUrl) }) { Text("Tải & Cài đặt") }
                is OtaCheckState.ReadyToInstall -> Button(onClick = { onInstallReadyApk(otaState.apkPath) }) { Text("Cài đặt ngay") }
                is OtaCheckState.Checking, is OtaCheckState.Downloading -> {}
                else -> Button(onClick = onCheckNow) { Text("Kiểm tra ngay") }
            }
        },
        dismissButton = {
            if (otaState !is OtaCheckState.Downloading) TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun OfflineMapDownloadDialog(
    onSaveOfflineMap: (Bitmap, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var centerLat by remember { mutableDoubleStateOf(21.9708) }
    var centerLon by remember { mutableDoubleStateOf(106.7128) }
    var zoom by remember { mutableIntStateOf(14) }
    var selectedLayer by remember { mutableStateOf(OnlineMapLayer.TOPO) }

    var previewPatch by remember { mutableStateOf<RenderedMapPatch?>(null) }
    var isLoadingMap by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(centerLat, centerLon, zoom, selectedLayer) {
        isLoadingMap = true
        errorMsg = null
        MapTileDownloader.fetchMapPatch(centerLat, centerLon, zoom, selectedLayer)
            .onSuccess { patch ->
                previewPatch = patch
                isLoadingMap = false
            }
            .onFailure { err ->
                errorMsg = err.message ?: "Không tải được bản đồ"
                isLoadingMap = false
            }
    }

    val estimatedWidthMeters = MapTileDownloader.computeRealWidthMeters(centerLat, zoom).toInt()
    val panStepDeg = 0.08 / 2.0.pow((zoom - 12).coerceAtLeast(0).toDouble())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Tải bản đồ địa hình chuẩn Offline",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Layer selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OnlineMapLayer.entries.forEach { layer ->
                        FilterChip(
                            selected = selectedLayer == layer,
                            onClick = { selectedLayer = layer },
                            label = { Text(layer.label, fontSize = 11.sp) }
                        )
                    }
                }
                Text(
                    text = selectedLayer.subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Search bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Tìm địa danh (VD: Lạng Sơn, Phú Quốc)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (searchQuery.isBlank()) return@Button
                            isSearching = true
                            errorMsg = null
                            scope.launch {
                                MapTileDownloader.searchPlace(searchQuery)
                                    .onSuccess { res ->
                                        searchResults = res
                                        if (res.isEmpty()) errorMsg = "Không tìm thấy địa danh phù hợp."
                                    }
                                    .onFailure { err ->
                                        errorMsg = "Lỗi tìm kiếm: ${err.message}"
                                    }
                                isSearching = false
                            }
                        },
                        enabled = !isSearching
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Tìm")
                    }
                }

                // Quick presets
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapTileDownloader.presetPlaces.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                centerLat = preset.lat
                                centerLon = preset.lon
                                searchResults = emptyList()
                            },
                            label = { Text(preset.displayName, fontSize = 11.sp) }
                        )
                    }
                }

                // Search results dropdown list
                if (searchResults.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            searchResults.forEach { item ->
                                Text(
                                    text = item.displayName,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            centerLat = item.lat
                                            centerLon = item.lon
                                            searchResults = emptyList()
                                        }
                                        .padding(vertical = 4.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Preview frame (16:10)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF102016))
                        .border(1.dp, Color(0xFF2E7D32), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewPatch?.bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Xem trước bản đồ",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Center crosshair
                    Text("+", color = Color(0xFFFBC02D), fontSize = 20.sp, fontWeight = FontWeight.Bold)

                    // Scale badge
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "Zoom $zoom • Rộng ~$estimatedWidthMeters m",
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (isLoadingMap) {
                        CircularProgressIndicator(
                            color = Color(0xFFFBC02D),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Pan & Zoom Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        IconButton(
                            onClick = { centerLon -= panStepDeg },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Sang Tây", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { centerLat += panStepDeg / cos(Math.toRadians(centerLat)) * 0.6 },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Lên Bắc", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { centerLat -= panStepDeg / cos(Math.toRadians(centerLat)) * 0.6 },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Xuống Nam", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { centerLon += panStepDeg },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Sang Đông", modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { if (zoom > 10) zoom-- },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Thu nhỏ", modifier = Modifier.size(18.dp))
                        }
                        Text("Z$zoom", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        IconButton(
                            onClick = { if (zoom < 18) zoom++ },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Phóng to", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val patch = previewPatch ?: return@Button
                    onSaveOfflineMap(patch.bitmap, patch.realWidthMeters)
                },
                enabled = previewPatch != null && !isLoadingMap
            ) {
                Text("Lưu Offline vào Sa bàn")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Đóng") }
        }
    )
}

@Composable
fun ScaleCalibrationDialog(
    worldDistance: Float,
    currentMapWidthMeters: Float,
    onApply: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    var realMetersText by remember { mutableStateOf("1000") }
    val realMeters = realMetersText.toFloatOrNull() ?: 0f
    val computedMapWidth = if (worldDistance > 5f && realMeters > 0f) {
        (SaBanConfig.WORLD_WIDTH * realMeters / worldDistance).toInt()
    } else {
        currentMapWidthMeters.toInt()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chuẩn hóa tỷ lệ bản đồ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Nhập khoảng cách thực tế ngoài đời (mét) giữa 2 điểm anh vừa chấm trên ảnh (ví dụ cạnh 1 ô lưới bản đồ giấy là 1000m).",
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = realMetersText,
                    onValueChange = { realMetersText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Khoảng cách thực tế (mét)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Chiều rộng toàn sa bàn sau khi tính: $computedMapWidth m",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(realMeters) },
                enabled = realMeters > 0f
            ) {
                Text("Áp dụng tỷ lệ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}
