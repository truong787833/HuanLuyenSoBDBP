package vn.bdbp.huanluyenso.chambia.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import vn.bdbp.huanluyenso.chambia.model.BulletHole
import vn.bdbp.huanluyenso.chambia.model.ScoringMode
import vn.bdbp.huanluyenso.chambia.model.ShootingGrade
import vn.bdbp.huanluyenso.chambia.model.ShootingSession
import vn.bdbp.huanluyenso.chambia.model.SoldierProfile
import vn.bdbp.huanluyenso.chambia.model.TargetRoundRecord
import vn.bdbp.huanluyenso.chambia.model.TargetType
import vn.bdbp.huanluyenso.chambia.model.WeaponType

object ShootingRepository {

    private const val FILE_NAME = "shooting_records.json"
    private const val PREFS_NAME = "chambia_prefs"
    private const val KEY_OTA_URL = "ota_version_url"

    fun getOtaUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_OTA_URL, vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL)
            ?: vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL
    }

    fun saveOtaUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_OTA_URL, url.trim()).apply()
    }

    fun loadData(context: Context): Pair<List<SoldierProfile>, List<ShootingSession>> {
        val file = context.filesDir.resolve(FILE_NAME)
        if (!file.exists()) {
            val seed = createSeedData()
            saveData(context, seed.first, seed.second)
            return seed
        }
        return try {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val soldiers = mutableListOf<SoldierProfile>()
            val sArr = root.optJSONArray("soldiers") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val o = sArr.getJSONObject(i)
                soldiers.add(
                    SoldierProfile(
                        id = o.optString("id"),
                        fullName = o.optString("fullName"),
                        unitName = o.optString("unitName")
                    )
                )
            }

            val sessions = mutableListOf<ShootingSession>()
            val sesArr = root.optJSONArray("sessions") ?: JSONArray()
            for (i in 0 until sesArr.length()) {
                val o = sesArr.getJSONObject(i)
                val holes = mutableListOf<BulletHole>()
                val hArr = o.optJSONArray("shots") ?: JSONArray()
                for (j in 0 until hArr.length()) {
                    val h = hArr.getJSONObject(j)
                    holes.add(
                        BulletHole(
                            id = h.optString("id"),
                            x = h.optDouble("x", 500.0).toFloat(),
                            y = h.optDouble("y", 500.0).toFloat(),
                            score = h.optInt("score", 0)
                        )
                    )
                }
                val targetRecords = mutableListOf<TargetRoundRecord>()
                val tArr = o.optJSONArray("targetRecords")
                if (tArr != null) {
                    for (tIdx in 0 until tArr.length()) {
                        val to = tArr.getJSONObject(tIdx)
                        val tShots = mutableListOf<BulletHole>()
                        val tsArr = to.optJSONArray("shots") ?: JSONArray()
                        for (k in 0 until tsArr.length()) {
                            val h = tsArr.getJSONObject(k)
                            tShots.add(
                                BulletHole(
                                    id = h.optString("id"),
                                    x = h.optDouble("x", 500.0).toFloat(),
                                    y = h.optDouble("y", 500.0).toFloat(),
                                    score = h.optInt("score", 0)
                                )
                            )
                        }
                        targetRecords.add(
                            TargetRoundRecord(
                                targetType = runCatching { TargetType.valueOf(to.optString("targetType")) }.getOrDefault(TargetType.BIA_6),
                                plannedShots = to.optInt("plannedShots", 3),
                                shots = tShots
                            )
                        )
                    }
                }
                sessions.add(
                    ShootingSession(
                        id = o.optString("id"),
                        soldierId = o.optString("soldierId"),
                        soldierName = o.optString("soldierName"),
                        unitName = o.optString("unitName"),
                        targetType = runCatching { TargetType.valueOf(o.optString("targetType")) }.getOrDefault(TargetType.BIA_6),
                        weaponType = runCatching { WeaponType.valueOf(o.optString("weaponType")) }.getOrDefault(WeaponType.AK_STV),
                        plannedShots = o.optInt("plannedShots", 3),
                        shots = holes,
                        totalScore = o.optInt("totalScore", 0),
                        maxScore = o.optInt("maxScore", 30),
                        grade = runCatching { ShootingGrade.valueOf(o.optString("grade")) }.getOrDefault(ShootingGrade.DAT),
                        diagnosisTitle = o.optString("diagnosisTitle"),
                        clusterDiameterCm = o.optDouble("clusterDiameterCm", 0.0).toFloat(),
                        timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        targetRecords = targetRecords,
                        scoringMode = runCatching { ScoringMode.valueOf(o.optString("scoringMode")) }.getOrDefault(ScoringMode.TOTAL_SCORE)
                    )
                )
            }
            soldiers to sessions.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) {
            createSeedData()
        }
    }

    fun saveData(
        context: Context,
        soldiers: List<SoldierProfile>,
        sessions: List<ShootingSession>
    ) {
        val root = JSONObject().apply {
            put("soldiers", JSONArray().apply {
                soldiers.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("fullName", s.fullName)
                        put("unitName", s.unitName)
                    })
                }
            })
            put("sessions", JSONArray().apply {
                sessions.forEach { ses ->
                    put(JSONObject().apply {
                        put("id", ses.id)
                        put("soldierId", ses.soldierId)
                        put("soldierName", ses.soldierName)
                        put("unitName", ses.unitName)
                        put("targetType", ses.targetType.name)
                        put("weaponType", ses.weaponType.name)
                        put("plannedShots", ses.plannedShots)
                        put("totalScore", ses.totalScore)
                        put("maxScore", ses.maxScore)
                        put("grade", ses.grade.name)
                        put("diagnosisTitle", ses.diagnosisTitle)
                        put("clusterDiameterCm", ses.clusterDiameterCm.toDouble())
                        put("timestampMillis", ses.timestampMillis)
                        put("scoringMode", ses.scoringMode.name)
                        put("targetRecords", JSONArray().apply {
                            ses.effectiveTargets.forEach { rec ->
                                put(JSONObject().apply {
                                    put("targetType", rec.targetType.name)
                                    put("plannedShots", rec.plannedShots)
                                    put("shots", JSONArray().apply {
                                        rec.shots.forEach { h ->
                                            put(JSONObject().apply {
                                                put("id", h.id)
                                                put("x", h.x.toDouble())
                                                put("y", h.y.toDouble())
                                                put("score", h.score)
                                            })
                                        }
                                    })
                                })
                            }
                        })
                        put("shots", JSONArray().apply {
                            ses.shots.forEach { h ->
                                put(JSONObject().apply {
                                    put("id", h.id)
                                    put("x", h.x.toDouble())
                                    put("y", h.y.toDouble())
                                    put("score", h.score)
                                })
                            }
                        })
                    })
                }
            })
        }
        context.filesDir.resolve(FILE_NAME).writeText(root.toString(2), Charsets.UTF_8)
    }

    private fun createSeedData(): Pair<List<SoldierProfile>, List<ShootingSession>> {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val s1 = SoldierProfile("sol_1", "Binh nhất Nguyễn Văn An", "Đội Vũ trang")
        val s2 = SoldierProfile("sol_2", "Trung sĩ Trần Minh Tâm", "Đội Trinh sát")

        val sessions = listOf(
            ShootingSession(
                id = "ses_1",
                soldierId = s1.id,
                soldierName = s1.fullName,
                unitName = s1.unitName,
                targetType = TargetType.BIA_6,
                weaponType = WeaponType.AK_STV,
                plannedShots = 3,
                shots = listOf(
                    BulletHole("b1", 340f, 710f, 6),
                    BulletHole("b2", 370f, 680f, 7),
                    BulletHole("b3", 320f, 740f, 6)
                ),
                totalScore = 19,
                maxScore = 30,
                grade = ShootingGrade.DAT,
                diagnosisTitle = "Chùm đạn lệch THẤP - TRÁI (hướng 7–8 giờ)",
                clusterDiameterCm = 5.4f,
                timestampMillis = now - 6 * day
            ),
            ShootingSession(
                id = "ses_2",
                soldierId = s1.id,
                soldierName = s1.fullName,
                unitName = s1.unitName,
                targetType = TargetType.BIA_6,
                weaponType = WeaponType.AK_STV,
                plannedShots = 3,
                shots = listOf(
                    BulletHole("b4", 440f, 620f, 9),
                    BulletHole("b5", 460f, 600f, 9),
                    BulletHole("b6", 420f, 635f, 8)
                ),
                totalScore = 26,
                maxScore = 30,
                grade = ShootingGrade.GIOI,
                diagnosisTitle = "Kỹ thuật ổn định — Đạt chuẩn tâm bia",
                clusterDiameterCm = 4.2f,
                timestampMillis = now - 2 * day
            ),
            ShootingSession(
                id = "ses_3",
                soldierId = s2.id,
                soldierName = s2.fullName,
                unitName = s2.unitName,
                targetType = TargetType.BIA_K54,
                weaponType = WeaponType.K54,
                plannedShots = 5,
                shots = listOf(
                    BulletHole("b7", 510f, 480f, 10),
                    BulletHole("b8", 470f, 520f, 9),
                    BulletHole("b9", 535f, 515f, 9),
                    BulletHole("b10", 495f, 465f, 9),
                    BulletHole("b11", 505f, 505f, 10)
                ),
                totalScore = 47,
                maxScore = 50,
                grade = ShootingGrade.GIOI,
                diagnosisTitle = "Kỹ thuật ổn định — Đạt chuẩn tâm bia",
                clusterDiameterCm = 4.1f,
                timestampMillis = now - 1 * day
            )
        )
        return listOf(s1, s2) to sessions
    }
}
