package com.skillcircle.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.skillcircle.resources.Res
import com.skillcircle.resources.inter_bold
import com.skillcircle.resources.inter_medium
import com.skillcircle.resources.inter_regular
import com.skillcircle.resources.inter_semibold
import org.jetbrains.compose.resources.Font

/**
 * Liquid Glass design system palette for SkillCircle (time credits only).
 */
object SkillCircleColors {
    val Ink = Color(0xFF0B0B0C)
    val Secondary = Color(0xFF5E5E66)
    val Faint = Color(0xFF8E8E96)
    val Accent = Color(0xFFE8481C)
    val AccentSoftText = Color(0xFFFFB59C)
    val Success = Color(0xFF2E9E6B)
    val Base = Color(0xFFF3F2EF)
    val White = Color(0xFFFFFFFF)

    // Soft blurred background blobs
    val BlobPeach = Color(0xFFFFB38A)
    val BlobBlue = Color(0xFFC9D7FF)
    val BlobMint = Color(0xFFC8F0E0)
    val BlobPink = Color(0xFFF7C6D9)
    val BlobCream = Color(0xFFFFE2B8)

    // Glass & Dark surfaces
    val GlassTop = Color(0xBCFFFFFF) // ~74%
    val GlassBottom = Color(0x7EFFFFFF) // ~49%
    val GlassStrongTop = Color(0xE8FFFFFF) // ~91%
    val GlassStrongBottom = Color(0xB8FFFFFF) // ~72%
    val GlassRim = Brush.linearGradient(
        0.0f to Color.White,
        0.45f to Color.White.copy(alpha = 0.42f),
        1.0f to Color.White.copy(alpha = 0.90f)
    )
    val GlassFillBrush = Brush.verticalGradient(listOf(GlassTop, GlassBottom))
    val GlassStrongFillBrush = Brush.verticalGradient(listOf(GlassStrongTop, GlassStrongBottom))

    val DarkGlassTop = Color(0xF01C1C1F) // ~94%
    val DarkGlassBottom = Color(0xE60B0B0C) // ~90%
    val DarkGlassFillBrush = Brush.verticalGradient(listOf(DarkGlassTop, DarkGlassBottom))
    val DarkGlassRim = Brush.linearGradient(
        0.0f to Color.White.copy(alpha = 0.35f),
        1.0f to Color.White.copy(alpha = 0.06f)
    )
    val ShadowTint = Color(0xFF1A1A2E)
    val Hairline = Color(0x140B0B0C)

    // Pastel avatar circle backgrounds matching screenshots
    val AvatarPalette = listOf(
        Color(0xFFFFD9C7), // Peach (AK)
        Color(0xFFD6E4FF), // Blue (RN / KH)
        Color(0xFFF3DDFB), // Lavender (RD / PD)
        Color(0xFFFFE8C2), // Warm cream (MJ / RM)
        Color(0xFFD6F3E7)  // Mint (AP / SP)
    )

    // Category / Role tag backgrounds & inks
    val TagPeachBg = Color(0xFFFFE3D6)
    val TagPeachText = Color(0xFFBE3E1B)
    val TagBlueBg = Color(0xFFDCE8FF)
    val TagBlueText = Color(0xFF2855B8)
    val TagMintBg = Color(0xFFDDF3E8)
    val TagMintText = Color(0xFF207E53)
}

enum class BackgroundVariant {
    WARM_GLOW,       // Splash, Login, Home, Wallet, Notifications
    ONBOARDING_MINT, // Onboarding, Signup skills, Timetable, Rate class
    EXPLORE_SOFT,    // Explore, Profile, Request swap, Chat
    ACCOUNT_ADMIN    // Swaps, Community, Account, Admin
}

private val SkillCircleColorScheme = lightColorScheme(
    primary = SkillCircleColors.Ink,
    onPrimary = SkillCircleColors.White,
    secondary = SkillCircleColors.Accent,
    onSecondary = SkillCircleColors.White,
    tertiary = SkillCircleColors.Success,
    onTertiary = SkillCircleColors.White,
    background = SkillCircleColors.Base,
    onBackground = SkillCircleColors.Ink,
    surface = SkillCircleColors.White,
    onSurface = SkillCircleColors.Ink,
    surfaceVariant = SkillCircleColors.Base,
    onSurfaceVariant = SkillCircleColors.Secondary,
    outline = SkillCircleColors.Hairline,
    error = SkillCircleColors.Accent
)

val SkillCircleShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun rememberInterFontFamily(): FontFamily {
    val regular = Font(Res.font.inter_regular, FontWeight.Normal)
    val medium = Font(Res.font.inter_medium, FontWeight.Medium)
    val semiBold = Font(Res.font.inter_semibold, FontWeight.SemiBold)
    val bold = Font(Res.font.inter_bold, FontWeight.Bold)
    return remember(regular, medium, semiBold, bold) {
        FontFamily(regular, medium, semiBold, bold)
    }
}

fun skillCircleTypography(inter: FontFamily): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
        color = SkillCircleColors.Ink
    ),
    headlineMedium = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
        color = SkillCircleColors.Ink
    ),
    headlineSmall = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
        color = SkillCircleColors.Ink
    ),
    titleLarge = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = SkillCircleColors.Ink
    ),
    titleMedium = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = SkillCircleColors.Ink
    ),
    bodyLarge = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = SkillCircleColors.Ink
    ),
    bodyMedium = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = SkillCircleColors.Secondary
    ),
    bodySmall = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = SkillCircleColors.Secondary
    ),
    labelLarge = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = SkillCircleColors.Ink
    ),
    labelMedium = TextStyle(
        fontFamily = inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = SkillCircleColors.Secondary
    )
)

@Composable
fun SkillCircleTheme(content: @Composable () -> Unit) {
    val inter = rememberInterFontFamily()
    MaterialTheme(
        colorScheme = SkillCircleColorScheme,
        typography = skillCircleTypography(inter),
        shapes = SkillCircleShapes,
        content = content
    )
}

/**
 * Soft Liquid Glass canvas background with 4 cached ambient pastel color blob layouts.
 */
@Composable
fun AppBackground(
    variant: BackgroundVariant,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val baseDim = maxOf(w, h).coerceAtLeast(1f)

                fun spec(cx: Float, cy: Float, rRatio: Float, color: Color, alpha: Float): Triple<Offset, Float, Brush> {
                    val center = Offset(w * cx, h * cy)
                    val radius = baseDim * rRatio
                    val brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha),
                            color.copy(alpha = alpha * 0.45f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    )
                    return Triple(center, radius, brush)
                }

                val blobs = when (variant) {
                    BackgroundVariant.WARM_GLOW -> listOf(
                        spec(0.15f, 0.14f, 0.52f, SkillCircleColors.BlobPeach, 0.85f),
                        spec(0.88f, 0.28f, 0.48f, SkillCircleColors.BlobBlue, 0.82f),
                        spec(0.12f, 0.68f, 0.50f, SkillCircleColors.BlobCream, 0.78f),
                        spec(0.82f, 0.88f, 0.46f, SkillCircleColors.BlobPink, 0.72f)
                    )
                    BackgroundVariant.ONBOARDING_MINT -> listOf(
                        spec(0.12f, 0.14f, 0.48f, SkillCircleColors.BlobBlue, 0.82f),
                        spec(0.88f, 0.18f, 0.44f, SkillCircleColors.BlobPeach, 0.78f),
                        spec(0.18f, 0.56f, 0.52f, SkillCircleColors.BlobMint, 0.82f),
                        spec(0.84f, 0.86f, 0.48f, SkillCircleColors.BlobPink, 0.72f)
                    )
                    BackgroundVariant.EXPLORE_SOFT -> listOf(
                        spec(0.18f, 0.12f, 0.48f, SkillCircleColors.BlobBlue, 0.80f),
                        spec(0.92f, 0.24f, 0.45f, SkillCircleColors.BlobPeach, 0.74f),
                        spec(0.14f, 0.76f, 0.52f, SkillCircleColors.BlobMint, 0.76f),
                        spec(0.85f, 0.82f, 0.48f, SkillCircleColors.BlobPink, 0.75f)
                    )
                    BackgroundVariant.ACCOUNT_ADMIN -> listOf(
                        spec(0.18f, 0.14f, 0.46f, SkillCircleColors.BlobPeach, 0.76f),
                        spec(0.86f, 0.12f, 0.44f, SkillCircleColors.BlobMint, 0.78f),
                        spec(0.16f, 0.62f, 0.50f, SkillCircleColors.BlobPink, 0.68f),
                        spec(0.86f, 0.82f, 0.50f, SkillCircleColors.BlobBlue, 0.78f)
                    )
                }

                onDrawBehind {
                    drawRect(color = SkillCircleColors.Base)
                    for ((center, radius, brush) in blobs) {
                        drawCircle(brush = brush, radius = radius, center = center)
                    }
                }
            }
    )
}
