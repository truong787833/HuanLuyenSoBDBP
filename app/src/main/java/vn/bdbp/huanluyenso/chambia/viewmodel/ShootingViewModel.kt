package vn.bdbp.huanluyenso.chambia.viewmodel

import android.app.Application
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import vn.bdbp.huanluyenso.R
import vn.bdbp.huanluyenso.chambia.data.ChamBiaConfig
import vn.bdbp.huanluyenso.chambia.data.ShootingRepository
import vn.bdbp.huanluyenso.chambia.engine.ShootingAnalyzer
import vn.bdbp.huanluyenso.chambia.model.BulletHole
import vn.bdbp.huanluyenso.chambia.model.DiagnosisResult
import vn.bdbp.huanluyenso.chambia.model.OtaCheckState
import vn.bdbp.huanluyenso.chambia.model.ShootingGrade
import vn.bdbp.huanluyenso.chambia.model.ShootingSession
import vn.bdbp.huanluyenso.chambia.model.SoldierProfile
import vn.bdbp.huanluyenso.chambia.model.TargetType
import vn.bdbp.huanluyenso.chambia.model.WeaponType
import vn.bdbp.huanluyenso.ota.OtaUpdater
import vn.bdbp.huanluyenso.chambia.ui.canvas.TargetRenderer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChamBiaUiState(
    val soldiers: List<SoldierProfile> = emptyList(),
    val sessions: List<ShootingSession> = emptyList(),
    val selectedSoldierId: String? = null,
    val targetType: TargetType = TargetType.BIA_6,
    val weaponType: WeaponType = WeaponType.AK_STV,
    val plannedShots: Int = 3,
    val currentShots: List<BulletHole> = emptyList(),
    val diagnosis: DiagnosisResult? = null,
    val totalScore: Int = 0,
    val maxScore: Int = 30,
    val grade: ShootingGrade = ShootingGrade.KHONG_DAT,
    val showAddSoldierDialog: Boolean = false,
    val showOtaDialog: Boolean = false,
    val otaUrlText: String = vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL,
    val otaCheckState: OtaCheckState = OtaCheckState.Idle,
    val bannerMessage: String? = null
)

class ShootingViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ChamBiaUiState())
    val uiState: StateFlow<ChamBiaUiState> = _uiState.asStateFlow()

    val targetBitmaps: Map<TargetType, ImageBitmap> = mapOf(
        TargetType.BIA_6 to BitmapFactory.decodeResource(application.resources, R.drawable.bia_6).asImageBitmap(),
        TargetType.BIA_7B to BitmapFactory.decodeResource(application.resources, R.drawable.bia_7b).asImageBitmap(),
        TargetType.BIA_7C to BitmapFactory.decodeResource(application.resources, R.drawable.bia_7c).asImageBitmap(),
        TargetType.BIA_8_DAU to BitmapFactory.decodeResource(application.resources, R.drawable.bia_8_dau).asImageBitmap(),
        TargetType.BIA_8C to BitmapFactory.decodeResource(application.resources, R.drawable.bia_8c).asImageBitmap(),
        TargetType.BIA_10 to BitmapFactory.decodeResource(application.resources, R.drawable.bia_10).asImageBitmap()
    )

    init {
        OtaUpdater.cleanupOldOtaFiles(application)
        val (soldiers, sessions) = ShootingRepository.loadData(application)
        _uiState.update {
            it.copy(
                soldiers = soldiers,
                sessions = sessions,
                selectedSoldierId = soldiers.firstOrNull()?.id,
                otaUrlText = ShootingRepository.getOtaUrl(application)
            )
        }
    }

    fun selectSoldier(id: String) {
        _uiState.update { it.copy(selectedSoldierId = id) }
    }

    fun addSoldier(fullName: String, unitName: String) {
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) return
        val cleanUnit = unitName.trim().ifBlank { "Đơn vị BĐBP" }
        val newSoldier = SoldierProfile(
            id = "sol_${System.currentTimeMillis()}",
            fullName = cleanName,
            unitName = cleanUnit
        )
        _uiState.update { state ->
            val updatedSoldiers = listOf(newSoldier) + state.soldiers
            ShootingRepository.saveData(getApplication(), updatedSoldiers, state.sessions)
            state.copy(
                soldiers = updatedSoldiers,
                selectedSoldierId = newSoldier.id,
                showAddSoldierDialog = false,
                bannerMessage = "Đã thêm chiến sĩ: $cleanName"
            )
        }
    }

    fun renameSoldier(soldierId: String, fullName: String, unitName: String) {
        val cleanName = fullName.trim()
        if (cleanName.isBlank()) return
        val cleanUnit = unitName.trim().ifBlank { "Đơn vị BĐBP" }
        _uiState.update { state ->
            val updatedSoldiers = state.soldiers.map {
                if (it.id == soldierId) it.copy(fullName = cleanName, unitName = cleanUnit) else it
            }
            val updatedSessions = state.sessions.map {
                if (it.soldierId == soldierId) it.copy(soldierName = cleanName, unitName = cleanUnit) else it
            }
            ShootingRepository.saveData(getApplication(), updatedSoldiers, updatedSessions)
            state.copy(
                soldiers = updatedSoldiers,
                sessions = updatedSessions,
                bannerMessage = "Đã cập nhật tên chiến sĩ: $cleanName"
            )
        }
    }

    fun deleteSoldier(soldierId: String) {
        _uiState.update { state ->
            if (state.soldiers.size <= 1) {
                return@update state.copy(bannerMessage = "Phải giữ lại ít nhất 1 chiến sĩ trong danh sách.")
            }
            val updatedSoldiers = state.soldiers.filterNot { it.id == soldierId }
            val updatedSessions = state.sessions.filterNot { it.soldierId == soldierId }
            val nextSelected = if (state.selectedSoldierId == soldierId) {
                updatedSoldiers.firstOrNull()?.id
            } else {
                state.selectedSoldierId
            }
            ShootingRepository.saveData(getApplication(), updatedSoldiers, updatedSessions)
            state.copy(
                soldiers = updatedSoldiers,
                sessions = updatedSessions,
                selectedSoldierId = nextSelected,
                bannerMessage = "Đã xóa chiến sĩ và lịch sử bắn liên quan."
            )
        }
    }

    fun setTargetType(type: TargetType) {
        _uiState.update { state ->
            val rescored = state.currentShots.map { h ->
                h.copy(score = ShootingAnalyzer.scoreShot(type, h.x, h.y))
            }
            recomputeState(state.copy(targetType = type, currentShots = rescored))
        }
    }

    fun setWeaponType(weapon: WeaponType) {
        _uiState.update { state ->
            recomputeState(state.copy(weaponType = weapon))
        }
    }

    fun setPlannedShots(count: Int) {
        _uiState.update { state ->
            recomputeState(state.copy(plannedShots = count.coerceIn(1, 30)))
        }
    }

    fun addShot(worldX: Float, worldY: Float) {
        _uiState.update { state ->
            val x = worldX.coerceIn(10f, ChamBiaConfig.CANVAS_SIZE - 10f)
            val y = worldY.coerceIn(10f, ChamBiaConfig.CANVAS_SIZE - 10f)
            val score = ShootingAnalyzer.scoreShot(state.targetType, x, y)
            val hole = BulletHole(
                id = "b_${System.currentTimeMillis()}_${state.currentShots.size}",
                x = x,
                y = y,
                score = score
            )
            val nextShots = state.currentShots + hole
            val adjustedPlan = if (nextShots.size > state.plannedShots) nextShots.size else state.plannedShots
            recomputeState(state.copy(currentShots = nextShots, plannedShots = adjustedPlan))
        }
    }

    fun undoLastShot() {
        _uiState.update { state ->
            if (state.currentShots.isEmpty()) return@update state
            recomputeState(state.copy(currentShots = state.currentShots.dropLast(1)))
        }
    }

    fun clearShots() {
        _uiState.update { state ->
            recomputeState(state.copy(currentShots = emptyList()))
        }
    }

    fun saveCurrentSession() {
        val state = _uiState.value
        if (state.currentShots.isEmpty()) {
            showBanner("Hãy chạm đánh dấu ít nhất 1 phát đạn trên bia trước khi lưu.")
            return
        }
        val soldier = state.soldiers.find { it.id == state.selectedSoldierId }
            ?: state.soldiers.firstOrNull()
        if (soldier == null) {
            showBanner("Vui lòng thêm chiến sĩ trước khi lưu kết quả.")
            return
        }

        val session = ShootingSession(
            id = "ses_${System.currentTimeMillis()}",
            soldierId = soldier.id,
            soldierName = soldier.fullName,
            unitName = soldier.unitName,
            targetType = state.targetType,
            weaponType = state.weaponType,
            plannedShots = state.plannedShots,
            shots = state.currentShots,
            totalScore = state.totalScore,
            maxScore = state.maxScore,
            grade = state.grade,
            diagnosisTitle = state.diagnosis?.title ?: "Chưa đủ dữ liệu",
            clusterDiameterCm = state.diagnosis?.clusterDiameterCm ?: 0f,
            timestampMillis = System.currentTimeMillis()
        )
        val updatedSessions = listOf(session) + state.sessions
        ShootingRepository.saveData(getApplication(), state.soldiers, updatedSessions)
        _uiState.update {
            it.copy(
                sessions = updatedSessions,
                bannerMessage = "Đã lưu: ${soldier.fullName} — ${state.totalScore}/${state.maxScore}đ (${state.grade.label})"
            )
        }
    }

    fun loadSessionForReview(session: ShootingSession) {
        _uiState.update { state ->
            recomputeState(
                state.copy(
                    selectedSoldierId = session.soldierId,
                    targetType = session.targetType,
                    weaponType = session.weaponType,
                    plannedShots = session.plannedShots,
                    currentShots = session.shots,
                    bannerMessage = "Đang xem lại lượt bắn của ${session.soldierName} (${session.totalScore}/${session.maxScore}đ)"
                )
            )
        }
    }

    fun deleteSession(sessionId: String) {
        _uiState.update { state ->
            val updated = state.sessions.filterNot { it.id == sessionId }
            ShootingRepository.saveData(getApplication(), state.soldiers, updated)
            state.copy(sessions = updated, bannerMessage = "Đã xóa lượt bắn khỏi lịch sử.")
        }
    }

    fun saveTargetSnapshotToGallery() {
        val state = _uiState.value
        val ctx = getApplication<Application>()
        val size = ChamBiaConfig.CANVAS_SIZE.toInt()
        val imgBmp = ImageBitmap(size, size)
        val canvas = Canvas(imgBmp)
        val drawScope = CanvasDrawScope()

        drawScope.draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(ChamBiaConfig.CANVAS_SIZE, ChamBiaConfig.CANVAS_SIZE)
        ) {
            TargetRenderer.drawTarget(
                scope = this,
                targetType = state.targetType,
                shots = state.currentShots,
                diagnosis = state.diagnosis,
                holeScale = 1f,
                targetBitmaps = targetBitmaps
            )
        }

        val bitmap = imgBmp.asAndroidBitmap()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "ChamBia_BDBP_$stamp.png"

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ChamBia_BDBP")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = ctx.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Không tạo được file ảnh.")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                showBanner("Đã lưu ảnh bia: Pictures/ChamBia_BDBP/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ChamBia_BDBP")
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(ctx, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                showBanner("Đã lưu ảnh bia: ${outFile.absolutePath}")
            }
        } catch (e: Exception) {
            showBanner("Lỗi lưu ảnh: ${e.message}")
        } finally {
            bitmap.recycle()
        }
    }

    fun exportCsvReport(uri: Uri) {
        val state = _uiState.value
        val ctx = getApplication<Application>()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        try {
            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for Excel Vietnamese
            sb.appendLine("Thời gian,Chiến sĩ,Đơn vị,Loại súng,Loại bia,Số viên,Điểm,Tối đa,Xếp loại,Độ tản mát (cm),Chẩn đoán lỗi")
            state.sessions.forEach { s ->
                val dateStr = sdf.format(Date(s.timestampMillis))
                val diag = s.diagnosisTitle.replace("\"", "\"\"")
                sb.appendLine("\"$dateStr\",\"${s.soldierName}\",\"${s.unitName}\",\"${s.weaponType.label}\",\"${s.targetType.shortName}\",${s.shots.size},${s.totalScore},${s.maxScore},\"${s.grade.label}\",${"%.1f".format(s.clusterDiameterCm)},\"$diag\"")
            }
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            }
            showBanner("Đã xuất bảng điểm CSV thành công.")
        } catch (e: Exception) {
            showBanner("Lỗi xuất CSV: ${e.message}")
        }
    }

    private fun recomputeState(state: ChamBiaUiState): ChamBiaUiState {
        val total = state.currentShots.sumOf { it.score }
        val max = state.plannedShots.coerceAtLeast(1) * 10
        val grade = ShootingAnalyzer.evaluateGrade(total, state.plannedShots)
        val diag = ShootingAnalyzer.analyzeClusterAndDiagnose(state.targetType, state.weaponType, state.currentShots)
        return state.copy(
            totalScore = total,
            maxScore = max,
            grade = grade,
            diagnosis = diag
        )
    }

    fun setAddSoldierDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showAddSoldierDialog = visible) }
    }

    fun setOtaDialogVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                showOtaDialog = visible,
                otaCheckState = if (visible) OtaCheckState.Idle else it.otaCheckState
            )
        }
    }

    fun updateOtaUrl(url: String) {
        ShootingRepository.saveOtaUrl(getApplication(), url)
        _uiState.update { it.copy(otaUrlText = url) }
    }

    fun checkOtaUpdate() {
        val url = _uiState.value.otaUrlText.trim()
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Checking) }
        viewModelScope.launch {
            OtaUpdater.checkForUpdate(url).onSuccess { rel ->
                _uiState.update {
                    it.copy(
                        otaCheckState = if (rel == null) {
                            OtaCheckState.UpToDate(vn.bdbp.huanluyenso.data.AppConfig.VERSION_NAME)
                        } else {
                            OtaCheckState.UpdateAvailable(
                                vn.bdbp.huanluyenso.chambia.model.OtaReleaseInfo(
                                    version = rel.version,
                                    buildNumber = rel.buildNumber,
                                    apkUrl = rel.apkUrl,
                                    releaseNotes = rel.releaseNotes
                                )
                            )
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Lỗi kiểm tra OTA")) }
            }
        }
    }

    fun downloadAndInstallOta(apkUrl: String) {
        val ctx = getApplication<Application>()
        _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(0)) }
        viewModelScope.launch {
            OtaUpdater.downloadApk(ctx, apkUrl) { pct ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Downloading(pct)) }
            }.onSuccess { file ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.ReadyToInstall(file.absolutePath)) }
                installReadyOtaApk(file.absolutePath)
            }.onFailure { err ->
                _uiState.update { it.copy(otaCheckState = OtaCheckState.Error(err.message ?: "Lỗi tải OTA")) }
            }
        }
    }

    fun installReadyOtaApk(apkPath: String) {
        val ctx = getApplication<Application>()
        if (!OtaUpdater.canRequestPackageInstalls(ctx)) {
            showBanner("Vui lòng bật quyền cài đặt từ nguồn này để cập nhật.")
            OtaUpdater.openInstallPermissionSettings(ctx)
            return
        }
        OtaUpdater.installApk(ctx, File(apkPath))
    }

    fun showBanner(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }
}
