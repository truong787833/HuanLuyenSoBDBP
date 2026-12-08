package vn.bdbp.huanluyenso.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.data.AppConfig
import vn.bdbp.huanluyenso.data.NetworkInterfaceInfo
import vn.bdbp.huanluyenso.data.ServerState
import vn.bdbp.huanluyenso.network.MdnsAdvertiser
import vn.bdbp.huanluyenso.network.OnlineSyncConfig
import vn.bdbp.huanluyenso.network.OnlineSyncManager
import vn.bdbp.huanluyenso.network.UnitSession
import vn.bdbp.huanluyenso.ui.MainUiState
import vn.bdbp.huanluyenso.ui.theme.RunningGreen
import vn.bdbp.huanluyenso.ui.theme.StopRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    serverState: ServerState,
    activeDisplayUrl: String,
    onToggleServer: () -> Unit,
    onRefreshInterfaces: () -> Unit,
    onSelectInterface: (NetworkInterfaceInfo) -> Unit,
    onPortChange: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShowHomeQr: () -> Unit,
    onShowFixedDomainQr: (String) -> Unit = {},
    onShowWeb3DQr: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenPermissionGuide: () -> Unit,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
    onOpenOtaDialog: () -> Unit,
    onUpdateOnlineConfig: (OnlineSyncConfig) -> Unit = {},
    onSyncOnline: () -> Unit = {},
    onShowOnlineQr: () -> Unit = {},
    unitSession: UnitSession? = null,
    onUnitLoggedOut: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var interfaceDropdownExpanded by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "serverPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val buttonColor by animateColorAsState(
        targetValue = if (serverState.isRunning) StopRed else MaterialTheme.colorScheme.primary,
        animationSpec = tween(300),
        label = "toggleButtonColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AnimatedVisibility(
            visible = !uiState.hasStoragePermission,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chưa cấp quyền truy cập bộ nhớ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Cần cấp quyền để đọc thư mục học liệu và phát video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Button(onClick = onOpenPermissionGuide) {
                        Text("Cấp quyền")
                    }
                }
            }
        }

        // Khu vực 1: Trạng thái & Điều khiển Máy chủ
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "TRẠNG THÁI MÁY CHỦ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (serverState.isRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .scale(pulseScale)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(RunningGreen)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(if (serverState.isRunning) RunningGreen else Color.Gray)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (serverState.isRunning) "ĐANG PHÁT" else "ĐÃ DỪNG",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (serverState.isRunning) RunningGreen else Color.Gray
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleServer()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor)
                ) {
                    Icon(
                        imageVector = if (serverState.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (serverState.isRunning) "DỪNG PHÁT HỌC LIỆU" else "BẬT PHÁT HỌC LIỆU",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                AnimatedVisibility(
                    visible = serverState.isRunning,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Thiết bị kết nối: ${serverState.connectedDevicesCount}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Lượt truy cập: ${serverState.totalAccessCount}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (!serverState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = serverState.errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExposedDropdownMenuBox(
                        expanded = interfaceDropdownExpanded,
                        onExpandedChange = { interfaceDropdownExpanded = !interfaceDropdownExpanded },
                        modifier = Modifier.weight(2.1f)
                    ) {
                        OutlinedTextField(
                            value = uiState.selectedInterface?.displayLabel ?: "Chưa có IP mạng",
                            onValueChange = {},
                            readOnly = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            label = { Text("Giao diện mạng (IP)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = interfaceDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            singleLine = true
                        )

                        ExposedDropdownMenu(
                            expanded = interfaceDropdownExpanded,
                            onDismissRequest = { interfaceDropdownExpanded = false }
                        ) {
                            if (uiState.interfaces.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Không tìm thấy IP mạng (Hãy bật Điểm phát sóng)") },
                                    onClick = { interfaceDropdownExpanded = false }
                                )
                            } else {
                                uiState.interfaces.forEach { info ->
                                    DropdownMenuItem(
                                        text = { Text(info.displayLabel) },
                                        onClick = {
                                            onSelectInterface(info)
                                            interfaceDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.portText,
                        onValueChange = onPortChange,
                        enabled = !serverState.isRunning,
                        label = { Text("Cổng") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.85f)
                    )

                    IconButton(
                        onClick = onRefreshInterfaces,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới địa chỉ IP"
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Địa chỉ truy cập học liệu:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = activeDisplayUrl,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyUrl(activeDisplayUrl)
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(0.95f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sao chép", maxLines = 1)
                        }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onShowHomeQr()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1.45f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mã QR Trang chủ", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShowWeb3DQr()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mã QR Phòng học Vũ khí 3D (cho Chiến sĩ)", maxLines = 1)
                    }

                    val activePort = uiState.portText.toIntOrNull()?.takeIf { it in 1024..65535 } ?: 8080
                    val fixedDomainUrl = MdnsAdvertiser.buildFixedDomainUrl(activePort)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tên miền nhanh (cố định):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = fixedDomainUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Dùng tốt trên iPhone, Laptop, Android mới (nếu Hotspot chặn .local thì dùng IP gốc ở trên).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCopyUrl(fixedDomainUrl)
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Sao chép tên miền")
                        }
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShowFixedDomainQr(fixedDomainUrl)
                        }) {
                            Icon(Icons.Default.QrCode2, contentDescription = "QR tên miền cố định")
                        }
                    }
                }
            }
        }

        // Khu vực 2: Chọn thư mục gốc chứa học liệu
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "THƯ MỤC GỐC HỌC LIỆU",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = onPickFolder,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Chọn thư mục học liệu")
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (uiState.rootFolderPath.isBlank()) {
                            "Chưa chọn thư mục nào"
                        } else {
                            uiState.rootFolderPath
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    if (uiState.rootFolderPath.isNotBlank()) {
                        Text(
                            text = "Bên trong: ${uiState.folderCount} thư mục con • ${uiState.fileCount} tệp tin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (!AppConfig.IS_MASTER_ADMIN && unitSession != null) {
            UnitAccountCard(
                session = unitSession,
                onLoggedOut = onUnitLoggedOut
            )
        }

        // Khu vực 2B: Đồng bộ Web Online (4G - không cần Wi-Fi)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            var showOnlineSetup by remember { mutableStateOf(!AppConfig.IS_MASTER_ADMIN || uiState.onlineSyncConfig.supabaseUrl.isBlank()) }
            val cfg = uiState.onlineSyncConfig
            val onlineUrl = OnlineSyncManager.buildShareUrl(cfg, unitSession?.unitId)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WEB ONLINE (4G - KHÔNG CẦN WI-FI)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (AppConfig.IS_MASTER_ADMIN) {
                        OutlinedButton(
                            onClick = { showOnlineSetup = !showOnlineSetup },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(if (showOnlineSetup) "Thu gọn" else "Cấu hình", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                AnimatedVisibility(visible = !AppConfig.IS_MASTER_ADMIN || showOnlineSetup) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (AppConfig.IS_MASTER_ADMIN) {
                            OutlinedTextField(
                                value = cfg.supabaseUrl,
                                onValueChange = { onUpdateOnlineConfig(cfg.copy(supabaseUrl = it)) },
                                label = { Text("Supabase Project URL") },
                                placeholder = { Text("https://xxxx.supabase.co") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = cfg.supabaseKey,
                                onValueChange = { onUpdateOnlineConfig(cfg.copy(supabaseKey = it)) },
                                label = { Text("Supabase Anon Key") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = cfg.passcode,
                            onValueChange = { onUpdateOnlineConfig(cfg.copy(passcode = it)) },
                            label = { Text("Mã lớp học bảo vệ Web Online (tùy chọn)") },
                            placeholder = { Text("Để trống nếu không khóa") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (AppConfig.IS_MASTER_ADMIN) {
                            OutlinedTextField(
                                value = cfg.hfRepoId,
                                onValueChange = { onUpdateOnlineConfig(cfg.copy(hfRepoId = it)) },
                                label = { Text("Hugging Face Dataset Repo (file > 48MB, tùy chọn)") },
                                placeholder = { Text("vd: username/huanluyen-bdbp") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = cfg.hfToken,
                                onValueChange = { onUpdateOnlineConfig(cfg.copy(hfToken = it)) },
                                label = { Text("Hugging Face Write Token (tùy chọn)") },
                                placeholder = { Text("hf_...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.FilterChip(
                                selected = cfg.includeGlb,
                                onClick = { onUpdateOnlineConfig(cfg.copy(includeGlb = !cfg.includeGlb)) },
                                label = { Text("Mô hình 3D thật") }
                            )
                            androidx.compose.material3.FilterChip(
                                selected = cfg.includeLibraryDocs,
                                onClick = { onUpdateOnlineConfig(cfg.copy(includeLibraryDocs = !cfg.includeLibraryDocs)) },
                                label = { Text("Kèm Video/Tài liệu") }
                            )
                        }
                    }
                }

                Button(
                    onClick = onSyncOnline,
                    enabled = !uiState.isSyncingOnline && cfg.supabaseUrl.isNotBlank() && cfg.supabaseKey.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (uiState.isSyncingOnline) "Đang đồng bộ..." else "ĐỒNG BỘ DỮ LIỆU LÊN WEB ONLINE")
                }

                if (uiState.onlineSyncStatus.isNotBlank()) {
                    Text(
                        text = uiState.onlineSyncStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyUrl(onlineUrl) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Link 4G", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onShowOnlineQr,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mã QR 4G", maxLines = 1)
                    }
                }
            }
        }

        if (AppConfig.IS_MASTER_ADMIN) {
            MasterUnitManagementCard()
        }

        // Khu vực 3: Tối ưu hệ thống & Cập nhật OTA
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "HỆ THỐNG & CẬP NHẬT OTA",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (uiState.isIgnoringBatteryOptimizations) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = RunningGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Đã tắt tối ưu pin — chạy nền ổn định khi khóa màn hình.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RunningGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onRequestIgnoreBatteryOptimizations,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tắt tối ưu pin (Chống ngắt kết nối nền)")
                    }
                }

                OutlinedButton(
                    onClick = onOpenOtaDialog,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kiểm tra cập nhật OTA (v${AppConfig.VERSION_NAME})")
                }
            }
        }
    }
}

