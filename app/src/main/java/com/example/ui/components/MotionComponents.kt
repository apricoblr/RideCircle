package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Centralized Material 3 motion tokens and reusable animation specs for RideCircle.
 * All interactive transitions stay crisp and responsive (<= 280ms).
 */
object RideMotion {
    const val FAST_MS = 200
    const val MEDIUM_MS = 260

    val snappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val gentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val detailEnter: EnterTransition =
        slideInHorizontally(
            animationSpec = tween(MEDIUM_MS, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> fullWidth / 6 }
        ) + fadeIn(animationSpec = tween(FAST_MS, easing = FastOutSlowInEasing))

    val detailExit: ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(FAST_MS, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> -fullWidth / 12 }
        ) + fadeOut(animationSpec = tween(180))

    val detailPopEnter: EnterTransition =
        slideInHorizontally(
            animationSpec = tween(MEDIUM_MS, easing = FastOutSlowInEasing),
            initialOffsetX = { fullWidth -> -fullWidth / 12 }
        ) + fadeIn(animationSpec = tween(FAST_MS))

    val detailPopExit: ExitTransition =
        slideOutHorizontally(
            animationSpec = tween(MEDIUM_MS, easing = FastOutSlowInEasing),
            targetOffsetX = { fullWidth -> fullWidth / 6 }
        ) + fadeOut(animationSpec = tween(180))

    val tabFadeEnter: EnterTransition =
        fadeIn(animationSpec = tween(190, easing = FastOutSlowInEasing))

    val tabFadeExit: ExitTransition =
        fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing))

    val bottomBarEnter: EnterTransition =
        slideInVertically(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            initialOffsetY = { it }
        ) + fadeIn(animationSpec = tween(180))

    val bottomBarExit: ExitTransition =
        slideOutVertically(
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            targetOffsetY = { it }
        ) + fadeOut(animationSpec = tween(150))

    val fabEnter: EnterTransition =
        scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            initialScale = 0.72f
        ) + fadeIn(animationSpec = tween(180))

    val fabExit: ExitTransition =
        scaleOut(
            animationSpec = tween(160),
            targetScale = 0.72f
        ) + fadeOut(animationSpec = tween(140))

    fun <T> innerTabContentTransform(): AnimatedContentTransitionScope<T>.() -> ContentTransform = {
        (fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
            slideInVertically(
                animationSpec = tween(220, easing = FastOutSlowInEasing),
                initialOffsetY = { it / 24 }
            ))
            .togetherWith(fadeOut(animationSpec = tween(140)))
    }
}

/**
 * Adds a subtle, tactile spring press scale alongside standard Material ripple feedback.
 */
fun Modifier.pressScaleClickable(
    pressedScale: Float = 0.98f,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Tactile 48.dp icon button with spring pop animation and smooth tint transition on state toggle.
 */
@Composable
fun SpringToggleIconButton(
    checked: Boolean,
    onClick: () -> Unit,
    checkedIcon: ImageVector,
    uncheckedIcon: ImageVector,
    checkedTint: Color,
    uncheckedTint: Color = TextSecondary,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    var pulseTrigger by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(1f) }
    val tint by animateColorAsState(
        targetValue = if (checked) checkedTint else uncheckedTint,
        animationSpec = tween(200),
        label = "toggle_icon_tint"
    )

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) {
            scale.snapTo(0.76f)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.42f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    IconButton(
        onClick = {
            pulseTrigger++
            onClick()
        },
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = if (checked) checkedIcon else uncheckedIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
        )
    }
}

/**
 * Centered heart burst overlay triggered when double-tapping a feed post photo.
 */
@Composable
fun HeartBurstOverlay(
    burstTrigger: Int,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    val scale = remember { Animatable(0.4f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            visible = true
            scale.snapTo(0.45f)
            alpha.snapTo(0.95f)
            scale.animateTo(
                targetValue = 1.15f,
                animationSpec = spring(
                    dampingRatio = 0.45f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            delay(220)
            alpha.animateTo(0f, animationSpec = tween(220))
            visible = false
        }
    }

    if (visible) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = RideOrange.copy(alpha = alpha.value),
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }
    }
}

/**
 * Smoothly animates integer counts on initial appearance and on subsequent value changes.
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = TextPrimary,
    fontWeight: FontWeight? = FontWeight.Bold,
    maxLines: Int = 1
) {
    var hasAppeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasAppeared = true
    }
    val animatedValue by animateIntAsState(
        targetValue = if (hasAppeared) targetValue else 0,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "animated_counter"
    )
    Text(
        text = "$prefix$animatedValue$suffix",
        style = style,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Smoothly animated pill-shaped progress bar for ratings, achievements, and multi-step flows.
 */
@Composable
fun AnimatedProgressBar(
    targetProgress: Float,
    color: Color = RideOrange,
    trackColor: Color = ElevatedCardHigh,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        started = true
    }
    val clamped = targetProgress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = if (started) clamped else 0f,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "animated_progress"
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape),
        color = color,
        trackColor = trackColor
    )
}
