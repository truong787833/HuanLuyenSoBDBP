package vn.bdbp.huanluyenso.chambia.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import vn.bdbp.huanluyenso.chambia.model.ShootingGrade
import vn.bdbp.huanluyenso.chambia.model.ShootingSession
import vn.bdbp.huanluyenso.ui.theme.GradeFail
import vn.bdbp.huanluyenso.ui.theme.GradeGold
import vn.bdbp.huanluyenso.ui.theme.GradePass
import vn.bdbp.huanluyenso.ui.theme.GradeSilver
import vn.bdbp.huanluyenso.ui.theme.MilitaryGreen

@Composable
fun ProgressChart(
    sessionsNewestFirst: List<ShootingSession>,
    modifier: Modifier = Modifier
) {
    val chronological = sessionsNewestFirst.sortedBy { it.timestampMillis }.takeLast(12)
    val labelPaint = Paint().apply {
        color = android.graphics.Color.DKGRAY
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        isAntiAlias = true
    }
    val axisPaint = Paint().apply {
        color = android.graphics.Color.GRAY
        textSize = 21f
        textAlign = Paint.Align.RIGHT
        isAntiAlias = true
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val leftPad = 62f
        val rightPad = 28f
        val topPad = 24f
        val bottomPad = 36f
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(10f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

        // Threshold lines (83% Giỏi, 66% Khá, 50% Đạt)
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        listOf(
            100 to "100%",
            83 to "Giỏi",
            66 to "Khá",
            50 to "Đạt",
            0 to "0%"
        ).forEach { (pct, text) ->
            val y = topPad + chartH * (1f - pct / 100f)
            drawLine(
                color = Color(0xFFB0BEC5).copy(alpha = 0.65f),
                start = Offset(leftPad, y),
                end = Offset(leftPad + chartW, y),
                strokeWidth = 2f,
                pathEffect = if (pct in 1..99) dash else null
            )
            drawContext.canvas.nativeCanvas.drawText(text, leftPad - 8f, y + 7f, axisPaint)
        }

        if (chronological.isEmpty()) return@Canvas

        val pts = chronological.mapIndexed { idx, s ->
            val pct = ((s.totalScore.toFloat() / s.maxScore.coerceAtLeast(1)) * 100f).coerceIn(0f, 100f)
            val x = if (chronological.size == 1) {
                leftPad + chartW / 2f
            } else {
                leftPad + (idx.toFloat() / (chronological.size - 1)) * chartW
            }
            val y = topPad + chartH * (1f - pct / 100f)
            Triple(Offset(x, y), s, pct.toInt())
        }

        if (pts.size >= 2) {
            val path = Path().apply {
                moveTo(pts.first().first.x, pts.first().first.y)
                pts.drop(1).forEach { lineTo(it.first.x, it.first.y) }
            }
            drawPath(
                path = path,
                color = MilitaryGreen,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )
        }

        pts.forEachIndexed { idx, (pos, ses, _) ->
            val dotColor = when (ses.grade) {
                ShootingGrade.GIOI -> GradeGold
                ShootingGrade.KHA -> GradeSilver
                ShootingGrade.DAT -> GradePass
                ShootingGrade.KHONG_DAT -> GradeFail
            }
            drawCircle(Color.White, radius = 12f, center = pos)
            drawCircle(dotColor, radius = 9f, center = pos)
            drawContext.canvas.nativeCanvas.drawText(
                "${ses.totalScore}/${ses.maxScore}",
                pos.x,
                pos.y - 16f,
                labelPaint
            )
            drawContext.canvas.nativeCanvas.drawText(
                "L${idx + 1}",
                pos.x,
                topPad + chartH + 26f,
                labelPaint
            )
        }
    }
}
