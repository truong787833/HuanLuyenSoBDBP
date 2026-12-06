package vn.bdbp.huanluyenso.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.data.AppConfig
import vn.bdbp.huanluyenso.data.OtaCheckState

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
        onDismissRequest = {
            if (otaState !is OtaCheckState.Downloading) onDismiss()
        },
        title = {
            Text(
                text = "Cập nhật OTA (${AppConfig.VERSION_NAME})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Phiên bản hiện tại: v${AppConfig.VERSION_NAME} (Build ${AppConfig.VERSION_CODE})",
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
                    is OtaCheckState.Idle -> {
                        Text(
                            text = "Hỗ trợ kiểm tra từ máy chủ GitHub hoặc máy chủ nội bộ (LAN) khi có mạng.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    is OtaCheckState.Checking -> {
                        Text("Đang kiểm tra phiên bản mới...", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    is OtaCheckState.UpToDate -> {
                        Text(
                            text = "Ứng dụng đang ở phiên bản mới nhất (v${otaState.currentVersion}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    is OtaCheckState.UpdateAvailable -> {
                        val rel = otaState.release
                        Text(
                            text = "Có bản mới: v${rel.version} (Build ${rel.buildNumber})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (rel.releaseNotes.isNotBlank()) {
                            Text(
                                text = rel.releaseNotes,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    is OtaCheckState.Downloading -> {
                        Text(
                            text = "Đang tải gói cập nhật: ${otaState.progressPercent}%",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { otaState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    is OtaCheckState.ReadyToInstall -> {
                        Text(
                            text = "Đã tải xong gói cập nhật. Bấm \"Cài đặt ngay\" để nâng cấp.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is OtaCheckState.Error -> {
                        Text(
                            text = "Lỗi: ${otaState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (otaState) {
                is OtaCheckState.UpdateAvailable -> {
                    Button(onClick = { onDownloadAndInstall(otaState.release.apkUrl) }) {
                        Text("Tải & Cài đặt")
                    }
                }

                is OtaCheckState.ReadyToInstall -> {
                    Button(onClick = { onInstallReadyApk(otaState.apkPath) }) {
                        Text("Cài đặt ngay")
                    }
                }

                is OtaCheckState.Checking, is OtaCheckState.Downloading -> {}

                else -> {
                    Button(onClick = onCheckNow) {
                        Text("Kiểm tra ngay")
                    }
                }
            }
        },
        dismissButton = {
            if (otaState !is OtaCheckState.Downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Đóng")
                }
            }
        }
    )
}

