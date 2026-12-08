package vn.bdbp.huanluyenso.saban.model

enum class MapBackgroundType(val label: String) {
    SEA_ISLAND("Địa bàn Biển đảo"),
    LAND_BORDER("Địa bàn Biên giới đất liền"),
    CUSTOM_IMAGE("Ảnh bản đồ từ máy")
}

enum class SymbolFaction(val label: String) {
    FRIENDLY("Lực lượng ta (Đỏ)"),
    TARGET("Đối tượng / Địch (Xanh)")
}

enum class SymbolGroup(val label: String) {
    COMMAND("Chỉ huy & Đồn"),
    FORMATION("Đội hình (a/b/c)"),
    FIREPOWER("Hỏa lực & Súng"),
    NAVAL("Tàu thuyền"),
    ENEMY("Địch & Mục tiêu")
}

enum class TacticalSymbolType(
    val label: String,
    val faction: SymbolFaction,
    val group: SymbolGroup
) {
    // Chỉ huy & Đồn (Ta - Đỏ)
    BORDER_POST("Đồn / Trạm BP", SymbolFaction.FRIENDLY, SymbolGroup.COMMAND),
    RADAR_POST("Đài quan sát / Radar", SymbolFaction.FRIENDLY, SymbolGroup.COMMAND),
    RESCUE_POINT("Điểm cứu hộ / Tập kết", SymbolFaction.FRIENDLY, SymbolGroup.COMMAND),

    // Đội hình & Công sự (Ta - Đỏ)
    SQUAD_UNIT("Tiểu đội (a) / Tổ BB", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),
    PLATOON_UNIT("Trung đội (b)", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),
    COMPANY_UNIT("Đại đội (c)", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),
    DEFENSE_TRENCH("Công sự / Trận địa", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),
    PATROL_FOOT("Tổ tuần tra bộ", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),
    AMBUSH_POST("Chốt mật phục", SymbolFaction.FRIENDLY, SymbolGroup.FORMATION),

    // Hỏa lực & Vũ khí (Ta - Đỏ)
    MACHINE_GUN("Súng máy / Trung liên", SymbolFaction.FRIENDLY, SymbolGroup.FIREPOWER),
    MORTAR_POS("Trận địa Cối / Pháo", SymbolFaction.FRIENDLY, SymbolGroup.FIREPOWER),
    ANTI_TANK("Tổ B41 / Chống tăng", SymbolFaction.FRIENDLY, SymbolGroup.FIREPOWER),

    // Tàu thuyền (Ta Đỏ / Địch Xanh)
    PATROL_BOAT("Tàu / Xuồng tuần tra", SymbolFaction.FRIENDLY, SymbolGroup.NAVAL),
    VIOLATOR_BOAT("Tàu cá / Tàu lạ VP", SymbolFaction.TARGET, SymbolGroup.NAVAL),

    // Địch & Đối tượng vi phạm (Màu Xanh lam #1565C0)
    INTRUDER("Đối tượng vượt biên / Buôn lậu", SymbolFaction.TARGET, SymbolGroup.ENEMY),
    ENEMY_SQUAD("Tiểu đội / Toán địch (a)", SymbolFaction.TARGET, SymbolGroup.ENEMY),
    ENEMY_PLATOON("Trung đội địch (b)", SymbolFaction.TARGET, SymbolGroup.ENEMY),
    ENEMY_POST("Điểm tựa / Chốt địch", SymbolFaction.TARGET, SymbolGroup.ENEMY),
    SMUGGLE_CACHE("Điểm tập kết / Tàu gặp nạn", SymbolFaction.TARGET, SymbolGroup.ENEMY)
}

enum class ToolMode(val label: String) {
    VIEW_PAN("Xem / Di chuyển"),
    PLACE_SYMBOL("Đặt ký hiệu"),
    DRAW_PATH("Vẽ đường đi"),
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
    val rotationDeg: Float = 0f,
    val pathWaypoints: List<Pair<Float, Float>> = emptyList()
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
