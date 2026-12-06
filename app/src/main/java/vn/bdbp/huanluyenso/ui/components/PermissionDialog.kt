package vn.bdbp.huanluyenso.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PermissionDialog(
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val detailText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        "Để phát trực tiếp video MP4, PDF và tài liệu huấn luyện ổn định không bị gián đoạn, " +
            "ứng dụng cần quyền \"Truy cập tất cả tệp\" (MANAGE_EXTERNAL_STORAGE).\n\n" +
            "Khi bấm \"Cấp quyền ngay\", hệ thống sẽ mở màn hình Cài đặt:\n" +
            "1. Tìm mục \"Huấn Luyện Số BĐBP\".\n" +
            "2. Bật công tắc \"Cho phép quản lý tất cả các tệp\".\n" +
            "3. Quay lại ứng dụng để sử dụng."
    } else {
        "Để đọc thư mục học liệu và lưu ảnh mã QR vào thư viện ảnh, " +
            "ứng dụng cần quyền truy cập bộ nhớ thiết bị.\n\n" +
            "Vui lòng bấm \"Cấp quyền ngay\" và chọn \"Cho phép\"."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Yêu cầu quyền truy cập bộ nhớ",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Lưu ý: Ứng dụng hoạt động 100% ngoại tuyến, không thu thập hay gửi dữ liệu ra ngoài.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            Button(onClick = onRequestPermission) {
                Text("Cấp quyền ngay")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Để sau")
            }
        }
    )
}

