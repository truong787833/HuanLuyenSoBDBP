package vn.bdbp.huanluyenso.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import vn.bdbp.huanluyenso.chambia.data.ShootingRepository
import vn.bdbp.huanluyenso.chambia.engine.ShootingAnalyzer
import vn.bdbp.huanluyenso.data.AppConfig
import vn.bdbp.huanluyenso.data.WeaponRepository
import vn.bdbp.huanluyenso.saban.data.ScenarioRepository
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class OnlineSyncConfig(
    val supabaseUrl: String = "",
    val supabaseKey: String = "",
    val passcode: String = "",
    val includeGlb: Boolean = false,
    val includeLibraryDocs: Boolean = false,
    val hfRepoId: String = "",
    val hfToken: String = ""
)

object OnlineSyncManager {

    const val ONLINE_WEB_BASE = "https://truong787833.github.io/HuanLuyenSoBDBP/"
    private const val DEFAULT_SB_URL = "https://sxwehlskiviuafkptaea.supabase.co"
    private const val DEFAULT_SB_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InN4d2VobHNraXZpdWFma3B0YWVhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY3MjA1NzgsImV4cCI6MjExMjI5NjU3OH0._BdzWpJkksLm4kVr7jlJ1Lr9n-FbBkFp6pFU_auNGZc"
    private const val PREFS = "bdbp_online_sync_prefs"
    private const val BUCKET = "huanluyen-assets"
    private const val SUPABASE_MAX_BYTES = 48L * 1024 * 1024
    private const val HF_MAX_BYTES = 500L * 1024 * 1024

    fun loadConfig(context: Context): OnlineSyncConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val savedUrl = p.getString("sb_url", "").orEmpty().ifBlank { DEFAULT_SB_URL }
        val savedKey = p.getString("sb_key", "").orEmpty().ifBlank { DEFAULT_SB_KEY }
        return OnlineSyncConfig(
            supabaseUrl = savedUrl,
            supabaseKey = savedKey,
            passcode = p.getString("passcode", "").orEmpty(),
            includeGlb = p.getBoolean("inc_glb", false),
            includeLibraryDocs = p.getBoolean("inc_lib", false),
            hfRepoId = p.getString("hf_repo", "").orEmpty(),
            hfToken = p.getString("hf_token", "").orEmpty()
        )
    }

    fun saveConfig(context: Context, cfg: OnlineSyncConfig) {
        val safeUrl = cfg.supabaseUrl.trim().trimEnd('/').ifBlank { DEFAULT_SB_URL }
        val safeKey = cfg.supabaseKey.trim().ifBlank { DEFAULT_SB_KEY }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("sb_url", safeUrl)
            .putString("sb_key", safeKey)
            .putString("passcode", cfg.passcode.trim())
            .putBoolean("inc_glb", cfg.includeGlb)
            .putBoolean("inc_lib", cfg.includeLibraryDocs)
            .putString("hf_repo", cfg.hfRepoId.trim().trim('/'))
            .putString("hf_token", cfg.hfToken.trim())
            .apply()
    }

    fun buildShareUrl(cfg: OnlineSyncConfig, unitId: String? = null): String {
        val u = cfg.supabaseUrl.trim().trimEnd('/')
        val k = cfg.supabaseKey.trim()
        if (u.isBlank() || k.isBlank()) return ONLINE_WEB_BASE
        val eu = URLEncoder.encode(u, StandardCharsets.UTF_8.name())
        val ek = URLEncoder.encode(k, StandardCharsets.UTF_8.name())
        val cleanUnit = unitId?.trim().orEmpty()
        return if (cleanUnit.isNotEmpty()) {
            val eUnit = URLEncoder.encode(cleanUnit, StandardCharsets.UTF_8.name())
            "${ONLINE_WEB_BASE}?u=$eu&k=$ek&unit=$eUnit"
        } else {
            "${ONLINE_WEB_BASE}?u=$eu&k=$ek"
        }
    }

    private fun sha256Hex(input: String): String {
        if (input.isBlank()) return ""
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun syncAllToSupabase(
        context: Context,
        cfg: OnlineSyncConfig,
        rootFolderPath: String,
        onProgress: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = cfg.supabaseUrl.trim().trimEnd('/')
            val apiKey = cfg.supabaseKey.trim()
            if (baseUrl.isBlank() || apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập Supabase URL và Anon Key."))
            }

            val rowId: String
            val assetPrefix: String
            if (!AppConfig.IS_MASTER_ADMIN) {
                val session = UnitAuthManager.getSession(context)
                    ?: return@withContext Result.failure(IllegalStateException("Vui lòng đăng nhập tài khoản đơn vị trước khi đồng bộ."))
                if (!UnitAuthManager.isUnitActive(baseUrl, apiKey, session.unitId)) {
                    return@withContext Result.failure(IllegalStateException("Tài khoản đơn vị '${session.unitId}' đã bị khóa hoặc không tồn tại."))
                }
                rowId = "unit_${session.unitId}"
                assetPrefix = "units/${session.unitId}/"
            } else {
                rowId = "default"
                assetPrefix = ""
            }

            onProgress("Đang chuẩn bị dữ liệu Sa bàn...")
            val sabanJson = buildSaBanJsonAndUploadMaps(context, baseUrl, apiKey, assetPrefix)

            onProgress("Đang chuẩn bị dữ liệu Chấm bia...")
            val chambiaJson = buildChamBiaJson(context)

            onProgress("Đang chuẩn bị dữ liệu Vũ khí 3D...")
            val weaponsJson = buildWeapons3DJson(context, baseUrl, apiKey, cfg, assetPrefix, onProgress)

            val libJson = if (cfg.includeLibraryDocs && rootFolderPath.isNotBlank()) {
                onProgress("Đang đồng bộ tài liệu & video...")
                buildLibraryJson(File(rootFolderPath), baseUrl, apiKey, cfg, assetPrefix, onProgress)
            } else {
                JSONArray()
            }

            onProgress("Đang cập nhật lên máy chủ Online...")
            val payload = JSONObject().apply {
                put("id", rowId)
                put("access_code_hash", sha256Hex(cfg.passcode.trim()))
                put("saban_json", sabanJson)
                put("chambia_json", chambiaJson)
                put("weapons_3d_json", weaponsJson)
                put("library_json", libJson)
            }

            val endpoint = URL("$baseUrl/rest/v1/huanluyen_sync_state")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("Lỗi Supabase ($code): $errBody"))
            }
            conn.disconnect()

            Result.success("Đồng bộ Online thành công!")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Đồng bộ nhanh tức thì chỉ phần Chấm bia và/hoặc Sa bàn (vài KB JSON)
     * mà không chạm vào file `.glb` hay tài liệu/video nặng.
     */
    suspend fun syncQuickSection(
        context: Context,
        syncChamBia: Boolean = false,
        syncSaBan: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!syncChamBia && !syncSaBan) return@withContext Result.success(Unit)
            val cfg = loadConfig(context)
            val baseUrl = cfg.supabaseUrl.trim().trimEnd('/')
            val apiKey = cfg.supabaseKey.trim()
            if (baseUrl.isBlank() || apiKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Thiếu cấu hình Supabase."))
            }

            val rowId: String
            val assetPrefix: String
            if (!AppConfig.IS_MASTER_ADMIN) {
                val session = UnitAuthManager.getSession(context)
                    ?: return@withContext Result.failure(IllegalStateException("Chưa đăng nhập đơn vị."))
                if (!UnitAuthManager.isUnitActive(baseUrl, apiKey, session.unitId)) {
                    return@withContext Result.failure(IllegalStateException("Tài khoản đơn vị đã bị khóa."))
                }
                rowId = "unit_${session.unitId}"
                assetPrefix = "units/${session.unitId}/"
            } else {
                rowId = "default"
                assetPrefix = ""
            }

            val patchPayload = JSONObject().apply {
                if (syncChamBia) put("chambia_json", buildChamBiaJson(context))
                if (syncSaBan) put("saban_json", buildSaBanJsonAndUploadMaps(context, baseUrl, apiKey, assetPrefix))
            }

            val encId = URLEncoder.encode(rowId, StandardCharsets.UTF_8.name())
            val patchConn = (URL("$baseUrl/rest/v1/huanluyen_sync_state?id=eq.$encId").openConnection() as HttpURLConnection).apply {
                requestMethod = "PATCH"
                connectTimeout = 10000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Prefer", "return=representation")
            }
            patchConn.outputStream.use { it.write(patchPayload.toString().toByteArray(StandardCharsets.UTF_8)) }
            val patchCode = patchConn.responseCode
            val patchResp = if (patchCode in 200..299) {
                patchConn.inputStream.bufferedReader().use { it.readText() }.trim()
            } else {
                ""
            }
            patchConn.disconnect()

            if (patchCode in 200..299 && patchResp != "[]" && patchResp.isNotEmpty()) {
                return@withContext Result.success(Unit)
            }

            // Nếu dòng chưa tồn tại trên Supabase -> tạo mới qua UPSERT
            val insertPayload = JSONObject().apply {
                put("id", rowId)
                put("access_code_hash", sha256Hex(cfg.passcode.trim()))
                if (syncChamBia) put("chambia_json", patchPayload.getJSONObject("chambia_json"))
                if (syncSaBan) put("saban_json", patchPayload.getJSONObject("saban_json"))
            }
            val postConn = (URL("$baseUrl/rest/v1/huanluyen_sync_state").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
            postConn.outputStream.use { it.write(insertPayload.toString().toByteArray(StandardCharsets.UTF_8)) }
            val postCode = postConn.responseCode
            postConn.disconnect()
            if (postCode !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Lỗi đồng bộ nhanh ($postCode)"))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun uploadStreamToBucket(
        baseUrl: String,
        apiKey: String,
        objectPath: String,
        mimeType: String,
        size: Long,
        openStream: () -> java.io.InputStream?
    ): String? {
        val cleanPath = objectPath.trimStart('/')
        val url = URL("$baseUrl/storage/v1/object/$BUCKET/$cleanPath")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 120000
            doOutput = true
            if (size > 0) setFixedLengthStreamingMode(size) else setChunkedStreamingMode(65536)
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", mimeType)
            setRequestProperty("x-upsert", "true")
        }
        val stream = openStream() ?: run {
            conn.disconnect()
            return null
        }
        conn.outputStream.use { out ->
            stream.use { ins -> ins.copyTo(out, 65536) }
        }
        val code = conn.responseCode
        conn.disconnect()
        return if (code in 200..299) {
            "$baseUrl/storage/v1/object/public/$BUCKET/$cleanPath"
        } else null
    }

    private fun uploadToHuggingFaceLfs(
        repoId: String,
        token: String,
        repoPath: String,
        size: Long,
        openStream: () -> java.io.InputStream?
    ): String? {
        val cleanRepo = repoId.trim().trim('/')
        val cleanToken = token.trim()
        if (cleanRepo.isBlank() || cleanToken.isBlank() || size <= 0) return null

        // 1. Tính SHA-256 dạng stream (không nạp file vào RAM)
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(65536)
        val s1 = openStream() ?: return null
        s1.use { ins ->
            var r: Int
            while (ins.read(buf).also { r = it } != -1) {
                digest.update(buf, 0, r)
            }
        }
        val oid = digest.digest().joinToString("") { "%02x".format(it) }

        // 2. Xin URL upload từ Git LFS batch API
        val batchUrl = URL("https://huggingface.co/datasets/$cleanRepo.git/info/lfs/objects/batch")
        val batchReq = JSONObject().apply {
            put("operation", "upload")
            put("transfers", JSONArray().put("basic"))
            put("hash_algo", "sha256")
            put("objects", JSONArray().put(JSONObject().put("oid", oid).put("size", size)))
        }
        val batchConn = (batchUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $cleanToken")
            setRequestProperty("Accept", "application/vnd.git-lfs+json")
            setRequestProperty("Content-Type", "application/vnd.git-lfs+json")
        }
        batchConn.outputStream.use { it.write(batchReq.toString().toByteArray(StandardCharsets.UTF_8)) }
        if (batchConn.responseCode !in 200..299) {
            batchConn.disconnect()
            return null
        }
        val batchResp = JSONObject(batchConn.inputStream.bufferedReader().use { it.readText() })
        batchConn.disconnect()

        val obj = batchResp.optJSONArray("objects")?.optJSONObject(0) ?: return null
        val uploadAction = obj.optJSONObject("actions")?.optJSONObject("upload")
        if (uploadAction != null) {
            val href = uploadAction.optString("href")
            val headers = uploadAction.optJSONObject("header")
            val putConn = (URL(href).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 25000
                readTimeout = 300000
                doOutput = true
                setFixedLengthStreamingMode(size)
                if (headers != null) {
                    headers.keys().forEach { k -> setRequestProperty(k, headers.optString(k)) }
                }
            }
            val s2 = openStream() ?: run { putConn.disconnect(); return null }
            putConn.outputStream.use { out -> s2.use { ins -> ins.copyTo(out, 65536) } }
            val putCode = putConn.responseCode
            putConn.disconnect()
            if (putCode !in 200..299) return null
        }

        // 3. Commit con trỏ LFS vào nhánh main
        val headerLine = JSONObject()
            .put("key", "header")
            .put("value", JSONObject().put("summary", "Sync $repoPath from HuanLuyenSoBDBP"))
            .toString()
        val fileLine = JSONObject()
            .put("key", "lfsFile")
            .put("value", JSONObject()
                .put("path", repoPath)
                .put("algo", "sha256")
                .put("oid", oid)
                .put("size", size))
            .toString()
        val ndjson = "$headerLine\n$fileLine\n"

        val commitUrl = URL("https://huggingface.co/api/datasets/$cleanRepo/commit/main")
        val commitConn = (commitUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $cleanToken")
            setRequestProperty("Content-Type", "application/x-ndjson")
        }
        commitConn.outputStream.use { it.write(ndjson.toByteArray(StandardCharsets.UTF_8)) }
        val commitCode = commitConn.responseCode
        commitConn.disconnect()
        if (commitCode !in 200..299) return null

        val encodedPath = repoPath.split('/')
            .joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        return "https://huggingface.co/datasets/$cleanRepo/resolve/main/$encodedPath"
    }

    private fun uploadBytesToBucket(
        baseUrl: String,
        apiKey: String,
        objectPath: String,
        mimeType: String,
        bytes: ByteArray
    ): String? = uploadStreamToBucket(baseUrl, apiKey, objectPath, mimeType, bytes.size.toLong()) {
        bytes.inputStream()
    }

    private fun buildSaBanJsonAndUploadMaps(
        context: Context,
        baseUrl: String,
        apiKey: String,
        assetPrefix: String
    ): JSONObject {
        val scenarios = ScenarioRepository.listScenarios(context)
        val arr = JSONArray()
        val mapsDir = File(context.filesDir, "custom_maps")

        scenarios.forEach { scn ->
            var customMapUrl = ""
            if (scn.mapType.name == "CUSTOM_IMAGE" && !scn.customMapFileName.isNullOrBlank()) {
                val mapFile = File(mapsDir, File(scn.customMapFileName).name)
                if (mapFile.exists() && mapFile.length() <= 15 * 1024 * 1024) {
                    val safeName = URLEncoder.encode(mapFile.name, "UTF-8").replace("+", "%20")
                    val mime = if (mapFile.extension.lowercase() == "png") "image/png" else "image/jpeg"
                    customMapUrl = uploadBytesToBucket(baseUrl, apiKey, "${assetPrefix}saban_maps/$safeName", mime, mapFile.readBytes())
                        .orEmpty()
                }
            }

            arr.put(JSONObject().apply {
                put("id", scn.id)
                put("name", scn.name)
                put("mapType", scn.mapType.name)
                put("customMapFileName", scn.customMapFileName ?: "")
                if (customMapUrl.isNotEmpty()) put("customMapUrl", customMapUrl)
                put("mapRealWidthMeters", scn.mapRealWidthMeters.toDouble())
                put("phases", JSONArray().apply {
                    scn.phases.forEach { ph ->
                        put(JSONObject().apply {
                            put("id", ph.id)
                            put("title", ph.title)
                            put("narration", ph.narration)
                            put("symbols", JSONArray().apply {
                                ph.symbols.forEach { s ->
                                    put(JSONObject().apply {
                                        put("id", s.id)
                                        put("type", s.type.name)
                                        put("label", s.label)
                                        put("x", s.x.toDouble())
                                        put("y", s.y.toDouble())
                                        put("rotationDeg", s.rotationDeg.toDouble())
                                        put("waypoints", JSONArray().apply {
                                            s.pathWaypoints.forEach { (wx, wy) ->
                                                put(JSONObject().apply {
                                                    put("x", wx.toDouble())
                                                    put("y", wy.toDouble())
                                                })
                                            }
                                        })
                                    })
                                }
                            })
                            put("arrows", JSONArray().apply {
                                ph.arrows.forEach { a ->
                                    put(JSONObject().apply {
                                        put("id", a.id)
                                        put("isFriendly", a.isFriendly)
                                        put("isDashed", a.isDashed)
                                        put("points", JSONArray().apply {
                                            a.points.forEach { (px, py) ->
                                                put(JSONObject().apply {
                                                    put("x", px.toDouble())
                                                    put("y", py.toDouble())
                                                })
                                            }
                                        })
                                    })
                                }
                            })
                            put("circles", JSONArray().apply {
                                ph.circles.forEach { c ->
                                    put(JSONObject().apply {
                                        put("id", c.id)
                                        put("centerX", c.centerX.toDouble())
                                        put("centerY", c.centerY.toDouble())
                                        put("radiusWorld", c.radiusWorld.toDouble())
                                        put("isFriendly", c.isFriendly)
                                    })
                                }
                            })
                        })
                    }
                })
            })
        }
        return JSONObject().put("scenarios", arr)
    }

    private fun buildChamBiaJson(context: Context): JSONObject {
        val (soldiers, sessions) = ShootingRepository.loadData(context)
        val sArr = JSONArray()
        soldiers.forEach { sol ->
            sArr.put(JSONObject().apply {
                put("id", sol.id)
                put("fullName", sol.fullName)
                put("unitName", sol.unitName)
            })
        }
        val sesArr = JSONArray()
        sessions.forEach { ses ->
            val rect = ShootingAnalyzer.getTargetImageRect(ses.targetType)
            val diag = ShootingAnalyzer.analyzeClusterAndDiagnose(ses.targetType, ses.weaponType, ses.shots)
            sesArr.put(JSONObject().apply {
                put("id", ses.id)
                put("soldierId", ses.soldierId)
                put("soldierName", ses.soldierName)
                put("unitName", ses.unitName)
                put("targetType", ses.targetType.name)
                put("targetShort", ses.targetSummary)
                put("scoringModeLabel", ses.scoringMode.label)
                put("hitCount", ses.totalHitCount)
                put("plannedShots", ses.totalPlannedShotsCount)
                put("weaponLabel", ses.weaponType.label)
                put("totalScore", ses.totalScore)
                put("maxScore", ses.maxScore)
                put("grade", ses.grade.name)
                put("gradeLabel", ses.grade.label)
                put("diagnosisTitle", ses.diagnosisTitle)
                put("clusterDiameterCm", ses.clusterDiameterCm.toDouble())
                put("timestampMillis", ses.timestampMillis)
                put("targets", JSONArray().apply {
                    ses.effectiveTargets.forEach { rec ->
                        val tRect = ShootingAnalyzer.getTargetImageRect(rec.targetType)
                        val tDiag = ShootingAnalyzer.analyzeClusterAndDiagnose(rec.targetType, ses.weaponType, rec.shots)
                        put(JSONObject().apply {
                            put("targetType", rec.targetType.name)
                            put("targetShort", rec.targetType.shortName)
                            put("plannedShots", rec.plannedShots)
                            put("totalScore", rec.totalScore)
                            put("maxScore", rec.maxScore)
                            put("hitCount", rec.hitCount)
                            put("targetRect", JSONObject().apply {
                                put("left", tRect.left.toDouble())
                                put("top", tRect.top.toDouble())
                                put("width", tRect.width.toDouble())
                                put("height", tRect.height.toDouble())
                            })
                            put("shots", JSONArray().apply {
                                rec.shots.forEach { h ->
                                    put(JSONObject().apply {
                                        put("x", h.x.toDouble())
                                        put("y", h.y.toDouble())
                                        put("score", h.score)
                                    })
                                }
                            })
                            if (tDiag != null) {
                                put("diagnosis", JSONObject().apply {
                                    put("title", tDiag.title)
                                    put("directionLabel", tDiag.directionLabel)
                                    put("mpiX", tDiag.mpiX.toDouble())
                                    put("mpiY", tDiag.mpiY.toDouble())
                                    put("clusterRadiusWorld", tDiag.clusterRadiusWorld.toDouble())
                                    put("causes", JSONArray(tDiag.causes))
                                    put("fixes", JSONArray(tDiag.fixes))
                                })
                            }
                        })
                    }
                })
                put("targetRect", JSONObject().apply {
                    put("left", rect.left.toDouble())
                    put("top", rect.top.toDouble())
                    put("width", rect.width.toDouble())
                    put("height", rect.height.toDouble())
                })
                put("shots", JSONArray().apply {
                    ses.shots.forEach { h ->
                        put(JSONObject().apply {
                            put("x", h.x.toDouble())
                            put("y", h.y.toDouble())
                            put("score", h.score)
                        })
                    }
                })
                if (diag != null) {
                    put("diagnosis", JSONObject().apply {
                        put("title", diag.title)
                        put("directionLabel", diag.directionLabel)
                        put("mpiX", diag.mpiX.toDouble())
                        put("mpiY", diag.mpiY.toDouble())
                        put("clusterRadiusWorld", diag.clusterRadiusWorld.toDouble())
                        put("causes", JSONArray(diag.causes))
                        put("fixes", JSONArray(diag.fixes))
                    })
                }
            })
        }
        return JSONObject().apply {
            put("soldiers", sArr)
            put("sessions", sesArr)
        }
    }

    private fun buildWeapons3DJson(
        context: Context,
        baseUrl: String,
        apiKey: String,
        cfg: OnlineSyncConfig,
        assetPrefix: String,
        onProgress: (String) -> Unit
    ): JSONArray {
        val weapons = WeaponRepository.getBuiltInWeapons() + WeaponRepository.getCustomWeapons(context)
        val hasHf = cfg.hfRepoId.isNotBlank() && cfg.hfToken.isNotBlank()
        val arr = JSONArray()
        weapons.forEach { w ->
            var glbUrl = ""
            if (cfg.includeGlb) {
                val linkedUri = WeaponRepository.getLinkedGlbUri(context, w.id)
                if (linkedUri != null) {
                    runCatching {
                        val size = context.contentResolver.openAssetFileDescriptor(linkedUri, "r")?.use { it.length } ?: -1L
                        if (hasHf && size in 1..HF_MAX_BYTES) {
                            onProgress("Đang đẩy .glb lên Hugging Face: ${w.name}...")
                            glbUrl = uploadToHuggingFaceLfs(cfg.hfRepoId, cfg.hfToken, "${assetPrefix}glb/${w.id}.glb", size) {
                                context.contentResolver.openInputStream(linkedUri)
                            }.orEmpty()
                        } else if (size in 1..SUPABASE_MAX_BYTES) {
                            onProgress("Đang đẩy .glb lên Supabase: ${w.name}...")
                            glbUrl = uploadStreamToBucket(baseUrl, apiKey, "${assetPrefix}glb/${w.id}.glb", "model/gltf-binary", size) {
                                context.contentResolver.openInputStream(linkedUri)
                            }.orEmpty()
                        }
                    }
                }
            }
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("name", w.name)
                put("subtitle", w.subtitle)
                put("category", w.category)
                put("isCustomModel", false)
                put("hasLinkedGlb", glbUrl.isNotEmpty())
                put("linkedGlbUrl", glbUrl)
                put("specs", JSONArray().apply {
                    w.specs.forEach { s ->
                        put(JSONObject().put("label", s.label).put("value", s.value))
                    }
                })
                put("parts", JSONArray().apply {
                    w.parts.forEach { p ->
                        put(JSONObject()
                            .put("id", p.id)
                            .put("name", p.name)
                            .put("functionDesc", p.functionDesc)
                            .put("maintenanceNote", p.maintenanceNote))
                    }
                })
                put("disassemblySteps", JSONArray(w.disassemblySteps))
                put("safetyNotes", JSONArray(w.safetyNotes))
            })
        }
        return arr
    }

    private fun buildLibraryJson(
        rootDir: File,
        baseUrl: String,
        apiKey: String,
        cfg: OnlineSyncConfig,
        assetPrefix: String,
        onProgress: (String) -> Unit
    ): JSONArray {
        val arr = JSONArray()
        if (!rootDir.exists() || !rootDir.isDirectory) return arr
        val hasHf = cfg.hfRepoId.isNotBlank() && cfg.hfToken.isNotBlank()
        val maxLimit = if (hasHf) HF_MAX_BYTES else SUPABASE_MAX_BYTES
        val files = rootDir.listFiles()
            ?.filter { it.isFile && !it.name.startsWith(".") && it.length() in 1..maxLimit }
            ?.sortedBy { it.name.lowercase(Locale.getDefault()) }
            ?: emptyList()

        files.take(35).forEach { f ->
            onProgress("Đang tải (${"%.1f".format(Locale.US, f.length() / (1024.0 * 1024.0))}MB): ${f.name}...")
            val ext = f.extension.lowercase(Locale.getDefault())
            val safeName = URLEncoder.encode(f.name, "UTF-8").replace("+", "%20")
            val mime = when (ext) {
                "pdf" -> "application/pdf"
                "mp4" -> "video/mp4"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                else -> "application/octet-stream"
            }
            val url = if (hasHf) {
                uploadToHuggingFaceLfs(cfg.hfRepoId, cfg.hfToken, "${assetPrefix}library/${f.name}", f.length()) { f.inputStream() }
            } else {
                uploadStreamToBucket(baseUrl, apiKey, "${assetPrefix}library/$safeName", mime, f.length()) { f.inputStream() }
            }
            if (url != null) {
                arr.put(JSONObject().apply {
                    put("name", f.name)
                    put("ext", ext.uppercase(Locale.US))
                    put("sizeLabel", "%.1f MB".format(Locale.US, f.length() / (1024.0 * 1024.0)))
                    put("url", url)
                })
            }
        }
        return arr
    }

    /**
     * Tải toàn bộ bộ mô hình `.glb` chuẩn từ App Chủ (`id=default`) về lưu cục bộ để App Đơn Vị
     * dùng được ngay cả khi mất mạng hoặc phát Wi-Fi nội bộ Offline.
     */
    suspend fun downloadMaster3DModelsForOffline(
        context: Context,
        onProgress: (String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val cfg = loadConfig(context)
            val baseUrl = cfg.supabaseUrl.trim().trimEnd('/')
            val apiKey = cfg.supabaseKey.trim()
            if (baseUrl.isBlank() || apiKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Thiếu cấu hình máy chủ."))
            }

            onProgress("Đang kiểm tra danh sách mô hình 3D từ App Chủ...")
            val endpoint = URL("$baseUrl/rest/v1/huanluyen_sync_state?id=eq.default&select=weapons_3d_json")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(IllegalStateException("Không đọc được dữ liệu máy chủ ($code)."))
            }
            val rows = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            conn.disconnect()
            if (rows.length() == 0) {
                return@withContext Result.failure(IllegalStateException("App Chủ chưa đồng bộ bộ 3D nào lên máy chủ."))
            }
            val weapons = rows.getJSONObject(0).optJSONArray("weapons_3d_json") ?: JSONArray()
            val items = buildList {
                for (i in 0 until weapons.length()) {
                    val w = weapons.optJSONObject(i) ?: continue
                    val id = w.optString("id").trim()
                    val name = w.optString("name", id).trim()
                    val url = w.optString("linkedGlbUrl").trim()
                    if (id.isNotEmpty() && url.startsWith("http")) {
                        add(Triple(id, name, url))
                    }
                }
            }
            if (items.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("App Chủ chưa đồng bộ file .glb nào lên Web Online."))
            }

            val cacheDir = File(context.filesDir, "master_glb_cache").apply { if (!exists()) mkdirs() }
            var count = 0
            items.forEachIndexed { idx, (id, name, urlStr) ->
                onProgress("Đang tải ${idx + 1}/${items.size}: $name...")
                val outFile = File(cacheDir, "$id.glb")
                val tmpFile = File(cacheDir, "$id.glb.part")
                downloadFileFollowingRedirects(urlStr, tmpFile)
                if (tmpFile.exists() && tmpFile.length() > 0L) {
                    if (outFile.exists()) outFile.delete()
                    if (tmpFile.renameTo(outFile)) {
                        WeaponRepository.linkLocalGlbFile(context, id, outFile, "$name.glb")
                        count++
                    }
                }
            }
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun downloadFileFollowingRedirects(startUrl: String, destFile: File) {
        var current = startUrl
        repeat(5) {
            val c = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 180000
            }
            val status = c.responseCode
            if (status in 300..399) {
                val loc = c.getHeaderField("Location").orEmpty()
                c.disconnect()
                if (loc.isBlank()) throw IllegalStateException("Redirect URL rỗng.")
                current = URL(URL(current), loc).toString()
            } else if (status in 200..299) {
                c.inputStream.use { ins ->
                    destFile.outputStream().use { out -> ins.copyTo(out, 65536) }
                }
                c.disconnect()
                return
            } else {
                c.disconnect()
                throw IllegalStateException("Tải file thất bại (HTTP $status)")
            }
        }
        throw IllegalStateException("Quá nhiều chuyển hướng khi tải file.")
    }
}
