package vn.bdbp.huanluyenso.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.network.OnlineSyncManager
import vn.bdbp.huanluyenso.network.TrainingUnitInfo
import vn.bdbp.huanluyenso.network.UnitAuthManager
import vn.bdbp.huanluyenso.network.UnitSession

/**
 * Màn hình đăng nhập dành riêng cho bản App Đơn Vị (`unit` flavor).
 */
@Composable
fun UnitLoginScreen(onLoggedIn: (UnitSession) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = remember { OnlineSyncManager.loadConfig(context) }

    var unitId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "HUẤN LUYỆN SỐ BĐBP — ĐƠN VỊ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Đăng nhập bằng Mã đơn vị và Mật khẩu do Quản trị viên cấp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = unitId,
                        onValueChange = { unitId = it; errorMsg = null },
                        label = { Text("Mã đơn vị (vd: don1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("Mật khẩu") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            scope.launch {
                                val res = UnitAuthManager.loginUnit(
                                    context,
                                    cfg.supabaseUrl,
                                    cfg.supabaseKey,
                                    unitId,
                                    password
                                )
                                isLoading = false
                                res.onSuccess { session -> onLoggedIn(session) }
                                    .onFailure { errorMsg = it.message ?: "Đăng nhập thất bại." }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isLoading) "Đang xác thực..." else "ĐĂNG NHẬP ĐƠN VỊ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Thẻ thông tin tài khoản & đổi mật khẩu cho bản App Đơn Vị (`unit` flavor).
 */
@Composable
fun UnitAccountCard(
    session: UnitSession,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = remember { OnlineSyncManager.loadConfig(context) }

    var showChangePwdDialog by remember { mutableStateOf(false) }
    var oldPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var dialogErr by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isDownloading3D by remember { mutableStateOf(false) }
    var download3DStatus by remember { mutableStateOf<String?>(null) }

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
                text = "TÀI KHOẢN ĐƠN VỊ: ${session.unitName.uppercase()}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Mã đơn vị: ${session.unitId} • Dữ liệu Web Online tách riêng cho đơn vị.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        oldPwd = ""; newPwd = ""; confirmPwd = ""; dialogErr = null
                        showChangePwdDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đổi mật khẩu", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        UnitAuthManager.logout(context)
                        onLoggedOut()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đăng xuất", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = {
                    isDownloading3D = true
                    download3DStatus = "Đang kết nối máy chủ..."
                    scope.launch {
                        val res = OnlineSyncManager.downloadMaster3DModelsForOffline(context) { msg ->
                            download3DStatus = msg
                        }
                        isDownloading3D = false
                        res.onSuccess { count ->
                            download3DStatus = "Đã tải $count mô hình 3D thật về máy (dùng Offline & Wi-Fi nội bộ)."
                            Toast.makeText(context, "Đã tải xong $count mô hình 3D!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            download3DStatus = err.message ?: "Không tải được mô hình 3D."
                        }
                    }
                },
                enabled = !isDownloading3D,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isDownloading3D) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDownloading3D) "Đang tải bộ 3D..." else "Tải bộ 3D chuẩn về máy (dùng Offline)",
                    maxLines = 1
                )
            }
            if (!download3DStatus.isNullOrBlank()) {
                Text(
                    text = download3DStatus.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (showChangePwdDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showChangePwdDialog = false },
            title = { Text("Đổi mật khẩu đơn vị") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sau khi đổi, chỉ đơn vị biết mật khẩu mới (Admin không xem hay đăng nhập được, nhưng vẫn có thể đặt lại khi đơn vị nhờ).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = oldPwd,
                        onValueChange = { oldPwd = it; dialogErr = null },
                        label = { Text("Mật khẩu hiện tại") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; dialogErr = null },
                        label = { Text("Mật khẩu mới (≥ 4 ký tự)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; dialogErr = null },
                        label = { Text("Nhập lại mật khẩu mới") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!dialogErr.isNullOrBlank()) {
                        Text(dialogErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSaving,
                    onClick = {
                        if (newPwd != confirmPwd) {
                            dialogErr = "Mật khẩu nhập lại chưa khớp."
                            return@Button
                        }
                        isSaving = true
                        scope.launch {
                            val res = UnitAuthManager.changeUnitPassword(context, cfg.supabaseUrl, cfg.supabaseKey, oldPwd, newPwd)
                            isSaving = false
                            res.onSuccess {
                                showChangePwdDialog = false
                                Toast.makeText(context, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                dialogErr = it.message ?: "Không đổi được mật khẩu."
                            }
                        }
                    }
                ) {
                    Text(if (isSaving) "Đang lưu..." else "Lưu mật khẩu")
                }
            },
            dismissButton = {
                TextButton(enabled = !isSaving, onClick = { showChangePwdDialog = false }) { Text("Hủy") }
            }
        )
    }
}

/**
 * Thẻ quản lý & cấp tài khoản đơn vị dành riêng cho App Chủ (`admin` flavor).
 */
@Composable
fun MasterUnitManagementCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = remember { OnlineSyncManager.loadConfig(context) }

    var expanded by remember { mutableStateOf(false) }
    var units by remember { mutableStateOf<List<TrainingUnitInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusErr by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newUnitId by remember { mutableStateOf("") }
    var newUnitName by remember { mutableStateOf("") }
    var newUnitPwd by remember { mutableStateOf("") }
    var createErr by remember { mutableStateOf<String?>(null) }

    var resetTarget by remember { mutableStateOf<TrainingUnitInfo?>(null) }
    var resetPwd by remember { mutableStateOf("") }
    var resetErr by remember { mutableStateOf<String?>(null) }

    fun reloadUnits() {
        isLoading = true
        statusErr = null
        scope.launch {
            val res = UnitAuthManager.listUnits(cfg.supabaseUrl, cfg.supabaseKey)
            isLoading = false
            res.onSuccess { units = it }
                .onFailure { statusErr = it.message ?: "Không tải được danh sách đơn vị." }
        }
    }

    LaunchedEffect(expanded) {
        if (expanded && units.isEmpty()) reloadUnits()
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUẢN LÝ ĐƠN VỊ (CẤP TÀI KHOẢN)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Thu gọn" else "Mở rộng")
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            newUnitId = ""; newUnitName = ""; newUnitPwd = ""; createErr = null
                            showCreateDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cấp tài khoản mới", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { reloadUnits() },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                if (isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Đang tải danh sách đơn vị...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!statusErr.isNullOrBlank()) {
                    Text(statusErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (!isLoading && units.isEmpty() && statusErr == null) {
                    Text(
                        text = "Chưa có tài khoản đơn vị nào. Bấm 'Cấp tài khoản mới' để tạo cho đơn vị khác.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                units.forEach { u ->
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${u.unitName} (${u.unitId})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (u.isActive) "Đang hoạt động" else "Đã khóa",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (u.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = {
                                resetPwd = ""; resetErr = null; resetTarget = u
                            }) {
                                Icon(Icons.Default.Key, contentDescription = "Đặt lại mật khẩu")
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    UnitAuthManager.setUnitActive(cfg.supabaseUrl, cfg.supabaseKey, u.unitId, !u.isActive)
                                        .onSuccess { reloadUnits() }
                                        .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                }
                            }) {
                                Icon(
                                    imageVector = if (u.isActive) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (u.isActive) "Khóa" else "Mở khóa"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Cấp tài khoản đơn vị mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newUnitId,
                        onValueChange = { newUnitId = it; createErr = null },
                        label = { Text("Mã đơn vị (vd: don1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUnitName,
                        onValueChange = { newUnitName = it; createErr = null },
                        label = { Text("Tên đơn vị (vd: Đồn Biên phòng 1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newUnitPwd,
                        onValueChange = { newUnitPwd = it; createErr = null },
                        label = { Text("Mật khẩu khởi tạo (≥ 4 ký tự)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!createErr.isNullOrBlank()) {
                        Text(createErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val res = UnitAuthManager.createUnit(cfg.supabaseUrl, cfg.supabaseKey, newUnitId, newUnitName, newUnitPwd)
                        res.onSuccess {
                            showCreateDialog = false
                            Toast.makeText(context, "Đã tạo tài khoản ${it.unitId}", Toast.LENGTH_SHORT).show()
                            reloadUnits()
                        }.onFailure {
                            createErr = it.message ?: "Không tạo được tài khoản."
                        }
                    }
                }) { Text("Tạo tài khoản") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Hủy") }
            }
        )
    }

    val target = resetTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { resetTarget = null },
            title = { Text("Đặt lại mật khẩu: ${target.unitId}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Nhập mật khẩu mới để cấp lại cho ${target.unitName} (họ có thể tự đổi lại sau khi đăng nhập).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = resetPwd,
                        onValueChange = { resetPwd = it; resetErr = null },
                        label = { Text("Mật khẩu mới (≥ 4 ký tự)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!resetErr.isNullOrBlank()) {
                        Text(resetErr.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        UnitAuthManager.resetUnitPassword(cfg.supabaseUrl, cfg.supabaseKey, target.unitId, resetPwd)
                            .onSuccess {
                                resetTarget = null
                                Toast.makeText(context, "Đã đặt lại mật khẩu cho ${target.unitId}", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { resetErr = it.message ?: "Không đặt lại được mật khẩu." }
                    }
                }) { Text("Xác nhận") }
            },
            dismissButton = {
                TextButton(onClick = { resetTarget = null }) { Text("Hủy") }
            }
        )
    }
}
