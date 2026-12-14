package com.englishlearning.app.ui.effects

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.englishlearning.app.ui.theme.FluentColors
import java.io.File
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Angle
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.Spread
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val HOLO_GOLD_AGSL = """
    uniform float2 resolution;
    uniform float time;
    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / max(resolution, float2(1.0));
        float diag = (uv.x * 0.7 + uv.y * 0.5) - fract(time * 0.35) * 1.6 + 0.3;
        float beam = exp(-diag * diag * 28.0);
        float wave = 0.5 + 0.5 * sin(uv.x * 8.0 + uv.y * 6.0 + time * 2.4);
        half3 baseGold = half3(0.98, 0.76, 0.16);
        half3 holoTint = half3(0.95, 0.92, 0.55) * wave + half3(0.25, 0.65, 1.0) * (1.0 - wave) * 0.35;
        half3 col = mix(baseGold, holoTint, 0.25) + half3(1.0, 0.98, 0.88) * beam * 0.65;
        return half4(col, 1.0);
    }
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberHoloGoldBrush(timeSec: Float, boxSize: IntSize): Brush {
    val shader = remember { RuntimeShader(HOLO_GOLD_AGSL) }
    val w = boxSize.width.coerceAtLeast(1).toFloat()
    val h = boxSize.height.coerceAtLeast(1).toFloat()
    shader.setFloatUniform("resolution", w, h)
    shader.setFloatUniform("time", timeSec)
    return remember(shader, timeSec, w, h) { ShaderBrush(shader) }
}

/**
 * Physics-based 3D tumbling confetti & dual firework cannons powered by Konfetti Compose,
 * supporting unlocked cosmetic confetti styles ("default", "confetti_galaxy", "confetti_golden").
 */
@Composable
fun CelebrationConfetti3DOverlay(
    modifier: Modifier = Modifier,
    styleId: String = "default"
) {
    val parties = remember(styleId) {
        val colors = when (styleId) {
            "confetti_galaxy" -> listOf(0xFF7C3AED.toInt(), 0xFF38BDF8.toInt(), 0xFFC084FC.toInt(), 0xFF312E81.toInt(), 0xFFE0E7FF.toInt())
            "confetti_golden" -> listOf(0xFFF59E0B.toInt(), 0xFFFDE68A.toInt(), 0xFFD97706.toInt(), 0xFFFEF3C7.toInt(), 0xFFB45309.toInt())
            else -> listOf(0xFF4F46E5.toInt(), 0xFFF59E0B.toInt(), 0xFF059669.toInt(), 0xFFEC4899.toInt(), 0xFF7C3AED.toInt())
        }
        listOf(
            // Center-top firework burst
            Party(
                speed = 4f,
                maxSpeed = 28f,
                damping = 0.9f,
                spread = 360,
                colors = colors,
                emitter = Emitter(duration = 120, TimeUnit.MILLISECONDS).max(90),
                position = Position.Relative(0.5, 0.25)
            ),
            // Left cannon
            Party(
                speed = 8f,
                maxSpeed = 32f,
                damping = 0.9f,
                angle = Angle.RIGHT - 45,
                spread = Spread.SMALL,
                colors = colors,
                emitter = Emitter(duration = 900, TimeUnit.MILLISECONDS).perSecond(45),
                position = Position.Relative(0.0, 0.65)
            ),
            // Right cannon
            Party(
                speed = 8f,
                maxSpeed = 32f,
                damping = 0.9f,
                angle = Angle.LEFT + 45,
                spread = Spread.SMALL,
                colors = colors,
                emitter = Emitter(duration = 900, TimeUnit.MILLISECONDS).perSecond(45),
                position = Position.Relative(1.0, 0.65)
            )
        )
    }
    KonfettiView(
        modifier = modifier.fillMaxSize(),
        parties = parties
    )
}

/**
 * Real 3D perspective rotating metallic medal/trophy coin with extruded rim depth,
 * shockwave rings, and AGSL holographic shader (Android 13+) with smooth fallback.
 */
@Composable
fun Trophy3DCoin(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    icon: ImageVector = Icons.Outlined.EmojiEvents,
    primaryColor: Color = Color(0xFFF59E0B),
    accentColor: Color = Color(0xFFFEF3C7),
    spinContinuously: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "trophy3D")
    val angleY by infinite.animateFloat(
        initialValue = -28f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coinRotY"
    )
    val shimmerTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "holoTime"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shockwave"
    )

    var coinSize by remember { mutableStateOf(IntSize(300, 300)) }
    val activeRotY = if (spinContinuously) angleY else 0f
    val activeRotX = if (spinContinuously) sin(shimmerTime) * 8f else 0f
    val faceBrush: Brush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberHoloGoldBrush(shimmerTime, coinSize)
    } else {
        val sweep = (cos(shimmerTime) + 1f) * 0.5f
        Brush.linearGradient(
            colors = listOf(primaryColor, accentColor, primaryColor.copy(alpha = 0.85f), Color(0xFFB45309)),
            start = Offset(sweep * 140f, 0f),
            end = Offset(140f + sweep * 140f, 220f)
        )
    }

    Box(
        modifier = modifier
            .size(size + 36.dp)
            .onSizeChanged { coinSize = it },
        contentAlignment = Alignment.Center
    ) {
        // 3D Shockwave pulse rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val maxR = this.size.minDimension * 0.48f
            val r1 = maxR * (0.55f + 0.45f * pulse)
            drawCircle(
                color = primaryColor.copy(alpha = (1f - pulse) * 0.42f),
                radius = r1,
                style = Stroke(width = 4f)
            )
            val p2 = (pulse + 0.5f) % 1f
            val r2 = maxR * (0.55f + 0.45f * p2)
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = (1f - p2) * 0.25f),
                radius = r2,
                style = Stroke(width = 2.5f)
            )
        }

        // Stacked 3D extruded rim layers for physical coin thickness
        for (layer in 4 downTo 1) {
            val depthShift = -(activeRotY / 28f) * layer * 2.2f
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = depthShift
                        translationY = layer * 1.4f
                        rotationY = activeRotY
                        rotationX = activeRotX
                        cameraDistance = 12f * density
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF92400E).copy(alpha = 0.85f))
            )
        }

        // Front metallic holographic coin face
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    rotationY = activeRotY
                    rotationX = activeRotX
                    cameraDistance = 12f * density
                }
                .clip(CircleShape)
                .background(faceBrush),
            contentAlignment = Alignment.Center
        ) {
            // Inner bevel ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.45f),
                    radius = this.size.minDimension * 0.42f,
                    style = Stroke(width = 3f)
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF78350F),
                modifier = Modifier.size(size * 0.50f)
            )
        }
    }
}

/**
 * Spinning 3D extruded metallic Bitcoin emblem coin with specular bevel,
 * pulse shockwave rings, and Holo Gold AGSL sheen (Android 13+).
 */
@Composable
fun BitcoinCoin3D(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    spinContinuously: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "bitcoin3D")
    val angleY by infinite.animateFloat(
        initialValue = -24f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btcRotY"
    )
    val shimmerTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "btcHoloTime"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "btcShockwave"
    )

    val activeRotY = if (spinContinuously) angleY else -8f
    val activeRotX = if (spinContinuously) sin(shimmerTime) * 7f else 4f

    Box(
        modifier = modifier.size(size + 26.dp),
        contentAlignment = Alignment.Center
    ) {
        if (spinContinuously) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = this.size.minDimension * 0.48f
                val r1 = maxR * (0.58f + 0.42f * pulse)
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = (1f - pulse) * 0.36f),
                    radius = r1,
                    style = Stroke(width = 3.5f)
                )
            }
        }

        // Extruded physical rim thickness layers
        for (layer in 4 downTo 1) {
            val depthShift = -(activeRotY / 24f) * layer * 2.0f
            Box(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = depthShift
                        translationY = layer * 1.3f
                        rotationY = activeRotY
                        rotationX = activeRotX
                        cameraDistance = 12f * density
                    }
                    .clip(CircleShape)
                    .background(Color(0xFF92400E).copy(alpha = 0.85f))
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    rotationY = activeRotY
                    rotationX = activeRotX
                    cameraDistance = 12f * density
                },
            contentAlignment = Alignment.Center
        ) {
            CoinBitcoinIcon(size = size)
        }
    }
}

/**
 * Scroll-friendly 3D perspective card driven by the device Accelerometer/Gyroscope tilt
 * (never intercepts vertical LazyColumn scrolling!).
 */
@Composable
fun Holographic3DCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values.getOrNull(0) ?: 0f
                val gy = event.values.getOrNull(1) ?: 0f
                tiltY = (-gx * 0.9f).coerceIn(-8f, 8f)
                tiltX = ((gy - 5.5f) * 0.7f).coerceIn(-6f, 6f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sm != null && sensor != null) {
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }

    val animTiltX by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "holoTiltX"
    )
    val animTiltY by animateFloatAsState(
        targetValue = tiltY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "holoTiltY"
    )

    Box(
        modifier = modifier.graphicsLayer {
            rotationX = animTiltX
            rotationY = animTiltY
            cameraDistance = 16f * density
        },
        content = content
    )
}

/**
 * True 3D 180-degree card flip container (rotationY + cameraDistance) with separate Front & Back faces.
 */
@Composable
fun Flip3DCard(
    isFlipped: Boolean,
    modifier: Modifier = Modifier,
    front: @Composable () -> Unit,
    back: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "flip3DRotY"
    )
    val liftScale = 1f + (1f - abs(rotation - 90f) / 90f) * 0.04f

    Box(
        modifier = modifier.graphicsLayer {
            rotationY = rotation
            scaleX = liftScale
            scaleY = liftScale
            cameraDistance = 15f * density
        }
    ) {
        if (rotation <= 90f) {
            front()
        } else {
            Box(
                modifier = Modifier.graphicsLayer {
                    rotationY = 180f
                }
            ) {
                back()
            }
        }
    }
}

/**
 * Tactile 3D extruded button with physical press depression and haptic feedback.
 */
@Composable
fun Tactile3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = FluentColors.OneDriveBlue,
    edgeColor: Color = FluentColors.OneDriveBlueDark,
    cornerRadius: Dp = 16.dp,
    depth: Dp = 4.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val topOffset by animateDpAsState(
        targetValue = if (isPressed) depth else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "tactileOffset"
    )

    Box(modifier = modifier.padding(bottom = depth)) {
        // 3D bottom extruded lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = depth)
                .clip(RoundedCornerShape(cornerRadius))
                .background(edgeColor)
        )
        // Top interactive face
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = topOffset)
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(topColor, topColor.copy(alpha = 0.92f))
                    )
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * 3D-shaded circular progress ring with gradient arc and glowing specular tip.
 */
@Composable
fun Progress3DRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    strokeWidth: Dp = 9.dp,
    primaryColor: Color = FluentColors.OneDriveBlue,
    secondaryColor: Color = FluentColors.AccentViolet,
    trackColor: Color = FluentColors.OneDriveBlueTint,
    centerContent: @Composable BoxScope.() -> Unit
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "ring3DProgress"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Recessed 3D track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = 360f * animProgress
            if (sweep > 1f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Specular highlight dot at the tip of the arc
                val tipRad = Math.toRadians((-90f + sweep).toDouble())
                val radius = arcSize.width / 2f
                val cx = this.size.width / 2f + (radius * cos(tipRad)).toFloat()
                val cy = this.size.height / 2f + (radius * sin(tipRad)).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = 0.88f),
                    radius = strokePx * 0.28f,
                    center = Offset(cx, cy)
                )
            }
        }
        centerContent()
    }
}

/**
 * Elevated Porcelain-White card with subtle press-sink 3D physics.
 */
@Composable
fun Spatial3DCard(
    modifier: Modifier = Modifier,
    containerColor: Color = FluentColors.SurfaceCard,
    borderColor: Color = FluentColors.SubtleBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "spatialCardScale"
    )

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        shadowElevation = if (isPressed) 1.dp else 4.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
            } else Modifier,
            content = content
        )
    }
}

/**
 * Animated shimmer loading surface for image/content placeholders.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp
) {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shift by infinite.animateFloat(
        initialValue = -200f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val base = FluentColors.SubtleSurface
    val highlight = FluentColors.SurfaceCard
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 220f, 180f)
                )
            )
    )
}

/**
 * Animated 14-bar equalizer waveform for Listening & Hands-Free audio cards.
 */
@Composable
fun AnimatedAudioWaveform(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = FluentColors.OneDriveBlue
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    Canvas(modifier = modifier) {
        val barCount = 16
        val gap = 4f
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        for (i in 0 until barCount) {
            val factor = if (isPlaying) {
                0.28f + 0.72f * ((sin(phase + i * 0.65f) + 1f) * 0.5f)
            } else {
                0.22f + 0.14f * ((i % 3) / 2f)
            }
            val barHeight = (size.height * factor).coerceAtLeast(6f)
            val x = i * (barWidth + gap)
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = if (isPlaying) barColor else barColor.copy(alpha = 0.35f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Breathing halo ring to highlight the user's active stage/unit node.
 */
@Composable
fun PulseHaloNode(
    isActive: Boolean,
    color: Color = FluentColors.OneDriveBlue,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "pulseNode")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isActive) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val r = (size.minDimension * 0.5f) * (0.85f + 0.35f * pulse)
                drawCircle(
                    color = color.copy(alpha = (1f - pulse) * 0.38f),
                    radius = r
                )
            }
        }
        content()
    }
}

/**
 * High-FPS hardware vector Lottie animation wrapper loading from `pro_resources/lottie/`
 * if downloaded via Resource Updater, otherwise from bundled `assets/lottie/`.
 */
@Composable
fun LottieFxBadge(
    assetName: String,
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever,
    speed: Float = 1f
) {
    val context = LocalContext.current
    val proFile = remember(assetName) { File(context.filesDir, "pro_resources/lottie/$assetName") }
    val spec = remember(assetName, proFile.exists()) {
        if (proFile.exists() && proFile.length() > 0L) {
            LottieCompositionSpec.File(proFile.absolutePath)
        } else {
            LottieCompositionSpec.Asset("lottie/$assetName")
        }
    }
    val composition by rememberLottieComposition(spec)
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = iterations,
        speed = speed
    )
    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier
    )
}

/**
 * Custom metallic gold vector coin icon modeled after Bitcoin's iconic circular emblem:
 * specular gold gradient disc, engraved rim, and tilted double-barred ₿ monogram.
 */
@Composable
fun CoinBitcoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val r = d * 0.5f
        val center = Offset(r, r)

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFDE68A), Color(0xFFD97706), Color(0xFF92400E)),
                start = Offset(0f, 0f),
                end = Offset(d, d)
            ),
            radius = r,
            center = center
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFFD97706)),
                center = Offset(d * 0.34f, d * 0.30f),
                radius = d * 0.72f
            ),
            radius = r * 0.88f,
            center = center
        )

        drawCircle(
            color = Color(0xFFFFFBEB).copy(alpha = 0.55f),
            radius = r * 0.76f,
            center = center,
            style = Stroke(width = (d * 0.04f).coerceAtLeast(0.8f))
        )

        rotate(degrees = -12f, pivot = center) {
            val sw = (d * 0.085f).coerceAtLeast(1.2f)
            val glyphColor = Color(0xFFFFFBEB)
            val shadowColor = Color(0xFF92400E).copy(alpha = 0.45f)

            fun drawMonogram(dx: Float, dy: Float, tint: Color) {
                val ox = center.x + dx
                val oy = center.y + dy
                val halfH = d * 0.23f
                val leftX = ox - d * 0.11f
                val midX = ox + d * 0.02f
                val bowRTop = d * 0.095f
                val bowRBot = d * 0.105f

                val barX1 = ox - d * 0.05f
                val barX2 = ox + d * 0.04f
                drawLine(tint, Offset(barX1, oy - halfH - d * 0.07f), Offset(barX1, oy - halfH), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                drawLine(tint, Offset(barX2, oy - halfH - d * 0.07f), Offset(barX2, oy - halfH), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                drawLine(tint, Offset(barX1, oy + halfH), Offset(barX1, oy + halfH + d * 0.07f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
                drawLine(tint, Offset(barX2, oy + halfH), Offset(barX2, oy + halfH + d * 0.07f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)

                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(leftX, oy - halfH)
                    lineTo(leftX, oy + halfH)
                    moveTo(leftX, oy - halfH)
                    lineTo(midX, oy - halfH)
                    cubicTo(
                        midX + bowRTop * 1.45f, oy - halfH,
                        midX + bowRTop * 1.45f, oy - d * 0.01f,
                        midX, oy - d * 0.01f
                    )
                    lineTo(leftX, oy - d * 0.01f)
                    moveTo(leftX, oy - d * 0.01f)
                    lineTo(midX + d * 0.02f, oy - d * 0.01f)
                    cubicTo(
                        midX + bowRBot * 1.55f, oy - d * 0.01f,
                        midX + bowRBot * 1.55f, oy + halfH,
                        midX + d * 0.02f, oy + halfH
                    )
                    lineTo(leftX, oy + halfH)
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawMonogram(d * 0.02f, d * 0.025f, shadowColor)
            drawMonogram(0f, 0f, glyphColor)
        }
    }
}

@Composable
fun CoinAmountRow(
    text: String,
    textColor: Color = Color(0xFFD97706),
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    fontWeight: FontWeight = FontWeight.Bold,
    iconSize: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = text,
            style = textStyle,
            fontWeight = fontWeight,
            color = textColor,
            maxLines = 1
        )
        CoinBitcoinIcon(size = iconSize)
    }
}
