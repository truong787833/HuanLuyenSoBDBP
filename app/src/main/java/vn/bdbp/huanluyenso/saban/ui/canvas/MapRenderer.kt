package vn.bdbp.huanluyenso.saban.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import vn.bdbp.huanluyenso.saban.data.SaBanConfig
import vn.bdbp.huanluyenso.saban.model.MapBackgroundType

object MapRenderer {

    private val gridLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(210, 255, 255, 255)
        textSize = 22f
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    private val mapTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(230, 255, 248, 220)
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun drawMapLayer(
        scope: DrawScope,
        mapType: MapBackgroundType,
        customBitmap: ImageBitmap?,
        showGrid: Boolean
    ) {
        when (mapType) {
            MapBackgroundType.CUSTOM_IMAGE -> {
                if (customBitmap != null) {
                    scope.drawImage(
                        image = customBitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(customBitmap.width, customBitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(SaBanConfig.WORLD_WIDTH.toInt(), SaBanConfig.WORLD_HEIGHT.toInt())
                    )
                } else {
                    drawLandBorderMap(scope)
                }
            }
            MapBackgroundType.SEA_ISLAND -> drawSeaIslandMap(scope)
            MapBackgroundType.LAND_BORDER -> drawLandBorderMap(scope)
        }

        if (showGrid) {
            drawMilitaryGrid(scope)
        }
    }

    private fun drawSeaIslandMap(scope: DrawScope) = with(scope) {
        val w = SaBanConfig.WORLD_WIDTH
        val h = SaBanConfig.WORLD_HEIGHT

        // Nền biển sâu gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF0A2E47), Color(0xFF0E4568), Color(0xFF0A324D)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            size = Size(w, h)
        )

        // Các đường đẳng sâu
        val depthDash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
        listOf(380f, 520f, 700f).forEach { r ->
            drawCircle(
                color = Color(0xFF4FC3F7).copy(alpha = 0.22f),
                radius = r,
                center = Offset(280f, 290f),
                style = Stroke(width = 2f, pathEffect = depthDash)
            )
        }

        // Luồng tàu (shipping channel)
        val lanePath = Path().apply {
            moveTo(260f, 440f)
            quadraticTo(640f, 520f, 1540f, 760f)
        }
        drawPath(
            path = lanePath,
            color = Color(0xFF81D4FA).copy(alpha = 0.45f),
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f)))
        )

        // Đường ranh giới vùng biển
        val borderPath = Path().apply {
            moveTo(1180f, 0f)
            lineTo(1320f, 420f)
            lineTo(1480f, 1000f)
        }
        drawPath(
            path = borderPath,
            color = Color(0xFFFBC02D).copy(alpha = 0.78f),
            style = Stroke(width = 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 14f, 8f, 14f)))
        )

        // Hòn đảo chính (góc Tây Bắc)
        val islandPath = Path().apply {
            moveTo(0f, 0f)
            lineTo(540f, 0f)
            cubicTo(520f, 150f, 460f, 260f, 380f, 340f)
            cubicTo(290f, 420f, 160f, 420f, 0f, 390f)
            close()
        }
        drawPath(islandPath, Color(0xFFD7CCC8)) // Bãi cát ven bờ
        val innerIsland = Path().apply {
            moveTo(0f, 0f)
            lineTo(490f, 0f)
            cubicTo(470f, 130f, 420f, 230f, 345f, 305f)
            cubicTo(265f, 380f, 145f, 380f, 0f, 350f)
            close()
        }
        drawPath(innerIsland, Color(0xFF2E5E2E)) // Rừng cây trên đảo

        // Cầu cảng
        drawLine(
            color = Color(0xFFBCAAA4),
            start = Offset(280f, 340f),
            end = Offset(340f, 445f),
            strokeWidth = 18f,
            cap = StrokeCap.Butt
        )

        // Đảo nhỏ & Bãi đá phía Đông Bắc
        drawOval(
            color = Color(0xFF33691E),
            topLeft = Offset(1020f, 140f),
            size = Size(140f, 90f)
        )
        drawCircle(color = Color(0xFF78909C), radius = 26f, center = Offset(820f, 780f))
        drawCircle(color = Color(0xFF78909C), radius = 16f, center = Offset(860f, 810f))

        drawContext.canvas.nativeCanvas.apply {
            drawText("ĐẢO CHÍNH & CẢNG BP", 40f, 120f, mapTextPaint)
            drawText("LUỒNG TÀU", 660f, 510f, mapTextPaint)
            drawText("RANH GIỚI VÙNG BIỂN", 1220f, 110f, mapTextPaint)
            drawText("BÃI ĐÁ NGẦM", 750f, 855f, mapTextPaint)
        }
    }

    private fun drawLandBorderMap(scope: DrawScope) = with(scope) {
        val w = SaBanConfig.WORLD_WIDTH
        val h = SaBanConfig.WORLD_HEIGHT

        // Nền địa hình đồi núi xanh ô-liu
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF233B24), Color(0xFF2D4A2E), Color(0xFF1F3521)),
                start = Offset.Zero,
                end = Offset(w, h)
            ),
            size = Size(w, h)
        )

        // Đường bình độ đồi núi
        val contourStroke = Stroke(width = 2.2f)
        listOf(
            Offset(420f, 320f) to 140f,
            Offset(420f, 320f) to 220f,
            Offset(1050f, 680f) to 160f,
            Offset(1050f, 680f) to 250f
        ).forEach { (c, r) ->
            drawCircle(
                color = Color(0xFFA5D6A7).copy(alpha = 0.22f),
                radius = r,
                center = c,
                style = contourStroke
            )
        }

        // Sông suối uốn lượn
        val river = Path().apply {
            moveTo(0f, 520f)
            cubicTo(320f, 470f, 520f, 680f, 840f, 620f)
            cubicTo(1160f, 560f, 1340f, 760f, 1600f, 700f)
        }
        drawPath(river, Color(0xFF1E88E5).copy(alpha = 0.65f), style = Stroke(width = 22f, cap = StrokeCap.Round))

        // Đường mòn lối mở
        val trail = Path().apply {
            moveTo(1340f, 220f)
            quadraticTo(960f, 390f, 640f, 560f)
            quadraticTo(420f, 660f, 250f, 790f)
        }
        drawPath(
            trail,
            Color(0xFFD7CCC8).copy(alpha = 0.72f),
            style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
        )

        // Đường biên giới quốc gia
        val border = Path().apply {
            moveTo(780f, 0f)
            lineTo(1020f, 210f)
            lineTo(1360f, 330f)
            lineTo(1600f, 520f)
        }
        drawPath(
            border,
            Color(0xFFEF5350),
            style = Stroke(width = 6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(32f, 14f)))
        )

        // Cột mốc biên giới
        val markers = listOf(
            Offset(860f, 75f) to "MỐC 101",
            Offset(1150f, 255f) to "MỐC 102",
            Offset(1460f, 410f) to "MỐC 103"
        )
        markers.forEach { (pos, label) ->
            drawRect(Color.White, topLeft = Offset(pos.x - 9f, pos.y - 14f), size = Size(18f, 28f))
            drawRect(Color(0xFFD32F2F), topLeft = Offset(pos.x - 9f, pos.y - 14f), size = Size(18f, 10f))
            drawContext.canvas.nativeCanvas.drawText(label, pos.x + 16f, pos.y + 6f, mapTextPaint)
        }

        drawContext.canvas.nativeCanvas.apply {
            drawText("ĐƯỜNG MÒN LỐI MỞ", 720f, 525f, mapTextPaint)
            drawText("SUỐI BIÊN GIỚI", 220f, 500f, mapTextPaint)
        }
    }

    private fun drawMilitaryGrid(scope: DrawScope) = with(scope) {
        val w = SaBanConfig.WORLD_WIDTH
        val h = SaBanConfig.WORLD_HEIGHT
        val step = 200f
        val lineColor = Color.White.copy(alpha = 0.20f)

        var x = 0f
        var col = 0
        while (x <= w) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
            if (x < w) {
                drawContext.canvas.nativeCanvas.drawText(
                    String.format("%02d", col),
                    x + 8f,
                    28f,
                    gridLabelPaint
                )
            }
            x += step
            col++
        }

        var y = 0f
        var row = 0
        while (y <= h) {
            drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
            if (y > 0f && y < h) {
                drawContext.canvas.nativeCanvas.drawText(
                    String.format("%02d", row),
                    8f,
                    y - 8f,
                    gridLabelPaint
                )
            }
            y += step
            row++
        }
    }
}
