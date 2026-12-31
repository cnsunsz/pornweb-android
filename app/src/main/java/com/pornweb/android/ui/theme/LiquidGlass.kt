package com.pornweb.android.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** Reserved bottom clearance so scrollable lists glide cleanly underneath the floating dock. */
val LiquidDockBottomPadding = 104.dp

/**
 * Deep obsidian ambient canvas with whisper-soft warm & cool refractive light orbs
 * so Liquid Glass surfaces always have subtle color depth to refract.
 */
@Composable
fun AmbientGlassBackground(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D16),
                        PwBg,
                        Color(0xFF080A12)
                    )
                )
            )
    ) {
        val w = size.width
        val h = size.height
        // Top-right warm liquid amber ambient bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PwAccent.copy(alpha = 0.11f),
                    PwAccent.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                center = Offset(w * 0.90f, h * 0.06f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.90f, h * 0.06f)
        )
        // Mid-left cool sapphire mist bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF3B82F6).copy(alpha = 0.09f),
                    Color(0xFF1E3A8A).copy(alpha = 0.025f),
                    Color.Transparent
                ),
                center = Offset(w * 0.08f, h * 0.42f),
                radius = w * 0.90f
            ),
            radius = w * 0.90f,
            center = Offset(w * 0.08f, h * 0.42f)
        )
        // Bottom-right subtle warm refraction bloom behind the floating tab dock
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF9E2C).copy(alpha = 0.07f),
                    Color(0xFF6366F1).copy(alpha = 0.04f),
                    Color.Transparent
                ),
                center = Offset(w * 0.78f, h * 0.94f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * 0.78f, h * 0.94f)
        )
    }
}

/**
 * Core iOS 26 / iOS 27 Liquid Glass surface modifier:
 * - Real GPU backdrop blur via Haze (Android 12+) with polished frosted scrim fallback (Android 8-11)
 * - Optical caustic top highlight & directional 45-degree specular rim border
 * - Optional luminous accent tint when active/selected
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    hazeState: HazeState? = null,
    blurRadius: Dp = 26.dp,
    tint: Color = PwGlassTint,
    tintAlpha: Float = 0.54f,
    accentGlow: Color? = null,
    borderWidth: Dp = 0.9.dp,
    elevation: Dp = 0.dp
): Modifier = composed {
    val hazeStyle = remember(tint, tintAlpha, blurRadius, accentGlow) {
        val baseTint = accentGlow?.copy(alpha = 0.16f) ?: tint.copy(alpha = tintAlpha)
        HazeStyle(
            backgroundColor = PwBg,
            tints = listOf(HazeTint(baseTint)),
            blurRadius = blurRadius,
            noiseFactor = 0.07f,
            fallbackTint = HazeTint(
                accentGlow?.copy(alpha = 0.28f) ?: tint.copy(alpha = (tintAlpha + 0.30f).coerceAtMost(0.92f))
            )
        )
    }

    val specularRim = remember(accentGlow) {
        if (accentGlow != null) {
            Brush.linearGradient(
                colors = listOf(
                    accentGlow.copy(alpha = 0.75f),
                    Color.White.copy(alpha = 0.28f),
                    accentGlow.copy(alpha = 0.18f),
                    accentGlow.copy(alpha = 0.52f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.05f),
                    Color.White.copy(alpha = 0.22f)
                )
            )
        }
    }

    val causticSheen = remember(accentGlow) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (accentGlow != null) 0.18f else 0.12f),
                Color.White.copy(alpha = 0.03f),
                Color.Transparent,
                Color.White.copy(alpha = 0.04f)
            )
        )
    }

    var mod = this
    if (elevation > 0.dp) {
        mod = mod.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.55f),
            spotColor = (accentGlow ?: Color.Black).copy(alpha = if (accentGlow != null) 0.35f else 0.65f)
        )
    }
    mod = mod.clip(shape)
    mod = if (hazeState != null) {
        mod.hazeEffect(state = hazeState, style = hazeStyle)
    } else {
        mod.background(
            color = accentGlow?.copy(alpha = 0.18f) ?: tint.copy(alpha = (tintAlpha + 0.18f).coerceAtMost(0.84f)),
            shape = shape
        )
    }
    mod
        .background(brush = causticSheen, shape = shape)
        .border(width = borderWidth, brush = specularRim, shape = shape)
}

/**
 * Primary Liquid Glass card for grouped iOS 26/27 sections and panels.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    hazeState: HazeState? = null,
    accentGlow: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .liquidGlass(
                shape = shape,
                hazeState = hazeState,
                tint = PwGlassElevatedTint,
                tintAlpha = 0.50f,
                accentGlow = accentGlow,
                borderWidth = 0.9.dp
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Hairline separator for inside Liquid Glass grouped cards.
 */
@Composable
fun LiquidGlassDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.6.dp,
        color = Color.White.copy(alpha = 0.10f)
    )
}

data class LiquidNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

/**
 * Signature iOS 26 / iOS 27 Floating Liquid Glass Tab Bar:
 * - Left floating capsule dock (4 primary tabs) with a spring-animated sliding refractive glass lens
 * - Right detached circular Liquid Glass Search orb
 * - Real backdrop blur over live scrolling media artwork underneath
 */
@Composable
fun LiquidGlassTabBar(
    primaryTabs: List<LiquidNavTab>,
    selectedPrimaryIndex: Int,
    searchSelected: Boolean,
    hazeState: HazeState,
    onSelectPrimary: (LiquidNavTab) -> Unit,
    onSelectSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val dockHeight = 64.dp
    val innerPad = 5.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: 4-tab primary floating Liquid Glass capsule with sliding refractive lens
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(dockHeight)
                .liquidGlass(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 30.dp,
                    tint = Color(0xFF141926),
                    tintAlpha = 0.56f,
                    borderWidth = 1.dp,
                    elevation = 18.dp
                )
                .padding(innerPad)
        ) {
            val count = primaryTabs.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count
            val hasPrimarySelection = selectedPrimaryIndex in primaryTabs.indices

            val targetOffset = if (hasPrimarySelection) slotWidth * selectedPrimaryIndex else 0.dp
            val indicatorOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 430f
                ),
                label = "liquidLensOffset"
            )
            val indicatorAlpha by animateFloatAsState(
                targetValue = if (hasPrimarySelection) 1f else 0f,
                animationSpec = tween(220),
                label = "liquidLensAlpha"
            )
            val indicatorScale by animateFloatAsState(
                targetValue = if (hasPrimarySelection) 1f else 0.82f,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
                label = "liquidLensScale"
            )

            // Sliding Liquid Glass Lens Pill
            if (indicatorAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .scale(indicatorScale)
                        .alpha(indicatorAlpha)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.24f),
                                    PwAccent.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            width = 0.9.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.58f),
                                    PwAccentGlow.copy(alpha = 0.36f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.36f)
                                )
                            ),
                            shape = CircleShape
                        )
                )
            }

            // Tab buttons
            Row(modifier = Modifier.fillMaxSize()) {
                primaryTabs.forEachIndexed { index, tab ->
                    val selected = index == selectedPrimaryIndex
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = when {
                            pressed -> 0.91f
                            selected -> 1.03f
                            else -> 1f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tabScale"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) PwAccentGlow else Color.White.copy(alpha = 0.66f),
                        animationSpec = tween(200),
                        label = "tabColor"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPrimary(tab)
                                }
                            )
                            .scale(pressScale),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = contentColor,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Right: Detached Circular Liquid Glass Search Orb (signature iOS 26/27 silhouette)
        val searchInteraction = remember { MutableInteractionSource() }
        val searchPressed by searchInteraction.collectIsPressedAsState()
        val orbScale by animateFloatAsState(
            targetValue = when {
                searchPressed -> 0.90f
                searchSelected -> 1.05f
                else -> 1f
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "searchOrbScale"
        )
        val orbIconColor by animateColorAsState(
            targetValue = if (searchSelected) PwAccentGlow else Color.White.copy(alpha = 0.84f),
            animationSpec = tween(200),
            label = "searchOrbColor"
        )

        Box(
            modifier = Modifier
                .size(dockHeight)
                .scale(orbScale)
                .liquidGlass(
                    shape = CircleShape,
                    hazeState = hazeState,
                    blurRadius = 30.dp,
                    tint = Color(0xFF141926),
                    tintAlpha = 0.56f,
                    accentGlow = if (searchSelected) PwAccent else null,
                    borderWidth = if (searchSelected) 1.2.dp else 1.dp,
                    elevation = 18.dp
                )
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSearch()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "搜索",
                tint = orbIconColor,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

/**
 * Floating frosted Liquid Glass Top Header bar that scrolling content glides beneath.
 */
@Composable
fun LiquidGlassTopHeader(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = remember {
        HazeStyle(
            backgroundColor = PwBg,
            tints = listOf(HazeTint(Color(0xFF0D111B).copy(alpha = 0.62f))),
            blurRadius = 26.dp,
            noiseFactor = 0.06f,
            fallbackTint = HazeTint(Color(0xFF0E121D).copy(alpha = 0.90f))
        )
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .hazeEffect(state = hazeState, style = style)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    )
                )
            )
            .drawWithContent {
                drawContent()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.22f),
                            PwAccent.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    start = Offset(0f, size.height - 0.8f),
                    end = Offset(size.width, size.height - 0.8f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .statusBarsPadding(),
        content = content
    )
}

/**
 * Circular Liquid Glass icon button (used for floating Back orbs, Close buttons, quick actions).
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    hazeState: HazeState? = null,
    accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "glassIconScale"
    )
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .liquidGlass(
                shape = CircleShape,
                hazeState = hazeState,
                blurRadius = 22.dp,
                tint = Color(0xFF141824),
                tintAlpha = 0.56f,
                accentGlow = accentGlow,
                borderWidth = 0.9.dp,
                elevation = 8.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Convenience floating circular back button with Liquid Glass styling.
 */
@Composable
fun LiquidGlassBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    LiquidGlassIconButton(
        onClick = onClick,
        modifier = modifier,
        hazeState = hazeState
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "返回",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Refined iOS 26/27 sliding Liquid Glass Segmented Control (选项卡 / 分段选择器).
 */
@Composable
fun <T> LiquidGlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .liquidGlass(
                shape = CircleShape,
                tint = Color(0xFF0E121D),
                tintAlpha = 0.65f,
                borderWidth = 0.85.dp
            )
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val thumbOffset by animateDpAsState(
            targetValue = slotWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
            label = "segThumbOffset"
        )

        // Sliding luminous glass pill thumb
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(slotWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            PwAccent.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            PwAccentGlow.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                val isSel = value == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSel) Color.White else PwMuted,
                    animationSpec = tween(180),
                    label = "segTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isSel) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(value)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tactile frosted Liquid Glass pill chip for filters, genres, episodes, and playback options.
 */
@Composable
fun LiquidGlassPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showDropdownArrow: Boolean = false,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "chipScale"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) PwAccentGlow else Color.White.copy(alpha = 0.84f),
        animationSpec = tween(180),
        label = "chipColor"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.5f)
            .height(36.dp)
            .liquidGlass(
                shape = CircleShape,
                tint = Color(0xFF171C2A),
                tintAlpha = if (selected) 0.62f else 0.48f,
                accentGlow = if (selected) PwAccent else null,
                borderWidth = if (selected) 1.dp else 0.8.dp
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(
                start = if (leadingIcon != null) 11.dp else 14.dp,
                end = if (showDropdownArrow) 9.dp else 14.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showDropdownArrow) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Capsule Liquid Glass Search Input Bar with animated clear button.
 */
@Composable
fun LiquidGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .liquidGlass(
                shape = CircleShape,
                tint = Color(0xFF171C2B),
                tintAlpha = 0.62f,
                accentGlow = if (query.isNotEmpty()) PwAccent else null,
                borderWidth = 0.9.dp
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (query.isNotEmpty()) PwAccentGlow else PwMuted,
            modifier = Modifier.size(20.dp)
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = PwMuted.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = PwOnBg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(PwAccent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(150)) + scaleIn(tween(150)),
            exit = fadeOut(tween(120)) + scaleOut(tween(120))
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "清除",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Luminous Liquid Amber Primary CTA Pill Button.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "primaryBtnScale"
    )
    Row(
        modifier = modifier
            .height(height)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.48f)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = CircleShape,
                ambientColor = PwAccent.copy(alpha = 0.35f),
                spotColor = PwAccent.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFC154),
                        PwAccent,
                        Color(0xFFE5890A)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.14f),
                        Color(0xFFFFDF9E).copy(alpha = 0.42f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Frosted Translucent Liquid Glass Secondary Pill Button.
 */
@Composable
fun LiquidGlassSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    height: Dp = 46.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "secBtnScale"
    )
    Row(
        modifier = modifier
            .height(height)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.48f)
            .liquidGlass(
                shape = CircleShape,
                tint = if (danger) Color(0xFF3A1419) else Color(0xFF1A2030),
                tintAlpha = 0.62f,
                accentGlow = if (danger) PwDanger else null,
                borderWidth = 0.9.dp
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/**
 * Frosted Liquid Glass TextField for auth, settings, and dialogs.
 */
@Composable
fun LiquidGlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = singleLine,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PwAccent.copy(alpha = 0.85f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
            disabledBorderColor = Color.White.copy(alpha = 0.08f),
            focusedContainerColor = Color.White.copy(alpha = 0.07f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.045f),
            disabledContainerColor = Color.White.copy(alpha = 0.03f),
            focusedLabelColor = PwAccentGlow,
            unfocusedLabelColor = PwMuted,
            cursorColor = PwAccent,
            focusedTextColor = PwOnBg,
            unfocusedTextColor = PwOnBg
        ),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Styled frosted dark dropdown menu with active checkmark indicator.
 */
@Composable
fun <T> LiquidGlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(18.dp),
        containerColor = Color(0xEE141926),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.18f))
    ) {
        items.forEach { (value, label) ->
            val isSelected = value == selected
            DropdownMenuItem(
                text = {
                    Text(
                        text = label,
                        color = if (isSelected) PwAccentGlow else PwOnBg,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = PwAccentGlow,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                },
                onClick = {
                    onSelect(value)
                    onDismissRequest()
                }
            )
        }
    }
}

/**
 * Frosted iOS-style switch with luminous liquid amber active track.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = PwAccent,
            checkedBorderColor = PwAccentGlow.copy(alpha = 0.65f),
            uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
            uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
            uncheckedBorderColor = Color.White.copy(alpha = 0.22f)
        )
    )
}

/**
 * Frosted Liquid Glass Modal Dialog replacing generic Material AlertDialog.
 */
@Composable
fun LiquidGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .liquidGlass(
                    shape = RoundedCornerShape(28.dp),
                    tint = Color(0xFF131826),
                    tintAlpha = 0.86f,
                    borderWidth = 1.dp,
                    elevation = 24.dp
                )
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PwOnBg
            )
            Spacer(Modifier.height(14.dp))
            content()
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/**
 * Crisp small frosted badge pill (e.g. count, status, year, rating).
 */
@Composable
fun LiquidGlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val fg = accent ?: Color.White.copy(alpha = 0.90f)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(
                color = (accent ?: Color.White).copy(alpha = if (accent != null) 0.18f else 0.11f)
            )
            .border(
                width = 0.75.dp,
                color = (accent ?: Color.White).copy(alpha = if (accent != null) 0.42f else 0.22f),
                shape = CircleShape
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
