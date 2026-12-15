package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.avatar.AvatarAnimationMode
import com.example.avatar.AvatarSizeOption
import com.example.avatar.AvatarStyle
import com.example.avatar.JarvisAvatarState
import com.example.avatar.RobotHeadShape
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisIsDarkTheme
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// Exclusive Robot-Head purple accents — the ONLY purple elements in both Light and Dark themes.
private val RobotPurpleLightPrimary = Color(0xFF7C3AED)
private val RobotPurpleLightGlow = Color(0xFF9333EA)
private val RobotPurpleLightSoft = Color(0xFFC084FC)
private val RobotPurpleDarkPrimary = Color(0xFFA855F7)
private val RobotPurpleDarkGlow = Color(0xFF9333EA)
private val RobotPurpleDarkSoft = Color(0xFFD8B4FE)
private val RobotPurpleSleep = Color(0xFF6D5A8E)

private val RobotChassisLightTop = Color(0xFFFFFFFF)
private val RobotChassisLightBottom = Color(0xFFEEEEF3)
private val RobotChassisDarkTop = Color(0xFF16161C)
private val RobotChassisDarkBottom = Color(0xFF07070A)
private val RobotVisorLight = Color(0xFF121218)
private val RobotVisorDark = Color(0xFF040406)

/**
 * UI status pill / header tint for non-robot elements: strictly monochrome + red on ERROR
 * so purple remains exclusive to the Robot-Head avatar.
 */
@Composable
fun avatarAccentForState(state: JarvisAvatarState): Color = when (state) {
    JarvisAvatarState.ERROR -> JarvisAlertRed
    JarvisAvatarState.SLEEPING -> JarvisTextMuted
    else -> JarvisTextPrimary
}

@Composable
private fun robotPrimaryAccentForState(state: JarvisAvatarState, isDark: Boolean): Color = when (state) {
    JarvisAvatarState.ERROR -> JarvisAlertRed
    JarvisAvatarState.SLEEPING -> RobotPurpleSleep
    JarvisAvatarState.IDLE -> if (isDark) RobotPurpleDarkPrimary else RobotPurpleLightPrimary
    JarvisAvatarState.LISTENING,
    JarvisAvatarState.THINKING,
    JarvisAvatarState.SEARCHING,
    JarvisAvatarState.WORKING,
    JarvisAvatarState.SPEAKING,
    JarvisAvatarState.HAPPY -> if (isDark) RobotPurpleDarkSoft else RobotPurpleLightGlow
}

@Composable
private fun robotSecondaryAccentForState(state: JarvisAvatarState, isDark: Boolean): Color = when (state) {
    JarvisAvatarState.ERROR -> Color(0xFFFCA5A5)
    JarvisAvatarState.SLEEPING -> Color(0xFF4C3F68)
    else -> if (isDark) Color(0xFFE9D5FF) else RobotPurpleLightSoft
}

fun avatarSizeMultiplier(sizeOption: AvatarSizeOption): Float = when (sizeOption) {
    AvatarSizeOption.SMALL -> 0.84f
    AvatarSizeOption.MEDIUM -> 1.0f
    AvatarSizeOption.LARGE -> 1.16f
}

/**
 * Unified JARVIS Avatar supporting all 3 styles (Orb, Robot-Head, Orb + Robot-Head),
 * 4 robot head shapes (Circle, Square, Rectangle, Hexagon), 3 animation modes (Full, Reduced, Off),
 * 3 size presets, and all 9 reactive states.
 */
@Composable
fun JarvisUnifiedAvatar(
    state: JarvisAvatarState,
    baseSize: Dp,
    avatarStyle: AvatarStyle = AvatarStyle.ORB_AND_ROBOT,
    robotShape: RobotHeadShape = RobotHeadShape.CIRCLE,
    animationMode: AvatarAnimationMode = AvatarAnimationMode.FULL,
    sizeOption: AvatarSizeOption = AvatarSizeOption.MEDIUM,
    voiceRmsProvider: (() -> Float)? = null,
    modifier: Modifier = Modifier
) {
    val scaledSize = (baseSize.value * avatarSizeMultiplier(sizeOption)).dp
    val isActive = state == JarvisAvatarState.LISTENING ||
        state == JarvisAvatarState.THINKING ||
        state == JarvisAvatarState.SEARCHING ||
        state == JarvisAvatarState.WORKING ||
        state == JarvisAvatarState.SPEAKING
    val isError = state == JarvisAvatarState.ERROR
    val isIdle = state == JarvisAvatarState.IDLE || state == JarvisAvatarState.SLEEPING
    val animateOrb = animationMode != AvatarAnimationMode.OFF

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .semantics { contentDescription = "JARVIS Avatar: ${state.displayLabel}" }
            .testTag("jarvis_unified_avatar")
    ) {
        when (avatarStyle) {
            AvatarStyle.ORB -> {
                JarvisHologramOrb(
                    size = scaledSize,
                    activeGold = isActive,
                    voiceRmsProvider = voiceRmsProvider,
                    alertRed = isError,
                    idleCyan = isIdle,
                    animateMotion = animateOrb
                )
            }

            AvatarStyle.ROBOT_HEAD -> {
                JarvisRobotHeadAvatar(
                    state = state,
                    size = scaledSize,
                    shape = robotShape,
                    animationMode = animationMode,
                    voiceRmsProvider = voiceRmsProvider
                )
            }

            AvatarStyle.ORB_AND_ROBOT -> {
                if (scaledSize < 44.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        JarvisHologramOrb(
                            size = scaledSize * 0.72f,
                            activeGold = isActive,
                            voiceRmsProvider = voiceRmsProvider,
                            alertRed = isError,
                            idleCyan = isIdle,
                            animateMotion = animateOrb
                        )
                        JarvisRobotHeadAvatar(
                            state = state,
                            size = scaledSize * 0.92f,
                            shape = robotShape,
                            animationMode = animationMode,
                            voiceRmsProvider = voiceRmsProvider
                        )
                    }
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        JarvisHologramOrb(
                            size = scaledSize,
                            activeGold = isActive,
                            voiceRmsProvider = voiceRmsProvider,
                            alertRed = isError,
                            idleCyan = isIdle,
                            animateMotion = animateOrb
                        )
                        JarvisRobotHeadAvatar(
                            state = state,
                            size = scaledSize * 0.62f,
                            shape = robotShape,
                            animationMode = animationMode,
                            voiceRmsProvider = voiceRmsProvider
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight state-only Robot-Head icon intended for the Wearable HUD header
 * without infinite animation loops or heavy particle rendering.
 */
@Composable
fun JarvisWearableStateRobotIcon(
    state: JarvisAvatarState,
    shape: RobotHeadShape = RobotHeadShape.CIRCLE,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    JarvisRobotHeadAvatar(
        state = state,
        size = size,
        shape = shape,
        animationMode = AvatarAnimationMode.OFF,
        lightweightStateOnly = true,
        modifier = modifier.testTag("wearable_state_robot_icon")
    )
}

/**
 * Animated 9-state Robot-Head Avatar built with Jetpack Compose Canvas.
 * Uses exclusive purple glow, eyes/face accents, and state ring in both Light & Dark themes
 * (red only for ERROR), with crisp Light-white or Dark-black chassis.
 */
@Composable
fun JarvisRobotHeadAvatar(
    state: JarvisAvatarState,
    size: Dp,
    shape: RobotHeadShape = RobotHeadShape.CIRCLE,
    animationMode: AvatarAnimationMode = AvatarAnimationMode.FULL,
    voiceRmsProvider: (() -> Float)? = null,
    lightweightStateOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = JarvisIsDarkTheme
    val accentColor by animateColorAsState(
        targetValue = robotPrimaryAccentForState(state, isDark),
        animationSpec = tween(durationMillis = if (animationMode == AvatarAnimationMode.OFF) 0 else 280),
        label = "robot_accent"
    )
    val secondaryColor by animateColorAsState(
        targetValue = robotSecondaryAccentForState(state, isDark),
        animationSpec = tween(durationMillis = if (animationMode == AvatarAnimationMode.OFF) 0 else 280),
        label = "robot_secondary"
    )
    val chassisTop = if (isDark) RobotChassisDarkTop else RobotChassisLightTop
    val chassisBottom = if (isDark) RobotChassisDarkBottom else RobotChassisLightBottom
    val visorColor = if (isDark) RobotVisorDark else RobotVisorLight

    val useFullMotion = animationMode == AvatarAnimationMode.FULL && !lightweightStateOnly
    val useReducedMotion = animationMode == AvatarAnimationMode.REDUCED && !lightweightStateOnly

    val transition = rememberInfiniteTransition(label = "robot_head_anim")
    val pulsePhase = if (useFullMotion || useReducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        state == JarvisAvatarState.ERROR -> 550
                        state == JarvisAvatarState.SLEEPING -> 2600
                        useReducedMotion -> 2400
                        else -> 1400
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val cyclePhase = if (useFullMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        JarvisAvatarState.WORKING -> 1500
                        JarvisAvatarState.SEARCHING -> 2000
                        JarvisAvatarState.THINKING -> 2200
                        JarvisAvatarState.SPEAKING -> 900
                        JarvisAvatarState.LISTENING -> 1200
                        else -> 3600
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "cycle_phase"
        )
    } else {
        remember { mutableFloatStateOf(45f) }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Robot avatar ${state.displayLabel}" }
            .testTag("jarvis_robot_head_avatar")
    ) {
        val minDim = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val strokeThin = (minDim * 0.048f).coerceAtLeast(1.4f)
        val pulse = pulsePhase.value
        val angle = cyclePhase.value
        val rms = (voiceRmsProvider?.invoke() ?: 0f).coerceIn(0f, 1f)

        val headWidth = when (shape) {
            RobotHeadShape.RECTANGLE -> minDim * 0.86f
            RobotHeadShape.SQUARE -> minDim * 0.76f
            RobotHeadShape.HEXAGON -> minDim * 0.80f
            RobotHeadShape.CIRCLE -> minDim * 0.78f
        }
        val headHeight = when (shape) {
            RobotHeadShape.RECTANGLE -> minDim * 0.66f
            RobotHeadShape.SQUARE -> minDim * 0.76f
            RobotHeadShape.HEXAGON -> minDim * 0.76f
            RobotHeadShape.CIRCLE -> minDim * 0.78f
        }
        val headCenter = Offset(center.x, center.y + minDim * 0.055f)
        val headLeft = headCenter.x - headWidth / 2f
        val headTop = headCenter.y - headHeight / 2f

        // 1. Subtle purple state glow / aura around the robot-head (lightweight skips radial glow)
        if (!lightweightStateOnly) {
            val auraScale = if (isDark) 0.78f else 1f
            val auraAlpha = auraScale * when (state) {
                JarvisAvatarState.SLEEPING -> 0.12f
                JarvisAvatarState.IDLE -> 0.22f + pulse * 0.07f
                else -> 0.28f + pulse * 0.12f
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = auraAlpha), Color.Transparent),
                    center = headCenter,
                    radius = minDim * 0.56f
                ),
                radius = minDim * 0.56f,
                center = headCenter
            )
        }

        // 2. Top antenna & beacon
        val antennaBaseY = headTop
        val antennaTipY = (headTop - minDim * 0.14f).coerceAtLeast(minDim * 0.04f)
        drawLine(
            color = accentColor.copy(alpha = 0.92f),
            start = Offset(headCenter.x, antennaBaseY),
            end = Offset(headCenter.x, antennaTipY + minDim * 0.03f),
            strokeWidth = strokeThin * 0.85f,
            cap = StrokeCap.Round
        )
        val beaconRadius = (minDim * 0.055f) * (if (useFullMotion && state != JarvisAvatarState.SLEEPING) 0.85f + pulse * 0.35f else 1f)
        drawCircle(
            color = if (state == JarvisAvatarState.SLEEPING) RobotPurpleSleep else accentColor,
            radius = beaconRadius,
            center = Offset(headCenter.x, antennaTipY + beaconRadius * 0.5f)
        )

        // 3. Side audio sensors / listening radar ears
        val earWidth = minDim * 0.06f
        val earHeight = headHeight * 0.34f
        val earTop = headCenter.y - earHeight / 2f
        drawRoundRect(
            color = accentColor.copy(alpha = if (state == JarvisAvatarState.LISTENING) 0.95f else 0.72f),
            topLeft = Offset(headLeft - earWidth * 0.8f, earTop),
            size = Size(earWidth, earHeight),
            cornerRadius = CornerRadius(earWidth / 2f, earWidth / 2f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = if (state == JarvisAvatarState.LISTENING) 0.95f else 0.72f),
            topLeft = Offset(headLeft + headWidth - earWidth * 0.2f, earTop),
            size = Size(earWidth, earHeight),
            cornerRadius = CornerRadius(earWidth / 2f, earWidth / 2f)
        )

        if (state == JarvisAvatarState.LISTENING && useFullMotion) {
            val waveOffset = minDim * (0.04f + 0.05f * pulse)
            drawArc(
                color = accentColor.copy(alpha = 0.72f * (1f - pulse * 0.4f)),
                startAngle = 145f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(headLeft - waveOffset * 2f, headCenter.y - headHeight * 0.32f),
                size = Size(waveOffset * 2f, headHeight * 0.64f),
                style = Stroke(width = strokeThin * 0.65f, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor.copy(alpha = 0.72f * (1f - pulse * 0.4f)),
                startAngle = -35f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(headLeft + headWidth, headCenter.y - headHeight * 0.32f),
                size = Size(waveOffset * 2f, headHeight * 0.64f),
                style = Stroke(width = strokeThin * 0.65f, cap = StrokeCap.Round)
            )
        }

        // 4. Outer head silhouette (Circle / Square / Rectangle / Hexagon)
        drawRobotChassis(
            shape = shape,
            headLeft = headLeft,
            headTop = headTop,
            headWidth = headWidth,
            headHeight = headHeight,
            headCenter = headCenter,
            chassisTop = chassisTop,
            chassisBottom = chassisBottom,
            accentColor = accentColor,
            strokeWidth = strokeThin
        )

        // 5. Inner visor plate
        val visorMarginX = headWidth * 0.14f
        val visorMarginY = headHeight * 0.17f
        val visorLeft = headLeft + visorMarginX
        val visorTop = headTop + visorMarginY
        val visorWidth = headWidth - visorMarginX * 2f
        val visorHeight = headHeight - visorMarginY * 2f
        drawRoundRect(
            color = visorColor,
            topLeft = Offset(visorLeft, visorTop),
            size = Size(visorWidth, visorHeight),
            cornerRadius = CornerRadius(visorHeight * 0.28f, visorHeight * 0.28f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.48f),
            topLeft = Offset(visorLeft, visorTop),
            size = Size(visorWidth, visorHeight),
            cornerRadius = CornerRadius(visorHeight * 0.28f, visorHeight * 0.28f),
            style = Stroke(width = (strokeThin * 0.45f).coerceAtLeast(1f))
        )

        // 6. State-specific working / searching rings or telemetry
        if (!lightweightStateOnly && state == JarvisAvatarState.WORKING) {
            val ringPad = minDim * 0.04f
            val sweepStart = if (useFullMotion) angle else 0f
            drawArc(
                color = accentColor.copy(alpha = 0.92f),
                startAngle = sweepStart,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(headLeft - ringPad, headTop - ringPad),
                size = Size(headWidth + ringPad * 2f, headHeight + ringPad * 2f),
                style = Stroke(width = strokeThin * 0.72f, cap = StrokeCap.Round)
            )
            drawArc(
                color = secondaryColor.copy(alpha = 0.85f),
                startAngle = sweepStart + 180f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(headLeft - ringPad, headTop - ringPad),
                size = Size(headWidth + ringPad * 2f, headHeight + ringPad * 2f),
                style = Stroke(width = strokeThin * 0.72f, cap = StrokeCap.Round)
            )
        }

        if (!lightweightStateOnly && state == JarvisAvatarState.SEARCHING) {
            val radarAngleRad = ((if (useFullMotion) angle else 45f) * PI / 180.0).toFloat()
            val scanX = visorLeft + visorWidth * 0.5f + cos(radarAngleRad) * visorWidth * 0.36f
            drawLine(
                color = secondaryColor.copy(alpha = 0.82f),
                start = Offset(scanX, visorTop + visorHeight * 0.1f),
                end = Offset(scanX, visorTop + visorHeight * 0.9f),
                strokeWidth = strokeThin * 0.65f,
                cap = StrokeCap.Round
            )
        }

        // 7. Eyes & Mouth Expressions for all 9 States (purple accents, red for ERROR)
        val eyeY = visorTop + visorHeight * 0.39f
        val eyeOffsetX = visorWidth * 0.22f
        val leftEyeCenter = Offset(headCenter.x - eyeOffsetX, eyeY)
        val rightEyeCenter = Offset(headCenter.x + eyeOffsetX, eyeY)
        val eyeRadius = (visorHeight * 0.145f).coerceAtLeast(1.8f)

        val thinkShiftX = if (state == JarvisAvatarState.THINKING && useFullMotion) {
            sin(angle * PI.toFloat() / 180f) * eyeRadius * 0.65f
        } else 0f
        val blinkScaleY = if (state == JarvisAvatarState.IDLE && useFullMotion && pulse > 0.94f) 0.22f else 1f
        val eyeGlowColor = if (state == JarvisAvatarState.ERROR) accentColor else secondaryColor

        when (state) {
            JarvisAvatarState.ERROR -> {
                val r = eyeRadius * 0.9f
                val stroke = (strokeThin * 0.95f).coerceAtLeast(1.5f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawLine(accentColor, Offset(eye.x - r, eye.y - r), Offset(eye.x + r, eye.y + r), stroke, StrokeCap.Round)
                    drawLine(accentColor, Offset(eye.x - r, eye.y + r), Offset(eye.x + r, eye.y - r), stroke, StrokeCap.Round)
                }
            }

            JarvisAvatarState.HAPPY -> {
                val r = eyeRadius * 1.15f
                val stroke = (strokeThin * 0.95f).coerceAtLeast(1.5f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawArc(
                        color = eyeGlowColor,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(eye.x - r, eye.y - r * 0.55f),
                        size = Size(r * 2f, r * 1.4f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            JarvisAvatarState.SLEEPING -> {
                val r = eyeRadius * 1.1f
                val stroke = (strokeThin * 0.85f).coerceAtLeast(1.4f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawArc(
                        color = eyeGlowColor,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(eye.x - r, eye.y - r * 0.35f),
                        size = Size(r * 2f, r * 1.1f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            JarvisAvatarState.WORKING -> {
                val r = eyeRadius * 1.1f
                val stroke = (strokeThin * 0.95f).coerceAtLeast(1.4f)
                drawLine(eyeGlowColor, Offset(leftEyeCenter.x - r, leftEyeCenter.y - r * 0.35f), Offset(leftEyeCenter.x + r, leftEyeCenter.y + r * 0.25f), stroke, StrokeCap.Round)
                drawLine(eyeGlowColor, Offset(rightEyeCenter.x - r, rightEyeCenter.y + r * 0.25f), Offset(rightEyeCenter.x + r, rightEyeCenter.y - r * 0.35f), stroke, StrokeCap.Round)
                drawCircle(eyeGlowColor, eyeRadius * 0.65f, Offset(leftEyeCenter.x, leftEyeCenter.y + eyeRadius * 0.35f))
                drawCircle(eyeGlowColor, eyeRadius * 0.65f, Offset(rightEyeCenter.x, rightEyeCenter.y + eyeRadius * 0.35f))
            }

            JarvisAvatarState.SEARCHING -> {
                val ringStroke = (strokeThin * 0.7f).coerceAtLeast(1.2f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawCircle(accentColor, eyeRadius * 1.15f, eye, style = Stroke(width = ringStroke))
                    drawCircle(secondaryColor, eyeRadius * 0.48f, eye)
                }
            }

            JarvisAvatarState.SPEAKING -> {
                val r = eyeRadius * 1.1f
                val stroke = (strokeThin * 0.95f).coerceAtLeast(1.5f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawArc(
                        color = eyeGlowColor,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(eye.x - r, eye.y - r * 0.7f),
                        size = Size(r * 2f, r * 1.5f),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawCircle(secondaryColor, eyeRadius * 0.45f, Offset(eye.x, eye.y + eyeRadius * 0.15f))
                }
            }

            else -> {
                val eyeScale = if (state == JarvisAvatarState.LISTENING) 1.12f else 1f
                val rx = eyeRadius * eyeScale
                val ry = (eyeRadius * eyeScale * blinkScaleY).coerceAtLeast(1.2f)
                listOf(leftEyeCenter, rightEyeCenter).forEach { eye ->
                    drawOval(
                        color = secondaryColor,
                        topLeft = Offset(eye.x - rx + thinkShiftX, eye.y - ry),
                        size = Size(rx * 2f, ry * 2f)
                    )
                    if (ry > 2.2f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.9f),
                            radius = (rx * 0.32f).coerceAtLeast(1f),
                            center = Offset(eye.x - rx * 0.25f + thinkShiftX, eye.y - ry * 0.25f)
                        )
                    }
                }
            }
        }

        // 8. Mouth / Telemetry Equalizer
        val mouthY = visorTop + visorHeight * 0.74f
        val mouthWidth = visorWidth * 0.44f
        val mouthStroke = (strokeThin * 0.85f).coerceAtLeast(1.3f)

        when (state) {
            JarvisAvatarState.SPEAKING, JarvisAvatarState.LISTENING -> {
                val bars = 5
                val barSpacing = mouthWidth / bars
                val barW = (barSpacing * 0.56f).coerceAtLeast(1.4f)
                val maxAmp = visorHeight * 0.18f
                val voiceBoost = if (rms > 0.05f) rms else if (useFullMotion) (0.35f + 0.55f * abs(sin(angle * PI.toFloat() / 180f))) else 0.5f
                for (i in 0 until bars) {
                    val phaseMod = abs(sin((angle * 2f + i * 52f) * PI.toFloat() / 180f))
                    val barFactor = if (useFullMotion) (0.35f + 0.65f * ((voiceBoost + phaseMod) * 0.5f)) else 0.55f
                    val barH = (maxAmp * barFactor).coerceAtLeast(2.2f)
                    val bx = headCenter.x - mouthWidth / 2f + i * barSpacing + (barSpacing - barW) / 2f
                    drawRoundRect(
                        color = if (i % 2 == 0) secondaryColor else accentColor,
                        topLeft = Offset(bx, mouthY - barH),
                        size = Size(barW, barH * 2f),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            JarvisAvatarState.HAPPY -> {
                drawArc(
                    color = secondaryColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(headCenter.x - mouthWidth * 0.48f, mouthY - visorHeight * 0.16f),
                    size = Size(mouthWidth * 0.96f, visorHeight * 0.26f),
                    style = Stroke(width = mouthStroke, cap = StrokeCap.Round)
                )
            }

            JarvisAvatarState.ERROR -> {
                drawArc(
                    color = accentColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(headCenter.x - mouthWidth * 0.45f, mouthY - visorHeight * 0.02f),
                    size = Size(mouthWidth * 0.90f, visorHeight * 0.24f),
                    style = Stroke(width = mouthStroke, cap = StrokeCap.Round)
                )
            }

            JarvisAvatarState.THINKING -> {
                val dots = 3
                val dotGap = mouthWidth * 0.34f
                for (i in 0 until dots) {
                    val activeDot = if (useFullMotion) ((angle / 120f).toInt() % 3 == i) else (i == 1)
                    drawCircle(
                        color = if (activeDot) secondaryColor else accentColor.copy(alpha = 0.5f),
                        radius = (visorHeight * if (activeDot) 0.068f else 0.048f).coerceAtLeast(1.3f),
                        center = Offset(headCenter.x - dotGap + i * dotGap, mouthY)
                    )
                }
            }

            JarvisAvatarState.SLEEPING -> {
                drawLine(
                    color = secondaryColor.copy(alpha = 0.8f),
                    start = Offset(headCenter.x - mouthWidth * 0.25f, mouthY),
                    end = Offset(headCenter.x + mouthWidth * 0.25f, mouthY),
                    strokeWidth = mouthStroke * 0.8f,
                    cap = StrokeCap.Round
                )
                if (!lightweightStateOnly) {
                    val zx = headLeft + headWidth * 0.82f
                    val zy = headTop + headHeight * (0.14f - (if (useFullMotion) pulse * 0.08f else 0f))
                    val zs = minDim * 0.08f
                    val zStroke = (strokeThin * 0.55f).coerceAtLeast(1f)
                    drawLine(secondaryColor, Offset(zx, zy), Offset(zx + zs, zy), zStroke, StrokeCap.Round)
                    drawLine(secondaryColor, Offset(zx + zs, zy), Offset(zx, zy + zs), zStroke, StrokeCap.Round)
                    drawLine(secondaryColor, Offset(zx, zy + zs), Offset(zx + zs, zy + zs), zStroke, StrokeCap.Round)
                }
            }

            else -> {
                val lineFactor = if (state == JarvisAvatarState.WORKING && useFullMotion) 0.6f + 0.3f * pulse else 0.75f
                drawLine(
                    color = secondaryColor.copy(alpha = 0.9f),
                    start = Offset(headCenter.x - mouthWidth * 0.38f * lineFactor, mouthY),
                    end = Offset(headCenter.x + mouthWidth * 0.38f * lineFactor, mouthY),
                    strokeWidth = mouthStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawRobotChassis(
    shape: RobotHeadShape,
    headLeft: Float,
    headTop: Float,
    headWidth: Float,
    headHeight: Float,
    headCenter: Offset,
    chassisTop: Color,
    chassisBottom: Color,
    accentColor: Color,
    strokeWidth: Float
) {
    val fillBrush = Brush.verticalGradient(
        colors = listOf(chassisTop, chassisBottom),
        startY = headTop,
        endY = headTop + headHeight
    )

    when (shape) {
        RobotHeadShape.CIRCLE -> {
            val radius = headWidth / 2f
            drawCircle(brush = fillBrush, radius = radius, center = headCenter)
            drawCircle(
                color = accentColor,
                radius = radius,
                center = headCenter,
                style = Stroke(width = strokeWidth)
            )
        }

        RobotHeadShape.SQUARE -> {
            val corner = CornerRadius(headWidth * 0.22f, headWidth * 0.22f)
            drawRoundRect(brush = fillBrush, topLeft = Offset(headLeft, headTop), size = Size(headWidth, headHeight), cornerRadius = corner)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(headLeft, headTop),
                size = Size(headWidth, headHeight),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth)
            )
        }

        RobotHeadShape.RECTANGLE -> {
            val corner = CornerRadius(headHeight * 0.24f, headHeight * 0.24f)
            drawRoundRect(brush = fillBrush, topLeft = Offset(headLeft, headTop), size = Size(headWidth, headHeight), cornerRadius = corner)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(headLeft, headTop),
                size = Size(headWidth, headHeight),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth)
            )
        }

        RobotHeadShape.HEXAGON -> {
            val hexPath = Path()
            val rx = headWidth / 2f
            val ry = headHeight / 2f
            for (i in 0 until 6) {
                val theta = ((i * 60.0 - 90.0) * PI / 180.0).toFloat()
                val px = headCenter.x + rx * cos(theta)
                val py = headCenter.y + ry * sin(theta)
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()
            drawPath(path = hexPath, brush = fillBrush)
            drawPath(
                path = hexPath,
                color = accentColor,
                style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
            )
        }
    }
}
