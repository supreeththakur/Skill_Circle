package com.skillcircle.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skillcircle.theme.SkillCircleColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interlocking SkillCircle mark matching the Figma vector geometry.
 */
@Composable
fun SkillCircleLogoMark(
    size: Dp = 28.dp,
    primaryColor: Color = SkillCircleColors.Ink,
    accentColor: Color = SkillCircleColors.Accent,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.175f
        val r = this.size.minDimension * 0.36f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val topCenter = Offset(cx, cy - r * 0.25f)
        val botCenter = Offset(cx, cy + r * 0.25f)
        drawArc(
            color = primaryColor,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(topCenter.x - r, topCenter.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = accentColor,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(botCenter.x - r, botCenter.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
    }
}

private fun DrawScope.strokeStyle(widthFactor: Float = 0.08f): Stroke = Stroke(
    width = size.minDimension * widthFactor,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round
)

@Composable
fun ChevronBackIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.625f, h * 0.25f)
            lineTo(w * 0.375f, h * 0.50f)
            lineTo(w * 0.625f, h * 0.75f)
        }
        drawPath(p, tint, style = strokeStyle(0.085f))
    }
}

@Composable
fun ChevronRightIcon(
    tint: Color = SkillCircleColors.Faint,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.375f, h * 0.25f)
            lineTo(w * 0.625f, h * 0.50f)
            lineTo(w * 0.375f, h * 0.75f)
        }
        drawPath(p, tint, style = strokeStyle(0.09f))
    }
}

@Composable
fun SearchLensIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val s = strokeStyle(0.085f)
        drawCircle(tint, radius = w * 0.29f, center = Offset(w * 0.45f, w * 0.45f), style = s)
        drawLine(tint, Offset(w * 0.67f, w * 0.67f), Offset(w * 0.84f, w * 0.84f), s.width, StrokeCap.Round)
    }
}

@Composable
fun BellIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val body = Path().apply {
            moveTo(w * 0.25f, h * 0.36f)
            cubicTo(w * 0.25f, h * 0.14f, w * 0.75f, h * 0.14f, w * 0.75f, h * 0.36f)
            cubicTo(w * 0.75f, h * 0.56f, w * 0.86f, h * 0.68f, w * 0.86f, h * 0.71f)
            lineTo(w * 0.14f, h * 0.71f)
            cubicTo(w * 0.14f, h * 0.68f, w * 0.25f, h * 0.56f, w * 0.25f, h * 0.36f)
            close()
        }
        drawPath(body, tint, style = s)
        drawArc(
            color = tint,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.40f, h * 0.74f),
            size = Size(w * 0.20f, h * 0.14f),
            style = s
        )
    }
}

@Composable
fun HomeNavIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.082f)
        val house = Path().apply {
            moveTo(w * 0.13f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.87f, h * 0.44f)
            lineTo(w * 0.87f, h * 0.83f)
            quadraticTo(w * 0.87f, h * 0.87f, w * 0.82f, h * 0.87f)
            lineTo(w * 0.62f, h * 0.87f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.38f, h * 0.87f)
            lineTo(w * 0.18f, h * 0.87f)
            quadraticTo(w * 0.13f, h * 0.87f, w * 0.13f, h * 0.83f)
            close()
        }
        drawPath(house, tint, style = s)
    }
}

@Composable
fun SwapArrowsIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.082f)
        drawLine(tint, Offset(w * 0.13f, h * 0.33f), Offset(w * 0.72f, h * 0.33f), s.width, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.30f, h * 0.17f)
                lineTo(w * 0.13f, h * 0.33f)
                lineTo(w * 0.30f, h * 0.50f)
            },
            tint,
            style = s
        )
        drawLine(tint, Offset(w * 0.28f, h * 0.67f), Offset(w * 0.87f, h * 0.67f), s.width, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.70f, h * 0.50f)
                lineTo(w * 0.87f, h * 0.67f)
                lineTo(w * 0.70f, h * 0.83f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun ChatBubbleOutlineIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.082f)
        val p = Path().apply {
            moveTo(w * 0.86f, h * 0.50f)
            cubicTo(w * 0.86f, h * 0.70f, w * 0.70f, h * 0.84f, w * 0.49f, h * 0.84f)
            lineTo(w * 0.36f, h * 0.81f)
            lineTo(w * 0.15f, h * 0.85f)
            lineTo(w * 0.19f, h * 0.66f)
            cubicTo(w * 0.14f, h * 0.59f, w * 0.14f, h * 0.40f, w * 0.22f, h * 0.28f)
            cubicTo(w * 0.34f, h * 0.12f, w * 0.66f, h * 0.12f, w * 0.78f, h * 0.28f)
            cubicTo(w * 0.84f, h * 0.35f, w * 0.86f, h * 0.42f, w * 0.86f, h * 0.50f)
            close()
        }
        drawPath(p, tint, style = s)
    }
}

@Composable
fun PersonNavIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.082f)
        drawCircle(tint, radius = w * 0.17f, center = Offset(w * 0.50f, h * 0.33f), style = s)
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(w * 0.17f, h * 0.56f),
            size = Size(w * 0.66f, h * 0.56f),
            style = s
        )
    }
}

@Composable
fun UsersGroupIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.082f)
        drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.38f, h * 0.34f), style = s)
        drawArc(
            color = tint,
            startAngle = 195f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.56f),
            size = Size(w * 0.58f, h * 0.56f),
            style = s
        )
        drawArc(
            color = tint,
            startAngle = -65f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.54f, h * 0.18f),
            size = Size(w * 0.24f, h * 0.30f),
            style = s
        )
        drawArc(
            color = tint,
            startAngle = -75f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(w * 0.58f, h * 0.58f),
            size = Size(w * 0.34f, h * 0.50f),
            style = s
        )
    }
}

@Composable
fun BookmarkRibbonIcon(
    filled: Boolean,
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.25f, h * 0.14f)
            lineTo(w * 0.75f, h * 0.14f)
            lineTo(w * 0.75f, h * 0.86f)
            lineTo(w * 0.50f, h * 0.69f)
            lineTo(w * 0.25f, h * 0.86f)
            close()
        }
        if (filled) drawPath(p, tint)
        drawPath(p, tint, style = strokeStyle(0.085f))
    }
}

@Composable
fun MicIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.375f, h * 0.10f),
            size = Size(w * 0.25f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.125f, w * 0.125f),
            style = s
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.21f, h * 0.26f),
            size = Size(w * 0.58f, h * 0.46f),
            style = s
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.74f), Offset(w * 0.50f, h * 0.90f), s.width, StrokeCap.Round)
    }
}

@Composable
fun FilterSlidersIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f).width
        drawLine(tint, Offset(w * 0.17f, h * 0.26f), Offset(w * 0.83f, h * 0.26f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.29f, h * 0.50f), Offset(w * 0.71f, h * 0.50f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.41f, h * 0.74f), Offset(w * 0.59f, h * 0.74f), s, StrokeCap.Round)
    }
}

@Composable
fun MailIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.11f, h * 0.19f),
            size = Size(w * 0.78f, h * 0.62f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = s
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.13f, h * 0.30f)
                lineTo(w * 0.50f, h * 0.54f)
                lineTo(w * 0.87f, h * 0.30f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun LockIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.17f, h * 0.46f),
            size = Size(w * 0.66f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = s
        )
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.33f, h * 0.14f),
            size = Size(w * 0.34f, h * 0.36f),
            style = s
        )
        drawLine(tint, Offset(w * 0.33f, h * 0.32f), Offset(w * 0.33f, h * 0.46f), s.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.67f, h * 0.32f), Offset(w * 0.67f, h * 0.46f), s.width, StrokeCap.Round)
    }
}

@Composable
fun EyePasswordIcon(
    visible: Boolean,
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val eye = Path().apply {
            moveTo(w * 0.09f, h * 0.50f)
            cubicTo(w * 0.24f, h * 0.21f, w * 0.76f, h * 0.21f, w * 0.91f, h * 0.50f)
            cubicTo(w * 0.76f, h * 0.79f, w * 0.24f, h * 0.79f, w * 0.09f, h * 0.50f)
            close()
        }
        drawPath(eye, tint, style = s)
        drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.50f), style = s)
        if (!visible) {
            drawLine(tint, Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.18f), s.width, StrokeCap.Round)
        }
    }
}

@Composable
fun CheckIcon(
    tint: Color = Color.White,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            lineTo(w * 0.40f, h * 0.73f)
            lineTo(w * 0.83f, h * 0.27f)
        }
        drawPath(p, tint, style = strokeStyle(0.11f))
    }
}

@Composable
fun CloseXIcon(
    tint: Color = SkillCircleColors.Faint,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val s = strokeStyle(0.105f).width
        drawLine(tint, Offset(w * 0.25f, w * 0.25f), Offset(w * 0.75f, w * 0.75f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.75f, w * 0.25f), Offset(w * 0.25f, w * 0.75f), s, StrokeCap.Round)
    }
}

@Composable
fun PlusIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val s = strokeStyle(0.088f).width
        drawLine(tint, Offset(w * 0.50f, w * 0.21f), Offset(w * 0.50f, w * 0.79f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.21f, w * 0.50f), Offset(w * 0.79f, w * 0.50f), s, StrokeCap.Round)
    }
}

@Composable
fun MoreDotsIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val r = w * 0.068f
        drawCircle(tint, r, Offset(w * 0.22f, w * 0.50f))
        drawCircle(tint, r, Offset(w * 0.50f, w * 0.50f))
        drawCircle(tint, r, Offset(w * 0.78f, w * 0.50f))
    }
}

@Composable
fun SendPlaneIcon(
    tint: Color = Color.White,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val p = Path().apply {
            moveTo(w * 0.90f, h * 0.10f)
            lineTo(w * 0.62f, h * 0.90f)
            lineTo(w * 0.45f, h * 0.55f)
            lineTo(w * 0.10f, h * 0.38f)
            close()
        }
        drawPath(p, tint, style = s)
        drawLine(tint, Offset(w * 0.90f, h * 0.10f), Offset(w * 0.45f, h * 0.55f), s.width, StrokeCap.Round)
    }
}

@Composable
fun PaperclipIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val path = Path().apply {
            moveTo(w * 0.84f, h * 0.47f)
            lineTo(w * 0.48f, h * 0.83f)
            cubicTo(w * 0.34f, h * 0.97f, w * 0.12f, h * 0.75f, w * 0.26f, h * 0.61f)
            lineTo(w * 0.60f, h * 0.27f)
            cubicTo(w * 0.72f, h * 0.15f, w * 0.87f, h * 0.30f, w * 0.75f, h * 0.42f)
            lineTo(w * 0.41f, h * 0.76f)
        }
        drawPath(path, tint, style = s)
    }
}

@Composable
fun VideoCamIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.25f),
            size = Size(w * 0.58f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = s
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.66f, h * 0.42f)
                lineTo(w * 0.92f, h * 0.27f)
                lineTo(w * 0.92f, h * 0.73f)
                lineTo(w * 0.66f, h * 0.58f)
                close()
            },
            tint,
            style = s
        )
    }
}

@Composable
fun CalendarIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.13f, h * 0.17f),
            size = Size(w * 0.74f, h * 0.70f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = s
        )
        drawLine(tint, Offset(w * 0.34f, h * 0.09f), Offset(w * 0.34f, h * 0.25f), s.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.09f), Offset(w * 0.66f, h * 0.25f), s.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.13f, h * 0.42f), Offset(w * 0.87f, h * 0.42f), s.width, StrokeCap.Round)
    }
}

@Composable
fun MapPinIcon(
    tint: Color = SkillCircleColors.Secondary,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.088f)
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.88f)
            cubicTo(w * 0.24f, h * 0.64f, w * 0.20f, h * 0.48f, w * 0.20f, h * 0.40f)
            cubicTo(w * 0.20f, h * 0.22f, w * 0.34f, h * 0.11f, w * 0.50f, h * 0.11f)
            cubicTo(w * 0.66f, h * 0.11f, w * 0.80f, h * 0.22f, w * 0.80f, h * 0.40f)
            cubicTo(w * 0.80f, h * 0.48f, w * 0.76f, h * 0.64f, w * 0.50f, h * 0.88f)
            close()
        }
        drawPath(p, tint, style = s)
        drawCircle(tint, radius = w * 0.105f, center = Offset(w * 0.50f, h * 0.41f), style = s)
    }
}

@Composable
fun TrendingUpIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.088f)
        drawPath(
            Path().apply {
                moveTo(w * 0.12f, h * 0.70f)
                lineTo(w * 0.38f, h * 0.45f)
                lineTo(w * 0.55f, h * 0.62f)
                lineTo(w * 0.88f, h * 0.29f)
            },
            tint,
            style = s
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.63f, h * 0.29f)
                lineTo(w * 0.88f, h * 0.29f)
                lineTo(w * 0.88f, h * 0.54f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun BookSkillIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val p = Path().apply {
            moveTo(w * 0.17f, h * 0.18f)
            quadraticTo(w * 0.17f, h * 0.08f, w * 0.28f, h * 0.08f)
            lineTo(w * 0.83f, h * 0.08f)
            lineTo(w * 0.83f, h * 0.79f)
            lineTo(w * 0.28f, h * 0.79f)
            quadraticTo(w * 0.17f, h * 0.79f, w * 0.17f, h * 0.89f)
            close()
        }
        drawPath(p, tint, style = s)
        drawLine(tint, Offset(w * 0.17f, h * 0.89f), Offset(w * 0.17f, h * 0.18f), s.width, StrokeCap.Round)
    }
}

@Composable
fun WalletCardIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.13f, h * 0.25f),
            size = Size(w * 0.74f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = s
        )
        drawLine(tint, Offset(w * 0.13f, h * 0.42f), Offset(w * 0.87f, h * 0.42f), s.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.62f), Offset(w * 0.75f, h * 0.62f), s.width, StrokeCap.Round)
    }
}

@Composable
fun ClockHistoryIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val s = strokeStyle(0.085f)
        drawCircle(tint, radius = w * 0.37f, center = Offset(w * 0.50f, w * 0.50f), style = s)
        drawLine(tint, Offset(w * 0.50f, w * 0.29f), Offset(w * 0.50f, w * 0.50f), s.width, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, w * 0.50f), Offset(w * 0.63f, w * 0.58f), s.width, StrokeCap.Round)
    }
}

@Composable
fun ShieldCheckIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.83f, h * 0.25f)
            lineTo(w * 0.83f, h * 0.50f)
            cubicTo(w * 0.83f, h * 0.70f, w * 0.68f, h * 0.83f, w * 0.50f, h * 0.88f)
            cubicTo(w * 0.32f, h * 0.83f, w * 0.17f, h * 0.70f, w * 0.17f, h * 0.50f)
            lineTo(w * 0.17f, h * 0.25f)
            close()
        }
        drawPath(p, tint, style = s)
        drawPath(
            Path().apply {
                moveTo(w * 0.37f, h * 0.50f)
                lineTo(w * 0.46f, h * 0.58f)
                lineTo(w * 0.63f, h * 0.42f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun HelpCircleIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawCircle(tint, radius = w * 0.37f, center = Offset(w * 0.50f, w * 0.50f), style = s)
        drawArc(
            color = tint,
            startAngle = 190f,
            sweepAngle = 210f,
            useCenter = false,
            topLeft = Offset(w * 0.39f, h * 0.28f),
            size = Size(w * 0.22f, h * 0.22f),
            style = s
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.58f), s.width, StrokeCap.Round)
        drawCircle(tint, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.70f))
    }
}

@Composable
fun LogOutIcon(
    tint: Color = SkillCircleColors.Accent,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawPath(
            Path().apply {
                moveTo(w * 0.38f, h * 0.87f)
                lineTo(w * 0.20f, h * 0.87f)
                quadraticTo(w * 0.13f, h * 0.87f, w * 0.13f, h * 0.79f)
                lineTo(w * 0.13f, h * 0.21f)
                quadraticTo(w * 0.13f, h * 0.13f, w * 0.20f, h * 0.13f)
                lineTo(w * 0.38f, h * 0.13f)
            },
            tint,
            style = s
        )
        drawLine(tint, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.87f, h * 0.50f), s.width, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.67f, h * 0.30f)
                lineTo(w * 0.87f, h * 0.50f)
                lineTo(w * 0.67f, h * 0.70f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun SettingsSunIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val cx = w / 2f
        val cy = w / 2f
        val s = strokeStyle(0.085f)
        drawCircle(tint, radius = w * 0.13f, center = Offset(cx, cy), style = s)
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            drawLine(
                color = tint,
                start = Offset(cx + (w * 0.24f * cos(a)).toFloat(), cy + (w * 0.24f * sin(a)).toFloat()),
                end = Offset(cx + (w * 0.38f * cos(a)).toFloat(), cy + (w * 0.38f * sin(a)).toFloat()),
                strokeWidth = s.width,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AdminBarChartIcon(
    tint: Color = Color.White,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f).width
        drawLine(tint, Offset(w * 0.17f, h * 0.83f), Offset(w * 0.17f, h * 0.42f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.83f), Offset(w * 0.42f, h * 0.17f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.67f, h * 0.83f), Offset(w * 0.67f, h * 0.54f), s, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.08f, h * 0.83f), Offset(w * 0.92f, h * 0.83f), s, StrokeCap.Round)
    }
}

@Composable
fun AdminFlagIcon(
    tint: Color = SkillCircleColors.Ink,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = strokeStyle(0.085f)
        drawLine(tint, Offset(w * 0.17f, h * 0.87f), Offset(w * 0.17f, h * 0.17f), s.width, StrokeCap.Round)
        drawPath(
            Path().apply {
                moveTo(w * 0.17f, h * 0.17f)
                lineTo(w * 0.67f, h * 0.17f)
                lineTo(w * 0.58f, h * 0.33f)
                lineTo(w * 0.67f, h * 0.50f)
                lineTo(w * 0.17f, h * 0.50f)
            },
            tint,
            style = s
        )
    }
}

@Composable
fun SingleStarIcon(
    filled: Boolean,
    tint: Color = SkillCircleColors.Accent,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f + h * 0.02f
        val outerR = w * 0.44f
        val innerR = w * 0.19f
        val path = Path()
        for (i in 0 until 10) {
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        if (filled) drawPath(path, tint)
        drawPath(path, tint, style = strokeStyle(0.085f))
    }
}

@Composable
fun StarRatingRow(
    rating: Float,
    starSize: Dp = 13.dp,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier) {
        for (i in 1..5) {
            val filled = rating >= i - 0.3f
            SingleStarIcon(
                filled = filled,
                tint = if (filled) SkillCircleColors.Accent else SkillCircleColors.Faint,
                size = starSize
            )
            if (i < 5) Spacer(Modifier.width(2.dp))
        }
    }
}
