package vn.bdbp.huanluyenso.chambia.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import vn.bdbp.huanluyenso.chambia.data.ChamBiaConfig
import vn.bdbp.huanluyenso.chambia.engine.ShootingAnalyzer
import vn.bdbp.huanluyenso.chambia.model.BulletHole
import vn.bdbp.huanluyenso.chambia.model.DiagnosisResult
import vn.bdbp.huanluyenso.chambia.model.TargetType
import kotlin.math.roundToInt

object TargetRenderer {

    private val ringTextPaintLight = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val ringTextPaintDark = Paint().apply {
        color = android.graphics.Color.rgb(30, 35, 30)
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    private val shotNumberPaint = Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 20f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }

    fun drawTarget(
        scope: DrawScope,
        targetType: TargetType,
        shots: List<BulletHole>,
        diagnosis: DiagnosisResult?,
        holeScale: Float = 1f,
        targetBitmaps: Map<TargetType, ImageBitmap> = emptyMap()
    ) = with(scope) {
        when (targetType) {
            TargetType.BIA_K54 -> drawBiaK54(this, targetType)
            else -> drawPhotoTarget(this, targetType, targetBitmaps[targetType])
        }

        // Draw cluster circle & MPI if available
        if (diagnosis != null && shots.isNotEmpty()) {
            val mpi = Offset(diagnosis.mpiX, diagnosis.mpiY)
            if (shots.size >= 2) {
                drawCircle(
                    color = Color(0xFFFF9800).copy(alpha = 0.16f),
                    radius = diagnosis.clusterRadiusWorld,
                    center = mpi
                )
                drawCircle(
                    color = Color(0xFFFF9800),
                    radius = diagnosis.clusterRadiusWorld,
                    center = mpi,
                    style = Stroke(
                        width = 4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
            val cross = 18f * holeScale
            drawLine(Color(0xFFFF6D00), Offset(mpi.x - cross, mpi.y), Offset(mpi.x + cross, mpi.y), strokeWidth = 5f * holeScale)
            drawLine(Color(0xFFFF6D00), Offset(mpi.x, mpi.y - cross), Offset(mpi.x, mpi.y + cross), strokeWidth = 5f * holeScale)
            drawCircle(Color(0xFFFF6D00), radius = 6f * holeScale, center = mpi)
        }

        // Draw bullet holes
        shots.forEachIndexed { idx, hole ->
            val center = Offset(hole.x, hole.y)
            scale(scaleX = holeScale, scaleY = holeScale, pivot = center) {
                drawCircle(color = Color.White, radius = 19f, center = center)
                val fillCol = if (hole.score > 0) Color(0xFFD32F2F) else Color(0xFF455A64)
                drawCircle(color = fillCol, radius = 15f, center = center)
                drawContext.canvas.nativeCanvas.drawText(
                    "${idx + 1}",
                    center.x,
                    center.y + 7f,
                    shotNumberPaint
                )
            }
        }
    }

    private fun drawPhotoTarget(
        scope: DrawScope,
        targetType: TargetType,
        bitmap: ImageBitmap?
    ) = with(scope) {
        drawRect(Color(0xFFEAF0E8), topLeft = Offset.Zero, size = Size(ChamBiaConfig.CANVAS_SIZE, ChamBiaConfig.CANVAS_SIZE))
        val rect = ShootingAnalyzer.getTargetImageRect(targetType)
        if (bitmap != null) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
                dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt())
            )
        } else {
            drawRect(
                color = Color(0xFF28422B),
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width, rect.height)
            )
        }
        drawRect(
            color = Color(0xFF1B5E20).copy(alpha = 0.55f),
            topLeft = Offset(rect.left, rect.top),
            size = Size(rect.width, rect.height),
            style = Stroke(width = 3f)
        )

        // Subtle bullseye guide rings (5cm, 10cm, 15cm)
        val pxPerCm = 1f / ShootingAnalyzer.cmPerWorldUnit(targetType)
        val center = Offset(targetType.bullseyeX, targetType.bullseyeY)
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        listOf(5f, 10f, 15f).forEach { cm ->
            drawCircle(
                color = Color(0xFFFBC02D).copy(alpha = 0.55f),
                radius = cm * pxPerCm,
                center = center,
                style = Stroke(width = 2f, pathEffect = dash)
            )
        }
        drawCircle(color = Color(0xFFFBC02D), radius = 6f, center = center)
    }

    private fun drawBia4(scope: DrawScope, t: TargetType) = with(scope) {
        drawRect(Color(0xFFDDE7D8), topLeft = Offset.Zero, size = Size(ChamBiaConfig.CANVAS_SIZE, ChamBiaConfig.CANVAS_SIZE))
        val silColor = Color(0xFF28422B)
        drawRoundRect(
            color = silColor,
            topLeft = Offset(410f, 110f),
            size = Size(180f, 195f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(45f, 45f)
        )
        drawRoundRect(
            color = silColor,
            topLeft = Offset(140f, 290f),
            size = Size(720f, 640f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(80f, 80f)
        )

        val center = Offset(t.bullseyeX, t.bullseyeY)
        val rings = listOf(72f to "10", 140f to "9", 210f to "8", 280f to "7", 350f to "6")
        rings.forEach { (r, label) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = r,
                center = center,
                style = Stroke(width = 3f)
            )
            if (label != "10") {
                val prevR = rings[rings.indexOfFirst { it.second == label } - 1].first
                val midR = (r + prevR) / 2f
                drawContext.canvas.nativeCanvas.drawText(label, center.x, center.y - midR + 8f, ringTextPaintLight)
                drawContext.canvas.nativeCanvas.drawText(label, center.x, center.y + midR + 8f, ringTextPaintLight)
                drawContext.canvas.nativeCanvas.drawText(label, center.x - midR, center.y + 8f, ringTextPaintLight)
                drawContext.canvas.nativeCanvas.drawText(label, center.x + midR, center.y + 8f, ringTextPaintLight)
            }
        }
        drawCircle(color = Color(0xFFFBC02D), radius = 8f, center = center)
        drawContext.canvas.nativeCanvas.drawText("10", center.x, center.y - 32f, ringTextPaintLight)
        drawContext.canvas.nativeCanvas.drawText("5", 210f, 870f, ringTextPaintLight)
        drawContext.canvas.nativeCanvas.drawText("5", 790f, 870f, ringTextPaintLight)
    }

    private fun drawBiaK54(scope: DrawScope, t: TargetType) = with(scope) {
        drawRect(Color(0xFFF6F4E8), topLeft = Offset.Zero, size = Size(ChamBiaConfig.CANVAS_SIZE, ChamBiaConfig.CANVAS_SIZE))
        val center = Offset(t.bullseyeX, t.bullseyeY)
        val ringWidth = 43f
        drawCircle(color = Color(0xFF1E241F), radius = ringWidth * 4f, center = center)

        for (ring in 1..10) {
            val r = (11 - ring) * ringWidth
            val isDarkZone = ring >= 7
            val lineCol = if (isDarkZone) Color.White.copy(alpha = 0.8f) else Color(0xFF2B332C)
            drawCircle(color = lineCol, radius = r, center = center, style = Stroke(width = 2.5f))

            if (ring < 10) {
                val textR = r - ringWidth / 2f
                val txtPaint = if (isDarkZone) ringTextPaintLight else ringTextPaintDark
                drawContext.canvas.nativeCanvas.drawText("$ring", center.x, center.y - textR + 8f, txtPaint)
                drawContext.canvas.nativeCanvas.drawText("$ring", center.x, center.y + textR + 8f, txtPaint)
                drawContext.canvas.nativeCanvas.drawText("$ring", center.x - textR, center.y + 8f, txtPaint)
                drawContext.canvas.nativeCanvas.drawText("$ring", center.x + textR, center.y + 8f, txtPaint)
            }
        }
        drawCircle(color = Color(0xFFFBC02D), radius = 7f, center = center)
    }
}
