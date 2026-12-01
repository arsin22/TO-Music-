package com.example.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppColors

@Immutable
class AppHaptics(
    private val view: View?,
    val enabled: Boolean
) {
    fun tap() {
        if (!enabled) return
        view?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun tick() {
        if (!enabled) return
        view?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun confirm() {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view?.performHapticFeedback(constant)
    }

    fun heavy() {
        if (!enabled) return
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

val LocalAppHaptics = staticCompositionLocalOf { AppHaptics(view = null, enabled = false) }
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberAppHaptics(enabled: Boolean): AppHaptics {
    val view = LocalView.current
    return remember(view, enabled) { AppHaptics(view = view, enabled = enabled) }
}

/**
 * Sculpted iOS-style Liquid Glass surface with diagonal optical refraction, top specular glare,
 * and layered catchlight bevel border.
 */
fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(22.dp),
    elevated: Boolean = false,
    selected: Boolean = false,
    highlightTint: Color? = null,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val colors = LocalAppColors.current
    val fillBrush = when {
        highlightTint != null -> Brush.linearGradient(
            colors = listOf(
                highlightTint.copy(alpha = if (colors.isDark) 0.34f else 0.24f),
                highlightTint.copy(alpha = if (colors.isDark) 0.14f else 0.11f),
                highlightTint.copy(alpha = if (colors.isDark) 0.22f else 0.16f)
            )
        )
        selected -> Brush.linearGradient(
            colors = listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.98f),
                colors.glassSurfaceSelected,
                if (colors.isDark) Color.White.copy(alpha = 0.095f) else Color.White.copy(alpha = 0.74f)
            )
        )
        elevated -> Brush.linearGradient(
            colors = listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.175f) else Color.White.copy(alpha = 0.94f),
                colors.glassFillTop,
                colors.glassFillBottom,
                if (colors.isDark) Color.White.copy(alpha = 0.065f) else Color.White.copy(alpha = 0.58f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                colors.glassSurfaceElevated,
                colors.glassSurface,
                if (colors.isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.44f)
            )
        )
    }

    val topGlareBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(
            alpha = when {
                highlightTint != null -> if (colors.isDark) 0.15f else 0.36f
                selected -> if (colors.isDark) 0.17f else 0.44f
                elevated -> if (colors.isDark) 0.115f else 0.36f
                else -> if (colors.isDark) 0.065f else 0.22f
            }
        ),
        0.34f to Color.Transparent,
        1.0f to Color.Transparent
    )

    val rimBrush = when {
        highlightTint != null -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.70f),
                highlightTint.copy(alpha = 0.38f),
                highlightTint.copy(alpha = 0.24f)
            )
        )
        selected -> Brush.linearGradient(
            colors = listOf(
                colors.glassRimSelectedTop,
                colors.glassRimSelectedBottom,
                colors.glassRimSelectedTop.copy(alpha = if (colors.isDark) 0.42f else 0.30f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                colors.glassRimTop,
                colors.glassRimBottom,
                if (colors.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.80f)
            )
        )
    }

    this
        .clip(shape)
        .background(fillBrush)
        .background(topGlareBrush)
        .border(borderWidth, rimBrush, shape)
}

/**
 * Springy physical press scale feedback that respects Reduce Motion.
 */
fun Modifier.springPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f
): Modifier = composed {
    val reduceMotion = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "spring_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun LiquidGlassChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        modifier = modifier
            .heightIn(min = 44.dp)
            .springPressScale(interactionSource, pressedScale = 0.94f)
            .liquidGlass(shape = shape, elevated = true, selected = selected)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.RadioButton,
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.6f),
            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.6f)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.textStrong,
                modifier = Modifier.size(15.dp)
            )
        }
        if (!selected && leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.textStrong else colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackFillColor by animateColorAsState(
        targetValue = if (checked) {
            if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF16161B).copy(alpha = 0.14f)
        } else {
            if (colors.isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.45f)
        },
        animationSpec = tween(200),
        label = "switch_track_fill"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = if (reduceMotion) tween(140) else spring(
            dampingRatio = 0.72f,
            stiffness = 440f
        ),
        label = "switch_thumb_offset"
    )
    val thumbScale by animateFloatAsState(
        targetValue = when {
            pressed && !reduceMotion -> 1.12f
            checked -> 1.0f
            else -> 0.94f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "switch_thumb_scale"
    )

    val trackRim = Brush.verticalGradient(
        colors = listOf(
            if (checked) colors.glassRimSelectedTop else colors.glassRimTop,
            if (checked) colors.glassRimSelectedBottom else colors.glassRimBottom
        )
    )
    val thumbFill = Brush.verticalGradient(
        colors = if (colors.isDark) {
            listOf(
                Color.White.copy(alpha = if (checked) 0.36f else 0.20f),
                Color.White.copy(alpha = if (checked) 0.18f else 0.08f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.98f),
                Color(0xFFE6E6EC).copy(alpha = 0.92f)
            )
        }
    )

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .width(54.dp)
            .height(32.dp)
            .clip(CircleShape)
            .background(trackFillColor)
            .border(1.dp, trackRim, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = {
                    haptics.tick()
                    onCheckedChange(!checked)
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .clip(CircleShape)
                .background(thumbFill)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.55f else 1f),
                            if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF14141A).copy(alpha = 0.18f)
                        )
                    ),
                    CircleShape
                )
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.5f),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.5f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.textStrong,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
