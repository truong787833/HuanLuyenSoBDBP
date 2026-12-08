package vn.bdbp.huanluyenso.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.data.WifiSecurityType
import vn.bdbp.huanluyenso.network.MdnsAdvertiser
import vn.bdbp.huanluyenso.qr.QrUtils
import vn.bdbp.huanluyenso.ui.MainUiState

@Composable
fun WifiQrScreen(
    uiState: MainUiState,
    activeDisplayUrl: String = "",
    isServerRunning: Boolean = false,
    onSsidChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSecurityChange: (WifiSecurityType) -> Unit,
    onSaveWifiQr: () -> Unit,
    onCopyUrl: (String) -> Unit = {},
    onShowSubUrlQr: (title: String, path: String, prefix: String) -> Unit = { _, _, _ -> },
    onShowCustomUrlQr: (title: String, url: String, prefix: String) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    var passwordVisible by remember { mutableStateOf(false) }
    var useFixedDomain by remember { mutableStateOf(false) }

    val qrPayload = remember(uiState.wifiSsid, uiState.wifiPassword, uiState.wifiSecurity) {
        QrUtils.buildWifiQrPayload(uiState.wifiSsid, uiState.wifiPassword, uiState.wifiSecurity)
    }

    val qrBitmap = remember(qrPayload) {
        if (qrPayload.isBlank()) null else QrUtils.generateQrBitmap(qrPayload, 720)
    }

    val passwordTooShort = uiState.wifiSecurity == WifiSecurityType.WPA &&
        uiState.wifiSsid.isNotBlank() &&
        uiState.wifiPassword.length < 8

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "CẤU HÌNH ĐIỂM PHÁT WI-FI",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Nhập đúng Tên Wi-Fi và Mật khẩu đang phát trong mục Chia sẻ kết nối (Điểm phát sóng) trên điện thoại của bạn.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                        } catch (_: Exception) {
                            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mở cài đặt Điểm phát sóng (Hotspot)")
                }

                OutlinedTextField(
                    value = uiState.wifiSsid,
                    onValueChange = onSsidChange,
                    label = { Text("Tên Wi-Fi phát ra (SSID)") },
                    placeholder = { Text("Nhập đúng tên Wi-Fi đang phát") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WifiSecurityType.entries.forEach { security ->
                        FilterChip(
                            selected = uiState.wifiSecurity == security,
                            onClick = { onSecurityChange(security) },
                            label = { Text(security.label) }
                        )
                    }
                }

                if (uiState.wifiSecurity == WifiSecurityType.WPA) {
                    OutlinedTextField(
                        value = uiState.wifiPassword,
                        onValueChange = onPasswordChange,
                        label = { Text("Mật khẩu Wi-Fi") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = "Hiện hoặc ẩn mật khẩu"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "MÃ QR KẾT NỐI WI-FI NHANH",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = qrBitmap,
                        transitionSpec = {
                            (fadeIn(tween(260)) + scaleIn(initialScale = 0.92f))
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "wifiQrPreview"
                    ) { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Mã QR Wi-Fi",
                                modifier = Modifier.fillMaxWidth(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Text(
                                text = if (passwordTooShort) {
                                    "Mật khẩu WPA/WPA2 cần tối thiểu 8 ký tự\n(hoặc chọn Không mật khẩu)"
                                } else {
                                    "Nhập tên Wi-Fi (SSID) để tạo mã QR"
                                },
                                textAlign = TextAlign.Center,
                                color = if (passwordTooShort) Color(0xFFC62828) else Color.DarkGray,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (uiState.wifiSsid.isBlank()) {
                        "Chiến sĩ quét mã này bằng Camera để tự động kết nối Wi-Fi."
                    } else {
                        "Wi-Fi: ${uiState.wifiSsid.trim()} (${uiState.wifiSecurity.label})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onSaveWifiQr,
                    enabled = qrBitmap != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Lưu ảnh QR Wi-Fi vào thư viện")
                }
            }
        }

        // Chia sẻ liên kết nội bộ cho từng phân hệ
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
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
                    text = "CHIA SẺ LIÊN KẾT NỘI BỘ CÁC PHÂN HỆ",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (!isServerRunning) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Máy chủ chưa chạy — vào tab Điều khiển bấm Khởi động Máy chủ để Chiến sĩ truy cập được các liên kết dưới đây.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val activePort = uiState.portText.toIntOrNull()?.takeIf { it in 1024..65535 } ?: 8080
                val fixedDomainBase = MdnsAdvertiser.buildFixedDomainUrl(activePort)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !useFixedDomain,
                        onClick = { useFixedDomain = false },
                        label = { Text("IP gốc") }
                    )
                    FilterChip(
                        selected = useFixedDomain,
                        onClick = { useFixedDomain = true },
                        label = { Text("huanluyenso.local") }
                    )
                }

                val selectedBaseUrl = if (useFixedDomain) fixedDomainBase else activeDisplayUrl
                val base = selectedBaseUrl.trimEnd('/')
                val endpoints = listOf(
                    Triple("Kho Học liệu Ngoại tuyến", "", "TrangChu_HocLieu_BDBP"),
                    Triple("Phòng học Vũ khí 3D", "/__3d", "PhongHoc3D_BDBP"),
                    Triple("Sa bàn Chiến thuật Số", "/__saban", "SaBan_BDBP"),
                    Triple("Bảng điểm Chấm bia", "/__chambia", "BangDiem_ChamBia_BDBP")
                )

                endpoints.forEachIndexed { idx, (label, path, prefix) ->
                    val fullUrl = if (path.isEmpty()) selectedBaseUrl else "$base$path"
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = fullUrl.ifBlank { "Chưa có IP nội bộ" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { if (fullUrl.isNotBlank()) onCopyUrl(fullUrl) },
                            enabled = fullUrl.isNotBlank()
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Sao chép link")
                        }
                        IconButton(
                            onClick = {
                                if (fullUrl.isNotBlank()) {
                                    if (useFixedDomain) {
                                        onShowCustomUrlQr("QR $label", fullUrl, prefix)
                                    } else {
                                        onShowSubUrlQr("QR $label", path, prefix)
                                    }
                                }
                            },
                            enabled = fullUrl.isNotBlank()
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = "Mã QR")
                        }
                    }
                }
            }
        }
    }
}

