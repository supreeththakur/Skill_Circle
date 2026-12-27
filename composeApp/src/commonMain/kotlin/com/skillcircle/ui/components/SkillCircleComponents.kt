package com.skillcircle.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skillcircle.data.SeedData
import com.skillcircle.model.BottomTab
import com.skillcircle.model.CalendarDate
import com.skillcircle.model.EXPLORE_LEVEL_OPTIONS
import com.skillcircle.model.EXPLORE_MODE_OPTIONS
import com.skillcircle.model.ExploreFilterState
import com.skillcircle.model.ExploreSortOption
import com.skillcircle.model.ProfileCompleteness
import com.skillcircle.model.REQUIRED_MATCHABLE_ITEMS
import com.skillcircle.model.UserProfile
import com.skillcircle.model.WEEKDAY_SHORT_NAMES_MON_FIRST
import com.skillcircle.model.formatLocalSlotLabel
import com.skillcircle.model.formatTime12
import com.skillcircle.model.validateFutureDateTime
import com.skillcircle.platform.PlatformBackHandler
import com.skillcircle.platform.currentLocalDate
import com.skillcircle.platform.currentTimeMinutesOfDay
import com.skillcircle.platform.currentTimezoneLabel
import com.skillcircle.platform.triggerSelectionHaptic
import com.skillcircle.platform.usesNativeAppleChrome
import com.skillcircle.theme.SkillCircleColors
import com.skillcircle.ui.icons.AdminBarChartIcon
import com.skillcircle.ui.icons.AdminFlagIcon
import com.skillcircle.ui.icons.BookSkillIcon
import com.skillcircle.ui.icons.ChatBubbleOutlineIcon
import com.skillcircle.ui.icons.ChevronBackIcon
import com.skillcircle.ui.icons.ChevronRightIcon
import com.skillcircle.ui.icons.HomeNavIcon
import com.skillcircle.ui.icons.PersonNavIcon
import com.skillcircle.ui.icons.SearchLensIcon
import com.skillcircle.ui.icons.SwapArrowsIcon
import com.skillcircle.ui.icons.UsersGroupIcon
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import org.jetbrains.compose.resources.painterResource
import kotlin.math.absoluteValue

val LocalHazeState = compositionLocalOf<HazeState?> { null }

/**
 * Spring scale animation helper for tactile card/button presses.
 */
@Composable
fun Modifier.glassPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Pair<Modifier, MutableInteractionSource> {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )
    val scaleMod = if (scale < 0.999f) {
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else {
        this
    }
    return scaleMod to interactionSource
}

private fun Modifier.glassElevation(
    elevation: Dp,
    shape: Shape,
    ambientAlpha: Float = 0.12f,
    spotAlpha: Float = 0.14f,
    isHeroFloating: Boolean = false
): Modifier {
    if (!usesNativeAppleChrome && !isHeroFloating) {
        // Skip dynamic HWUI shadow buffers on scrolling list cards for 60fps on low-end Android
        return this.border(0.75.dp, SkillCircleColors.ShadowTint.copy(alpha = 0.06f), shape)
    }
    val effectiveElevation = if (usesNativeAppleChrome) elevation else minOf(elevation, 5.dp)
    return this.shadow(
        elevation = effectiveElevation,
        shape = shape,
        ambientColor = SkillCircleColors.ShadowTint.copy(alpha = ambientAlpha),
        spotColor = SkillCircleColors.ShadowTint.copy(alpha = spotAlpha)
    )
}

@Composable
private fun Modifier.applyFloatingBarBlur(
    radiusDp: Dp = 22.dp
): Modifier {
    if (usesNativeAppleChrome) return this
    val hazeState = LocalHazeState.current ?: return this
    val style = remember(radiusDp) {
        HazeBlurStyle {
            blurRadius(radiusDp)
            backgroundColor(Color.Transparent)
            colorEffects(listOf(HazeColorEffect.tint(Color.White.copy(alpha = 0.54f))))
            fallbackColorEffect(HazeColorEffect.tint(Color.White.copy(alpha = 0.84f)))
        }
    }
    return this.hazeBlur(input = HazeInput.Sources(hazeState), style = style)
}

/**
 * Translucent optical Liquid Glass card with specular rim bevel and spring press feedback.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (strong) SkillCircleColors.GlassStrongFillBrush else SkillCircleColors.GlassFillBrush
    val (pressMod, interaction) = if (onClick != null) {
        Modifier.glassPressScale(enabled = true)
    } else {
        Modifier to null
    }

    Box(
        modifier = modifier
            .then(pressMod)
            .glassElevation(elevation = 8.dp, shape = shape)
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.GlassRim, shape)
            .then(
                if (onClick != null && interaction != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            triggerSelectionHaptic()
                            onClick()
                        }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Dark near-black (~90%) translucent glass card for wallet/credits and highlight metrics.
 */
@Composable
fun DarkGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = SkillCircleColors.DarkGlassFillBrush
    val (pressMod, interaction) = if (onClick != null) {
        Modifier.glassPressScale(enabled = true)
    } else {
        Modifier to null
    }

    Box(
        modifier = modifier
            .then(pressMod)
            .glassElevation(
                elevation = 12.dp,
                shape = shape,
                ambientAlpha = 0.22f,
                spotAlpha = 0.24f,
                isHeroFloating = true
            )
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.DarkGlassRim, shape)
            .then(
                if (onClick != null && interaction != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = {
                            triggerSelectionHaptic()
                            onClick()
                        }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Primary dark pill button with spring press animation.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    fontSize: Int = 15,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    val shape = CircleShape
    val (pressMod, interaction) = Modifier.glassPressScale(enabled = enabled)
    val fillBrush = Brush.verticalGradient(
        listOf(
            Color(0xFF1C1C1F).copy(alpha = if (enabled) 0.94f else 0.45f),
            SkillCircleColors.Ink.copy(alpha = if (enabled) 0.92f else 0.45f)
        )
    )

    Box(
        modifier = modifier
            .height(height)
            .then(pressMod)
            .then(
                if (enabled) {
                    Modifier.glassElevation(
                        elevation = 8.dp,
                        shape = shape,
                        ambientAlpha = 0.22f,
                        spotAlpha = 0.24f,
                        isHeroFloating = true
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.DarkGlassRim, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    triggerSelectionHaptic()
                    onClick()
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Secondary frosted glass pill button with Haze blur.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    fontSize: Int = 15,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null
) {
    val shape = CircleShape
    val (pressMod, interaction) = Modifier.glassPressScale()
    val fillBrush = SkillCircleColors.GlassStrongFillBrush

    Box(
        modifier = modifier
            .height(height)
            .then(if (enabled) pressMod else Modifier)
            .then(
                if (enabled) {
                    Modifier.glassElevation(elevation = 5.dp, shape = shape, ambientAlpha = 0.10f, spotAlpha = 0.12f)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.GlassRim, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    triggerSelectionHaptic()
                    onClick()
                }
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) SkillCircleColors.Ink else SkillCircleColors.Secondary,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Circular 40dp Liquid Glass icon button with optional orange notification dot.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    showBadgeDot: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val (pressMod, interaction) = Modifier.glassPressScale(pressedScale = 0.93f)
    val fillBrush = SkillCircleColors.GlassStrongFillBrush

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(pressMod)
                .glassElevation(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(fillBrush, CircleShape)
                .border(1.dp, SkillCircleColors.GlassRim, CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                        triggerSelectionHaptic()
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 1.dp, y = (-1).dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(SkillCircleColors.Accent)
                    .border(1.5.dp, Color.White, CircleShape)
            )
        }
    }
}

/**
 * Selectable fully rounded pill chip (selected = dark pill, unselected = glass).
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (pressMod, interaction) = Modifier.glassPressScale()
    val shape = CircleShape
    val fillBrush = if (selected) {
        SkillCircleColors.DarkGlassFillBrush
    } else {
        SkillCircleColors.GlassFillBrush
    }
    val borderBrush = if (selected) SkillCircleColors.DarkGlassRim else SkillCircleColors.GlassRim
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else SkillCircleColors.Ink,
        label = "chipTextColor"
    )

    Box(
        modifier = modifier
            .then(pressMod)
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, borderBrush, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    triggerSelectionHaptic()
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1
        )
    }
}

/**
 * Compact pill tag for skill labels and role categories.
 */
@Composable
fun GlassTag(
    text: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    textColor: Color = SkillCircleColors.Ink,
    dark: Boolean = false
) {
    val shape = CircleShape
    val bg = when {
        dark -> Brush.verticalGradient(listOf(Color(0xFF1C1C1F), SkillCircleColors.Ink))
        backgroundColor != null -> SolidColor(backgroundColor)
        else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.62f)))
    }
    val fg = if (dark) Color.White else textColor

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .then(
                if (backgroundColor == null && !dark) {
                    Modifier.border(0.8.dp, Color.White.copy(alpha = 0.9f), shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Pastel circular avatar with crisp initials (or user photo when provided).
 */
@Composable
fun GlassAvatar(
    initials: String,
    size: Dp = 44.dp,
    toneSeed: String = initials,
    customBitmap: ImageBitmap? = null,
    fontSizeSp: Int = (size.value * 0.36f).toInt().coerceAtLeast(11),
    modifier: Modifier = Modifier
) {
    val palette = SkillCircleColors.AvatarPalette
    val tint = palette[toneSeed.hashCode().absoluteValue % palette.size]

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint)
            .border(1.2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = initials,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials.take(2).uppercase(),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                color = SkillCircleColors.Ink
            )
        }
    }
}

fun initialsFromName(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
        parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "SC"
    }
}

@Composable
fun UserAvatarImage(
    profile: UserProfile,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val custom: ImageBitmap? = profile.customPrimaryBitmap
    val presetIdx = profile.primaryPhotoPresetIndex
    if (custom != null) {
        GlassAvatar(
            initials = profile.initials,
            size = size,
            toneSeed = profile.email.ifBlank { profile.fullName },
            customBitmap = custom,
            modifier = modifier
        )
    } else if (presetIdx in SeedData.presetAvatars.indices) {
        Image(
            painter = painterResource(SeedData.presetAvatars[presetIdx].second),
            contentDescription = profile.fullName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
        )
    } else {
        GlassAvatar(
            initials = profile.initials,
            size = size,
            toneSeed = profile.email.ifBlank { profile.fullName },
            modifier = modifier
        )
    }
}

/**
 * Liquid Glass text input field (radius 16dp by default, or CircleShape for search bars).
 */
@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    height: Dp = 50.dp,
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    inputTestTag: String? = null
) {
    val fillBrush = SkillCircleColors.GlassStrongFillBrush
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (singleLine) Modifier.height(height) else Modifier.heightIn(min = height))
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.GlassRim, shape)
            .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(12.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = SkillCircleColors.Faint,
                        fontSize = 15.sp,
                        maxLines = if (singleLine) 1 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = TextStyle(
                        color = SkillCircleColors.Ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(SkillCircleColors.Accent),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier)
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
    }
}

/**
 * Spring-animated Liquid Glass 2-tab segmented control.
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.isEmpty()) return
    val shape = CircleShape
    val fillBrush = SkillCircleColors.GlassStrongFillBrush

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .glassElevation(elevation = 6.dp, shape = shape, ambientAlpha = 0.10f, spotAlpha = 0.12f)
            .clip(shape)
            .background(fillBrush, shape)
            .border(1.dp, SkillCircleColors.GlassRim, shape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex.coerceIn(0, options.lastIndex),
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "segmentIndicator"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF1C1C1F), SkillCircleColors.Ink)),
                    CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color.White else SkillCircleColors.Secondary,
                    label = "segmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            triggerSelectionHaptic()
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass 5-tab navigation bar positioned 16dp above bottom safe area.
 */
@Composable
fun FloatingTabBar(
    selectedTab: BottomTab?,
    hasUnreadMessages: Boolean,
    hasPendingSwaps: Boolean,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        Triple(BottomTab.HOME, "Home", false),
        Triple(BottomTab.EXPLORE, "Explore", false),
        Triple(BottomTab.SWAP, "Swaps", hasPendingSwaps),
        Triple(BottomTab.MESSAGES, "Chats", hasUnreadMessages),
        Triple(BottomTab.ACCOUNT, "Account", false)
    )
    val selectedIdx = tabs.indexOfFirst { it.first == selectedTab }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        val barShape = RoundedCornerShape(32.dp)
        val fillBrush = Brush.verticalGradient(
            listOf(SkillCircleColors.GlassStrongTop, SkillCircleColors.GlassStrongBottom)
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .glassElevation(
                    elevation = 16.dp,
                    shape = barShape,
                    ambientAlpha = 0.16f,
                    spotAlpha = 0.18f,
                    isHeroFloating = true
                )
                .clip(barShape)
                .applyFloatingBarBlur(radiusDp = 22.dp)
                .background(fillBrush, barShape)
                .border(1.dp, SkillCircleColors.GlassRim, barShape)
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            if (selectedIdx >= 0) {
                val pillX by animateDpAsState(
                    targetValue = tabWidth * selectedIdx,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "floatingTabPill"
                )
                Box(
                    modifier = Modifier
                        .offset(x = pillX)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.56f))
                            ),
                            RoundedCornerShape(28.dp)
                        )
                        .border(1.dp, SkillCircleColors.GlassRim, RoundedCornerShape(28.dp))
                )
            }

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { (tab, label, showDot) ->
                    val isSelected = selectedTab == tab
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) SkillCircleColors.Accent else SkillCircleColors.Ink,
                        label = "tabColor"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) SkillCircleColors.Accent else SkillCircleColors.Secondary,
                        label = "tabLabelColor"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box {
                                when (tab) {
                                    BottomTab.HOME -> HomeNavIcon(tint = contentColor, size = 20.dp)
                                    BottomTab.EXPLORE -> SearchLensIcon(tint = contentColor, size = 20.dp)
                                    BottomTab.SWAP -> SwapArrowsIcon(tint = contentColor, size = 20.dp)
                                    BottomTab.MESSAGES -> ChatBubbleOutlineIcon(tint = contentColor, size = 20.dp)
                                    BottomTab.ACCOUNT -> PersonNavIcon(tint = contentColor, size = 20.dp)
                                }
                                if (showDot && !isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 3.dp, y = (-2).dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(SkillCircleColors.Accent)
                                    )
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = labelColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dedicated 4-tab floating Liquid Glass bar for the Admin dashboard (Overview, Users, Reports, Skills).
 */
@Composable
fun FloatingAdminTabBar(
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = listOf("Overview", "Users", "Reports", "Skills")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        val barShape = RoundedCornerShape(32.dp)
        val fillBrush = Brush.verticalGradient(
            listOf(SkillCircleColors.GlassStrongTop, SkillCircleColors.GlassStrongBottom)
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .glassElevation(
                    elevation = 16.dp,
                    shape = barShape,
                    ambientAlpha = 0.16f,
                    spotAlpha = 0.16f,
                    isHeroFloating = true
                )
                .clip(barShape)
                .applyFloatingBarBlur(radiusDp = 22.dp)
                .background(fillBrush, barShape)
                .border(1.dp, SkillCircleColors.GlassRim, barShape)
                .padding(4.dp)
        ) {
            val tabWidth = maxWidth / labels.size
            val pillX by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, labels.lastIndex),
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "adminTabPill"
            )
            Box(
                modifier = Modifier
                    .offset(x = pillX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.56f))
                        ),
                        RoundedCornerShape(28.dp)
                    )
                    .border(1.dp, SkillCircleColors.GlassRim, RoundedCornerShape(28.dp))
            )
            Row(modifier = Modifier.fillMaxSize()) {
                labels.forEachIndexed { idx, label ->
                    val isSelected = idx == selectedIndex
                    val tint by animateColorAsState(if (isSelected) SkillCircleColors.Accent else SkillCircleColors.Ink)
                    val lblColor by animateColorAsState(if (isSelected) SkillCircleColors.Accent else SkillCircleColors.Secondary)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectIndex(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            when (idx) {
                                0 -> AdminBarChartIcon(tint = tint, size = 20.dp)
                                1 -> UsersGroupIcon(tint = tint, size = 20.dp)
                                2 -> AdminFlagIcon(tint = tint, size = 20.dp)
                                else -> BookSkillIcon(tint = tint, size = 20.dp)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = lblColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean transparent glass navigation header with circular Back button and centered title.
 */
@Composable
fun GlassTopBar(
    title: String = "",
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            GlassIconButton(onClick = onBack) {
                ChevronBackIcon(tint = SkillCircleColors.Ink, size = 20.dp)
            }
        } else {
            Spacer(Modifier.size(40.dp))
        }
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = SkillCircleColors.Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.size(40.dp))
        }
    }
}

/**
 * Liquid Glass monthly calendar card used in Schedule Class and Birth Date flows.
 */
@Composable
fun SkillCircleCalendarCard(
    monthIndex: Int,
    year: Int,
    selectedDay: Int,
    highlightedDays: Set<Int> = emptySet(),
    showYearInTitle: Boolean = false,
    mondayFirst: Boolean = true,
    minDate: CalendarDate? = null,
    maxDate: CalendarDate? = null,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val monthNames = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val safeMonth = monthIndex.coerceIn(0, 11)
    val canGoPrevious = minDate == null ||
        year > minDate.year ||
        (year == minDate.year && safeMonth > (minDate.month - 1))
    val canGoNext = maxDate == null ||
        year < maxDate.year ||
        (year == maxDate.year && safeMonth < (maxDate.month - 1))
    val daysInMonth = daysInMonth(year, safeMonth)
    val prevMonthIdx = if (safeMonth == 0) 11 else safeMonth - 1
    val prevYear = if (safeMonth == 0) year - 1 else year
    val daysInPrevMonth = daysInMonth(prevYear, prevMonthIdx)

    val firstDaySun0 = dayOfWeekSunday0(year, safeMonth + 1, 1)
    val leadingCount = if (mondayFirst) (firstDaySun0 + 6) % 7 else firstDaySun0
    val headers = if (mondayFirst) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    } else {
        listOf("S", "M", "T", "W", "T", "F", "S")
    }

    val cells = buildList {
        for (i in leadingCount downTo 1) add((daysInPrevMonth - i + 1) to false)
        for (d in 1..daysInMonth) add(d to true)
        var nextDay = 1
        while (size % 7 != 0 || size < 35) add(nextDay++ to false)
    }

    GlassCard(modifier = modifier.fillMaxWidth(), strong = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.graphicsLayer { alpha = if (canGoPrevious) 1f else 0.35f }) {
                GlassIconButton(
                    onClick = { if (canGoPrevious) onPreviousMonth() },
                    size = 34.dp
                ) {
                    ChevronBackIcon(size = 18.dp)
                }
            }
            Text(
                text = if (showYearInTitle) "${monthNames[safeMonth]} $year" else monthNames[safeMonth],
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
            Box(modifier = Modifier.graphicsLayer { alpha = if (canGoNext) 1f else 0.35f }) {
                GlassIconButton(
                    onClick = { if (canGoNext) onNextMonth() },
                    size = 34.dp
                ) {
                    ChevronRightIcon(tint = SkillCircleColors.Ink, size = 18.dp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { label ->
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = SkillCircleColors.Secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                week.forEach { (dayNum, inCurrentMonth) ->
                    val isBeforeMin = inCurrentMonth && minDate != null &&
                        CalendarDate(year, safeMonth + 1, dayNum) < minDate
                    val isAfterMax = inCurrentMonth && maxDate != null &&
                        CalendarDate(year, safeMonth + 1, dayNum) > maxDate
                    val isClickable = inCurrentMonth && !isBeforeMin && !isAfterMax
                    val isSelected = isClickable && dayNum == selectedDay
                    val hasClass = inCurrentMonth && dayNum in highlightedDays
                    Box(
                        modifier = Modifier.weight(1f).height(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) SkillCircleColors.Ink else Color.Transparent)
                                    .clickable(enabled = isClickable) { onDayClick(dayNum) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> Color.White
                                        isClickable -> SkillCircleColors.Ink
                                        else -> SkillCircleColors.Faint
                                    }
                                )
                            }
                            if (hasClass && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(SkillCircleColors.Accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkillCircleTimePickerControls(
    hour24: Int,
    minute: Int,
    onTimeChange: (hour24: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isPm = hour24 >= 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    fun setHour12(newHour12: Int, pm: Boolean) {
        val normalized = newHour12.coerceIn(1, 12)
        val newHour24 = when {
            pm && normalized == 12 -> 12
            pm -> normalized + 12
            normalized == 12 -> 0
            else -> normalized
        }
        onTimeChange(newHour24, minute)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassIconButton(
                    onClick = { setHour12(if (hour12 <= 1) 12 else hour12 - 1, isPm) },
                    size = 34.dp
                ) {
                    Text("−", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                }
                Text(
                    text = formatTime12(hour24, minute),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    modifier = Modifier.width(86.dp),
                    textAlign = TextAlign.Center
                )
                GlassIconButton(
                    onClick = { setHour12(if (hour12 >= 12) 1 else hour12 + 1, isPm) },
                    size = 34.dp
                ) {
                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SkillCircleColors.Ink)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassChip(
                    label = "AM",
                    selected = !isPm,
                    onClick = { setHour12(hour12, pm = false) }
                )
                GlassChip(
                    label = "PM",
                    selected = isPm,
                    onClick = { setHour12(hour12, pm = true) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0, 15, 30, 45).forEach { m ->
                val label = if (m < 10) ":0$m" else ":$m"
                GlassChip(
                    label = label,
                    selected = minute == m,
                    onClick = { onTimeChange(hour24, m) }
                )
            }
        }
    }
}

@Composable
fun SkillCircleDateTimePickerDialog(
    initialDate: CalendarDate,
    initialHour24: Int,
    initialMinute: Int,
    title: String = "Choose date & time",
    timezoneLabel: String = currentTimezoneLabel(),
    onConfirm: (date: CalendarDate, hour24: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { currentLocalDate() }
    val safeInitialDate = if (initialDate.isValid() && initialDate >= today) initialDate else today.plusDays(1)
    var displayMonthIdx by remember { mutableStateOf(safeInitialDate.month - 1) }
    var displayYear by remember { mutableStateOf(safeInitialDate.year) }
    var selectedDate by remember { mutableStateOf(safeInitialDate) }
    var selectedHour24 by remember { mutableStateOf(initialHour24.coerceIn(0, 23)) }
    var selectedMinute by remember { mutableStateOf(initialMinute.coerceIn(0, 59)) }

    val nowMinutes = currentTimeMinutesOfDay()
    val validationError = validateFutureDateTime(
        date = selectedDate,
        hour24 = selectedHour24,
        minute = selectedMinute,
        today = today,
        nowMinutesOfDay = nowMinutes
    )

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = SkillCircleColors.Ink)
                Text(
                    text = formatLocalSlotLabel(selectedDate, selectedHour24, selectedMinute, timezoneLabel),
                    fontSize = 13.sp,
                    color = SkillCircleColors.Secondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkillCircleCalendarCard(
                    monthIndex = displayMonthIdx,
                    year = displayYear,
                    selectedDay = if (selectedDate.year == displayYear && selectedDate.month - 1 == displayMonthIdx) {
                        selectedDate.dayOfMonth
                    } else {
                        -1
                    },
                    showYearInTitle = true,
                    minDate = today,
                    onPreviousMonth = {
                        if (displayMonthIdx == 0) {
                            displayMonthIdx = 11
                            displayYear -= 1
                        } else {
                            displayMonthIdx -= 1
                        }
                    },
                    onNextMonth = {
                        if (displayMonthIdx == 11) {
                            displayMonthIdx = 0
                            displayYear += 1
                        } else {
                            displayMonthIdx += 1
                        }
                    },
                    onDayClick = { day ->
                        selectedDate = CalendarDate(displayYear, displayMonthIdx + 1, day)
                    }
                )
                Text(
                    text = "Time ($timezoneLabel)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SkillCircleColors.Secondary
                )
                SkillCircleTimePickerControls(
                    hour24 = selectedHour24,
                    minute = selectedMinute,
                    onTimeChange = { h, m ->
                        selectedHour24 = h
                        selectedMinute = m
                    }
                )
                if (validationError != null) {
                    Text(
                        text = validationError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SkillCircleColors.Accent
                    )
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = "Confirm",
                height = 42.dp,
                fontSize = 14,
                enabled = validationError == null,
                onClick = { onConfirm(selectedDate, selectedHour24, selectedMinute) },
                modifier = Modifier.width(116.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SkillCircleColors.Secondary)
            }
        }
    )
}

private fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

private fun daysInMonth(year: Int, monthZeroBased: Int): Int = when (monthZeroBased) {
    0, 2, 4, 6, 7, 9, 11 -> 31
    3, 5, 8, 10 -> 30
    1 -> if (isLeapYear(year)) 29 else 28
    else -> 30
}

private fun dayOfWeekSunday0(year: Int, month1Based: Int, day: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month1Based < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[month1Based - 1] + day) % 7
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterMentorsDialog(
    filter: ExploreFilterState,
    categories: List<String> = SeedData.exploreCategories,
    languages: List<String> = listOf("All") + SeedData.languageOptions,
    onApply: (ExploreFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(filter) { mutableStateOf(filter) }
    val scrollState = rememberScrollState()

    PlatformBackHandler(enabled = true) { onDismiss() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SkillCircleColors.Base,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Filter & sort",
                fontWeight = FontWeight.Bold,
                color = SkillCircleColors.Ink
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sort by", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExploreSortOption.entries.forEach { option ->
                        GlassChip(
                            label = option.label,
                            selected = draft.sortBy == option,
                            onClick = { draft = draft.copy(sortBy = option) }
                        )
                    }
                }

                Text("Category", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        GlassChip(
                            label = cat,
                            selected = draft.category.equals(cat, ignoreCase = true),
                            onClick = { draft = draft.copy(category = cat) }
                        )
                    }
                }

                Text("Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EXPLORE_MODE_OPTIONS.forEach { mode ->
                        GlassChip(
                            label = mode,
                            selected = draft.mode.equals(mode, ignoreCase = true),
                            onClick = { draft = draft.copy(mode = mode) }
                        )
                    }
                }

                Text("Teach level", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EXPLORE_LEVEL_OPTIONS.forEach { level ->
                        GlassChip(
                            label = level,
                            selected = draft.level.equals(level, ignoreCase = true),
                            onClick = { draft = draft.copy(level = level) }
                        )
                    }
                }

                Text("Language", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { lang ->
                        GlassChip(
                            label = lang,
                            selected = draft.language.equals(lang, ignoreCase = true),
                            onClick = { draft = draft.copy(language = lang) }
                        )
                    }
                }

                Text("Availability day", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassChip(
                        label = "Any day",
                        selected = draft.availabilityDay == null,
                        onClick = { draft = draft.copy(availabilityDay = null) }
                    )
                    WEEKDAY_SHORT_NAMES_MON_FIRST.forEachIndexed { dayIndex, dayLabel ->
                        GlassChip(
                            label = dayLabel,
                            selected = draft.availabilityDay == dayIndex,
                            onClick = {
                                draft = draft.copy(
                                    availabilityDay = if (draft.availabilityDay == dayIndex) null else dayIndex
                                )
                            }
                        )
                    }
                }

                Text("Minimum experience", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "All", 3 to "3+ yrs", 5 to "5+ yrs").forEach { (yrs, lbl) ->
                        GlassChip(
                            label = lbl,
                            selected = draft.minExperience == yrs,
                            onClick = { draft = draft.copy(minExperience = yrs) }
                        )
                    }
                }

                Text("Minimum rating", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = SkillCircleColors.Secondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0f to "Any", 4.5f to "4.5+", 4.8f to "4.8+").forEach { (r, lbl) ->
                        GlassChip(
                            label = lbl,
                            selected = draft.minRating == r,
                            onClick = { draft = draft.copy(minRating = r) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(draft) }) {
                val count = draft.activeFilterCount
                Text(
                    text = if (count > 0) "Apply ($count)" else "Apply",
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { onApply(ExploreFilterState()) }) {
                Text("Reset", color = SkillCircleColors.Accent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileCompletenessCard(
    completeness: ProfileCompleteness,
    modifier: Modifier = Modifier,
    title: String = "Profile completeness",
    strong: Boolean = !completeness.isMatchable,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onMissingItemClick: ((String) -> Unit)? = null
) {
    val barColor = when {
        completeness.isComplete -> SkillCircleColors.Success
        completeness.isMatchable -> SkillCircleColors.Ink
        else -> SkillCircleColors.Accent
    }
    val badgeBg = when {
        completeness.isComplete -> SkillCircleColors.TagMintBg
        completeness.isMatchable -> SkillCircleColors.Base
        else -> SkillCircleColors.TagPeachBg
    }
    val badgeText = when {
        completeness.isComplete -> SkillCircleColors.TagMintText
        completeness.isMatchable -> SkillCircleColors.Ink
        else -> SkillCircleColors.TagPeachText
    }
    val subtitleText = when {
        completeness.isComplete -> "Your profile is complete and ready for matching."
        completeness.isMatchable -> "Ready for matching! Add ${completeness.missingItems.joinToString(", ").lowercase()} to stand out."
        else -> "Add ${completeness.requiredMissingItems.joinToString(", ").lowercase()} so people can discover and match with you."
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        strong = strong,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SkillCircleColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${completeness.completedSteps}/${completeness.totalSteps} · ${completeness.percent}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.72f))
                    .border(0.6.dp, SkillCircleColors.Hairline, CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(completeness.fraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }

            Text(
                text = subtitleText,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (completeness.isMatchable) SkillCircleColors.Secondary else SkillCircleColors.Ink
            )

            if (completeness.missingItems.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    completeness.missingItems.forEach { item ->
                        val isRequired = item in REQUIRED_MATCHABLE_ITEMS
                        val chipLabel = if (isRequired) "Add $item *" else "Add $item"
                        GlassChip(
                            label = chipLabel,
                            selected = false,
                            onClick = { onMissingItemClick?.invoke(item) }
                        )
                    }
                }
            }

            if (actionLabel != null && onActionClick != null) {
                PrimaryButton(
                    text = actionLabel,
                    height = 46.dp,
                    fontSize = 14,
                    onClick = onActionClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
