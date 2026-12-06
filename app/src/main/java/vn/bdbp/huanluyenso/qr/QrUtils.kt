package vn.bdbp.huanluyenso.qr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import vn.bdbp.huanluyenso.data.WifiSecurityType
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object QrUtils {

    fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 4
            )
            val matrix = QRCodeWriter().encode(
                content,
                BarcodeFormat.QR_CODE,
                sizePx,
                sizePx,
                hints
            )
            val width = matrix.width
            val height = matrix.height
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                val offset = y * width
                for (x in 0 until width) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, width, 0, 0, width, height)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun buildWifiQrPayload(
        ssid: String,
        password: String,
        security: WifiSecurityType
    ): String {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) return ""
        val escapedSsid = escapeWifiField(cleanSsid)
        return when (security) {
            WifiSecurityType.NONE -> "WIFI:T:nopass;S:$escapedSsid;;"
            WifiSecurityType.WPA -> {
                if (password.length < 8) return ""
                val escapedPass = escapeWifiField(password)
                "WIFI:T:WPA;S:$escapedSsid;P:$escapedPass;;"
            }
        }
    }

    private fun escapeWifiField(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")
    }

    fun createPrintableQrBitmap(
        content: String,
        caption: String,
        subtitle: String? = null
    ): Bitmap? {
        val qrSize = 820
        val qrBitmap = generateQrBitmap(content, qrSize) ?: return null

        val canvasWidth = 1080
        val horizontalPadding = 80
        val textMaxWidth = canvasWidth - horizontalPadding * 2

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(70, 70, 70)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 94, 32)
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val captionLayout = StaticLayout.Builder
            .obtain(caption, 0, caption.length, titlePaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.0f)
            .build()

        val subtitleLayout = if (!subtitle.isNullOrBlank()) {
            StaticLayout.Builder
                .obtain(subtitle, 0, subtitle.length, subtitlePaint, textMaxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4f, 1.0f)
                .build()
        } else {
            null
        }

        val topMargin = 64
        val headerHeight = 56
        val qrTop = topMargin + headerHeight + 24
        val captionTop = qrTop + qrSize + 36
        val subtitleTop = captionTop + captionLayout.height + 18
        val bottomPadding = 64
        val canvasHeight = if (subtitleLayout != null) {
            subtitleTop + subtitleLayout.height + bottomPadding
        } else {
            captionTop + captionLayout.height + bottomPadding
        }

        val result = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        // Khung viền nhẹ phục vụ cắt/in ấn
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 226, 220)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(16f, 16f, (canvasWidth - 16).toFloat(), (canvasHeight - 16).toFloat(), borderPaint)

        // Tiêu đề đơn vị
        canvas.drawText(
            "HỌC LIỆU SỐ BĐBP",
            canvasWidth / 2f,
            (topMargin + 32).toFloat(),
            headerPaint
        )

        // Vẽ mã QR ở giữa
        val qrLeft = (canvasWidth - qrSize) / 2f
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop.toFloat(), null)

        // Vẽ tên tệp / bài học / tên Wi-Fi in đậm
        canvas.save()
        canvas.translate(horizontalPadding.toFloat(), captionTop.toFloat())
        captionLayout.draw(canvas)
        canvas.restore()

        // Vẽ phụ đề (nếu có)
        if (subtitleLayout != null) {
            canvas.save()
            canvas.translate(horizontalPadding.toFloat(), subtitleTop.toFloat())
            subtitleLayout.draw(canvas)
            canvas.restore()
        }

        qrBitmap.recycle()
        return result
    }

    fun saveQrToGallery(
        context: Context,
        content: String,
        caption: String,
        subtitle: String?,
        fileNamePrefix: String
    ): Result<String> {
        val printableBitmap = createPrintableQrBitmap(content, caption, subtitle)
            ?: return Result.failure(IllegalStateException("Không thể tạo ảnh mã QR."))

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safePrefix = fileNamePrefix
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(40)
            .ifBlank { "QR" }
        val fileName = "${safePrefix}_$timestamp.png"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/HocLieuSo_QR"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return Result.failure(IllegalStateException("Không thể tạo tệp ảnh trong thư viện."))

                resolver.openOutputStream(uri)?.use { out ->
                    if (!printableBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        return Result.failure(IllegalStateException("Lỗi nén ảnh PNG."))
                    }
                } ?: return Result.failure(IllegalStateException("Không thể mở luồng ghi ảnh."))

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                Result.success("Pictures/HocLieuSo_QR/$fileName")
            } else {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val targetDir = File(picturesDir, "HocLieuSo_QR")
                if (!targetDir.exists()) targetDir.mkdirs()
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    printableBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("image/png"),
                    null
                )
                Result.success(outFile.absolutePath)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            printableBitmap.recycle()
        }
    }
}

