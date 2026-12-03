package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDim
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisGoldDim
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val OrbTiltAngles = floatArrayOf(0f, 28f, 58f, 88f, 118f, 148f)

/** Dense MCU-style golden wire sphere points, computed once. */
private val McuGoldenOrbPoints: List<Triple<Float, Float, Float>> by lazy {
    val count = 132
    val goldenAngle = PI * (3.0 - sqrt(5.0))
    List(count) { index ->
        val y = 1.0 - (index.toDouble() / (count - 1)) * 2.0
        val ringRadius = sqrt((1.0 - y * y).coerceAtLeast(0.0))
        val theta = goldenAngle * index
        Triple(
            (cos(theta) * ringRadius).toFloat(),
            y.toFloat(),
            (sin(theta) * ringRadius).toFloat()
        )
    }
}
private val OrbNucleusHighlight = Color(0xFFFFF9C4)
private val OrbCream = Color(0xFFFFF8E1)
private val OrbDarkAmber = Color(0xFF7A4E00).copy(alpha = 0.85f)

/**
 * Age of Ultron-style 3D Liquid Gold Core Orb blended with Google Gemini palette accents.
 * Uses drawWithCache and an optional draw-phase voiceRmsProvider so RMS ticks run at 60fps
 * without recomposing or allocating Brushes every frame.
 */
@Composable
fun JarvisHologramOrb(
    size: Dp,
    activeGold: Boolean,
    modifier: Modifier = Modifier,
    voiceRmsLevel: Float = 0f,
    voiceRmsProvider: (() -> Float)? = null,
    animate: Boolean = true
) {
    // B16: idle is the settled brand cyan (#00E5FF); gold only while Jarvis
    // is working / listening / speaking (activeGold = true).
    val primaryCore by animateColorAsState(
        targetValue = if (activeGold) Color(0xFFFFEA00) else JarvisCyan,
        label = "core_primary"
    )
    val rimAccent by animateColorAsState(
        targetValue = if (activeGold) Color(0xFFFFF176) else JarvisCyanDim,
        label = "core_rim"
    )
    val rmsSmooth by animateFloatAsState(
        targetValue = if (voiceRmsProvider == null) voiceRmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "rms_smooth"
    )

    // B27: the infinite spin/breathe transition is only created when the orb
    // is actually animating. Small/avatar orbs and idle orbs pass
    // animate = false, so they cost no continuous GPU/battery work.
    // The transition lives inside the `if (animate)` branch on purpose —
    // when animate is false no rememberInfiniteTransition exists at all.
    var spinPrimaryValue = 0f
    var spinCounterValue = 0f
    var breatheValue = 1f
    if (animate) {
        val transition = rememberInfiniteTransition(label = "ultron_gold_core")
        val spinPrimary by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (activeGold) 4200 else 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin_primary"
        )
        val spinCounter by transition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (activeGold) 3200 else 6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin_counter"
        )
        val breathe by transition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
        spinPrimaryValue = spinPrimary
        spinCounterValue = spinCounter
        breatheValue = breathe
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val strokeBase = (this.size.minDimension * 0.045f).coerceAtLeast(1.4f)
                val showParticles = this.size.minDimension >= 40.dp.toPx()

                val auraBrush = Brush.radialGradient(
                    colors = listOf(
                        primaryCore.copy(alpha = 0.45f),
                        rimAccent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
                val tendrilBrush = Brush.sweepGradient(
                    colors = listOf(
                        primaryCore.copy(alpha = 0.92f),
                        OrbCream.copy(alpha = 0.7f),
                        rimAccent.copy(alpha = 0.45f),
                        primaryCore.copy(alpha = 0.92f)
                    ),
                    center = center
                )
                val baseNucleusRadius = radius * 0.34f
                val nucleusHighlightOffset = Offset(
                    center.x - baseNucleusRadius * 0.28f,
                    center.y - baseNucleusRadius * 0.28f
                )
                // Molten nucleus: gold when active, cyan plasma when idle.
                // Derived from primaryCore/rimAccent (animated state), so the
                // draw cache invalidates whenever the orb changes state.
                val nucleusBrush = Brush.radialGradient(
                    colors = if (activeGold) {
                        listOf(
                            OrbNucleusHighlight,
                            primaryCore,
                            JarvisGoldDim,
                            OrbDarkAmber
                        )
                    } else {
                        listOf(
                            Color.White,
                            primaryCore,
                            Color(0xFF0097A7),
                            Color(0xFF00363F)
                        )
                    },
                    center = nucleusHighlightOffset,
                    radius = baseNucleusRadius * 1.65f
                )
                val tendrilTopLefts = Array(3) { idx ->
                    Offset(
                        this.size.width * (0.11f + idx * 0.045f),
                        this.size.height * (0.24f + idx * 0.03f)
                    )
                }
                val tendrilSizes = Array(3) { idx ->
                    val ix = tendrilTopLefts[idx].x
                    val iy = tendrilTopLefts[idx].y
                    Size(this.size.width - ix * 2f, this.size.height - iy * 2f)
                }
                val arcColor1 = rimAccent.copy(alpha = 0.85f)
                val arcColor2 = primaryCore.copy(alpha = 0.9f)
                val ringStroke = Stroke(width = strokeBase * 0.9f, cap = StrokeCap.Round)
                val baseTendrilStroke = Stroke(width = strokeBase * 0.9f)

                onDrawBehind {
                    val rms = (voiceRmsProvider?.invoke() ?: rmsSmooth).coerceIn(0f, 1f)
                    val curSpinPrimary = spinPrimaryValue
                    val curSpinCounter = spinCounterValue
                    val curBreathe = breatheValue
                    val audioBoost = 1f + rms * 0.34f
                    val tendrilStroke = if (rms > 0.01f) {
                        Stroke(width = strokeBase * (0.85f + rms * 0.35f))
                    } else {
                        baseTendrilStroke
                    }

                    // 1. Volumetric outer plasma aura
                    drawCircle(
                        brush = auraBrush,
                        radius = radius,
                        center = center
                    )

                    // 2. 3D Liquid Gold Orbital Tendrils (multi-layer tilted ellipses)
                    for (idx in OrbTiltAngles.indices) {
                        val rot = OrbTiltAngles[idx] + if (idx % 2 == 0) curSpinPrimary else curSpinCounter
                        rotate(degrees = rot, pivot = center) {
                            drawOval(
                                brush = tendrilBrush,
                                topLeft = tendrilTopLefts[idx],
                                size = tendrilSizes[idx],
                                style = tendrilStroke
                            )
                        }
                    }

                    // 2b. MCU golden orb: dense wire sphere + bright particles.
                    // This is the reference Sir sent — many fine gold lines,
                    // a glowing core, and no empty shell while Jarvis works.
                    if (activeGold && showParticles) {
                        val wireColor = Color(0xFFFFC400)
                        val wireStroke = Stroke(width = strokeBase * 0.42f, cap = StrokeCap.Round)
                        for (latStep in -3..3) {
                            val lat = latStep * 0.24f
                            val latRadius = radius * 0.88f * sqrt((1f - lat * lat).coerceAtLeast(0f))
                            drawOval(
                                color = wireColor.copy(alpha = 0.34f),
                                topLeft = Offset(
                                    center.x - latRadius,
                                    center.y + lat * radius * 0.88f - latRadius * 0.16f
                                ),
                                size = Size(latRadius * 2f, latRadius * 0.32f),
                                style = wireStroke
                            )
                        }

                        val rot = curSpinPrimary * PI.toFloat() / 180f
                        val cosRot = cos(rot)
                        val sinRot = sin(rot)
                        McuGoldenOrbPoints.forEachIndexed { index, point ->
                            val rotatedX = point.first * cosRot + point.third * sinRot
                            val rotatedZ = -point.first * sinRot + point.third * cosRot
                            val depth = (rotatedZ + 1f) / 2f
                            val px = center.x + rotatedX * radius * 0.88f * audioBoost
                            val py = center.y + point.second * radius * 0.88f
                            drawCircle(
                                color = if (index % 5 == 0) {
                                    OrbCream.copy(alpha = 0.35f + depth * 0.65f)
                                } else {
                                    wireColor.copy(alpha = 0.22f + depth * 0.72f)
                                },
                                radius = strokeBase * (0.28f + depth * 0.48f),
                                center = Offset(px, py)
                            )
                        }

                        for (ring in 0 until 3) {
                            val swirlRadius = radius * (0.18f + ring * 0.085f)
                            drawArc(
                                color = OrbCream.copy(alpha = 0.72f - ring * 0.14f),
                                startAngle = curSpinCounter + ring * 67f,
                                sweepAngle = 235f,
                                useCenter = false,
                                topLeft = Offset(center.x - swirlRadius, center.y - swirlRadius),
                                size = Size(swirlRadius * 2f, swirlRadius * 2f),
                                style = Stroke(width = strokeBase * 0.55f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // 3. Outer segmented containment ring
                    drawArc(
                        color = arcColor1,
                        startAngle = curSpinPrimary,
                        sweepAngle = 150f,
                        useCenter = false,
                        style = ringStroke
                    )
                    drawArc(
                        color = arcColor2,
                        startAngle = curSpinPrimary + 185f,
                        sweepAngle = 135f,
                        useCenter = false,
                        style = ringStroke
                    )

                    // 4. Molten 3D Liquid Gold Nucleus with specular highlight
                    val nucleusRadius = (baseNucleusRadius * curBreathe * audioBoost).coerceAtMost(radius * 0.54f)
                    drawCircle(
                        brush = nucleusBrush,
                        radius = nucleusRadius,
                        center = center
                    )

                    // 5. Voice-reactive orbiting energy particles (6 harmonics on larger orbs)
                    if (showParticles) {
                        val orbitR = radius * (0.62f + rms * 0.14f)
                        val pRadius = strokeBase * (0.75f + rms * 0.55f)
                        for (i in 0 until 6) {
                            val theta = ((curSpinCounter + i * 60f) * PI / 180.0).toFloat()
                            val px = center.x + cos(theta) * orbitR
                            val py = center.y + sin(theta) * orbitR
                            drawCircle(
                                color = if (i % 2 == 0) rimAccent else primaryCore,
                                radius = pRadius,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
    )
}

/**
 * Animated Edge Border Energy Transition:
 * Flows along the outer edges of the screen when JARVIS is listening, wake-word active,
 * speaking, or Edge Border Mode is engaged. Stops its infinite animation when inactive.
 */
@Composable
fun JarvisEdgeBorderOverlay(
    active: Boolean,
    voiceRmsLevel: Float = 0f,
    modifier: Modifier = Modifier,
    voiceRmsProvider: (() -> Float)? = null,
    content: @Composable () -> Unit
) {
    val alphaAnim = animateFloatAsState(
        targetValue = if (active) 0.92f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "edge_alpha"
    )
    val shouldAnimate = active || alphaAnim.value > 0.01f

    Box(modifier = modifier.fillMaxSize()) {
        content()

        if (shouldAnimate) {
            val transition = rememberInfiniteTransition(label = "edge_energy_flow")
            val flowPhase = transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "edge_flow_phase"
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val curAlpha = alphaAnim.value
                if (curAlpha <= 0.01f) return@Canvas
                val curRms = (voiceRmsProvider?.invoke() ?: voiceRmsLevel).coerceIn(0f, 1f)
                val strokeWidth = 4.dp.toPx() + curRms * 6.dp.toPx()
                val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val center = Offset(size.width / 2f, size.height / 2f)
                val angleRad = flowPhase.value * PI.toFloat() / 180f
                val dx = cos(angleRad) * size.width * 0.45f
                val dy = sin(angleRad) * size.height * 0.45f

                // P1-24: while Jarvis speaks the edge light cycles
                // blue -> pink -> purple instead of staying gold/cyan.
                val hue = edgeLightHue(flowPhase.value)
                val edgeColors = listOf(
                    Color.hsv(hue, 0.85f, 1f),
                    Color.hsv((hue + 45f) % 360f, 0.9f, 1f),
                    Color.hsv((hue + 90f) % 360f, 0.85f, 1f),
                    Color.hsv(hue, 0.85f, 1f)
                )
                val brush = Brush.linearGradient(
                    colors = edgeColors,
                    start = Offset(center.x - dx, center.y - dy),
                    end = Offset(center.x + dx, center.y + dy)
                )

                drawRoundRect(
                    brush = brush,
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth * 2.2f),
                    alpha = 0.25f * curAlpha,
                    blendMode = BlendMode.Plus
                )
                drawRoundRect(
                    brush = brush,
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth),
                    alpha = curAlpha
                )
            }
        }
    }
}

/**
 * P1-24: edge-light hue cycle — blue (210°) -> pink (330°) -> purple (275°)
 * -> blue, over one 360° flow lap.
 */
private fun edgeLightHue(flowDegrees: Float): Float {
    val phase = ((flowDegrees % 360f) + 360f) % 360f / 360f
    val keys = floatArrayOf(210f, 330f, 275f, 210f)
    val segment = (phase * 3f).coerceIn(0f, 2.999f)
    val idx = segment.toInt()
    val frac = segment - idx
    return keys[idx] + (keys[idx + 1] - keys[idx]) * frac
}

/**
 * 4-point Google Gemini sparkle emblem combined with liquid gold core glint.
 */
@Composable
fun GeminiSparkleMark(
    size: Dp = 20.dp,
    goldTint: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val path = Path().apply {
                    moveTo(cx, 0f)
                    quadraticTo(cx, cy, w, cy)
                    quadraticTo(cx, cy, cx, h)
                    quadraticTo(cx, cy, 0f, cy)
                    quadraticTo(cx, cy, cx, 0f)
                    close()
                }
                val brush = Brush.linearGradient(
                    colors = if (goldTint) {
                        listOf(Color(0xFFFFF59D), JarvisGold, JarvisGoldDim)
                    } else {
                        listOf(JarvisCyanDim, JarvisCyan, Color(0xFFC58AF9))
                    }
                )
                onDrawBehind {
                    drawPath(path = path, brush = brush)
                }
            }
    )
}
