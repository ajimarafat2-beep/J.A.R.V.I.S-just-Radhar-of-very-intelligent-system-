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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.agent.AgentRoute
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCrimsonAlarm
import com.example.ui.theme.JarvisGlassBg
import com.example.ui.theme.JarvisGlassBorder
import com.example.ui.theme.JarvisIsDarkTheme
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisOnAccent
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val OrbTiltAngles = floatArrayOf(0f, 58f, 118f)
private val OrbRedHighlight = Color(0xFFFFCDD2)
private val OrbDarkCrimson = Color(0xFF7F0000).copy(alpha = 0.9f)

private data class UnitSpherePoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val tone: Int
)

private val FibonacciSpherePoints: List<UnitSpherePoint> = List(68) { i ->
    val n = 68f
    val phi = PI * (3.0 - kotlin.math.sqrt(5.0))
    val y = 1f - (i / (n - 1f)) * 2f
    val rAtY = kotlin.math.sqrt((1f - y * y).coerceAtLeast(0f).toDouble()).toFloat()
    val theta = (phi * i).toFloat()
    UnitSpherePoint(
        x = cos(theta) * rAtY,
        y = y,
        z = sin(theta) * rAtY,
        tone = i % 5
    )
}

/**
 * 3D Neural Particle + Monochrome Core Orb (crisp white/silver in Dark Mode,
 * crisp charcoal/black in Light Mode, shifting to Crimson Alert pulse on [alertRed]).
 */
@Composable
fun JarvisHologramOrb(
    size: Dp,
    activeGold: Boolean,
    modifier: Modifier = Modifier,
    voiceRmsLevel: Float = 0f,
    voiceRmsProvider: (() -> Float)? = null,
    alertRed: Boolean = false,
    idleCyan: Boolean = false,
    animateMotion: Boolean = true,
    animate: Boolean = true
) {
    val isDark = JarvisIsDarkTheme
    val primaryInk = JarvisTextPrimary
    val mutedInk = JarvisTextMuted
    val alertColor = JarvisCrimsonAlarm

    val primaryCore by animateColorAsState(
        targetValue = when {
            alertRed -> alertColor
            activeGold -> primaryInk
            idleCyan -> primaryInk.copy(alpha = 0.85f)
            else -> primaryInk
        },
        label = "core_primary"
    )
    val rimAccent by animateColorAsState(
        targetValue = when {
            alertRed -> Color(0xFFFF8A80)
            activeGold -> if (isDark) Color(0xFFE4E4E7) else Color(0xFF27272A)
            else -> mutedInk
        },
        label = "core_rim"
    )
    val rmsSmooth by animateFloatAsState(
        targetValue = if (voiceRmsProvider == null) voiceRmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "rms_smooth"
    )

    val transition = rememberInfiniteTransition(label = "monochrome_core")
    val spinPrimary = if (animateMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (alertRed) 2200 else if (activeGold) 4800 else 9500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin_primary"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val spinCounter = if (animateMotion) {
        transition.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (alertRed) 1800 else if (activeGold) 3600 else 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spin_counter"
        )
    } else {
        remember { mutableFloatStateOf(180f) }
    }
    val breathe = if (animateMotion) {
        transition.animateFloat(
            initialValue = 0.88f,
            targetValue = if (alertRed) 1.12f else 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (alertRed) 680 else 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathe"
        )
    } else {
        remember { mutableFloatStateOf(1.0f) }
    }

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val strokeBase = (this.size.minDimension * 0.042f).coerceAtLeast(1.4f)
                val showOrbitalParticles = this.size.minDimension >= 40.dp.toPx()
                val showNeuralSphere = this.size.minDimension >= 72.dp.toPx()

                val auraBrush = Brush.radialGradient(
                    colors = listOf(
                        (if (alertRed) alertColor else primaryCore).copy(alpha = if (alertRed) 0.42f else 0.16f),
                        primaryCore.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
                val glassShellBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        mutedInk.copy(alpha = 0.12f),
                        (if (alertRed) alertColor else primaryInk).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 0.96f
                )
                val outerRingBrush = Brush.sweepGradient(
                    colors = listOf(
                        primaryInk.copy(alpha = 0.42f),
                        rimAccent.copy(alpha = 0.18f),
                        primaryCore.copy(alpha = 0.35f),
                        primaryInk.copy(alpha = 0.12f),
                        primaryInk.copy(alpha = 0.42f)
                    ),
                    center = center
                )
                val tendrilBrush = Brush.sweepGradient(
                    colors = listOf(
                        primaryCore.copy(alpha = 0.85f),
                        (if (alertRed) OrbRedHighlight else rimAccent).copy(alpha = 0.65f),
                        mutedInk.copy(alpha = 0.45f),
                        primaryCore.copy(alpha = 0.85f)
                    ),
                    center = center
                )
                val baseNucleusRadius = radius * (if (showNeuralSphere) 0.22f else 0.34f)
                val nucleusHighlightOffset = Offset(
                    center.x - baseNucleusRadius * 0.28f,
                    center.y - baseNucleusRadius * 0.28f
                )
                val nucleusBrush = Brush.radialGradient(
                    colors = when {
                        alertRed -> listOf(OrbRedHighlight, alertColor, Color(0xFFD32F2F), OrbDarkCrimson)
                        isDark -> listOf(Color.White, Color(0xFFE4E4E7), Color(0xFFA1A1AA), Color(0xFF27272A))
                        else -> listOf(Color(0xFF52525B), Color(0xFF27272A), Color(0xFF09090B), Color(0xFF000000))
                    },
                    center = nucleusHighlightOffset,
                    radius = baseNucleusRadius * 1.65f
                )
                val tendrilTopLefts = Array(3) { idx ->
                    Offset(
                        this.size.width * (0.14f + idx * 0.045f),
                        this.size.height * (0.26f + idx * 0.03f)
                    )
                }
                val tendrilSizes = Array(3) { idx ->
                    val ix = tendrilTopLefts[idx].x
                    val iy = tendrilTopLefts[idx].y
                    Size(this.size.width - ix * 2f, this.size.height - iy * 2f)
                }
                val arcColor1 = rimAccent.copy(alpha = 0.78f)
                val arcColor2 = primaryCore.copy(alpha = 0.85f)
                val ringStroke = Stroke(width = strokeBase * 0.75f, cap = StrokeCap.Round)
                val outerHaloStroke = Stroke(width = 1.4.dp.toPx())
                val baseTendrilStroke = Stroke(width = strokeBase * 0.65f)
                val dotColors = when {
                    alertRed -> arrayOf(OrbRedHighlight, alertColor, Color(0xFFFF8A80), Color(0xFFFCA5A5), alertColor)
                    isDark -> arrayOf(Color(0xFFFFFFFF), Color(0xFFE4E4E7), Color(0xFFD4D4D8), Color(0xFFA1A1AA), Color(0xFF71717A))
                    else -> arrayOf(Color(0xFF09090B), Color(0xFF18181B), Color(0xFF3F3F46), Color(0xFF52525B), Color(0xFF71717A))
                }
                val dotBucketColors = Array(4) { bucket ->
                    val alpha = 0.26f + bucket * 0.22f
                    Array(dotColors.size) { tone -> dotColors[tone].copy(alpha = alpha) }
                }

                onDrawBehind {
                    val rms = (voiceRmsProvider?.invoke() ?: rmsSmooth).coerceIn(0f, 1f)
                    val curSpinPrimary = spinPrimary.value
                    val curSpinCounter = spinCounter.value
                    val curBreathe = breathe.value
                    val audioBoost = 1f + rms * 0.30f

                    drawCircle(brush = auraBrush, radius = radius, center = center)

                    if (showNeuralSphere) {
                        drawCircle(brush = glassShellBrush, radius = radius * 0.92f, center = center)
                        drawCircle(
                            brush = outerRingBrush,
                            radius = radius * 0.90f,
                            center = center,
                            style = outerHaloStroke
                        )

                        val yawRad = (curSpinPrimary * PI / 180.0).toFloat()
                        val pitchRad = (curSpinCounter * 0.25f * PI / 180.0).toFloat()
                        val cosY = cos(yawRad)
                        val sinY = sin(yawRad)
                        val cosP = cos(pitchRad)
                        val sinP = sin(pitchRad)
                        val sphereR = radius * (0.68f + rms * 0.08f) * (0.96f + (curBreathe - 0.88f) * 0.22f)
                        val dotBase = (radius * 0.022f).coerceAtLeast(1.4f)

                        for (pt in FibonacciSpherePoints) {
                            val rx = pt.x * cosY - pt.z * sinY
                            val rz0 = pt.x * sinY + pt.z * cosY
                            val ry = pt.y * cosP - rz0 * sinP
                            val rz = pt.y * sinP + rz0 * cosP
                            val depth = ((rz + 1f) * 0.5f).coerceIn(0.15f, 1f)
                            val bucket = (depth * 3.99f).toInt().coerceIn(0, 3)
                            val px = center.x + rx * sphereR
                            val py = center.y + ry * sphereR
                            drawCircle(
                                color = dotBucketColors[bucket][pt.tone],
                                radius = dotBase * (0.65f + depth * 0.8f),
                                center = Offset(px, py)
                            )
                        }
                    } else {
                        val tendrilStroke = if (rms > 0.01f) {
                            Stroke(width = strokeBase * (0.8f + rms * 0.35f))
                        } else {
                            baseTendrilStroke
                        }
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
                    }

                    drawArc(
                        color = arcColor1,
                        startAngle = curSpinPrimary,
                        sweepAngle = 140f,
                        useCenter = false,
                        style = ringStroke
                    )
                    drawArc(
                        color = arcColor2,
                        startAngle = curSpinPrimary + 185f,
                        sweepAngle = 125f,
                        useCenter = false,
                        style = ringStroke
                    )

                    val nucleusRadius = (baseNucleusRadius * curBreathe * audioBoost).coerceAtMost(radius * 0.44f)
                    drawCircle(brush = nucleusBrush, radius = nucleusRadius, center = center)

                    if (showOrbitalParticles && !showNeuralSphere) {
                        val orbitR = radius * (0.64f + rms * 0.14f)
                        val pRadius = strokeBase * (0.72f + rms * 0.5f)
                        for (i in 0 until 6) {
                            val theta = ((curSpinCounter + i * 60f) * PI / 180.0).toFloat()
                            val px = center.x + cos(theta) * orbitR
                            val py = center.y + sin(theta) * orbitR
                            drawCircle(
                                color = if (i % 2 == 0) (if (alertRed) OrbRedHighlight else primaryInk) else rimAccent,
                                radius = pRadius,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
    )
}

data class GlassyNavTabItem(
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Monochrome Frosted Glass Pill Navigation Tabs with crisp top highlight bar
 * and 48dp+ accessible touch targets.
 */
@Composable
fun GlassyNavTabBar(
    items: List<GlassyNavTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = JarvisTextPrimary,
    respectNavigationBars: Boolean = false
) {
    Surface(
        color = JarvisGlassBg,
        border = BorderStroke(1.dp, JarvisGlassBorder),
        shape = RoundedCornerShape(999.dp),
        tonalElevation = 4.dp,
        modifier = modifier
            .then(if (respectNavigationBars) Modifier.navigationBarsPadding() else Modifier)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .drawBehind {
                            if (selected) {
                                val topGlow = Brush.verticalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.16f),
                                        accentColor.copy(alpha = 0.03f),
                                        Color.Transparent
                                    )
                                )
                                drawRect(brush = topGlow)
                                drawLine(
                                    color = accentColor,
                                    start = Offset(size.width * 0.28f, 2f),
                                    end = Offset(size.width * 0.72f, 2f),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        .testTag(item.testTag)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .then(
                                if (selected) {
                                    Modifier.background(accentColor.copy(alpha = 0.14f), CircleShape)
                                } else Modifier
                            )
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) accentColor else JarvisTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) JarvisTextPrimary else JarvisTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Monochrome Animated Edge Border Energy Transition when JARVIS is listening,
 * speaking, or Edge Border Mode is engaged.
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
        targetValue = if (active) 0.85f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "edge_alpha"
    )
    val shouldAnimate = active || alphaAnim.value > 0.01f
    val isDark = JarvisIsDarkTheme
    val primaryInk = JarvisTextPrimary
    val mutedInk = JarvisTextMuted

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
            val edgeColors = remember(isDark, primaryInk, mutedInk) {
                listOf(
                    primaryInk,
                    mutedInk,
                    primaryInk.copy(alpha = 0.35f),
                    mutedInk,
                    primaryInk
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val curAlpha = alphaAnim.value
                if (curAlpha <= 0.01f) return@Canvas
                val curRms = (voiceRmsProvider?.invoke() ?: voiceRmsLevel).coerceIn(0f, 1f)
                val strokeWidth = 3.5.dp.toPx() + curRms * 5.dp.toPx()
                val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val center = Offset(size.width / 2f, size.height / 2f)
                val angleRad = flowPhase.value * PI.toFloat() / 180f
                val dx = cos(angleRad) * size.width * 0.45f
                val dy = sin(angleRad) * size.height * 0.45f

                val brush = Brush.linearGradient(
                    colors = edgeColors,
                    start = Offset(center.x - dx, center.y - dy),
                    end = Offset(center.x + dx, center.y + dy)
                )

                drawRoundRect(
                    brush = brush,
                    cornerRadius = corner,
                    style = Stroke(width = strokeWidth * 2f),
                    alpha = if (isDark) 0.22f * curAlpha else 0.14f * curAlpha,
                    blendMode = if (isDark) BlendMode.Plus else BlendMode.SrcOver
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
 * 4-point sparkle emblem in strict monochrome gradient.
 */
@Composable
fun GeminiSparkleMark(
    size: Dp = 20.dp,
    goldTint: Boolean = false,
    modifier: Modifier = Modifier
) {
    val primaryInk = JarvisTextPrimary
    val mutedInk = JarvisTextMuted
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
                        listOf(primaryInk, mutedInk, primaryInk)
                    } else {
                        listOf(mutedInk, primaryInk, mutedInk)
                    }
                )
                onDrawBehind {
                    drawPath(path = path, brush = brush)
                }
            }
    )
}

/**
 * Floating Monochrome Glass Bottom Pill Dock with raised Center Mic button.
 */
@Composable
fun JarvisFloatingBottomDock(
    isHomeSelected: Boolean,
    isChatSelected: Boolean,
    isSettingsSelected: Boolean,
    isUpdatesSelected: Boolean,
    isVoiceActive: Boolean,
    isSpeaking: Boolean,
    updateBadgeCount: Int,
    onSelectHome: () -> Unit,
    onSelectChat: () -> Unit,
    onCenterMicClick: () -> Unit,
    onSelectSettings: () -> Unit,
    onSelectUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            color = JarvisGlassBg,
            border = BorderStroke(1.dp, JarvisGlassBorder),
            shape = RoundedCornerShape(999.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                DockNavTabButton(
                    label = "Home",
                    icon = Icons.Filled.Home,
                    selected = isHomeSelected,
                    badgeDot = false,
                    testTag = "bottom_nav_home",
                    onClick = onSelectHome,
                    modifier = Modifier.weight(1f)
                )
                DockNavTabButton(
                    label = "Chat",
                    icon = Icons.Outlined.ChatBubbleOutline,
                    selected = isChatSelected,
                    badgeDot = false,
                    testTag = "bottom_nav_chat",
                    onClick = onSelectChat,
                    modifier = Modifier.weight(1f)
                )

                val centerContainer = if (isSpeaking) JarvisCrimsonAlarm else JarvisTextPrimary
                val centerContent = if (isSpeaking) Color.White else JarvisOnAccent
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(color = centerContainer, shape = CircleShape)
                        .clickable(role = Role.Button, onClick = onCenterMicClick)
                        .testTag("bottom_nav_mic")
                ) {
                    Icon(
                        imageVector = when {
                            isSpeaking -> Icons.Filled.Stop
                            isVoiceActive -> Icons.Filled.GraphicEq
                            else -> Icons.Filled.Mic
                        },
                        contentDescription = if (isVoiceActive) "Stop or interrupt voice" else "Start voice",
                        tint = centerContent,
                        modifier = Modifier.size(26.dp)
                    )
                }

                DockNavTabButton(
                    label = "Settings",
                    icon = Icons.Filled.Settings,
                    selected = isSettingsSelected,
                    badgeDot = false,
                    testTag = "bottom_nav_settings",
                    onClick = onSelectSettings,
                    modifier = Modifier.weight(1f)
                )
                DockNavTabButton(
                    label = "Updates",
                    icon = Icons.Filled.NotificationsNone,
                    selected = isUpdatesSelected,
                    badgeDot = updateBadgeCount > 0,
                    testTag = "bottom_nav_updates",
                    onClick = onSelectUpdates,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DockNavTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeDot: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeInk = JarvisTextPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .drawBehind {
                if (selected) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                activeInk.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    drawLine(
                        color = activeInk,
                        start = Offset(size.width * 0.30f, 3f),
                        end = Offset(size.width * 0.70f, 3f),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) JarvisTextPrimary else JarvisTextMuted,
                modifier = Modifier.size(20.dp)
            )
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(JarvisCrimsonAlarm)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) JarvisTextPrimary else JarvisTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class MuseTabSpec(
    val route: AgentRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val showDot: Boolean = false
)

/**
 * Monochrome 5-icon Bottom Navigation Bar: Chat | Agent | Wearable | Tasks | Library
 */
@Composable
fun JarvisMuseBottomNav(
    currentRoute: AgentRoute,
    pendingTaskCount: Int,
    isVoiceActive: Boolean,
    onSelectRoute: (AgentRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = remember(pendingTaskCount, isVoiceActive) {
        listOf(
            MuseTabSpec(
                route = AgentRoute.CHAT,
                label = "Chat",
                selectedIcon = Icons.Filled.ChatBubble,
                unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                testTag = "bottom_nav_chat"
            ),
            MuseTabSpec(
                route = AgentRoute.LIVE_VOICE,
                label = "Agent",
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                testTag = "bottom_nav_agent",
                showDot = isVoiceActive
            ),
            MuseTabSpec(
                route = AgentRoute.WATCH_HUB,
                label = "Wearable",
                selectedIcon = Icons.Filled.Watch,
                unselectedIcon = Icons.Outlined.Watch,
                testTag = "bottom_nav_wearable"
            ),
            MuseTabSpec(
                route = AgentRoute.QUEUE,
                label = "Tasks",
                selectedIcon = Icons.Filled.CheckCircle,
                unselectedIcon = Icons.Outlined.CheckCircle,
                testTag = "bottom_nav_tasks",
                showDot = pendingTaskCount > 0
            ),
            MuseTabSpec(
                route = AgentRoute.STUDIO,
                label = "Library",
                selectedIcon = Icons.Filled.GridView,
                unselectedIcon = Icons.Outlined.GridView,
                testTag = "bottom_nav_library"
            )
        )
    }

    Surface(
        color = JarvisNavy,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(thickness = 0.8.dp, color = JarvisBorder.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Tab) { onSelectRoute(tab.route) }
                            .testTag(tab.testTag)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = if (selected) JarvisTextPrimary else JarvisTextMuted.copy(alpha = 0.85f),
                                modifier = Modifier.size(24.dp)
                            )
                            if (tab.showDot) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(JarvisTextPrimary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
