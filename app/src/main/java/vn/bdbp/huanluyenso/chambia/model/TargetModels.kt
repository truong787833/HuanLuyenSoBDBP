package vn.bdbp.huanluyenso.chambia.model

enum class TargetType(
    val label: String,
    val shortName: String,
    val realWidthCm: Float,
    val realHeightCm: Float,
    val bullseyeX: Float,
    val bullseyeY: Float,
    val description: String
) {
    BIA_6(
        label = "Bia số 6 (42×42cm)",
        shortName = "Bia số 6",
        realWidthCm = 42f,
        realHeightCm = 42f,
        bullseyeX = 500f,
        bullseyeY = 560f,
        description = "Bia ngực rằn ri AK (42cm × 42cm)"
    ),
    BIA_7B(
        label = "Bia 7b (42×100cm)",
        shortName = "Bia 7b",
        realWidthCm = 42f,
        realHeightCm = 100f,
        bullseyeX = 500f,
        bullseyeY = 400f,
        description = "Bia nửa người chính diện (42cm × 1m)"
    ),
    BIA_7C(
        label = "Bia 7c (46.5×100cm)",
        shortName = "Bia 7c",
        realWidthCm = 46.5f,
        realHeightCm = 100f,
        bullseyeX = 500f,
        bullseyeY = 420f,
        description = "Bia nửa người nghiêng (46.5cm × 1m)"
    ),
    BIA_8_DAU(
        label = "Bia số 8 đầu (42×150cm)",
        shortName = "Bia 8 đầu",
        realWidthCm = 42f,
        realHeightCm = 150f,
        bullseyeX = 500f,
        bullseyeY = 230f,
        description = "Bia toàn thân đen có vòng điểm (42cm × 150cm)"
    ),
    BIA_8C(
        label = "Bia 8c (49×149cm)",
        shortName = "Bia 8c",
        realWidthCm = 49f,
        realHeightCm = 149f,
        bullseyeX = 500f,
        bullseyeY = 390f,
        description = "Bia người chạy rằn ri (49cm × 149cm)"
    ),
    BIA_10(
        label = "Bia số 10 (75×55cm)",
        shortName = "Bia số 10",
        realWidthCm = 75f,
        realHeightCm = 55f,
        bullseyeX = 640f,
        bullseyeY = 490f,
        description = "Bia nhóm hỏa lực 2 mục tiêu (75cm × 55cm)"
    ),
    BIA_K54(
        label = "Bia K54 (Tròn 10 vòng)",
        shortName = "Bia K54",
        realWidthCm = 50f,
        realHeightCm = 50f,
        bullseyeX = 500f,
        bullseyeY = 500f,
        description = "Bia tròn đồng tâm 10..1 cho súng ngắn K54"
    );

    val isSilhouetteTarget: Boolean
        get() = this != BIA_K54
}

enum class WeaponType(val label: String) {
    AK_STV("AK-47 / STV-215"),
    K54("Súng ngắn K54"),
    CKC("Súng trường CKC"),
    RPK("Trung liên RPK")
}

enum class ShootingGrade(val label: String) {
    GIOI("GIỎI"),
    KHA("KHÁ"),
    DAT("ĐẠT"),
    KHONG_DAT("KHÔNG ĐẠT")
}

enum class ScoringMode(val label: String) {
    TOTAL_SCORE("Theo tổng điểm"),
    HIT_COUNT("Theo điểm chạm")
}

data class BulletHole(
    val id: String,
    val x: Float,
    val y: Float,
    val score: Int
)

data class TargetRoundRecord(
    val targetType: TargetType,
    val plannedShots: Int,
    val shots: List<BulletHole>
) {
    val totalScore: Int get() = shots.sumOf { it.score }
    val maxScore: Int get() = if (targetType.isSilhouetteTarget) plannedShots.coerceAtLeast(1) else plannedShots.coerceAtLeast(1) * 10
    val hitCount: Int get() = shots.count { it.score > 0 }
}

data class DiagnosisResult(
    val title: String,
    val directionLabel: String,
    val causes: List<String>,
    val fixes: List<String>,
    val mpiX: Float,
    val mpiY: Float,
    val clusterRadiusWorld: Float,
    val clusterDiameterCm: Float
)

data class SoldierProfile(
    val id: String,
    val fullName: String,
    val unitName: String
)

data class ShootingSession(
    val id: String,
    val soldierId: String,
    val soldierName: String,
    val unitName: String,
    val targetType: TargetType,
    val weaponType: WeaponType,
    val plannedShots: Int,
    val shots: List<BulletHole>,
    val totalScore: Int,
    val maxScore: Int,
    val grade: ShootingGrade,
    val diagnosisTitle: String,
    val clusterDiameterCm: Float,
    val timestampMillis: Long,
    val targetRecords: List<TargetRoundRecord> = emptyList(),
    val scoringMode: ScoringMode = ScoringMode.TOTAL_SCORE
) {
    val effectiveTargets: List<TargetRoundRecord>
        get() = if (targetRecords.isNotEmpty()) {
            targetRecords
        } else {
            listOf(TargetRoundRecord(targetType = targetType, plannedShots = plannedShots, shots = shots))
        }

    val targetSummary: String
        get() {
            val list = effectiveTargets
            return if (list.size <= 1) {
                targetType.shortName
            } else {
                list.joinToString(" + ") { it.targetType.shortName }
            }
        }

    val totalHitCount: Int
        get() = effectiveTargets.sumOf { it.hitCount }

    val totalPlannedShotsCount: Int
        get() = effectiveTargets.sumOf { it.plannedShots }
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
