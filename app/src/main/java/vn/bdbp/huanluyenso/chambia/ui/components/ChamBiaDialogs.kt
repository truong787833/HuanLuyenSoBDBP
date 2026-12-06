package vn.bdbp.huanluyenso.chambia.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.chambia.data.ChamBiaConfig
import vn.bdbp.huanluyenso.chambia.model.OtaCheckState
import vn.bdbp.huanluyenso.chambia.model.SoldierProfile

@Composable
fun AddSoldierDialog(
    onAdd: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var unitName by remember { mutableStateOf("Đội Vũ trang") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm chiến sĩ mới", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Cấp bậc & Họ tên (VD: Binh nhất Lê Văn B)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unitName,
                    onValueChange = { unitName = it },
                    label = { Text("Đơn vị / Đội / Phân đội") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (fullName.isNotBlank()) onAdd(fullName, unitName) },
                enabled = fullName.isNotBlank()
            ) {
                Text("Thêm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        }
    )
}

@Composable
fun EditSoldierDialog(
    soldier: SoldierProfile,
    canDelete: Boolean,
    onSave: (String, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember(soldier.id) { mutableStateOf(soldier.fullName) }
    var unitName by remember(soldier.id) { mutableStateOf(soldier.unitName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sửa / Xóa chiến sĩ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Cấp bậc & Họ tên") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unitName,
                    onValueChange = { unitName = it },
                    label = { Text("Đơn vị / Đội / Phân đội") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (canDelete) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFC62828)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(modifier = Modifier.height(0.dp))
                        Text(" Xóa chiến sĩ này")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (fullName.isNotBlank()) onSave(fullName, unitName) },
                enabled = fullName.isNotBlank()
            ) { Text("Lưu") }
        },
        dismissButton = {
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
        title = { Text("Cập nhật ứng dụng (OTA)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Phiên bản hiện tại: v${vn.bdbp.huanluyenso.data.AppConfig.VERSION_NAME} (Build ${vn.bdbp.huanluyenso.data.AppConfig.VERSION_CODE})")
                OutlinedTextField(
                    value = otaUrlText,
                    onValueChange = onOtaUrlChange,
                    label = { Text("URL version.json") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                when (otaState) {
                    is OtaCheckState.Idle -> Text("Bấm Kiểm tra ngay để tìm bản mới.")
                    is OtaCheckState.Checking -> {
                        Text("Đang kiểm tra...")
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    is OtaCheckState.UpToDate -> Text(
                        "Bạn đang ở phiên bản mới nhất (v${otaState.currentVersion}).",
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
