package app.bookflow.reader.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Monoline origami boat + twin waves + birds brand mark matching BookFlow v1.6.0.
 */
@Composable
fun AppLogoMark(
    modifier: Modifier = Modifier.size(26.dp),
    tint: Color
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 64f
        val sy = size.height / 64f
        val scaleAvg = (sx + sy) * 0.5f

        val boat = Path().apply {
            moveTo(13f * sx, 28f * sy)
            lineTo(21f * sx, 36.75f * sy)

            moveTo(13f * sx, 28f * sy)
            lineTo(23.75f * sx, 32.25f * sy)
            lineTo(31f * sx, 18.5f * sy)
            lineTo(38.5f * sx, 31.25f * sy)
            lineTo(48.75f * sx, 23f * sy)

            moveTo(13f * sx, 28f * sy)
            lineTo(30.5f * sx, 38f * sy)
            moveTo(31f * sx, 18.5f * sy)
            lineTo(30.5f * sx, 38f * sy)
            lineTo(51f * sx, 24.75f * sy)
            lineTo(43.5f * sx, 37.25f * sy)
        }
        drawPath(
            path = boat,
            color = tint,
            style = Stroke(width = 2.05f * scaleAvg, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val upperWave = Path().apply {
            moveTo(5.5f * sx, 37.25f * sy)
            cubicTo(13.5f * sx, 33.5f * sy, 22f * sx, 39.75f * sy, 32f * sx, 39.75f * sy)
            cubicTo(42f * sx, 39.75f * sy, 50.5f * sx, 34.25f * sy, 58.5f * sx, 37f * sy)
        }
        drawPath(
            path = upperWave,
            color = tint.copy(alpha = 0.74f),
            style = Stroke(width = 1.8f * scaleAvg, cap = StrokeCap.Round)
        )

        val lowerWave = Path().apply {
            moveTo(5.5f * sx, 43f * sy)
            cubicTo(16.5f * sx, 37.25f * sy, 24.75f * sx, 44.75f * sy, 34.75f * sx, 43.75f * sy)
            cubicTo(44.5f * sx, 42.75f * sy, 51.75f * sx, 38.5f * sy, 58.5f * sx, 41.5f * sy)
        }
        drawPath(
            path = lowerWave,
            color = tint,
            style = Stroke(width = 2.05f * scaleAvg, cap = StrokeCap.Round)
        )

        val ripple = Path().apply {
            moveTo(22.75f * sx, 48f * sy)
            quadraticTo(32f * sx, 47f * sy, 41.25f * sx, 48f * sy)
        }
        drawPath(
            path = ripple,
            color = tint.copy(alpha = 0.44f),
            style = Stroke(width = 1.65f * scaleAvg, cap = StrokeCap.Round)
        )

        val bird1 = Path().apply {
            moveTo(44.25f * sx, 14.25f * sy)
            quadraticTo(47f * sx, 12.75f * sy, 48.75f * sx, 15f * sy)
            quadraticTo(51.25f * sx, 11.75f * sy, 55f * sx, 12.5f * sy)
        }
        drawPath(
            path = bird1,
            color = tint.copy(alpha = 0.82f),
            style = Stroke(width = 1.65f * scaleAvg, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        val bird2 = Path().apply {
            moveTo(39.25f * sx, 18f * sy)
            quadraticTo(41.5f * sx, 16.85f * sy, 43f * sx, 18.75f * sy)
            quadraticTo(45.25f * sx, 16.1f * sy, 48f * sx, 16.75f * sy)
        }
        drawPath(
            path = bird2,
            color = tint.copy(alpha = 0.66f),
            style = Stroke(width = 1.5f * scaleAvg, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun VectorGlyph(
    size: Dp,
    tint: Color,
    strokeDp: Float = 1.9f,
    drawBlock: androidx.compose.ui.graphics.drawscope.DrawScope.(u: Float, stroke: Stroke) -> Unit
) {
    Canvas(modifier = Modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val stroke = Stroke(width = strokeDp * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawBlock(u, stroke)
    }
}

@Composable
fun BfMenuIcon(tint: Color, size: Dp = 20.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4f * u, 6f * u), Offset(20f * u, 6f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 18f * u), Offset(20f * u, 18f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfBackIcon(tint: Color, size: Dp = 20.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(15f * u, 5f * u)
        lineTo(8f * u, 12f * u)
        lineTo(15f * u, 19f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfChevronLeftIcon(tint: Color, size: Dp = 18.dp) = BfBackIcon(tint, size)

@Composable
fun BfChevronRightIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(9f * u, 5f * u)
        lineTo(16f * u, 12f * u)
        lineTo(9f * u, 19f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfCloseIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfSearchIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawCircle(tint, radius = 6.5f * u, center = Offset(10.5f * u, 10.5f * u), style = s)
    drawLine(tint, Offset(15.5f * u, 15.5f * u), Offset(20f * u, 20f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfCalendarIcon(tint: Color, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    drawRoundRect(tint, Offset(3.5f * u, 5f * u), Size(17f * u, 15.5f * u), CornerRadius(3f * u), style = s)
    drawLine(tint, Offset(3.5f * u, 9.8f * u), Offset(20.5f * u, 9.8f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8f * u, 3f * u), Offset(8f * u, 6.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16f * u, 3f * u), Offset(16f * u, 6.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfImportIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(12f * u, 4f * u)
        lineTo(12f * u, 15f * u)
        moveTo(8f * u, 11f * u)
        lineTo(12f * u, 15f * u)
        lineTo(16f * u, 11f * u)
        moveTo(4f * u, 17f * u)
        lineTo(4f * u, 19.5f * u)
        lineTo(20f * u, 19.5f * u)
        lineTo(20f * u, 17f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfBookmarkIcon(tint: Color, filled: Boolean = false, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(6.5f * u, 4f * u)
        lineTo(17.5f * u, 4f * u)
        lineTo(17.5f * u, 20.5f * u)
        lineTo(12f * u, 16.5f * u)
        lineTo(6.5f * u, 20.5f * u)
        close()
    }
    if (filled) drawPath(p, tint)
    drawPath(p, tint, style = s)
}

@Composable
fun BfHeartIcon(tint: Color, filled: Boolean = false, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(12f * u, 20f * u)
        cubicTo(4f * u, 14.5f * u, 3f * u, 8.5f * u, 6.2f * u, 5.8f * u)
        cubicTo(8.5f * u, 3.8f * u, 11.2f * u, 5.2f * u, 12f * u, 7.2f * u)
        cubicTo(12.8f * u, 5.2f * u, 15.5f * u, 3.8f * u, 17.8f * u, 5.8f * u)
        cubicTo(21f * u, 8.5f * u, 20f * u, 14.5f * u, 12f * u, 20f * u)
        close()
    }
    if (filled) drawPath(p, tint)
    drawPath(p, tint, style = s)
}

@Composable
fun BfStarIcon(tint: Color, filled: Boolean = false, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(12f * u, 3.2f * u)
        lineTo(14.7f * u, 8.8f * u)
        lineTo(20.8f * u, 9.6f * u)
        lineTo(16.4f * u, 13.8f * u)
        lineTo(17.5f * u, 19.8f * u)
        lineTo(12f * u, 16.9f * u)
        lineTo(6.5f * u, 19.8f * u)
        lineTo(7.6f * u, 13.8f * u)
        lineTo(3.2f * u, 9.6f * u)
        lineTo(9.3f * u, 8.8f * u)
        close()
    }
    if (filled) drawPath(p, tint)
    drawPath(p, tint, style = s)
}

@Composable
fun BfGridIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawRoundRect(tint, Offset(4f * u, 4f * u), Size(6.5f * u, 6.5f * u), CornerRadius(1.5f * u), style = s)
    drawRoundRect(tint, Offset(13.5f * u, 4f * u), Size(6.5f * u, 6.5f * u), CornerRadius(1.5f * u), style = s)
    drawRoundRect(tint, Offset(4f * u, 13.5f * u), Size(6.5f * u, 6.5f * u), CornerRadius(1.5f * u), style = s)
    drawRoundRect(tint, Offset(13.5f * u, 13.5f * u), Size(6.5f * u, 6.5f * u), CornerRadius(1.5f * u), style = s)
}

@Composable
fun BfListIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawCircle(tint, radius = 1.1f * u, center = Offset(5f * u, 6.5f * u))
    drawCircle(tint, radius = 1.1f * u, center = Offset(5f * u, 12f * u))
    drawCircle(tint, radius = 1.1f * u, center = Offset(5f * u, 17.5f * u))
    drawLine(tint, Offset(8.5f * u, 6.5f * u), Offset(20f * u, 6.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8.5f * u, 12f * u), Offset(20f * u, 12f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8.5f * u, 17.5f * u), Offset(20f * u, 17.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfMoreIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, _ ->
    drawCircle(tint, radius = 1.5f * u, center = Offset(12f * u, 5.5f * u))
    drawCircle(tint, radius = 1.5f * u, center = Offset(12f * u, 12f * u))
    drawCircle(tint, radius = 1.5f * u, center = Offset(12f * u, 18.5f * u))
}

@Composable
fun BfContentsIcon(tint: Color, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4f * u, 6.5f * u), Offset(16f * u, 6.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 17.5f * u), Offset(14f * u, 17.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfSettingsIcon(tint: Color, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4f * u, 7f * u), Offset(20f * u, 7f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 17f * u), Offset(20f * u, 17f * u), s.width, StrokeCap.Round)
    drawCircle(tint, radius = 2.1f * u, center = Offset(9f * u, 7f * u))
    drawCircle(tint, radius = 2.1f * u, center = Offset(15.5f * u, 12f * u))
    drawCircle(tint, radius = 2.1f * u, center = Offset(10f * u, 17f * u))
}

@Composable
fun BfSunMoonIcon(tint: Color, isDark: Boolean, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    if (isDark) {
        // Sun icon to switch to Day
        drawCircle(tint, radius = 4.2f * u, center = Offset(12f * u, 12f * u), style = s)
        val rays = listOf(
            Offset(12f * u, 3f * u) to Offset(12f * u, 5.2f * u),
            Offset(12f * u, 18.8f * u) to Offset(12f * u, 21f * u),
            Offset(3f * u, 12f * u) to Offset(5.2f * u, 12f * u),
            Offset(18.8f * u, 12f * u) to Offset(21f * u, 12f * u),
            Offset(5.7f * u, 5.7f * u) to Offset(7.3f * u, 7.3f * u),
            Offset(16.7f * u, 16.7f * u) to Offset(18.3f * u, 18.3f * u),
            Offset(18.3f * u, 5.7f * u) to Offset(16.7f * u, 7.3f * u),
            Offset(7.3f * u, 16.7f * u) to Offset(5.7f * u, 18.3f * u)
        )
        rays.forEach { (a, b) -> drawLine(tint, a, b, s.width, StrokeCap.Round) }
    } else {
        // Moon icon to switch to Night
        val p = Path().apply {
            moveTo(15.5f * u, 4.5f * u)
            cubicTo(9.5f * u, 4.5f * u, 5.2f * u, 9.2f * u, 6.2f * u, 14.8f * u)
            cubicTo(7.2f * u, 19.5f * u, 12.2f * u, 21.5f * u, 17.5f * u, 19.5f * u)
            cubicTo(13.2f * u, 18.8f * u, 11.2f * u, 14.5f * u, 12.5f * u, 10.2f * u)
            cubicTo(13.2f * u, 7.8f * u, 14.5f * u, 6f * u, 15.5f * u, 4.5f * u)
            close()
        }
        drawPath(p, tint, style = s)
    }
}

@Composable
fun BfReadingModeIcon(tint: Color, isPaged: Boolean, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    if (isPaged) {
        // Open book pages
        val p = Path().apply {
            moveTo(12f * u, 6.5f * u)
            lineTo(12f * u, 19f * u)
            moveTo(4f * u, 5.5f * u)
            quadraticTo(8f * u, 5f * u, 12f * u, 6.8f * u)
            quadraticTo(16f * u, 5f * u, 20f * u, 5.5f * u)
            lineTo(20f * u, 18f * u)
            quadraticTo(16f * u, 17.5f * u, 12f * u, 19f * u)
            quadraticTo(8f * u, 17.5f * u, 4f * u, 18f * u)
            close()
        }
        drawPath(p, tint, style = s)
    } else {
        // Vertical scroll bars + arrows
        drawRoundRect(tint, Offset(5.5f * u, 4f * u), Size(13f * u, 16f * u), CornerRadius(2.5f * u), style = s)
        drawLine(tint, Offset(8.5f * u, 8.5f * u), Offset(15.5f * u, 8.5f * u), s.width, StrokeCap.Round)
        drawLine(tint, Offset(8.5f * u, 12f * u), Offset(15.5f * u, 12f * u), s.width, StrokeCap.Round)
        drawLine(tint, Offset(8.5f * u, 15.5f * u), Offset(13.5f * u, 15.5f * u), s.width, StrokeCap.Round)
    }
}

@Composable
fun BfInfoIcon(tint: Color, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    drawCircle(tint, radius = 8.5f * u, center = Offset(12f * u, 12f * u), style = s)
    drawCircle(tint, radius = 1.0f * u, center = Offset(12f * u, 8.2f * u))
    drawLine(tint, Offset(12f * u, 11.2f * u), Offset(12f * u, 16.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfPaletteIcon(tint: Color, size: Dp = 19.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(12f * u, 3.8f * u)
        cubicTo(6.8f * u, 3.8f * u, 3.8f * u, 7.8f * u, 3.8f * u, 12.2f * u)
        cubicTo(3.8f * u, 16.5f * u, 7f * u, 19.8f * u, 11.2f * u, 19.8f * u)
        cubicTo(12.8f * u, 19.8f * u, 13.6f * u, 18.6f * u, 13.1f * u, 17.1f * u)
        cubicTo(12.7f * u, 15.9f * u, 13.8f * u, 14.8f * u, 15.2f * u, 14.8f * u)
        lineTo(17.5f * u, 14.8f * u)
        cubicTo(19.6f * u, 14.8f * u, 20.5f * u, 13.1f * u, 20.2f * u, 11.2f * u)
        cubicTo(19.6f * u, 6.8f * u, 16.2f * u, 3.8f * u, 12f * u, 3.8f * u)
        close()
    }
    drawPath(p, tint, style = s)
    drawCircle(tint, radius = 1.2f * u, center = Offset(8.5f * u, 9.5f * u))
    drawCircle(tint, radius = 1.2f * u, center = Offset(12f * u, 7.6f * u))
    drawCircle(tint, radius = 1.2f * u, center = Offset(15.6f * u, 9.5f * u))
}

@Composable
fun BfTrashIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4.5f * u, 6.5f * u), Offset(19.5f * u, 6.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(9.5f * u, 4f * u), Offset(14.5f * u, 4f * u), s.width, StrokeCap.Round)
    drawRoundRect(tint, Offset(6.5f * u, 6.5f * u), Size(11f * u, 13.5f * u), CornerRadius(2f * u), style = s)
    drawLine(tint, Offset(10f * u, 10f * u), Offset(10f * u, 16.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(14f * u, 10f * u), Offset(14f * u, 16.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfCheckIcon(tint: Color, size: Dp = 16.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(5.5f * u, 12.5f * u)
        lineTo(10f * u, 17f * u)
        lineTo(18.5f * u, 7.5f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfResetIcon(tint: Color, size: Dp = 16.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(5f * u, 8f * u)
        lineTo(5f * u, 4f * u)
        moveTo(5f * u, 8f * u)
        lineTo(9f * u, 8f * u)
    }
    drawPath(p, tint, style = s)
    drawArc(
        color = tint,
        startAngle = 210f,
        sweepAngle = 290f,
        useCenter = false,
        topLeft = Offset(5f * u, 5f * u),
        size = Size(14f * u, 14f * u),
        style = s
    )
}

@Composable
fun BfSwapVertIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(8f * u, 5f * u), Offset(8f * u, 19f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(5f * u, 8f * u), Offset(8f * u, 5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(11f * u, 8f * u), Offset(8f * u, 5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16f * u, 5f * u), Offset(16f * u, 19f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(13f * u, 16f * u), Offset(16f * u, 19f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(19f * u, 16f * u), Offset(16f * u, 19f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfShuffleIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4f * u, 7f * u), Offset(19f * u, 17f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(4f * u, 17f * u), Offset(19f * u, 7f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16.5f * u, 6.2f * u), Offset(19.5f * u, 7f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16.5f * u, 17.8f * u), Offset(19.5f * u, 17f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfImageIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawRoundRect(tint, Offset(3.8f * u, 4.8f * u), Size(16.4f * u, 14.4f * u), CornerRadius(2.4f * u), style = s)
    drawCircle(tint, radius = 1.6f * u, center = Offset(8.5f * u, 9.2f * u))
    val p = Path().apply {
        moveTo(5.2f * u, 17.5f * u)
        lineTo(10.2f * u, 12.2f * u)
        lineTo(13.5f * u, 15.2f * u)
        lineTo(16.2f * u, 12.8f * u)
        lineTo(18.8f * u, 17.5f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfPlayPauseIcon(tint: Color, isPlaying: Boolean, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    if (isPlaying) {
        drawLine(tint, Offset(8.5f * u, 5.5f * u), Offset(8.5f * u, 18.5f * u), s.width * 1.4f, StrokeCap.Round)
        drawLine(tint, Offset(15.5f * u, 5.5f * u), Offset(15.5f * u, 18.5f * u), s.width * 1.4f, StrokeCap.Round)
    } else {
        val p = Path().apply {
            moveTo(7.5f * u, 5.5f * u)
            lineTo(18.5f * u, 12f * u)
            lineTo(7.5f * u, 18.5f * u)
            close()
        }
        drawPath(p, tint)
    }
}

@Composable
fun BfNoteIcon(tint: Color, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(4.5f * u, 19.5f * u)
        lineTo(8.5f * u, 18.5f * u)
        lineTo(18.5f * u, 8.5f * u)
        lineTo(15.5f * u, 5.5f * u)
        lineTo(5.5f * u, 15.5f * u)
        close()
    }
    drawPath(p, tint, style = s)
    drawLine(tint, Offset(13.5f * u, 7.5f * u), Offset(16.5f * u, 10.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfDictionaryIcon(tint: Color, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    drawRoundRect(tint, Offset(5f * u, 4f * u), Size(14f * u, 16f * u), CornerRadius(2f * u), style = s)
    drawLine(tint, Offset(8.5f * u, 4f * u), Offset(8.5f * u, 20f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(11.5f * u, 9f * u), Offset(16f * u, 9f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(11.5f * u, 13f * u), Offset(15f * u, 13f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfShareIcon(tint: Color, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    drawCircle(tint, radius = 2.2f * u, center = Offset(17.2f * u, 5.8f * u), style = s)
    drawCircle(tint, radius = 2.2f * u, center = Offset(6.8f * u, 12f * u), style = s)
    drawCircle(tint, radius = 2.2f * u, center = Offset(17.2f * u, 18.2f * u), style = s)
    drawLine(tint, Offset(8.8f * u, 10.8f * u), Offset(15.2f * u, 7f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8.8f * u, 13.2f * u), Offset(15.2f * u, 17f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfUploadIcon(tint: Color, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    val p = Path().apply {
        moveTo(12f * u, 15f * u)
        lineTo(12f * u, 4.5f * u)
        moveTo(8f * u, 8.5f * u)
        lineTo(12f * u, 4.5f * u)
        lineTo(16f * u, 8.5f * u)
        moveTo(4.5f * u, 17f * u)
        lineTo(4.5f * u, 19.5f * u)
        lineTo(19.5f * u, 19.5f * u)
        lineTo(19.5f * u, 17f * u)
    }
    drawPath(p, tint, style = s)
}

@Composable
fun BfSwapHorizIcon(tint: Color, size: Dp = 17.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(5f * u, 8.5f * u), Offset(19f * u, 8.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16f * u, 5.5f * u), Offset(19f * u, 8.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(16f * u, 11.5f * u), Offset(19f * u, 8.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(19f * u, 15.5f * u), Offset(5f * u, 15.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8f * u, 12.5f * u), Offset(5f * u, 15.5f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(8f * u, 18.5f * u), Offset(5f * u, 15.5f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfHeadphonesIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawArc(
        color = tint,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(5f * u, 5f * u),
        size = Size(14f * u, 14f * u),
        style = s
    )
    drawRoundRect(
        color = tint,
        topLeft = Offset(4f * u, 12f * u),
        size = Size(3.6f * u, 6.5f * u),
        cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
        style = s
    )
    drawRoundRect(
        color = tint,
        topLeft = Offset(16.4f * u, 12f * u),
        size = Size(3.6f * u, 6.5f * u),
        cornerRadius = CornerRadius(1.5f * u, 1.5f * u),
        style = s
    )
}

@Composable
fun BfPlusIcon(tint: Color, size: Dp = 20.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), s.width, StrokeCap.Round)
}

@Composable
fun BfSortIcon(tint: Color, size: Dp = 18.dp) = VectorGlyph(size, tint) { u, s ->
    drawLine(tint, Offset(4f * u, 7f * u), Offset(20f * u, 7f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(7f * u, 12f * u), Offset(17f * u, 12f * u), s.width, StrokeCap.Round)
    drawLine(tint, Offset(10f * u, 17f * u), Offset(14f * u, 17f * u), s.width, StrokeCap.Round)
}


