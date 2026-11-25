package com.skillcircle.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skillcircle.theme.SkillCircleColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HamburgerMenuIcon(
    tint: Color = Color.White,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.height * 0.10f
        val left = this.size.width * 0.12f
        drawLine(
            color = tint,
            start = Offset(left, this.size.height * 0.24f),
            end = Offset(this.size.width * 0.88f, this.size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(left, this.size.height * 0.50f),
            end = Offset(this.size.width * 0.88f, this.size.height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(left, this.size.height * 0.76f),
            end = Offset(this.size.width * 0.62f, this.size.height * 0.76f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SearchLensIcon(
    tint: Color = Color.White,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val cx = w * 0.42f
        val cy = h * 0.42f
        val r = w * 0.29f
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        // Subtle inner highlight arc matching Figma
        drawArc(
            color = tint,
            startAngle = 215f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(cx - r * 0.55f, cy - r * 0.55f),
            size = Size(r * 1.1f, r * 1.1f),
            style = Stroke(width = stroke * 0.75f, cap = StrokeCap.Round)
        )
        drawLine(
            color = tint,
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(w * 0.88f, h * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CrownBadgeIcon(
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val bodyPath = Path().apply {
            moveTo(w * 0.14f, h * 0.76f)
            lineTo(w * 0.08f, h * 0.34f)
            lineTo(w * 0.33f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.22f)
            lineTo(w * 0.67f, h * 0.54f)
            lineTo(w * 0.92f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.76f)
            close()
        }
        drawPath(bodyPath, color = SkillCircleColors.CoralOrange)
        // Base band
        drawRoundRect(
            color = Color(0xFFFFD015),
            topLeft = Offset(w * 0.14f, h * 0.72f),
            size = Size(w * 0.72f, h * 0.12f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Three crown tip gems
        drawCircle(Color(0xFFFFD60A), radius = w * 0.065f, center = Offset(w * 0.09f, h * 0.30f))
        drawCircle(Color(0xFFFFD60A), radius = w * 0.078f, center = Offset(w * 0.50f, h * 0.19f))
        drawCircle(Color(0xFFFFD60A), radius = w * 0.065f, center = Offset(w * 0.91f, h * 0.30f))
    }
}

@Composable
fun BackArrowIcon(
    tint: Color = Color.White,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawLine(
            color = tint,
            start = Offset(w * 0.82f, h * 0.50f),
            end = Offset(w * 0.18f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.44f, h * 0.24f)
            lineTo(w * 0.16f, h * 0.50f)
            lineTo(w * 0.44f, h * 0.76f)
        }
        drawPath(head, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ForwardArrowIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.82f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val head = Path().apply {
            moveTo(w * 0.56f, h * 0.24f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.56f, h * 0.76f)
        }
        drawPath(head, color = tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun HomeNavIcon(
    tint: Color = Color.White,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val house = Path().apply {
            moveTo(w * 0.16f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.44f)
            lineTo(w * 0.84f, h * 0.80f)
            quadraticTo(w * 0.84f, h * 0.86f, w * 0.78f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f)
            quadraticTo(w * 0.16f, h * 0.86f, w * 0.16f, h * 0.80f)
            close()
        }
        drawPath(house, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.62f),
            end = Offset(w * 0.50f, h * 0.75f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun StarNavIcon(
    tint: Color = Color.White,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f + h * 0.02f
        val outerR = w * 0.40f
        val innerR = w * 0.18f
        val path = Path()
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = tint, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
    }
}

@Composable
fun SwapArrowsIcon(
    tint: Color = Color.White,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.08f
        // Top arrow ->
        drawLine(tint, Offset(w * 0.16f, h * 0.34f), Offset(w * 0.84f, h * 0.34f), stroke, StrokeCap.Round)
        val topHead = Path().apply {
            moveTo(w * 0.66f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.34f)
            lineTo(w * 0.66f, h * 0.50f)
        }
        drawPath(topHead, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Bottom arrow <-
        drawLine(tint, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.84f, h * 0.66f), stroke, StrokeCap.Round)
        val botHead = Path().apply {
            moveTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.16f, h * 0.66f)
            lineTo(w * 0.34f, h * 0.82f)
        }
        drawPath(botHead, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun PersonNavIcon(
    tint: Color = Color.White,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        drawCircle(
            color = tint,
            radius = w * 0.18f,
            center = Offset(w * 0.50f, h * 0.32f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.56f),
            size = Size(w * 0.68f, h * 0.56f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun HeartOutlineIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.14f, h * 0.62f, w * 0.08f, h * 0.30f, w * 0.28f, h * 0.18f)
            cubicTo(w * 0.40f, h * 0.11f, w * 0.50f, h * 0.22f, w * 0.50f, h * 0.28f)
            cubicTo(w * 0.50f, h * 0.22f, w * 0.60f, h * 0.11f, w * 0.72f, h * 0.18f)
            cubicTo(w * 0.92f, h * 0.30f, w * 0.86f, h * 0.62f, w * 0.50f, h * 0.84f)
            close()
        }
        drawPath(p, color = tint, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
    }
}

@Composable
fun ChatBubbleOutlineIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val p = Path().apply {
            moveTo(w * 0.16f, h * 0.20f)
            lineTo(w * 0.84f, h * 0.20f)
            quadraticTo(w * 0.90f, h * 0.20f, w * 0.90f, h * 0.28f)
            lineTo(w * 0.90f, h * 0.66f)
            quadraticTo(w * 0.90f, h * 0.74f, w * 0.82f, h * 0.74f)
            lineTo(w * 0.40f, h * 0.74f)
            lineTo(w * 0.20f, h * 0.88f)
            lineTo(w * 0.20f, h * 0.74f)
            lineTo(w * 0.16f, h * 0.74f)
            quadraticTo(w * 0.10f, h * 0.74f, w * 0.10f, h * 0.66f)
            lineTo(w * 0.10f, h * 0.28f)
            quadraticTo(w * 0.10f, h * 0.20f, w * 0.16f, h * 0.20f)
            close()
        }
        drawPath(p, color = tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.28f, h * 0.40f), Offset(w * 0.72f, h * 0.40f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.28f, h * 0.56f), Offset(w * 0.58f, h * 0.56f), stroke, StrokeCap.Round)
    }
}

@Composable
fun BookmarkRibbonIcon(
    filled: Boolean,
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.86f)
            lineTo(w * 0.50f, h * 0.68f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        if (filled) {
            drawPath(p, color = tint)
        } else {
            drawPath(p, color = tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun MicIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.14f),
            size = Size(w * 0.28f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = stroke)
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.34f),
            size = Size(w * 0.52f, h * 0.38f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.72f), Offset(w * 0.50f, h * 0.88f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.88f), Offset(w * 0.66f, h * 0.88f), stroke, StrokeCap.Round)
    }
}

@Composable
fun FilterFunnelIcon(
    tint: Color = SkillCircleColors.EspressoButton,
    size: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.12f, h * 0.18f)
            lineTo(w * 0.88f, h * 0.18f)
            lineTo(w * 0.58f, h * 0.54f)
            lineTo(w * 0.58f, h * 0.84f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.42f, h * 0.54f)
            close()
        }
        drawPath(p, color = tint, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
    }
}

@Composable
fun ExclamationHexIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.42f
        val p = Path()
        for (i in 0 until 6) {
            val ang = (i * 60.0 - 90.0) * PI / 180.0
            val px = cx + (r * cos(ang)).toFloat()
            val py = cy + (r * sin(ang)).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        drawPath(p, color = tint, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
        drawLine(tint, Offset(cx, h * 0.30f), Offset(cx, h * 0.55f), w * 0.10f, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.055f, center = Offset(cx, h * 0.69f))
    }
}

@Composable
fun StopwatchIcon(
    tint: Color = SkillCircleColors.BorderYellow,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawLine(tint, Offset(w * 0.38f, h * 0.10f), Offset(w * 0.62f, h * 0.10f), w * 0.10f, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.36f, center = Offset(w * 0.50f, h * 0.56f))
        drawLine(
            color = Color.White,
            start = Offset(w * 0.50f, h * 0.36f),
            end = Offset(w * 0.50f, h * 0.56f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun CrosshairGpsIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
        drawLine(tint, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.22f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.78f), Offset(w * 0.5f, h * 0.92f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.08f, h * 0.5f), Offset(w * 0.22f, h * 0.5f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.5f), Offset(w * 0.92f, h * 0.5f), stroke, StrokeCap.Round)
    }
}

@Composable
fun UploadTrayIcon(
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.075f
        drawLine(tint, Offset(w * 0.5f, h * 0.16f), Offset(w * 0.5f, h * 0.66f), stroke, StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(w * 0.30f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.70f, h * 0.36f)
        }
        drawPath(arrow, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        val tray = Path().apply {
            moveTo(w * 0.18f, h * 0.58f)
            lineTo(w * 0.18f, h * 0.80f)
            quadraticTo(w * 0.18f, h * 0.86f, w * 0.26f, h * 0.86f)
            lineTo(w * 0.74f, h * 0.86f)
            quadraticTo(w * 0.82f, h * 0.86f, w * 0.82f, h * 0.80f)
            lineTo(w * 0.82f, h * 0.58f)
        }
        drawPath(tray, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun EyePasswordIcon(
    visible: Boolean,
    tint: Color = SkillCircleColors.InkBlack,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        val eye = Path().apply {
            moveTo(w * 0.10f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.16f, w * 0.90f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.84f, w * 0.10f, h * 0.50f)
            close()
        }
        drawPath(eye, tint, style = Stroke(width = stroke, join = StrokeJoin.Round))
        drawCircle(tint, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.50f))
        if (!visible) {
            drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun PaperclipIcon(
    tint: Color = SkillCircleColors.MutedGrayText,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.085f
        val path = Path().apply {
            moveTo(w * 0.74f, h * 0.28f)
            lineTo(w * 0.34f, h * 0.68f)
            cubicTo(w * 0.20f, h * 0.82f, w * 0.42f, h * 0.94f, w * 0.56f, h * 0.80f)
            lineTo(w * 0.82f, h * 0.54f)
            cubicTo(w * 0.96f, h * 0.40f, w * 0.76f, h * 0.18f, w * 0.60f, h * 0.34f)
            lineTo(w * 0.28f, h * 0.66f)
        }
        drawPath(path, tint, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun GearIcon(
    tint: Color = SkillCircleColors.BorderYellow,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val cx = w / 2f
        val cy = w / 2f
        val stroke = w * 0.10f
        drawCircle(tint, radius = w * 0.26f, center = Offset(cx, cy), style = Stroke(stroke))
        drawCircle(tint, radius = w * 0.09f, center = Offset(cx, cy))
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            val p1 = Offset(cx + (w * 0.30f * cos(a)).toFloat(), cy + (w * 0.30f * sin(a)).toFloat())
            val p2 = Offset(cx + (w * 0.42f * cos(a)).toFloat(), cy + (w * 0.42f * sin(a)).toFloat())
            drawLine(tint, p1, p2, stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Float,
    starSize: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Row(modifier = modifier) {
        for (i in 1..5) {
            val filled = rating >= i - 0.3f
            Canvas(modifier = Modifier.size(starSize)) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val outerR = w * 0.46f
                val innerR = w * 0.20f
                val p = Path()
                for (k in 0 until 10) {
                    val ang = (-90.0 + k * 36.0) * PI / 180.0
                    val r = if (k % 2 == 0) outerR else innerR
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (k == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(
                    p,
                    color = if (filled) SkillCircleColors.StarAmber else Color(0xFF4D4D4D)
                )
            }
        }
    }
}
