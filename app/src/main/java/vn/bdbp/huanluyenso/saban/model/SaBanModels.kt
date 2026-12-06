package vn.bdbp.huanluyenso.saban.model

enum class MapBackgroundType(val label: String) {
    SEA_ISLAND("Địa bàn Biển đảo"),
    LAND_BORDER("Địa bàn Biên giới đất liền"),
    CUSTOM_IMAGE("Ảnh bản đồ từ máy")
}

enum class SymbolFaction(val label: String) {
    FRIENDLY("Lực lượng ta (Đỏ)"),
    TARGET("Đối tượng / Mục tiêu (Xanh)")
}

enum class TacticalSymbolType(
    val label: String,
    val faction: SymbolFaction
) {
    // Lực lượng ta (Màu Đỏ #D32F2F)
    BORDER_POST("Đồn / Trạm BP", SymbolFaction.FRIENDLY),
    PATROL_FOOT("Tổ tuần tra bộ", SymbolFaction.FRIENDLY),
    AMBUSH_POST("Chốt mật phục", SymbolFaction.FRIENDLY),
    PATROL_BOAT("Tàu / Xuồng tuần tra", SymbolFaction.FRIENDLY),
    RADAR_POST("Đài quan sát / Radar", SymbolFaction.FRIENDLY),
    RESCUE_POINT("Điểm cứu hộ / Tập kết", SymbolFaction.FRIENDLY),

    // Đối tượng / Mục tiêu (Màu Xanh dương #1565C0)
    INTRUDER("Đối tượng vượt biên / Buôn lậu", SymbolFaction.TARGET),
    VIOLATOR_BOAT("Tàu cá / PT vi phạm", SymbolFaction.TARGET),
    SMUGGLE_CACHE("Điểm tập kết / Tàu gặp nạn", SymbolFaction.TARGET)
}

enum class ToolMode(val label: String) {
    VIEW_PAN("Xem / Di chuyển"),
    PLACE_SYMBOL("Đặt ký hiệu"),
    DRAW_ARROW("Vẽ mũi tên"),
    DRAW_CIRCLE("Vẽ vùng / Vòng vây"),
    MEASURE("Đo khoảng cách"),
    CALIBRATE_SCALE("Chuẩn hóa tỷ lệ")
}

data class PlacedSymbol(
    val id: String,
    val type: TacticalSymbolType,
    val label: String,
    val x: Float,
    val y: Float,
    val rotationDeg: Float = 0f
)

data class TacticalArrow(
    val id: String,
    val points: List<Pair<Float, Float>>,
    val isFriendly: Boolean,
    val isDashed: Boolean
)

data class TacticalCircle(
    val id: String,
    val centerX: Float,
    val centerY: Float,
    val radiusWorld: Float,
    val isFriendly: Boolean,
    val label: String = ""
)

data class ScenarioPhase(
    val id: String,
    val title: String,
    val narration: String,
    val symbols: List<PlacedSymbol>,
    val arrows: List<TacticalArrow> = emptyList(),
    val circles: List<TacticalCircle> = emptyList()
)

data class TacticalScenario(
    val id: String,
    val name: String,
    val mapType: MapBackgroundType,
    val customMapFileName: String? = null,
    val mapRealWidthMeters: Float = 2000f,
    val phases: List<ScenarioPhase>,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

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
