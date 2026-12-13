package vn.bdbp.huanluyenso.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object WeaponRepository {

    private const val CUSTOM_MODELS_DIR = "custom_models"
    private const val PREFS_NAME = "vukhi3d_prefs"
    private const val KEY_CUSTOM_MODELS = "custom_models_json"
    private const val KEY_OTA_URL = "ota_version_url"
    private const val KEY_LINKED_URI_PREFIX = "linked_glb_uri_"
    private const val KEY_LINKED_NAME_PREFIX = "linked_glb_name_"

    fun getBuiltInWeapons(): List<WeaponInfo> = listOf(
        ak47(),
        stv215(),
        k54(),
        luuDanF1(),
        b41(),
        uavJammer()
    ) + WeaponCatalogExtra.getExtraWeapons()

    fun linkExternalGlbUri(context: Context, weaponId: String, uri: Uri): Result<String> {
        return try {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            val displayName = resolveDisplayName(context, uri) ?: "model.glb"
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString("$KEY_LINKED_URI_PREFIX$weaponId", uri.toString())
                .putString("$KEY_LINKED_NAME_PREFIX$weaponId", displayName)
                .apply()
            Result.success(displayName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun linkLocalGlbFile(context: Context, weaponId: String, file: File, displayName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString("$KEY_LINKED_URI_PREFIX$weaponId", Uri.fromFile(file).toString())
            .putString("$KEY_LINKED_NAME_PREFIX$weaponId", displayName)
            .apply()
    }

    fun getLinkedGlbUri(context: Context, weaponId: String): Uri? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_LINKED_URI_PREFIX$weaponId", null) ?: return null
        return try {
            Uri.parse(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun getLinkedGlbName(context: Context, weaponId: String): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("$KEY_LINKED_NAME_PREFIX$weaponId", null)
    }

    fun unlinkExternalGlb(context: Context, weaponId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove("$KEY_LINKED_URI_PREFIX$weaponId")
            .remove("$KEY_LINKED_NAME_PREFIX$weaponId")
            .apply()
    }

    fun getCustomModelsDir(context: Context): File {
        return File(context.filesDir, CUSTOM_MODELS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getOtaUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_OTA_URL, AppConfig.DEFAULT_OTA_VERSION_URL)
            ?: AppConfig.DEFAULT_OTA_VERSION_URL
    }

    fun saveOtaUrl(context: Context, url: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_OTA_URL, url).apply()
    }

    fun getCustomWeapons(context: Context): List<WeaponInfo> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CUSTOM_MODELS, "[]") ?: "[]"
        val dir = getCustomModelsDir(context)
        val result = mutableListOf<WeaponInfo>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fileName = obj.getString("fileName")
                if (!File(dir, fileName).exists()) continue
                val title = obj.getString("name")
                val id = obj.getString("id")
                result.add(
                    WeaponInfo(
                        id = id,
                        name = title,
                        subtitle = "Mô hình .glb nhập ngoài",
                        category = "Mô hình tùy chỉnh",
                        assetGlbPath = "https://appassets.androidplatform.net/custom_models/$fileName",
                        customGlbFileName = fileName,
                        parts = emptyList(),
                        specs = listOf(
                            WeaponSpec("Nguồn tệp", fileName),
                            WeaponSpec("Định dạng", "glTF Binary (.glb)")
                        ),
                        disassemblySteps = listOf("Kéo thanh trượt \"Tách rời chi tiết\" để quan sát các khối mesh bên trong tệp .glb."),
                        assemblySteps = listOf("Kéo thanh trượt về 0% để đưa mô hình về trạng thái ban đầu."),
                        safetyNotes = listOf("Mô hình do cán bộ nhập trực tiếp từ bộ nhớ thiết bị."),
                        quizQuestions = emptyList()
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun importCustomGlb(context: Context, uri: Uri): Result<WeaponInfo> {
        return try {
            val displayName = resolveDisplayName(context, uri) ?: "mo_hinh_3d.glb"
            val cleanBase = displayName.substringBeforeLast('.')
                .replace(Regex("[^a-zA-Z0-9_\\-\\s\\p{L}]"), "")
                .trim()
                .ifBlank { "Mô hình 3D" }
            val fileName = "custom_${System.currentTimeMillis()}.glb"
            val outFile = File(getCustomModelsDir(context), fileName)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return Result.failure(IllegalStateException("Không thể đọc tệp đã chọn."))

            val id = "custom_${System.currentTimeMillis()}"
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_CUSTOM_MODELS, "[]") ?: "[]")
            } catch (_: Exception) {
                JSONArray()
            }
            arr.put(
                JSONObject().apply {
                    put("id", id)
                    put("name", cleanBase)
                    put("fileName", fileName)
                }
            )
            prefs.edit().putString(KEY_CUSTOM_MODELS, arr.toString()).apply()

            val weapon = getCustomWeapons(context).first { it.id == id }
            Result.success(weapon)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    private fun ak47() = WeaponInfo(
        id = "ak47",
        name = "Súng tiểu liên AK",
        subtitle = "Cỡ nòng 7,62 mm",
        category = "Vũ khí bộ binh",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/ak47.glb",
        parts = listOf(
            WeaponPart("ak_barrel", "Nòng súng & Bộ phận ngắm", "Định hướng đường bay của đầu đạn, tạo độ xoáy ổn định; thước ngắm và đầu ruồi giúp lấy đường ngắm chính xác.", "Thông nòng và lau dầu ngay sau khi bắn; không để vật cứng va đập làm cong đầu ruồi hoặc rỉ sét rãnh xoắn."),
            WeaponPart("ak_receiver", "Hộp khóa nòng & Tay nắm", "Liên kết các cụm bộ phận của súng; chứa cần định cách bắn (Khóa an toàn / Liên thanh / Phát một).", "Giữ sạch bụi cát bên trong rãnh trượt; kiểm tra độ chắc chắn của ốc tay nắm."),
            WeaponPart("ak_cover", "Nắp hộp khóa nòng", "Che chắn bảo vệ bệ khóa nòng và bộ phận đẩy về khỏi bụi bẩn, bùn đất khi cơ động.", "Không tì đè mạnh làm móp méo nắp; lắp đúng khớp rãnh sau khi vệ sinh."),
            WeaponPart("ak_bolt", "Bệ khóa nòng & Bộ phận đẩy về", "Đẩy đạn vào buồng đốt, khóa nòng khi bắn, kéo vỏ đạn ra ngoài và đưa bệ khóa nòng trở lại vị trí sẵn sàng.", "Bôi lớp dầu mỏng lên mặt trượt và lò xo đẩy về; kiểm tra độ đàn hồi lò xo."),
            WeaponPart("ak_handguard", "Ốp lót tay & Ống dẫn thoi", "Bảo vệ tay xạ thủ khỏi bỏng khi nòng súng nóng và dẫn hướng thoi đẩy khí.", "Lau khô nếu dính nước mưa; giữ khít vòng giữ ốp lót tay."),
            WeaponPart("ak_stock", "Báng súng", "Giúp xạ thủ tì vai chắc chắn, giảm độ giật và giữ ổn định đường ngắm khi bắn.", "Kiểm tra ốc giữ báng và hộp phụ tùng bên trong báng luôn khô ráo."),
            WeaponPart("ak_magazine", "Hộp tiếp đạn cong (30 viên)", "Chứa và đẩy từng viên đạn lên cửa tiếp đạn của hộp khóa nòng.", "Không để đạn nén lò xo quá lâu khi bảo quản dài ngày; vệ sinh sạch miệng hộp tiếp đạn."),
            WeaponPart("ak_trigger", "Bộ phận cò & Vòng bảo vệ", "Giải phóng búa đập khi bóp cò để kim hỏa đập vào hạt lửa; vòng bảo vệ tránh cướp cò ngoài ý muốn.", "Không bóp cò khi chưa lắp đạn tập hoặc chưa kiểm tra an toàn.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×39 mm)"),
            WeaponSpec("Trọng lượng", "3,8 kg (không đạn) • 4,3 kg (có đạn)"),
            WeaponSpec("Tầm bắn ghi trên thước ngắm", "800 m (AKM: 1.000 m)"),
            WeaponSpec("Tầm bắn hiệu quả", "400 m (bắn tập trung: 800 m)"),
            WeaponSpec("Sơ tốc đầu đạn", "710 m/s"),
            WeaponSpec("Tốc độ bắn lý thuyết", "600 phát/phút"),
            WeaponSpec("Tốc độ bắn chiến đấu", "40 phát/phút (phát một) • 100 phát/phút (liên thanh)"),
            WeaponSpec("Sức chứa hộp tiếp đạn", "30 viên")
        ),
        disassemblySteps = listOf(
            "1. Tháo hộp tiếp đạn và kiểm tra súng (khám súng).",
            "2. Tháo ống phụ tùng.",
            "3. Tháo thông nòng.",
            "4. Tháo nắp hộp khóa nòng.",
            "5. Tháo bộ phận đẩy về.",
            "6. Tháo bệ khóa nòng và khóa nòng (tách khóa nòng khỏi bệ khóa nòng).",
            "7. Tháo ống dẫn thoi và ốp lót tay trên."
        ),
        assemblySteps = listOf(
            "Thực hiện ngược lại từ bước 7 về bước 4 (lắp xong nắp hộp khóa nòng).",
            "Kiểm tra chuyển động: kéo bệ khóa nòng về sau hết cỡ rồi buông tay (thả tự do), bóp cò kiểm tra, gạt cần định cách bắn về vị trí khóa an toàn.",
            "Lắp thông nòng, ống phụ tùng và cuối cùng là hộp tiếp đạn."
        ),
        safetyNotes = listOf(
            "Tuyệt đối không hướng nòng súng về phía người hoặc vật dễ cháy nổ.",
            "Luôn tháo hộp tiếp đạn và kéo bệ khóa nòng kiểm tra buồng đạn (khám súng) trước khi tháo lắp."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Tầm bắn hiệu quả của súng tiểu liên AK là bao nhiêu mét?",
                listOf("200 m", "400 m", "800 m", "1.000 m"),
                1,
                "Tầm bắn hiệu quả của súng tiểu liên AK là 400 m; tầm bắn tập trung đạt 800 m."
            ),
            QuizQuestion(
                "Thứ tự tháo thông thường súng tiểu liên AK gồm bao nhiêu bước và bước 1 là gì?",
                listOf(
                    "5 bước — Tháo nắp hộp khóa nòng",
                    "7 bước — Tháo hộp tiếp đạn và kiểm tra súng (khám súng)",
                    "6 bước — Tháo thông nòng",
                    "7 bước — Tháo ống phụ tùng"
                ),
                1,
                "Tháo thông thường súng tiểu liên AK gồm 7 bước; bước 1 bắt buộc là tháo hộp tiếp đạn và kiểm tra súng (khám súng)."
            ),
            QuizQuestion(
                "Súng tiểu liên AK sử dụng loại đạn cỡ nào?",
                listOf("5,56×45 mm", "7,62×39 mm", "7,62×25 mm", "9×19 mm"),
                1,
                "AK sử dụng đạn cỡ 7,62×39 mm."
            ),
            QuizQuestion(
                "Sơ tốc đầu đạn và tốc độ bắn lý thuyết của súng tiểu liên AK là bao nhiêu?",
                listOf("420 m/s • 300 phát/phút", "710 m/s • 600 phát/phút", "645 m/s • 700 phát/phút", "850 m/s • 650 phát/phút"),
                1,
                "Sơ tốc đầu đạn của AK đạt 710 m/s và tốc độ bắn lý thuyết 600 phát/phút."
            ),
            QuizQuestion(
                "Sau khi lắp xong nắp hộp khóa nòng AK, trình tự kiểm tra chuyển động đúng là gì?",
                listOf(
                    "Lắp hộp tiếp đạn trước rồi mới kéo bệ khóa nòng",
                    "Kéo bệ khóa nòng về sau hết cỡ rồi buông tay, bóp cò kiểm tra, gạt cần định cách bắn về khóa an toàn rồi mới lắp thông nòng, ống phụ tùng và hộp tiếp đạn",
                    "Bóp cò trước khi lắp bệ khóa nòng",
                    "Không cần kiểm tra chuyển động"
                ),
                1,
                "Phải kiểm tra chuyển động và đưa cần định cách bắn về khóa an toàn trước khi lắp thông nòng, ống phụ tùng và hộp tiếp đạn."
            )
        )
    )

    private fun stv215() = WeaponInfo(
        id = "stv215",
        name = "Súng trường STV-215",
        subtitle = "Cỡ nòng 7,62 mm (Việt Nam)",
        category = "Vũ khí bộ binh hiện đại",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/stv215.glb",
        parts = listOf(
            WeaponPart("stv_barrel", "Nòng súng & Loa che lửa", "Định hướng đầu đạn, giảm chớp sáng đầu nòng khi bắn ban đêm.", "Thông nòng và lau dầu sau khi bắn; kiểm tra đầu ruồi và loa che lửa."),
            WeaponPart("stv_receiver", "Thân súng & Tay nắm polymer", "Liên kết các cụm chi tiết; tích hợp cần chọn chế độ bắn thuận tiện hai bên.", "Giữ sạch bụi cát trong rãnh trượt; lau khô sau khi đi mưa."),
            WeaponPart("stv_cover", "Nắp hộp khóa nòng & Ray Picatinny", "Che chắn bệ khóa nòng và cho phép gắn kính ngắm quang học, đèn pin chiến thuật.", "Lắp khớp chốt giữ nắp hộp khóa nòng trước khi bắn."),
            WeaponPart("stv_bolt", "Bệ khóa nòng & Tay kéo bệ khóa nòng", "Đẩy đạn, khóa nòng và hất vỏ đạn; tay kéo bố trí thuận tiện thao tác nhanh.", "Bôi dầu bảo quản mỏng lên mặt trượt; kiểm tra độ đàn hồi lò xo đẩy về."),
            WeaponPart("stv_handguard", "Ốp lót tay polymer & Ray phụ kiện", "Cách nhiệt bảo vệ tay xạ thủ và gắn phụ kiện chiến thuật.", "Kiểm tra độ chắc chắn của ốp lót tay trên và dưới."),
            WeaponPart("stv_stock", "Báng gập polymer", "Gập gọn khi cơ động trên xe, trực thăng hoặc tác chiến trong không gian hẹp.", "Kiểm tra chốt khóa khớp gập báng luôn chắc chắn."),
            WeaponPart("stv_magazine", "Hộp tiếp đạn cong (30 viên)", "Chứa 30 viên đạn 7,62×39 mm, dùng chung chuẩn đạn với AK.", "Giữ sạch miệng hộp tiếp đạn; không nén lò xo quá lâu.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×39 mm)"),
            WeaponSpec("Chiều dài nòng súng", "215 mm (nhỏ gọn, cơ động)"),
            WeaponSpec("Trọng lượng (không đạn)", "3,7 kg"),
            WeaponSpec("Tầm bắn hiệu quả", "250 m"),
            WeaponSpec("Sơ tốc đầu đạn", "645 m/s"),
            WeaponSpec("Tốc độ bắn lý thuyết", "700 phát/phút"),
            WeaponSpec("Sức chứa hộp tiếp đạn", "30 viên")
        ),
        disassemblySteps = listOf(
            "1. Tháo hộp tiếp đạn, gạt cần định cách bắn về vị trí bắn, kéo bệ khóa nòng kiểm tra buồng đạn.",
            "2. Ấn chốt giữ ở đuôi hộp khóa nòng và tháo nắp hộp khóa nòng.",
            "3. Tháo bộ phận đẩy về.",
            "4. Tháo bệ khóa nòng và khóa nòng (tách khóa nòng khỏi bệ khóa nòng).",
            "5. Tháo ống dẫn thoi và ốp lót tay trên."
        ),
        assemblySteps = listOf(
            "Thực hiện ngược lại từ bước 5 về bước 2 (lắp xong nắp hộp khóa nòng).",
            "Kéo bệ khóa nòng về sau hết cỡ rồi buông tay, bóp cò kiểm tra hoạt động, gạt cần định cách bắn về vị trí khóa an toàn.",
            "Lắp hộp tiếp đạn vào súng."
        ),
        safetyNotes = listOf(
            "Luôn tháo hộp tiếp đạn và kiểm tra buồng đạn không có đạn trước khi tháo lắp hoặc bảo quản."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Con số 215 trong tên gọi súng trường STV-215 thể hiện thông số nào?",
                listOf("Trọng lượng 2,15 kg", "Chiều dài nòng súng 215 mm", "Tầm bắn 215 m", "Sức chứa 215 viên"),
                1,
                "STV-215 có chiều dài nòng súng 215 mm, nhỏ gọn và cơ động."
            ),
            QuizQuestion(
                "Tầm bắn hiệu quả của súng trường STV-215 là bao nhiêu mét?",
                listOf("150 m", "250 m", "400 m", "500 m"),
                1,
                "Tầm bắn hiệu quả của súng trường STV-215 là 250 m."
            ),
            QuizQuestion(
                "Súng trường STV-215 sử dụng cỡ đạn và có tốc độ bắn lý thuyết bao nhiêu?",
                listOf("7,62×39 mm • 700 phát/phút", "5,56×45 mm • 600 phát/phút", "7,62×25 mm • 400 phát/phút", "7,62×39 mm • 500 phát/phút"),
                0,
                "STV-215 dùng đạn 7,62×39 mm, sơ tốc đầu đạn 645 m/s, tốc độ bắn lý thuyết 700 phát/phút."
            ),
            QuizQuestion(
                "Ở bước 2 tháo thông thường STV-215, làm thế nào để tháo nắp hộp khóa nòng?",
                listOf(
                    "Rút chốt ngang thân súng",
                    "Ấn chốt giữ ở đuôi hộp khóa nòng và tháo nắp hộp khóa nòng",
                    "Vặn loa che lửa đầu nòng",
                    "Tháo báng súng trước"
                ),
                1,
                "Bước 2 là ấn chốt giữ ở đuôi hộp khóa nòng để tháo nắp hộp khóa nòng."
            ),
            QuizQuestion(
                "Hộp tiếp đạn tiêu chuẩn của STV-215 chứa được bao nhiêu viên?",
                listOf("15 viên", "20 viên", "30 viên", "45 viên"),
                2,
                "Hộp tiếp đạn tiêu chuẩn của STV-215 chứa 30 viên."
            )
        )
    )

    private fun k54() = WeaponInfo(
        id = "k54",
        name = "Súng ngắn K54",
        subtitle = "Cỡ nòng 7,62 mm",
        category = "Vũ khí cá nhân",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/k54.glb",
        parts = listOf(
            WeaponPart("k54_frame", "Thân súng & Tay nắm", "Liên kết toàn bộ các chi tiết; tay nắm chứa hộp tiếp đạn và có lẫy giữ hộp tiếp đạn.", "Lau sạch mồ hôi tay trên thân súng thép để chống rỉ; kiểm tra lẫy giữ hộp tiếp đạn."),
            WeaponPart("k54_slide", "Khối khóa nòng (Thanh trượt)", "Trượt lùi về sau khi bắn để đẩy vỏ đạn, lên búa và đẩy viên đạn mới vào buồng đạn.", "Giữ sạch rãnh trượt trên thân và thanh trượt; bôi dầu bảo quản mỏng."),
            WeaponPart("k54_barrel", "Nòng súng", "Định hướng đầu đạn với 4 rãnh xoắn bên trong; có khâu liên kết với thân súng.", "Thông nòng sạch muội thuốc sau khi bắn; kiểm tra khớp móc nòng."),
            WeaponPart("k54_spring", "Lò xo đẩy về & Cốt lò xo", "Đẩy khối khóa nòng tiến về trước sau mỗi phát bắn.", "Kiểm tra không để cong cốt lò xo và giữ sạch bụi bẩn."),
            WeaponPart("k54_magazine", "Hộp tiếp đạn (8 viên)", "Chứa tối đa 8 viên đạn 7,62×25 mm.", "Không thả rơi hộp tiếp đạn xuống nền cứng làm móp miệng kẹp đạn."),
            WeaponPart("k54_trigger", "Cò súng & Búa đập", "Điều khiển phát bắn; búa đập có nấc an toàn.", "Đưa búa đập về nấc an toàn khi mang đeo; không bóp cò khô liên tục.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng", "7,62 mm (đạn 7,62×25 mm)"),
            WeaponSpec("Trọng lượng", "0,85 kg (không đạn) • 0,94 kg (có đạn)"),
            WeaponSpec("Tầm bắn hiệu quả", "50 m"),
            WeaponSpec("Tầm bắn sát thương tối đa", "350 m"),
            WeaponSpec("Sơ tốc đầu đạn", "420 m/s"),
            WeaponSpec("Tốc độ bắn chiến đấu", "30 phát/phút"),
            WeaponSpec("Sức chứa hộp tiếp đạn", "8 viên")
        ),
        disassemblySteps = listOf(
            "1. Bấm nút giữ tháo hộp tiếp đạn, kéo khóa nòng về sau kiểm tra buồng đạn.",
            "2. Đẩy lẫy kẹp hãm ở bên phải thân súng về sau, rút chốt giữ khóa nòng ra ở bên trái thân súng.",
            "3. Đẩy khóa nòng cùng nòng súng trượt về phía trước tách khỏi thân súng.",
            "4. Tháo bộ phận đẩy về (lò xo, cần đẩy về), xoay bạc nòng 180° tháo ra rồi rút nòng súng về phía trước.",
            "5. Nhấc cụm máy cò ra khỏi thân súng."
        ),
        assemblySteps = listOf(
            "Thực hiện ngược lại từ bước 5 về bước 2 (lắp xong chốt giữ khóa nòng và gạt lại lẫy kẹp hãm).",
            "Kéo khóa nòng kiểm tra hoạt động lên đạn, kiểm tra nấc an toàn của búa đập rồi mới lắp hộp tiếp đạn."
        ),
        safetyNotes = listOf(
            "Súng ngắn K54 không có cần khóa an toàn riêng mà khóa an toàn bằng nấc an toàn (nấc thứ nhất) của búa đập."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Tầm bắn hiệu quả của súng ngắn K54 là bao nhiêu mét?",
                listOf("25 m", "50 m", "100 m", "150 m"),
                1,
                "K54 có tầm bắn hiệu quả 50 m và tầm bắn sát thương tối đa 350 m."
            ),
            QuizQuestion(
                "Hộp tiếp đạn súng ngắn K54 chứa được bao nhiêu viên?",
                listOf("6 viên", "8 viên", "10 viên", "12 viên"),
                1,
                "Hộp tiếp đạn của K54 chứa được 8 viên đạn 7,62×25 mm."
            ),
            QuizQuestion(
                "Trọng lượng súng ngắn K54 khi không đạn và khi có đạn là bao nhiêu?",
                listOf("0,55 kg / 0,70 kg", "0,85 kg / 0,94 kg", "1,10 kg / 1,25 kg", "1,40 kg / 1,60 kg"),
                1,
                "K54 nặng 0,85 kg khi không đạn và 0,94 kg khi có đạn."
            ),
            QuizQuestion(
                "Ở bước 4 tháo thông thường K54, để tháo được bạc nòng cần xoay bao nhiêu độ?",
                listOf("45°", "90°", "180°", "360°"),
                2,
                "Tháo bộ phận đẩy về, xoay bạc nòng 180° tháo ra rồi rút nòng súng về phía trước."
            ),
            QuizQuestion(
                "Súng ngắn K54 khóa an toàn bằng cơ cấu nào?",
                listOf(
                    "Cần khóa an toàn bên hông trái",
                    "Nấc an toàn (nấc thứ nhất) của búa đập",
                    "Chốt khóa trên vành cò",
                    "Nút bấm trên tay nắm"
                ),
                1,
                "K54 không có cần khóa an toàn riêng mà khóa an toàn bằng nấc an toàn (nấc thứ nhất) của búa đập."
            )
        )
    )

    private fun luuDanF1() = WeaponInfo(
        id = "luudan_f1",
        name = "Lựu đạn F1",
        subtitle = "Lựu đạn phòng ngự",
        category = "Lựu đạn & Vật nổ",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/luudan_f1.glb",
        parts = listOf(
            WeaponPart("f1_body", "Vỏ gang khía múi", "Tạo mảnh sát thương văng đều khi nổ nhờ các rãnh khía dọc ngang trên vỏ gang.", "Giữ lớp sơn chống rỉ; bảo quản nơi khô ráo, thoáng mát."),
            WeaponPart("f1_charge", "Thuốc nổ TNT bên trong", "Gây nổ mạnh làm vỡ vỏ gang tạo thành hàng trăm mảnh sát thương.", "Tuyệt đối không nung nóng, va đập mạnh hoặc để gần nguồn lửa."),
            WeaponPart("f1_detonator", "Kíp nổ & Hạt lửa", "Nhận tia lửa từ dây cháy chậm để kích nổ khối thuốc nổ TNT.", "Chỉ lắp ngòi nổ khi có lệnh chiến đấu; không tự ý tháo rời kíp nổ."),
            WeaponPart("f1_fuze", "Bộ phận gây nổ (Ngòi nổ UZRGM)", "Chứa kim hỏa, lò xo kim hỏa và dây cháy chậm giữ thời gian 3,2–4,2 giây.", "Kiểm tra ren vặn kín khít, không để ẩm ướt."),
            WeaponPart("f1_lever", "Cần bẩy an toàn (Mỏ vịt)", "Giữ kim hỏa không bật xuống khi chưa ném; tự bung ra khi rời tay người ném.", "Khi cầm lựu đạn, phải nắm chặt cần bẩy áp sát vào thân lựu đạn."),
            WeaponPart("f1_pin", "Chốt an toàn & Vòng kéo", "Khóa giữ cần bẩy an toàn không cho bật ra khi chưa sử dụng.", "Không bẻ thẳng hai chân chốt an toàn khi chưa chuẩn bị ném.")
        ),
        specs = listOf(
            WeaponSpec("Loại lựu đạn", "Lựu đạn phòng ngự (sát thương bằng mảnh)"),
            WeaponSpec("Trọng lượng toàn bộ", "600 g (thuốc nổ TNT: 60 g)"),
            WeaponSpec("Thời gian cháy chậm", "3,2 – 4,2 giây"),
            WeaponSpec("Bán kính sát thương hiệu quả", "15 – 20 m (mảnh văng xa tới 200 m)"),
            WeaponSpec("Cự ly ném trung bình", "30 – 45 m (phải có vật che đỡ)")
        ),
        disassemblySteps = listOf(
            "LƯU Ý: Chỉ thực hành trên lựu đạn huấn luyện (không thuốc nổ).",
            "1. Vặn ngòi nổ UZRGM ngược chiều kim đồng hồ để tách khỏi thân lựu đạn.",
            "2. Quan sát cấu tạo vỏ gang khía múi và bộ phận gây nổ (quan sát hạt lửa, dây cháy chậm, kíp nổ trên mô hình cắt bổ)."
        ),
        assemblySteps = listOf(
            "Vặn chặt ngòi nổ vào cổ thân lựu đạn theo chiều kim đồng hồ.",
            "Kiểm tra chốt an toàn đã bẻ cong hai đầu và cần bẩy ôm sát thân lựu đạn."
        ),
        safetyNotes = listOf(
            "Bán kính mảnh văng của F1 rất xa (tới 200 m), khi ném lựu đạn thật BẮT BUỘC phải ẩn nấp sau công sự hoặc vật che đỡ.",
            "Tuyệt đối không tháo rời, gõ hoặc tác động lực vào kíp nổ thật."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Lựu đạn F1 thuộc loại lựu đạn nào?",
                listOf("Lựu đạn tiến công", "Lựu đạn phòng ngự", "Lựu đạn khói", "Lựu đạn chống tăng"),
                1,
                "F1 là lựu đạn phòng ngự có vỏ gang dày tạo nhiều mảnh văng xa."
            ),
            QuizQuestion(
                "Thời gian cháy chậm của ngòi nổ lựu đạn F1 là bao lâu?",
                listOf("1 – 2 giây", "3,2 – 4,2 giây", "6 – 8 giây", "10 giây"),
                1,
                "Ngòi UZRGM có thời gian cháy chậm tiêu chuẩn từ 3,2 đến 4,2 giây."
            ),
            QuizQuestion(
                "Bán kính mảnh văng nguy hiểm tối đa của lựu đạn F1 có thể tới bao nhiêu mét?",
                listOf("20 m", "50 m", "100 m", "200 m"),
                3,
                "Mảnh gang F1 có thể văng xa tới 200 m nên chiến sĩ bắt buộc phải có vật che đỡ khi ném."
            ),
            QuizQuestion(
                "Trọng lượng toàn bộ của quả lựu đạn F1 là khoảng bao nhiêu?",
                listOf("310 g", "450 g", "600 g", "900 g"),
                2,
                "Lựu đạn F1 nặng khoảng 600 g (trong đó có 60 g thuốc nổ TNT)."
            ),
            QuizQuestion(
                "Trước khi rút chốt an toàn để ném, bàn tay thuận phải giữ bộ phận nào áp sát thân lựu đạn?",
                listOf("Đáy vỏ gang", "Cần bẩy an toàn (mỏ vịt)", "Đỉnh hạt lửa", "Đầu kíp nổ"),
                1,
                "Phải nắm chặt cần bẩy áp sát thân để kim hỏa không bật xuống trước khi ném."
            )
        )
    )

    private fun b41() = WeaponInfo(
        id = "b41",
        name = "Súng chống tăng B41",
        subtitle = "Cỡ nòng 40 mm (RPG-7)",
        category = "Hỏa lực chống tăng",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/b41.glb",
        parts = listOf(
            WeaponPart("b41_tube", "Thân ống phóng & Loa phụt", "Dẫn hướng quả đạn và thoát luồng khí phản lực về phía sau giúp súng không giật.", "Kiểm tra thông suốt trong lòng ống phóng, tuyệt đối không để đất đá lọt vào loa phụt."),
            WeaponPart("b41_wood", "Ốp gỗ cách nhiệt", "Bảo vệ vai và mặt xạ thủ khỏi sức nóng của ống phóng khi bắn liên tiếp.", "Giữ khô ráo, kiểm tra đai giữ ốp gỗ luôn chắc chắn."),
            WeaponPart("b41_grip", "Tay nắm & Bộ phận cò", "Giúp xạ thủ giữ chắc súng và kích nổ hạt lửa phóng đạn.", "Giữ sạch cơ cấu kim hỏa và khóa an toàn cò."),
            WeaponPart("b41_sight", "Kính ngắm quang học PGO-7", "Hỗ trợ lấy đường ngắm chính xác theo cự ly và lượng đón mục tiêu di động.", "Lau mặt kính bằng vải mềm chuyên dụng; đậy nắp cao su bảo vệ khi hành quân."),
            WeaponPart("b41_warhead", "Đầu đạn lõm xuyên giáp PG-7", "Tạo luồng xuyên hội tụ nhiệt độ và áp suất cực cao phá hủy giáp xe tăng, lô cốt.", "Giữ nguyên nắp bảo vệ đầu đạn đến khi chuẩn bị bắn; tránh va đập mạnh."),
            WeaponPart("b41_booster", "Ống liều phóng & Cánh ổn định", "Đẩy quả đạn bay ra khỏi nòng và giữ ổn định đường bay bằng 4 cánh đuôi.", "Kiểm tra độ kín của ống liều phóng, tránh ẩm mốc.")
        ),
        specs = listOf(
            WeaponSpec("Cỡ nòng ống phóng", "40 mm (đầu đạn PG-7V: 85 mm)"),
            WeaponSpec("Trọng lượng súng (có kính ngắm)", "6,3 kg"),
            WeaponSpec("Tầm bắn thẳng (mục tiêu cao 2 m)", "330 m"),
            WeaponSpec("Tầm bắn hiệu quả (mục tiêu di động)", "300 m"),
            WeaponSpec("Tầm bắn tối đa trên kính ngắm", "500 m"),
            WeaponSpec("Sức xuyên giáp thép đồng nhất", "260 mm (đạn PG-7V)"),
            WeaponSpec("Tốc độ bắn chiến đấu", "4 – 6 phát/phút"),
            WeaponSpec("Vùng nguy hiểm phía sau loa phụt", "Tối thiểu 30 m (góc quạt 90°, tức 45° sang mỗi bên)")
        ),
        disassemblySteps = listOf(
            "1. Kiểm tra ống phóng trống đạn, tháo bao che miệng nòng và loa phụt (nếu có).",
            "2. Tháo kính ngắm quang học PGO-7.",
            "3. Tháo bộ phận cò (ấn, rút chốt giữ và tách cụm tay cầm cò khỏi ống phóng).",
            "4. Tháo bộ phận kim hỏa (dùng chìa vặn tháo đai ốc hãm, lấy kim hỏa, lò xo và vòng đệm). (Ốp gỗ cách nhiệt chỉ tháo khi bảo dưỡng sâu)."
        ),
        assemblySteps = listOf(
            "Lắp ngược lại từ bước 4 về bước 1.",
            "Kiểm tra hoạt động của búa đập, cò súng, khóa an toàn và độ chắc chắn của khớp lắp kính ngắm."
        ),
        safetyNotes = listOf(
            "Tuyệt đối không để người, vật cản hoặc chất dễ cháy trong vùng nguy hiểm phía sau loa phụt (sâu tối thiểu 30 m, góc quạt 90°)."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Cỡ nòng ống phóng và cỡ đầu đạn PG-7V của súng chống tăng B41 là bao nhiêu?",
                listOf("30 mm / 73 mm", "40 mm / 85 mm", "40 mm / 73 mm", "85 mm / 100 mm"),
                1,
                "Ống phóng B41 (RPG-7) có cỡ nòng 40 mm, đầu đạn PG-7V cỡ 85 mm."
            ),
            QuizQuestion(
                "Vùng nguy hiểm phía sau loa phụt của B41 khi bắn có phạm vi tối thiểu bao nhiêu?",
                listOf("Sâu 10 m, góc quạt 45°", "Sâu 30 m, góc quạt 90° (45° sang mỗi bên)", "Sâu 15 m, góc quạt 60°", "Sâu 50 m, góc quạt 180°"),
                1,
                "Vùng nguy hiểm phía sau loa phụt sâu tối thiểu 30 m, góc quạt 90° (tức 45° sang mỗi bên)."
            ),
            QuizQuestion(
                "Kính ngắm quang học tiêu chuẩn đi kèm súng B41 có ký hiệu là gì?",
                listOf("PSO-1", "PGO-7", "1PN58", "NSPU"),
                1,
                "Súng B41 sử dụng kính ngắm quang học PGO-7."
            ),
            QuizQuestion(
                "Tầm bắn thẳng (mục tiêu cao 2 m) và tầm bắn hiệu quả (mục tiêu di động) của B41 lần lượt là?",
                listOf("300 m và 250 m", "330 m và 300 m", "500 m và 330 m", "400 m và 300 m"),
                1,
                "Tầm bắn thẳng (mục tiêu cao 2 m) là 330 m; tầm bắn hiệu quả (mục tiêu di động) là 300 m."
            ),
            QuizQuestion(
                "Đầu đạn PG-7V xuyên được giáp thép đồng nhất dày bao nhiêu mm?",
                listOf("120 mm", "180 mm", "260 mm", "400 mm"),
                2,
                "Đạn lõm PG-7V có sức xuyên giáp thép đồng nhất 260 mm."
            )
        )
    )

    private fun uavJammer() = WeaponInfo(
        id = "uav_jammer",
        name = "Súng chế áp UAV (Chống Flycam)",
        subtitle = "Chế áp vô tuyến đa băng tần 0,9 / 1,5 / 2,4 / 5,8 GHz",
        category = "Vũ khí công nghệ cao",
        assetGlbPath = "https://appassets.androidplatform.net/assets/models/uav_jammer.glb",
        parts = listOf(
            WeaponPart("uav_antenna", "Cụm ăng-ten định hướng", "Phát chùm sóng định hướng về phía mục tiêu UAV/Flycam để cắt liên kết điều khiển và định vị vệ tinh.", "Tránh va đập mạnh làm cong vênh chấn tử; lau sạch bụi ẩm trước khi cất giữ."),
            WeaponPart("uav_emitter", "Khối phát nhiễu đa băng tần", "Tạo và khuếch đại tín hiệu gây nhiễu trên các dải tần GPS/GNSS, 2,4 GHz và 5,8 GHz.", "Không che kín khe tản nhiệt khi phát liên tục; để nguội sau mỗi đợt chế áp dài."),
            WeaponPart("uav_optic", "Kính ngắm điểm đỏ (Red Dot)", "Hỗ trợ lấy đường ngắm nhanh, bám bắt mục tiêu bay nhỏ ở cự ly xa.", "Lau mặt kính bằng khăn mềm chuyên dụng; tắt nguồn kính ngắm sau khi sử dụng."),
            WeaponPart("uav_body", "Thân súng & Tay nắm công thái học", "Chứa mạch điều khiển, công tắc chọn băng tần và cò kích hoạt phát sóng.", "Kiểm tra độ kín gioăng chống nước; giữ khô ráo công tắc và cổng kết nối."),
            WeaponPart("uav_battery", "Khối pin Lithium rời", "Cung cấp nguồn điện DC công suất cao cho toàn bộ mô-đun phát nhiễu.", "Tháo pin khỏi thân súng khi không sử dụng; sạc duy trì 50–80% nếu lưu kho dài ngày."),
            WeaponPart("uav_stock", "Báng tì vai chống trượt", "Giúp xạ thủ giữ ổn định hướng chĩa ăng-ten khi bám theo mục tiêu bay cơ động.", "Kiểm tra chốt khóa báng chắc chắn trước khi cơ động tuần tra.")
        ),
        specs = listOf(
            WeaponSpec("Cự ly chế áp hiệu quả", "1.000 – 2.000 m (tùy địa hình, thời tiết)"),
            WeaponSpec("Băng tần chế áp", "900 MHz / 1,5 GHz (GPS) / 2,4 GHz / 5,8 GHz"),
            WeaponSpec("Góc mở chùm sóng", "Khoảng 30° – 45° theo hướng ngắm"),
            WeaponSpec("Trọng lượng sẵn sàng", "3,8 – 4,5 kg (kèm pin)"),
            WeaponSpec("Thời gian hoạt động pin", "45 – 60 phút phát liên tục"),
            WeaponSpec("Chế độ tác động", "Buộc UAV hạ cánh tại chỗ hoặc quay về điểm xuất phát")
        ),
        disassemblySteps = listOf(
            "1. Đưa công tắc nguồn tổng và các nút băng tần về trạng thái TẮT (OFF).",
            "2. Ấn chốt hãm và rút khối pin Lithium rời khỏi khoang chứa phía dưới/sau thân súng.",
            "3. Tháo kính ngắm điểm đỏ khỏi ray gắn trên thân súng (nếu đóng hòm bảo quản).",
            "4. Tháo cụm ăng-ten định hướng phía đầu súng (với loại ăng-ten tháo rời) và đậy nắp bảo vệ đầu nối RF."
        ),
        assemblySteps = listOf(
            "1. Kiểm tra sạch đầu nối RF và lắp chặt cụm ăng-ten định hướng vào thân súng.",
            "2. Gắn kính ngắm điểm đỏ lên ray, vặn chặt ốc hãm.",
            "3. Lắp khối pin đã sạc đủ vào khoang pin đến khi nghe tiếng chốt khóa.",
            "4. Bật công tắc nguồn kiểm tra đèn báo pin và đèn trạng thái từng băng tần trước khi làm nhiệm vụ."
        ),
        safetyNotes = listOf(
            "Không chĩa trực tiếp đầu phát ăng-ten ở cự ly gần (< 2 m) vào người, thiết bị y tế hoặc thiết bị thông tin liên lạc đang hoạt động.",
            "Không bấm cò phát khi chưa lắp ăng-ten hoặc đầu nối RF chưa siết chặt để tránh hỏng tầng công suất phát.",
            "Chỉ sử dụng chế áp khi có lệnh hoặc đúng quy định xử lý mục tiêu bay xâm phạm."
        ),
        quizQuestions = listOf(
            QuizQuestion(
                "Súng chế áp UAV hoạt động dựa trên nguyên lý nào?",
                listOf(
                    "Bắn đạn lưới cơ khí tầm xa",
                    "Phát sóng vô tuyến định hướng gây nhiễu kênh điều khiển và tín hiệu định vị vệ tinh của UAV",
                    "Chiếu tia laser đốt cháy cánh quạt",
                    "Phát xung âm thanh tần số thấp"
                ),
                1,
                "Súng chế áp UAV phát sóng vô tuyến định hướng để cắt liên kết điều khiển (2,4 / 5,8 GHz) và tín hiệu định vị (GPS/GNSS)."
            ),
            QuizQuestion(
                "Lưu ý an toàn bắt buộc trước khi bấm cò phát sóng trên súng chế áp UAV là gì?",
                listOf(
                    "Phải tháo khối pin ra trước",
                    "Phải lắp chặt cụm ăng-ten và không chĩa gần (< 2 m) vào người hoặc thiết bị thông tin",
                    "Chỉ bật mỗi băng tần 5,8 GHz",
                    "Ngâm ăng-ten vào nước để làm mát"
                ),
                1,
                "Phát sóng khi chưa lắp chặt ăng-ten dễ gây hỏng tầng công suất phát, đồng thời không chĩa gần vào người/thiết bị điện tử."
            ),
            QuizQuestion(
                "Dải tần 1,5 GHz trên súng chế áp UAV dùng để chế áp tín hiệu nào?",
                listOf("Tín hiệu truyền hình ảnh 5,8 GHz", "Tín hiệu định vị vệ tinh GPS / GNSS", "Sóng bộ đàm VHF", "Sóng Wi-Fi nội bộ"),
                1,
                "Dải tần ~1,5 GHz (1560–1620 MHz) dùng để chế áp tín hiệu định vị vệ tinh GPS/GLONASS/BeiDou."
            ),
            QuizQuestion(
                "Khi bảo quản dài ngày, cần xử lý khối pin Lithium của súng chế áp UAV như thế nào?",
                listOf(
                    "Cắm nguyên trên súng và bật công tắc nguồn",
                    "Tháo pin khỏi thân súng, sạc duy trì mức 50–80% và cất nơi khô ráo",
                    "Xả cạn 0% rồi mới cất",
                    "Phơi nắng trước khi lắp vào hòm"
                ),
                1,
                "Tháo pin khỏi thân súng và duy trì dung lượng 50–80% giúp bảo vệ cell pin và an toàn phòng chống cháy nổ."
            )
        )
    )
}

