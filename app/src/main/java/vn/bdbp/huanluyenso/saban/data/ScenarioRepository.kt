package vn.bdbp.huanluyenso.saban.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import vn.bdbp.huanluyenso.saban.model.MapBackgroundType
import vn.bdbp.huanluyenso.saban.model.PlacedSymbol
import vn.bdbp.huanluyenso.saban.model.ScenarioPhase
import vn.bdbp.huanluyenso.saban.model.TacticalArrow
import vn.bdbp.huanluyenso.saban.model.TacticalCircle
import vn.bdbp.huanluyenso.saban.model.TacticalScenario
import vn.bdbp.huanluyenso.saban.model.TacticalSymbolType
import java.io.File
import java.io.FileOutputStream

object ScenarioRepository {

    private const val SCENARIOS_DIR = "scenarios"
    private const val MAPS_DIR = "custom_maps"
    private const val PREFS_NAME = "saban_prefs"
    private const val KEY_OTA_URL = "ota_version_url"

    fun getScenariosDir(context: Context): File =
        File(context.filesDir, SCENARIOS_DIR).apply { if (!exists()) mkdirs() }

    fun getCustomMapsDir(context: Context): File =
        File(context.filesDir, MAPS_DIR).apply { if (!exists()) mkdirs() }

    fun getOtaUrl(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OTA_URL, vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL)
            ?: vn.bdbp.huanluyenso.data.AppConfig.DEFAULT_OTA_VERSION_URL

    fun saveOtaUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_OTA_URL, url).apply()
    }

    fun ensureSampleScenarios(context: Context) {
        val dir = getScenariosDir(context)
        val existing = dir.listFiles { f -> f.extension == "json" }
        if (existing == null || existing.isEmpty()) {
            saveScenario(context, sampleSeaScenario())
            saveScenario(context, sampleLandScenario())
        }
    }

    fun listScenarios(context: Context): List<TacticalScenario> {
        ensureSampleScenarios(context)
        val dir = getScenariosDir(context)
        val files = dir.listFiles { f -> f.extension == "json" } ?: return emptyList()
        return files.mapNotNull { file ->
            try {
                fromJson(file.readText())
            } catch (_: Exception) {
                null
            }
        }.sortedByDescending { it.updatedAtMillis }
    }

    fun saveScenario(context: Context, scenario: TacticalScenario) {
        val updated = scenario.copy(updatedAtMillis = System.currentTimeMillis())
        val outFile = File(getScenariosDir(context), "${updated.id}.json")
        outFile.writeText(toJson(updated).toString(2))
    }

    fun deleteScenario(context: Context, scenarioId: String) {
        File(getScenariosDir(context), "$scenarioId.json").delete()
    }

    fun importMapImage(context: Context, uri: Uri): Result<String> {
        return try {
            val fileName = "map_${System.currentTimeMillis()}.jpg"
            val outFile = File(getCustomMapsDir(context), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Không thể đọc ảnh bản đồ."))
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importScenarioJson(context: Context, uri: Uri): Result<TacticalScenario> {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return Result.failure(IllegalStateException("Không thể đọc tệp kịch bản."))
            val parsed = fromJson(text).copy(
                id = "scn_${System.currentTimeMillis()}",
                updatedAtMillis = System.currentTimeMillis()
            )
            saveScenario(context, parsed)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportScenarioToUri(context: Context, scenario: TacticalScenario, uri: Uri): Result<Unit> {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(toJson(scenario).toString(2).toByteArray())
            } ?: return Result.failure(IllegalStateException("Không thể ghi tệp."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun toJson(s: TacticalScenario): JSONObject {
        return JSONObject().apply {
            put("id", s.id)
            put("name", s.name)
            put("mapType", s.mapType.name)
            put("customMapFileName", s.customMapFileName ?: JSONObject.NULL)
            put("mapRealWidthMeters", s.mapRealWidthMeters.toDouble())
            put("updatedAtMillis", s.updatedAtMillis)
            put("phases", JSONArray().apply {
                s.phases.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("narration", p.narration)
                        put("symbols", JSONArray().apply {
                            p.symbols.forEach { sym ->
                                put(JSONObject().apply {
                                    put("id", sym.id)
                                    put("type", sym.type.name)
                                    put("label", sym.label)
                                    put("x", sym.x.toDouble())
                                    put("y", sym.y.toDouble())
                                    put("rotationDeg", sym.rotationDeg.toDouble())
                                    if (sym.pathWaypoints.isNotEmpty()) {
                                        put("waypoints", JSONArray().apply {
                                            sym.pathWaypoints.forEach { (wx, wy) ->
                                                put(JSONArray().put(wx.toDouble()).put(wy.toDouble()))
                                            }
                                        })
                                    }
                                })
                            }
                        })
                        put("arrows", JSONArray().apply {
                            p.arrows.forEach { ar ->
                                put(JSONObject().apply {
                                    put("id", ar.id)
                                    put("isFriendly", ar.isFriendly)
                                    put("isDashed", ar.isDashed)
                                    put("points", JSONArray().apply {
                                        ar.points.forEach { (px, py) ->
                                            put(JSONArray().put(px.toDouble()).put(py.toDouble()))
                                        }
                                    })
                                })
                            }
                        })
                        put("circles", JSONArray().apply {
                            p.circles.forEach { c ->
                                put(JSONObject().apply {
                                    put("id", c.id)
                                    put("centerX", c.centerX.toDouble())
                                    put("centerY", c.centerY.toDouble())
                                    put("radiusWorld", c.radiusWorld.toDouble())
                                    put("isFriendly", c.isFriendly)
                                    put("label", c.label)
                                })
                            }
                        })
                    })
                }
            })
        }
    }

    fun fromJson(raw: String): TacticalScenario {
        val obj = JSONObject(raw)
        val mapType = MapBackgroundType.entries.firstOrNull {
            it.name == obj.optString("mapType")
        } ?: MapBackgroundType.SEA_ISLAND
        val customMap = if (obj.isNull("customMapFileName")) null else obj.optString("customMapFileName")
        val phasesArr = obj.getJSONArray("phases")
        val phases = mutableListOf<ScenarioPhase>()
        for (i in 0 until phasesArr.length()) {
            val pObj = phasesArr.getJSONObject(i)
            val syms = mutableListOf<PlacedSymbol>()
            val symsArr = pObj.optJSONArray("symbols") ?: JSONArray()
            for (j in 0 until symsArr.length()) {
                val sObj = symsArr.getJSONObject(j)
                val symType = TacticalSymbolType.entries.firstOrNull {
                    it.name == sObj.optString("type")
                } ?: TacticalSymbolType.PATROL_FOOT
                val wpArr = sObj.optJSONArray("waypoints")
                val waypoints = mutableListOf<Pair<Float, Float>>()
                if (wpArr != null) {
                    for (k in 0 until wpArr.length()) {
                        val pt = wpArr.optJSONArray(k) ?: continue
                        if (pt.length() >= 2) {
                            waypoints.add(pt.getDouble(0).toFloat() to pt.getDouble(1).toFloat())
                        }
                    }
                }
                syms.add(
                    PlacedSymbol(
                        id = sObj.getString("id"),
                        type = symType,
                        label = sObj.optString("label", symType.label),
                        x = sObj.getDouble("x").toFloat(),
                        y = sObj.getDouble("y").toFloat(),
                        rotationDeg = sObj.optDouble("rotationDeg", 0.0).toFloat(),
                        pathWaypoints = waypoints
                    )
                )
            }

            val arrows = mutableListOf<TacticalArrow>()
            val arrArr = pObj.optJSONArray("arrows") ?: JSONArray()
            for (j in 0 until arrArr.length()) {
                val aObj = arrArr.getJSONObject(j)
                val ptsArr = aObj.getJSONArray("points")
                val pts = mutableListOf<Pair<Float, Float>>()
                for (k in 0 until ptsArr.length()) {
                    val pair = ptsArr.getJSONArray(k)
                    pts.add(pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat())
                }
                arrows.add(
                    TacticalArrow(
                        id = aObj.getString("id"),
                        points = pts,
                        isFriendly = aObj.optBoolean("isFriendly", true),
                        isDashed = aObj.optBoolean("isDashed", false)
                    )
                )
            }

            val circles = mutableListOf<TacticalCircle>()
            val circArr = pObj.optJSONArray("circles") ?: JSONArray()
            for (j in 0 until circArr.length()) {
                val cObj = circArr.getJSONObject(j)
                circles.add(
                    TacticalCircle(
                        id = cObj.getString("id"),
                        centerX = cObj.getDouble("centerX").toFloat(),
                        centerY = cObj.getDouble("centerY").toFloat(),
                        radiusWorld = cObj.getDouble("radiusWorld").toFloat(),
                        isFriendly = cObj.optBoolean("isFriendly", true),
                        label = cObj.optString("label", "")
                    )
                )
            }

            phases.add(
                ScenarioPhase(
                    id = pObj.getString("id"),
                    title = pObj.optString("title", "Giai đoạn ${i + 1}"),
                    narration = pObj.optString("narration", ""),
                    symbols = syms,
                    arrows = arrows,
                    circles = circles
                )
            )
        }

        return TacticalScenario(
            id = obj.getString("id"),
            name = obj.getString("name"),
            mapType = mapType,
            customMapFileName = customMap,
            mapRealWidthMeters = obj.optDouble("mapRealWidthMeters", 2000.0).toFloat(),
            phases = phases,
            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private fun sampleSeaScenario(): TacticalScenario {
        val p1 = ScenarioPhase(
            id = "sea_p1",
            title = "Giai đoạn 1: Phát hiện mục tiêu",
            narration = "Giai đoạn 1: Trạm Radar Đồn Biên phòng phát hiện 01 tàu lạ xâm phạm vùng biển hướng Đông Nam, đang di chuyển vào gần đảo.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn BP Cảng", 240f, 320f, 0f),
                PlacedSymbol("radar", TacticalSymbolType.RADAR_POST, "Trạm Radar", 360f, 260f, 0f),
                PlacedSymbol("boat1", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-01", 320f, 450f, 35f),
                PlacedSymbol("boat2", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-02", 470f, 210f, 60f),
                PlacedSymbol("target", TacticalSymbolType.VIOLATOR_BOAT, "Tàu vi phạm", 1280f, 740f, 300f)
            ),
            arrows = listOf(
                TacticalArrow("a_t1", listOf(1280f to 740f, 1020f to 580f), isFriendly = false, isDashed = true)
            )
        )

        val p2 = ScenarioPhase(
            id = "sea_p2",
            title = "Giai đoạn 2: Cơ động bao vây",
            narration = "Giai đoạn 2: Xuồng tuần tra BP-01 và BP-02 tăng tốc cơ động theo hai gọng kìm, cắt hướng rút ra vùng biển quốc tế của tàu vi phạm.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn BP Cảng", 240f, 320f, 0f),
                PlacedSymbol("radar", TacticalSymbolType.RADAR_POST, "Trạm Radar", 360f, 260f, 0f),
                PlacedSymbol("boat1", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-01", 780f, 680f, 20f),
                PlacedSymbol("boat2", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-02", 1040f, 390f, 110f),
                PlacedSymbol("target", TacticalSymbolType.VIOLATOR_BOAT, "Tàu vi phạm", 980f, 560f, 290f)
            ),
            arrows = listOf(
                TacticalArrow("a_b1", listOf(320f to 450f, 780f to 680f), isFriendly = true, isDashed = false),
                TacticalArrow("a_b2", listOf(470f to 210f, 1040f to 390f), isFriendly = true, isDashed = false)
            )
        )

        val p3 = ScenarioPhase(
            id = "sea_p3",
            title = "Giai đoạn 3: Khép vòng vây & Kiểm tra",
            narration = "Giai đoạn 3: Hai xuồng tuần tra áp sát mạn trái và mạn phải, phát tín hiệu dừng tàu, khống chế phương tiện vi phạm và dẫn giải về cảng.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn BP Cảng", 240f, 320f, 0f),
                PlacedSymbol("radar", TacticalSymbolType.RADAR_POST, "Trạm Radar", 360f, 260f, 0f),
                PlacedSymbol("boat1", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-01", 890f, 610f, 350f),
                PlacedSymbol("boat2", TacticalSymbolType.PATROL_BOAT, "Xuồng BP-02", 1020f, 490f, 170f),
                PlacedSymbol("target", TacticalSymbolType.VIOLATOR_BOAT, "Tàu vi phạm", 960f, 550f, 250f)
            ),
            circles = listOf(
                TacticalCircle("c_surround", 960f, 550f, 150f, isFriendly = true, label = "Vùng khống chế")
            )
        )

        return TacticalScenario(
            id = "sample_sea_intercept",
            name = "Phương án mẫu 1: Vây bắt phương tiện xâm phạm vùng biển",
            mapType = MapBackgroundType.SEA_ISLAND,
            mapRealWidthMeters = 4000f,
            phases = listOf(p1, p2, p3)
        )
    }

    private fun sampleLandScenario(): TacticalScenario {
        val p1 = ScenarioPhase(
            id = "land_p1",
            title = "Giai đoạn 1: Nắm tình hình tuyến đường mòn",
            narration = "Giai đoạn 1: Đài quan sát khu vực Mốc quốc giới phát hiện nhóm đối tượng mang vác hàng lậu vượt biên trái phép theo đường mòn.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn Biên phòng", 280f, 760f, 0f),
                PlacedSymbol("obs", TacticalSymbolType.RADAR_POST, "Đài quan sát", 480f, 360f, 0f),
                PlacedSymbol("ambush", TacticalSymbolType.AMBUSH_POST, "Chốt mật phục", 640f, 560f, 45f),
                PlacedSymbol("patrol", TacticalSymbolType.PATROL_FOOT, "Tổ tuần tra 1", 430f, 680f, 35f),
                PlacedSymbol("intruder", TacticalSymbolType.INTRUDER, "Nhóm buôn lậu", 1260f, 280f, 215f)
            ),
            arrows = listOf(
                TacticalArrow("a_i1", listOf(1260f to 280f, 940f to 430f), isFriendly = false, isDashed = true)
            )
        )

        val p2 = ScenarioPhase(
            id = "land_p2",
            title = "Giai đoạn 2: Chặn đầu & Khóa đường rút",
            narration = "Giai đoạn 2: Chốt mật phục cơ động lên khe núi khóa chặt hướng tiến; Tổ tuần tra 1 vòng sườn phải cắt đứt đường rút về biên giới.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn Biên phòng", 280f, 760f, 0f),
                PlacedSymbol("obs", TacticalSymbolType.RADAR_POST, "Đài quan sát", 480f, 360f, 0f),
                PlacedSymbol("ambush", TacticalSymbolType.AMBUSH_POST, "Chốt mật phục", 820f, 470f, 30f),
                PlacedSymbol("patrol", TacticalSymbolType.PATROL_FOOT, "Tổ tuần tra 1", 1040f, 320f, 330f),
                PlacedSymbol("intruder", TacticalSymbolType.INTRUDER, "Nhóm buôn lậu", 920f, 420f, 220f)
            ),
            arrows = listOf(
                TacticalArrow("a_p1", listOf(430f to 680f, 1040f to 320f), isFriendly = true, isDashed = false),
                TacticalArrow("a_a1", listOf(640f to 560f, 820f to 470f), isFriendly = true, isDashed = false)
            )
        )

        val p3 = ScenarioPhase(
            id = "land_p3",
            title = "Giai đoạn 3: Bắt giữ & Thu giữ tang vật",
            narration = "Giai đoạn 3: Hai mũi đồng loạt nổ súng chỉ thiên cảnh cáo, áp sát khống chế bắt giữ toàn bộ đối tượng và thu giữ tang vật an toàn.",
            symbols = listOf(
                PlacedSymbol("post", TacticalSymbolType.BORDER_POST, "Đồn Biên phòng", 280f, 760f, 0f),
                PlacedSymbol("obs", TacticalSymbolType.RADAR_POST, "Đài quan sát", 480f, 360f, 0f),
                PlacedSymbol("ambush", TacticalSymbolType.AMBUSH_POST, "Chốt mật phục", 870f, 440f, 25f),
                PlacedSymbol("patrol", TacticalSymbolType.PATROL_FOOT, "Tổ tuần tra 1", 970f, 380f, 210f),
                PlacedSymbol("intruder", TacticalSymbolType.INTRUDER, "Nhóm buôn lậu", 920f, 410f, 0f)
            ),
            circles = listOf(
                TacticalCircle("c_land", 920f, 410f, 130f, isFriendly = true, label = "Khu vực bắt giữ")
            )
        )

        return TacticalScenario(
            id = "sample_land_ambush",
            name = "Phương án mẫu 2: Mật phục ngăn chặn buôn lậu qua đường mòn",
            mapType = MapBackgroundType.LAND_BORDER,
            mapRealWidthMeters = 2000f,
            phases = listOf(p1, p2, p3)
        )
    }
}
