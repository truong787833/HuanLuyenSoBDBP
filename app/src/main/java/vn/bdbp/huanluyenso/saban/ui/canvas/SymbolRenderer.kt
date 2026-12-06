package vn.bdbp.huanluyenso.saban.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import vn.bdbp.huanluyenso.saban.data.SaBanConfig
import vn.bdbp.huanluyenso.saban.model.PlacedSymbol
import vn.bdbp.huanluyenso.saban.model.SymbolFaction
import vn.bdbp.huanluyenso.saban.model.TacticalArrow
import vn.bdbp.huanluyenso.saban.model.TacticalCircle
import vn.bdbp.huanluyenso.saban.model.TacticalSymbolType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object SymbolRenderer {

    private val friendlyColor = Color(0xFFD32F2F)
    private val targetColor = Color(0xFF1565C0)

    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 22f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(190, 12, 22, 14)
    }

    private val measureTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(251, 192, 45)
        textSize = 25f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    fun drawTacticalCircle(scope: DrawScope, circle: TacticalCircle, mapRealWidthMeters: Float) = with(scope) {
        val baseColor = if (circle.isFriendly) friendlyColor else targetColor
        val center = Offset(circle.centerX, circle.centerY)

        drawCircle(
            color = baseColor.copy(alpha = 0.16f),
            radius = circle.radiusWorld,
            center = center
        )
        drawCircle(
            color = baseColor,
            radius = circle.radiusWorld,
            center = center,
            style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f)))
        )

        val metersPerUnit = mapRealWidthMeters / SaBanConfig.WORLD_WIDTH
        val radiusMeters = (circle.radiusWorld * metersPerUnit).toInt()
        val text = if (circle.label.isNotBlank()) "${circle.label} (R=${radiusMeters}m)" else "R = ${radiusMeters}m"
        drawContext.canvas.nativeCanvas.drawText(
            text,
            center.x,
            center.y - circle.radiusWorld - 12f,
            measureTextPaint
        )
    }

    fun drawTacticalArrow(scope: DrawScope, arrow: TacticalArrow, progress: Float = 1f) = with(scope) {
        if (arrow.points.size < 2) return@with
        val color = if (arrow.isFriendly) friendlyColor else targetColor
        val dash = if (arrow.isDashed) PathEffect.dashPathEffect(floatArrayOf(20f, 12f)) else null

        val pts = arrow.points
        val totalSegs = pts.size - 1
        val scaled = progress.coerceIn(0f, 1f) * totalSegs
        val fullSegs = scaled.toInt()
        val frac = scaled - fullSegs

        val path = Path().apply {
            moveTo(pts[0].first, pts[0].second)
            for (i in 1..fullSegs.coerceAtMost(totalSegs)) {
                lineTo(pts[i].first, pts[i].second)
            }
            if (fullSegs < totalSegs && frac > 0.01f) {
                val pA = pts[fullSegs]
                val pB = pts[fullSegs + 1]
                lineTo(pA.first + (pB.first - pA.first) * frac, pA.second + (pB.second - pA.second) * frac)
            }
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash)
        )

        // Đầu mũi tên tại điểm cuối hiện tại
        val endIdx = fullSegs.coerceAtMost(totalSegs - 1)
        val pStart = pts[endIdx]
        val pEndRaw = pts[endIdx + 1]
        val endX = if (fullSegs < totalSegs) pStart.first + (pEndRaw.first - pStart.first) * frac else pEndRaw.first
        val endY = if (fullSegs < totalSegs) pStart.second + (pEndRaw.second - pStart.second) * frac else pEndRaw.second

        if (hypot((endX - pStart.first).toDouble(), (endY - pStart.second).toDouble()) > 6.0) {
            val angle = atan2((endY - pStart.second).toDouble(), (endX - pStart.first).toDouble())
            val headLen = 26f
            val spread = 0.48
            val headPath = Path().apply {
                moveTo(endX, endY)
                lineTo(
                    endX - headLen * cos(angle - spread).toFloat(),
                    endY - headLen * sin(angle - spread).toFloat()
                )
                lineTo(
                    endX - headLen * cos(angle + spread).toFloat(),
                    endY - headLen * sin(angle + spread).toFloat()
                )
                close()
            }
            drawPath(headPath, color)
        }
    }

    fun drawMotionTrail(scope: DrawScope, start: Offset, current: Offset, isFriendly: Boolean) = with(scope) {
        if (hypot((current.x - start.x).toDouble(), (current.y - start.y).toDouble()) < 8.0) return@with
        val color = (if (isFriendly) friendlyColor else targetColor).copy(alpha = 0.72f)
        drawLine(
            color = color,
            start = start,
            end = current,
            strokeWidth = 5f,
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
        )
    }

    fun drawSymbol(
        scope: DrawScope,
        symbol: PlacedSymbol,
        isSelected: Boolean,
        radarPulse: Float,
        symbolScale: Float = 1f
    ) = with(scope) {
        val center = Offset(symbol.x, symbol.y)
        val mainColor = if (symbol.type.faction == SymbolFaction.FRIENDLY) friendlyColor else targetColor

        scale(scaleX = symbolScale, scaleY = symbolScale, pivot = center) {
            if (isSelected) {
            drawCircle(
                color = Color(0xFFFBC02D),
                radius = 42f,
                center = center,
                style = Stroke(width = 4f)
            )
        }

        if (symbol.type == TacticalSymbolType.RADAR_POST && radarPulse > 0f) {
            drawCircle(
                color = Color(0xFFFBC02D).copy(alpha = (1f - radarPulse) * 0.55f),
                radius = 32f + radarPulse * 75f,
                center = center,
                style = Stroke(width = 3f)
            )
        }

        rotate(degrees = symbol.rotationDeg, pivot = center) {
            when (symbol.type) {
                TacticalSymbolType.BORDER_POST -> {
                    // Cờ & nhà chỉ huy
                    drawRect(
                        color = mainColor,
                        topLeft = Offset(center.x - 22f, center.y - 16f),
                        size = Size(44f, 32f)
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(center.x - 22f, center.y - 16f),
                        size = Size(44f, 32f),
                        style = Stroke(width = 3f)
                    )
                    drawLine(Color.White, Offset(center.x, center.y - 32f), Offset(center.x, center.y - 16f), strokeWidth = 3.5f)
                    val flag = Path().apply {
                        moveTo(center.x, center.y - 32f)
                        lineTo(center.x + 22f, center.y - 25f)
                        lineTo(center.x, center.y - 18f)
                        close()
                    }
                    drawPath(flag, Color(0xFFFBC02D))
                }

                TacticalSymbolType.PATROL_FOOT -> {
                    drawRect(mainColor, Offset(center.x - 24f, center.y - 16f), Size(48f, 32f))
                    drawRect(Color.White, Offset(center.x - 24f, center.y - 16f), Size(48f, 32f), style = Stroke(3f))
                    drawLine(Color.White, Offset(center.x - 22f, center.y - 14f), Offset(center.x + 22f, center.y + 14f), 2.5f)
                    drawLine(Color.White, Offset(center.x - 22f, center.y + 14f), Offset(center.x + 22f, center.y - 14f), 2.5f)
                }

                TacticalSymbolType.AMBUSH_POST -> {
                    drawArc(
                        color = mainColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(center.x - 26f, center.y - 18f),
                        size = Size(52f, 36f)
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(center.x - 26f, center.y - 18f),
                        size = Size(52f, 36f),
                        style = Stroke(3f)
                    )
                }

                TacticalSymbolType.PATROL_BOAT, TacticalSymbolType.VIOLATOR_BOAT -> {
                    val boat = Path().apply {
                        moveTo(center.x + 30f, center.y)
                        lineTo(center.x + 8f, center.y - 15f)
                        lineTo(center.x - 26f, center.y - 15f)
                        lineTo(center.x - 26f, center.y + 15f)
                        lineTo(center.x + 8f, center.y + 15f)
                        close()
                    }
                    drawPath(boat, mainColor)
                    drawPath(boat, Color.White, style = Stroke(3f))
                }

                TacticalSymbolType.RADAR_POST -> {
                    val tri = Path().apply {
                        moveTo(center.x, center.y - 24f)
                        lineTo(center.x + 22f, center.y + 18f)
                        lineTo(center.x - 22f, center.y + 18f)
                        close()
                    }
                    drawPath(tri, mainColor)
                    drawPath(tri, Color.White, style = Stroke(3f))
                    drawCircle(Color(0xFFFBC02D), 5f, Offset(center.x, center.y + 2f))
                }

                TacticalSymbolType.RESCUE_POINT, TacticalSymbolType.SMUGGLE_CACHE -> {
                    drawCircle(mainColor, 20f, center)
                    drawCircle(Color.White, 20f, center, style = Stroke(3f))
                    drawLine(Color.White, Offset(center.x - 10f, center.y), Offset(center.x + 10f, center.y), 4f)
                    drawLine(Color.White, Offset(center.x, center.y - 10f), Offset(center.x, center.y + 10f), 4f)
                }

                TacticalSymbolType.INTRUDER -> {
                    val diamond = Path().apply {
                        moveTo(center.x, center.y - 22f)
                        lineTo(center.x + 22f, center.y)
                        lineTo(center.x, center.y + 22f)
                        lineTo(center.x - 22f, center.y)
                        close()
                    }
                    drawPath(diamond, mainColor)
                    drawPath(diamond, Color.White, style = Stroke(3f))
                }
            }
        }

        // Nhãn tên ký hiệu bên dưới
        if (symbol.label.isNotBlank()) {
            val textWidth = labelTextPaint.measureText(symbol.label)
            val boxW = textWidth + 16f
            val boxY = center.y + 28f
            drawContext.canvas.nativeCanvas.apply {
                drawRoundRect(
                    center.x - boxW / 2f,
                    boxY,
                    center.x + boxW / 2f,
                    boxY + 28f,
                    8f,
                    8f,
                    labelBgPaint
                )
                drawText(symbol.label, center.x, boxY + 21f, labelTextPaint)
                }
            }
        }
    }

    fun drawMeasureRuler(
        scope: DrawScope,
        p1: Offset,
        p2: Offset,
        mapRealWidthMeters: Float
    ) = with(scope) {
        drawLine(
            color = Color(0xFFFBC02D),
            start = p1,
            end = p2,
            strokeWidth = 5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
        )
        drawCircle(Color(0xFFFBC02D), 10f, p1)
        drawCircle(Color(0xFFFBC02D), 10f, p2)

        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val distWorld = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val meters = distWorld * (mapRealWidthMeters / SaBanConfig.WORLD_WIDTH)
        val distStr = if (meters >= 1000f) {
            String.format("%.2f km", meters / 1000f)
        } else {
            "${meters.toInt()} m"
        }

        // Góc phương vị: 0° là hướng Bắc (-Y), quay thuận chiều kim đồng hồ
        var azimuth = Math.toDegrees(atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
        if (azimuth < 0f) azimuth += 360f

        val midX = (p1.x + p2.x) / 2f
        val midY = (p1.y + p2.y) / 2f - 14f
        val label = "$distStr • ${azimuth.toInt()}°"
        val tw = measureTextPaint.measureText(label) + 24f
        drawContext.canvas.nativeCanvas.apply {
            drawRoundRect(midX - tw / 2f, midY - 26f, midX + tw / 2f, midY + 8f, 10f, 10f, labelBgPaint)
            drawText(label, midX, midY, measureTextPaint)
        }
    }
}
