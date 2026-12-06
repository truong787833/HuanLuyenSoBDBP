package vn.bdbp.huanluyenso.data

import java.io.File

data class NetworkInterfaceInfo(
    val name: String,
    val ipAddress: String,
    val priority: Int
) {
    val displayLabel: String
        get() = "$name ($ipAddress)"
}

enum class FileType {
    FOLDER, VIDEO, PDF, IMAGE, WEB, AUDIO, OTHER
}

data class FileItem(
    val file: File,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val type: FileType,
    val relativePath: String
)

enum class WifiSecurityType(val label: String, val qrCodeType: String) {
    WPA("WPA / WPA2", "WPA"),
    NONE("Không mật khẩu", "nopass")
}

data class QrDialogData(
    val title: String,
    val subtitle: String,
    val qrContent: String,
    val fileNamePrefix: String
)

data class ServerState(
    val isRunning: Boolean = false,
    val activeUrl: String = "",
    val port: Int = 8080,
    val rootPath: String = "",
    val errorMessage: String? = null,
    val connectedDevicesCount: Int = 0,
    val totalAccessCount: Long = 0L
)

data class WeaponPart(
    val id: String,
    val name: String,
    val functionDesc: String,
    val maintenanceNote: String
)

data class WeaponSpec(
    val label: String,
    val value: String
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class WeaponInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: String,
    val assetGlbPath: String,
    val customGlbFileName: String? = null,
    val parts: List<WeaponPart>,
    val specs: List<WeaponSpec>,
    val disassemblySteps: List<String>,
    val assemblySteps: List<String>,
    val safetyNotes: List<String>,
    val quizQuestions: List<QuizQuestion>
) {
    val isCustomModel: Boolean
        get() = customGlbFileName != null
}

data class OtaReleaseInfo(
    val version: String,
    val buildNumber: Int,
    val apkUrl: String,
    val releaseNotes: String
)

sealed class OtaCheckState {
    data object Idle : OtaCheckState()
    data object Checking : OtaCheckState()
    data class UpToDate(val currentVersion: String) : OtaCheckState()
    data class UpdateAvailable(val release: OtaReleaseInfo) : OtaCheckState()
    data class Downloading(val progressPercent: Int) : OtaCheckState()
    data class ReadyToInstall(val apkPath: String) : OtaCheckState()
    data class Error(val message: String) : OtaCheckState()
}
