package com.skillcircle.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SkillCircleColors {
    val CreamBg = Color(0xFFFFF7D4)
    val CreamLight = Color(0xFFFFFCEB)
    val CardYellow = Color(0xFFFFDC52)
    val PastelYellow = Color(0xFFFBE893)
    val FieldYellow = Color(0xFFF5E28A)
    val SplashYellowTop = Color(0xFFFFE45E)
    val SplashYellowBottom = Color(0xFFFFC700)
    val BronzeBar = Color(0xFFB89653)
    val BronzeMuted = Color(0xFFBD9B52)
    val ActiveNavPill = Color(0xFFF5CE5E)
    val EspressoButton = Color(0xFF4A3C39)
    val EspressoDark = Color(0xFF2D1E1A)
    val InkNavy = Color(0xFF001129)
    val InkBlack = Color(0xFF141414)
    val MutedGrayText = Color(0xFF6E6A60)
    val BorderDark = Color(0xFF1A1A1A)
    val BorderYellow = Color(0xFFFFD400)
    val ButtonGray = Color(0xFFD0D0D0)
    val AcceptYellow = Color(0xFFF7C90F)
    val UnswapGreen = Color(0xFF119F0A)
    val SuccessGreen = Color(0xFF109E0A)
    val CoralOrange = Color(0xFFEA6E55)
    val CoralDot = Color(0xFFEA644A)
    val BadgeRed = Color(0xFFD82B2B)
    val StarAmber = Color(0xFFFF8C21)
    val ExperienceGreen = Color(0xFF3E8E1E)
    val LinkBlue = Color(0xFF1E56D9)
    val PeachCard = Color(0xFFFFAC62)
    val PinkCard = Color(0xFFFFAFE3)
    val BlushCard = Color(0xFFFFBDC4)
    val CharcoalCard = Color(0xFF463B3D)
    val White = Color(0xFFFFFFFF)
    val DividerLight = Color(0xFFE6DEC0)
    val GrayPill = Color(0xFFE5E5E5)
}

private val SkillCircleColorScheme = lightColorScheme(
    primary = SkillCircleColors.EspressoButton,
    onPrimary = SkillCircleColors.White,
    secondary = SkillCircleColors.CardYellow,
    onSecondary = SkillCircleColors.InkNavy,
    tertiary = SkillCircleColors.BronzeBar,
    onTertiary = SkillCircleColors.White,
    background = SkillCircleColors.CreamBg,
    onBackground = SkillCircleColors.InkNavy,
    surface = SkillCircleColors.White,
    onSurface = SkillCircleColors.InkNavy,
    surfaceVariant = SkillCircleColors.PastelYellow,
    onSurfaceVariant = SkillCircleColors.MutedGrayText,
    outline = SkillCircleColors.BorderDark,
    error = SkillCircleColors.BadgeRed
)

val SkillCircleTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        color = SkillCircleColors.InkBlack
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        color = SkillCircleColors.InkNavy
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = SkillCircleColors.InkNavy
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        color = SkillCircleColors.InkNavy
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = SkillCircleColors.InkNavy
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = SkillCircleColors.InkBlack
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = SkillCircleColors.InkBlack
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun SkillCircleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkillCircleColorScheme,
        typography = SkillCircleTypography,
        content = content
    )
}
