package vn.bdbp.huanluyenso.chambia.engine

import vn.bdbp.huanluyenso.chambia.data.ChamBiaConfig
import vn.bdbp.huanluyenso.chambia.model.BulletHole
import vn.bdbp.huanluyenso.chambia.model.DiagnosisResult
import vn.bdbp.huanluyenso.chambia.model.ScoringMode
import vn.bdbp.huanluyenso.chambia.model.ShootingGrade
import vn.bdbp.huanluyenso.chambia.model.TargetRoundRecord
import vn.bdbp.huanluyenso.chambia.model.TargetType
import vn.bdbp.huanluyenso.chambia.model.WeaponType
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class TargetRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

object ShootingAnalyzer {

    fun getTargetImageRect(targetType: TargetType): TargetRect {
        val maxBox = 900f
        val aspect = targetType.realWidthCm / targetType.realHeightCm
        val w: Float
        val h: Float
        if (aspect >= 1f) {
            w = maxBox
            h = maxBox / aspect
        } else {
            h = maxBox
            w = maxBox * aspect
        }
        val left = (ChamBiaConfig.CANVAS_SIZE - w) / 2f
        val top = (ChamBiaConfig.CANVAS_SIZE - h) / 2f
        return TargetRect(left, top, w, h)
    }

    fun cmPerWorldUnit(targetType: TargetType): Float {
        val rect = getTargetImageRect(targetType)
        return when (targetType) {
            TargetType.BIA_K54 -> targetType.realWidthCm / ChamBiaConfig.CANVAS_SIZE
            else -> targetType.realWidthCm / rect.width
        }
    }

    fun isHitInSilhouette(targetType: TargetType, x: Float, y: Float): Boolean {
        val rect = getTargetImageRect(targetType)
        if (x !in rect.left..(rect.left + rect.width) || y !in rect.top..(rect.top + rect.height)) {
            return false
        }
        val u = (x - rect.left) / rect.width
        val v = (y - rect.top) / rect.height
        return when (targetType) {
            TargetType.BIA_6 -> {
                val inHead = u in 0.24f..0.76f && v in 0.02f..0.32f
                val inTorso = u in 0.03f..0.97f && v in 0.30f..0.98f
                inHead || inTorso
            }
            TargetType.BIA_7B -> {
                val inHead = u in 0.25f..0.75f && v in 0.02f..0.28f
                val inTorso = u in 0.04f..0.96f && v in 0.26f..0.98f
                inHead || inTorso
            }
            TargetType.BIA_7C -> {
                val inHead = u in 0.24f..0.76f && v in 0.02f..0.28f
                val inTorso = u in 0.04f..0.96f && v in 0.26f..0.98f
                inHead || inTorso
            }
            TargetType.BIA_8_DAU -> {
                val inHead = u in 0.22f..0.76f && v in 0.01f..0.18f
                val inTorso = u in 0.04f..0.96f && v in 0.16f..0.68f
                val inLegs = u in 0.14f..0.86f && v in 0.66f..0.97f
                inHead || inTorso || inLegs
            }
            TargetType.BIA_8C -> {
                val inHead = u in 0.25f..0.76f && v in 0.02f..0.22f
                val inTorso = u in 0.04f..0.96f && v in 0.20f..0.68f
                val inLegs = u in 0.20f..0.82f && v in 0.66f..0.96f
                inHead || inTorso || inLegs
            }
            TargetType.BIA_10 -> {
                val inLeftFig = u in 0.06f..0.46f && v in 0.24f..0.97f
                val inRightFig = u in 0.52f..0.96f && v in 0.22f..0.97f
                inLeftFig || inRightFig
            }
            TargetType.BIA_K54 -> true
        }
    }

    fun scoreShot(targetType: TargetType, x: Float, y: Float): Int {
        val dx = x - targetType.bullseyeX
        val dy = y - targetType.bullseyeY
        val r = hypot(dx, dy)

        return when (targetType) {
            TargetType.BIA_K54 -> {
                val ringWidth = 43f
                val ring = 10 - (r / ringWidth).toInt()
                if (r <= ringWidth * 10f) ring.coerceIn(1, 10) else 0
            }
            else -> if (isHitInSilhouette(targetType, x, y)) 1 else 0
        }
    }

    fun evaluateGrade(totalScore: Int, plannedShots: Int): ShootingGrade {
        val maxScore = (plannedShots.coerceAtLeast(1) * 10).toFloat()
        val ratio = totalScore / maxScore
        return when {
            ratio >= 0.83f -> ShootingGrade.GIOI
            ratio >= 0.66f -> ShootingGrade.KHA
            ratio >= 0.50f -> ShootingGrade.DAT
            else -> ShootingGrade.KHONG_DAT
        }
    }

    fun evaluateSessionGrade(
        targets: List<TargetRoundRecord>,
        scoringMode: ScoringMode
    ): ShootingGrade {
        if (targets.isEmpty()) return ShootingGrade.KHONG_DAT
        val allSilhouette = targets.all { it.targetType.isSilhouetteTarget }
        val effectiveMode = if (allSilhouette) ScoringMode.HIT_COUNT else scoringMode
        return when (effectiveMode) {
            ScoringMode.TOTAL_SCORE -> {
                val totalScore = targets.sumOf { it.totalScore }
                val totalMax = targets.sumOf { it.maxScore }.toFloat().coerceAtLeast(1f)
                val ratio = totalScore / totalMax
                when {
                    ratio >= 0.83f -> ShootingGrade.GIOI
                    ratio >= 0.66f -> ShootingGrade.KHA
                    ratio >= 0.50f -> ShootingGrade.DAT
                    else -> ShootingGrade.KHONG_DAT
                }
            }
            ScoringMode.HIT_COUNT -> {
                // Đếm số bia có ít nhất 1 viên trúng (chạm bia)
                val hitTargets = targets.count { rec -> rec.shots.any { it.score > 0 } }
                val hasBia8c = targets.any { it.targetType == TargetType.BIA_8C }
                val hitBia8c = targets.any { it.targetType == TargetType.BIA_8C && it.shots.any { s -> s.score > 0 } }
                if (hasBia8c && targets.size >= 3) {
                    // Chuẩn bài bắn AK Bài 2 (có bia 8c vận động)
                    when {
                        hitTargets >= 4 && hitBia8c -> ShootingGrade.GIOI
                        hitTargets >= 3 && hitBia8c -> ShootingGrade.KHA
                        (hitTargets >= 2 && hitBia8c) || hitTargets >= 3 -> ShootingGrade.DAT
                        else -> ShootingGrade.KHONG_DAT
                    }
                } else {
                    val ratio = hitTargets.toFloat() / targets.size.coerceAtLeast(1)
                    when {
                        ratio >= 0.83f -> ShootingGrade.GIOI
                        ratio >= 0.66f -> ShootingGrade.KHA
                        ratio >= 0.50f -> ShootingGrade.DAT
                        else -> ShootingGrade.KHONG_DAT
                    }
                }
            }
        }
    }

    fun analyzeClusterAndDiagnose(
        targetType: TargetType,
        weaponType: WeaponType,
        shots: List<BulletHole>
    ): DiagnosisResult? {
        if (shots.isEmpty()) return null

        val isHandgun = weaponType == WeaponType.K54
        val mpiX = shots.map { it.x }.average().toFloat()
        val mpiY = shots.map { it.y }.average().toFloat()

        val maxRadiusWorld = if (shots.size == 1) {
            16f
        } else {
            max(16f, shots.maxOf { hypot(it.x - mpiX, it.y - mpiY) })
        }

        val cmPerUnit = cmPerWorldUnit(targetType)
        val diameterCm = maxRadiusWorld * 2f * cmPerUnit

        val dx = mpiX - targetType.bullseyeX
        val dy = mpiY - targetType.bullseyeY
        val offsetDist = hypot(dx, dy)
        val offsetCm = offsetDist * cmPerUnit

        val isScattered = shots.size >= 3 && diameterCm >= 22f
        val isCentered = offsetCm <= 4.5f

        if (isCentered && !isScattered) {
            return DiagnosisResult(
                title = "Kỹ thuật ổn định — Đạt chuẩn tâm bia",
                directionLabel = "Tâm chùm đạn chuẩn (lệch ${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    if (isHandgun) {
                        "Tư thế cầm súng ngắn K54 chắc đều, cổ tay khóa thẳng và bóp cò êm."
                    } else {
                        "Đường ngắm cơ bản, điểm tỳ báng súng vào vai và nhịp bóp cò đều tốt."
                    }
                ),
                fixes = listOf("Tiếp tục duy trì nhịp thở êm và giữ đường ngắm sau phát bắn."),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
        }

        if (isScattered) {
            return DiagnosisResult(
                title = "Chùm đạn tản mát rộng (${"%.1f".format(diameterCm)} cm)",
                directionLabel = "Tản mát đa hướng",
                causes = if (isHandgun) {
                    listOf(
                        "Lực nắm báng tay súng K54 không đều giữa các phát bắn hoặc cổ tay bị lỏng.",
                        "Mắt chuyển tiêu điểm sang bia thay vì giữ nét vào đỉnh đầu ruồi.",
                        "Bóp cò giật cục, nháy mắt hoặc gồng tay chờ tiếng nổ."
                    )
                } else {
                    listOf(
                        "Điểm tỳ báng súng vào hõm vai / kẹp má chưa thống nhất giữa các phát bắn.",
                        "Nhịp nín thở không đều hoặc mắt điều tiết thay đổi giữa đầu ruồi và bia.",
                        "Bóp cò giật cục, chưa giữ nguyên đường ngắm sau khi đạn nổ."
                    )
                },
                fixes = if (isHandgun) {
                    listOf(
                        "Cầm chắc báng súng ngắn bằng 3 ngón dưới, giữ khóa thẳng khớp cổ tay.",
                        "Tập trung mắt nhìn rõ đỉnh đầu ruồi trong khe ngắm, để bia hơi mờ tự nhiên.",
                        "Tăng lực bóp cò từ từ bằng phần đệm đốt 1 ngón trỏ và giữ ngắm thêm 1 giây sau nổ."
                    )
                } else {
                    listOf(
                        "Kiểm tra lại điểm tỳ báng súng vào hõm vai và độ thả lỏng cơ thể.",
                        "Tập trung nhìn rõ đỉnh đầu ruồi (bia mờ nhẹ), nín thở tự nhiên ở cuối nhịp thở ra.",
                        "Tập bóp cò êm, tăng lực từ từ theo trục nòng súng và giữ ngắm thêm 1 giây sau khi nổ."
                    )
                },
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
        }

        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        return when {
            angleDeg in 112.5..157.5 -> DiagnosisResult(
                title = "Chùm đạn lệch THẤP - TRÁI (hướng 7–8 giờ)",
                directionLabel = "Lệch Thấp - Trái (${"%.1f".format(offsetCm)} cm)",
                causes = if (isHandgun) {
                    listOf(
                        "Giật cò súng K54 hoặc gập cả 3 ngón nắm báng súng cùng lúc khi điểm hỏa.",
                        "Phản xạ gật cổ tay xuống dưới để chống giật trước khi đạn rời nòng."
                    )
                } else {
                    listOf(
                        "Giật cò đột ngột hoặc dùng đốt ngón tay trỏ bóp cò quá sâu kéo mũi súng xuống trái.",
                        "Gồng cổ tay phải hoặc phản xạ chớp mắt/nhấn vai chờ tiếng nổ."
                    )
                },
                fixes = if (isHandgun) {
                    listOf(
                        "Chỉ cử động độc lập đốt 1 ngón trỏ kéo cò thẳng về sau, giữ nguyên lực nắm 3 ngón dưới.",
                        "Tập bóp cò khô (không đạn) giữ đầu ruồi đứng im hoàn toàn trong khe ngắm."
                    )
                } else {
                    listOf(
                        "Đặt phần đệm đốt 1 ngón trỏ vào mặt cò, kéo thẳng về sau dọc trục nòng.",
                        "Thực hành bắn khan (không đạn) đặt vỏ đạn trên đầu nòng để rèn phản xạ êm tay."
                    )
                },
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in 22.5..67.5 -> DiagnosisResult(
                title = "Chùm đạn lệch THẤP - PHẢI (hướng 4–5 giờ)",
                directionLabel = "Lệch Thấp - Phải (${"%.1f".format(offsetCm)} cm)",
                causes = if (isHandgun) {
                    listOf(
                        "Đặt ngón trỏ quá cạn (chỉ chạm đầu móng) đẩy cò sang phải kết hợp gật cổ tay.",
                        "Thả lỏng ngón út / lòng bàn tay dưới khi siết cò K54."
                    )
                } else {
                    listOf(
                        "Áp má / đè cằm quá mạnh lên báng súng hoặc ghì tay nắm quá chặt.",
                        "Thả lỏng vai tỳ súng đúng thời điểm bóp cò."
                    )
                },
                fixes = if (isHandgun) {
                    listOf(
                        "Đưa phần thịt giữa đốt 1 ngón trỏ vào mặt cò, giữ cổ tay khóa thẳng về phía bia.",
                        "Giữ lực siết đều của lòng bàn tay từ đầu đến sau khi phát súng nổ."
                    )
                } else {
                    listOf(
                        "Giữ lực áp má vừa phải, ổn định trước khi bóp cò.",
                        "Siết đều các ngón tay nắm vừa đủ chắc, tránh bóp cả bàn tay lúc điểm hỏa."
                    )
                },
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in 67.5..112.5 -> DiagnosisResult(
                title = "Chùm đạn lệch THẤP (hướng 6 giờ)",
                directionLabel = "Lệch Thấp (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Đầu ruồi thấp hơn mép trên khe ngắm (đường ngắm non).",
                    if (isHandgun) "Gục cổ tay xuống trước tiếng nổ (anticipation)." else "Nhấn mũi súng xuống hoặc cúi đầu theo mục tiêu khi bóp cò."
                ),
                fixes = listOf(
                    "Căn đỉnh đầu ruồi bằng ngang với mặt trên khe ngắm.",
                    if (isHandgun) "Khóa cứng cổ tay thẳng trục cánh tay, chỉ co ngón trỏ khi siết cò." else "Giữ nguyên tư thế đầu và vai sau khi phát súng nổ."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in -112.5..-67.5 -> DiagnosisResult(
                title = "Chùm đạn lệch CAO (hướng 12 giờ)",
                directionLabel = "Lệch Cao (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Đầu ruồi nhô cao hơn khe ngắm (đường ngắm thô).",
                    if (isHandgun) "Ngửa cổ tay lên khi bóp cò hoặc giữ tay súng quá lâu gây mỏi run." else "Nín thở quá lâu gây thiếu oxy làm cơ run nâng đầu nòng lên."
                ),
                fixes = listOf(
                    "Hạ đỉnh đầu ruồi bằng đúng mặt trên khe ngắm, nhìn chính giữa khe sáng hai bên.",
                    "Nếu ngắm quá 6–8 giây chưa bắn được thì hạ súng thở đều rồi lấy lại đường ngắm."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in -157.5..-112.5 -> DiagnosisResult(
                title = "Chùm đạn lệch CAO - TRÁI (hướng 10–11 giờ)",
                directionLabel = "Lệch Cao - Trái (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Đầu ruồi lệch trái trong khe ngắm kết hợp ngắm thô.",
                    if (isHandgun) "Ngón cái tay phải tỳ ép vào thân súng K54 đẩy lệch trái." else "Đẩy vai hoặc nghiêng mặt súng sang trái."
                ),
                fixes = listOf(
                    if (isHandgun) "Thả lỏng ngón cái tay phải, chỉ đặt nhẹ tự nhiên dọc thân súng." else "Giữ mặt súng thăng bằng không nghiêng, chia đều khe sáng hai bên đầu ruồi."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in -67.5..-22.5 -> DiagnosisResult(
                title = "Chùm đạn lệch CAO - PHẢI (hướng 1–2 giờ)",
                directionLabel = "Lệch Cao - Phải (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Ngắm thô (đầu ruồi cao) kết hợp dùng đầu ngón tay đẩy ngang cò sang phải.",
                    if (isHandgun) "Nắm báng súng bằng lòng bàn tay không cân đối." else "Gồng bả vai phải khi điểm hỏa."
                ),
                fixes = listOf(
                    if (isHandgun) "Điều chỉnh lại vị trí ngón trỏ trên cò và chia đều khe sáng đầu ruồi." else "Thả lỏng vai phải, đặt cò đúng vị trí và căn lại đỉnh đầu ruồi."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            angleDeg in -22.5..22.5 -> DiagnosisResult(
                title = "Chùm đạn chụm nhưng lệch PHẢI (hướng 3 giờ)",
                directionLabel = "Lệch Phải (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Lấy khe sáng bên trái đầu ruồi rộng hơn bên phải (đầu ruồi lệch phải).",
                    "Hoặc súng bị lệch thước ngắm/đầu ruồi, hoặc gió tạt ngang."
                ),
                fixes = listOf(
                    "Căn đều khe sáng hai bên đầu ruồi; nếu ngắm chuẩn vẫn lệch đều thì kiểm tra hiệu chỉnh đầu ruồi."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
            else -> DiagnosisResult(
                title = "Chùm đạn chụm nhưng lệch TRÁI (hướng 9 giờ)",
                directionLabel = "Lệch Trái (${"%.1f".format(offsetCm)} cm)",
                causes = listOf(
                    "Đầu ruồi áp sát cạnh trái khe ngắm, hoặc bóp cò kéo ngang sang trái.",
                    "Hoặc gió tạt từ phải sang / cần hiệu chỉnh đầu ruồi."
                ),
                fixes = listOf(
                    "Chia đều khe sáng hai bên đầu ruồi và kéo cò thẳng trục nòng."
                ),
                mpiX = mpiX,
                mpiY = mpiY,
                clusterRadiusWorld = maxRadiusWorld,
                clusterDiameterCm = diameterCm
            )
        }
    }
}
