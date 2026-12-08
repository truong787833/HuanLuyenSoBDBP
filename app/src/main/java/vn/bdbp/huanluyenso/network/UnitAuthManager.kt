package vn.bdbp.huanluyenso.network

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Locale

data class TrainingUnitInfo(
    val unitId: String,
    val unitName: String,
    val isActive: Boolean,
    val updatedAt: String
)

data class UnitSession(
    val unitId: String,
    val unitName: String
)

/**
 * Quản lý tài khoản Đơn vị trên Supabase (`training_units`).
 * Mật khẩu chỉ được lưu dạng `SHA-256(salt:password)`, không lưu mật khẩu thô:
 * - App Chủ tạo tài khoản và có thể Reset mật khẩu bất cứ lúc nào.
 * - App Đơn Vị tự đổi mật khẩu qua hash mới; App Chủ không đọc được mật khẩu này.
 */
object UnitAuthManager {

    private const val SESSION_PREFS = "bdbp_unit_session_prefs"
    private const val KEY_UNIT_ID = "unit_id"
    private const val KEY_UNIT_NAME = "unit_name"

    fun normalizeUnitId(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_-]"), "")

    private fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPassword(salt: String, password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(StandardCharsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun getSession(context: Context): UnitSession? {
        val p = context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)
        val id = p.getString(KEY_UNIT_ID, "").orEmpty()
        val name = p.getString(KEY_UNIT_NAME, "").orEmpty()
        return if (id.isNotBlank()) UnitSession(id, name.ifBlank { id }) else null
    }

    private fun saveSession(context: Context, session: UnitSession) {
        context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_UNIT_ID, session.unitId)
            .putString(KEY_UNIT_NAME, session.unitName)
            .apply()
    }

    fun logout(context: Context) {
        context.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    suspend fun listUnits(sbUrl: String, sbKey: String): Result<List<TrainingUnitInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sbUrl.trim().trimEnd('/')
            val endpoint = URL("$base/rest/v1/training_units?select=unit_id,unit_name,is_active,updated_at&order=created_at.desc")
            val body = requestJson(endpoint, "GET", sbKey)
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TrainingUnitInfo(
                            unitId = o.optString("unit_id"),
                            unitName = o.optString("unit_name"),
                            isActive = o.optBoolean("is_active", true),
                            updatedAt = o.optString("updated_at")
                        )
                    )
                }
            }
        }
    }

    suspend fun createUnit(
        sbUrl: String,
        sbKey: String,
        rawUnitId: String,
        unitName: String,
        initialPassword: String
    ): Result<TrainingUnitInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val unitId = normalizeUnitId(rawUnitId)
            require(unitId.length in 2..32) { "Mã đơn vị phải từ 2–32 ký tự (chữ không dấu, số, _ hoặc -)." }
            require(unitName.trim().isNotEmpty()) { "Vui lòng nhập tên đơn vị." }
            require(initialPassword.length >= 4) { "Mật khẩu khởi tạo phải từ 4 ký tự trở lên." }

            val salt = generateSalt()
            val hash = hashPassword(salt, initialPassword)
            val payload = JSONObject().apply {
                put("unit_id", unitId)
                put("unit_name", unitName.trim())
                put("password_salt", salt)
                put("password_hash", hash)
                put("is_active", true)
            }
            val base = sbUrl.trim().trimEnd('/')
            requestJson(
                URL("$base/rest/v1/training_units"),
                "POST",
                sbKey,
                payload.toString(),
                prefer = "return=minimal"
            )
            TrainingUnitInfo(unitId, unitName.trim(), true, Instant.now().toString())
        }
    }

    suspend fun resetUnitPassword(
        sbUrl: String,
        sbKey: String,
        unitId: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(newPassword.length >= 4) { "Mật khẩu mới phải từ 4 ký tự trở lên." }
            val salt = generateSalt()
            val hash = hashPassword(salt, newPassword)
            val payload = JSONObject().apply {
                put("password_salt", salt)
                put("password_hash", hash)
                put("updated_at", Instant.now().toString())
            }
            val base = sbUrl.trim().trimEnd('/')
            val encId = URLEncoder.encode(unitId, StandardCharsets.UTF_8.name())
            requestJson(
                URL("$base/rest/v1/training_units?unit_id=eq.$encId"),
                "PATCH",
                sbKey,
                payload.toString(),
                prefer = "return=minimal"
            )
            Unit
        }
    }

    suspend fun setUnitActive(
        sbUrl: String,
        sbKey: String,
        unitId: String,
        isActive: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("is_active", isActive)
                put("updated_at", Instant.now().toString())
            }
            val base = sbUrl.trim().trimEnd('/')
            val encId = URLEncoder.encode(unitId, StandardCharsets.UTF_8.name())
            requestJson(
                URL("$base/rest/v1/training_units?unit_id=eq.$encId"),
                "PATCH",
                sbKey,
                payload.toString(),
                prefer = "return=minimal"
            )
            Unit
        }
    }

    suspend fun loginUnit(
        context: Context,
        sbUrl: String,
        sbKey: String,
        rawUnitId: String,
        password: String
    ): Result<UnitSession> = withContext(Dispatchers.IO) {
        runCatching {
            val unitId = normalizeUnitId(rawUnitId)
            require(unitId.isNotEmpty() && password.isNotEmpty()) { "Vui lòng nhập đầy đủ Mã đơn vị và Mật khẩu." }
            val row = fetchUnitRow(sbUrl, sbKey, unitId)
                ?: throw IllegalArgumentException("Không tìm thấy tài khoản đơn vị '$unitId'.")
            if (!row.optBoolean("is_active", true)) {
                throw IllegalStateException("Tài khoản đơn vị đang bị khóa. Vui lòng liên hệ Quản trị viên.")
            }
            val salt = row.optString("password_salt")
            val expectedHash = row.optString("password_hash")
            if (hashPassword(salt, password) != expectedHash) {
                throw IllegalArgumentException("Mật khẩu chưa chính xác.")
            }
            val session = UnitSession(unitId, row.optString("unit_name", unitId))
            saveSession(context, session)
            session
        }
    }

    suspend fun changeUnitPassword(
        context: Context,
        sbUrl: String,
        sbKey: String,
        oldPassword: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val session = getSession(context) ?: throw IllegalStateException("Chưa đăng nhập đơn vị.")
            require(newPassword.length >= 4) { "Mật khẩu mới phải từ 4 ký tự trở lên." }
            val row = fetchUnitRow(sbUrl, sbKey, session.unitId)
                ?: throw IllegalStateException("Tài khoản đơn vị không tồn tại.")
            if (!row.optBoolean("is_active", true)) {
                throw IllegalStateException("Tài khoản đơn vị đã bị khóa.")
            }
            val oldSalt = row.optString("password_salt")
            val oldExpected = row.optString("password_hash")
            if (hashPassword(oldSalt, oldPassword) != oldExpected) {
                throw IllegalArgumentException("Mật khẩu hiện tại chưa đúng.")
            }
            val newSalt = generateSalt()
            val newHash = hashPassword(newSalt, newPassword)
            val payload = JSONObject().apply {
                put("password_salt", newSalt)
                put("password_hash", newHash)
                put("updated_at", Instant.now().toString())
            }
            val base = sbUrl.trim().trimEnd('/')
            val encId = URLEncoder.encode(session.unitId, StandardCharsets.UTF_8.name())
            requestJson(
                URL("$base/rest/v1/training_units?unit_id=eq.$encId"),
                "PATCH",
                sbKey,
                payload.toString(),
                prefer = "return=minimal"
            )
            Unit
        }
    }

    suspend fun isUnitActive(sbUrl: String, sbKey: String, unitId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val row = fetchUnitRow(sbUrl, sbKey, unitId) ?: return@runCatching false
            row.optBoolean("is_active", false)
        }.getOrDefault(false)
    }

    private fun fetchUnitRow(sbUrl: String, sbKey: String, unitId: String): JSONObject? {
        val base = sbUrl.trim().trimEnd('/')
        val encId = URLEncoder.encode(unitId, StandardCharsets.UTF_8.name())
        val body = requestJson(
            URL("$base/rest/v1/training_units?unit_id=eq.$encId&select=*"),
            "GET",
            sbKey
        )
        val arr = JSONArray(body)
        return if (arr.length() > 0) arr.getJSONObject(0) else null
    }

    private fun requestJson(
        url: URL,
        method: String,
        sbKey: String,
        jsonBody: String? = null,
        prefer: String? = null
    ): String {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", sbKey.trim())
            setRequestProperty("Authorization", "Bearer ${sbKey.trim()}")
            setRequestProperty("Accept", "application/json")
            if (prefer != null) setRequestProperty("Prefer", prefer)
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        if (jsonBody != null) {
            conn.outputStream.use { it.write(jsonBody.toByteArray(StandardCharsets.UTF_8)) }
        }
        val code = conn.responseCode
        val resp = if (code in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            val err = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
            conn.disconnect()
            throw IllegalStateException("Lỗi máy chủ ($code): $err")
        }
        conn.disconnect()
        return resp
    }
}
