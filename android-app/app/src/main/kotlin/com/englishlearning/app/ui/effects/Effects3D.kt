package com.englishlearning.app.ui.effects

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
private fun rememberHoloGoldBrush(timeSec: Float): Brush {
    val shader = remember { RuntimeShader(HOLO_GOLD_AGSL) }
    return remember(timeSec) {
        shader.setFloatUniform("resolution", 300f, 300f)
        shader.setFloatUniform("time", timeSec)
        ShaderBrush(shader)
    }
}

/**
 * Physics-based 3D tumbling confetti & dual firework cannons powered by Konfetti Compose.
 */
@Composable
fun CelebrationConfetti3DOverlay(modifier: Modifier = Modifier) {
    val parties = remember {
        val colors = listOf(0xFF0078D4.toInt(), 0xFFF59E0B.toInt(), 0xFF10B981.toInt(), 0xFFEC4899.toInt(), 0xFF8B5CF6.toInt())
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

    val activeRotY = if (spinContinuously) angleY else 0f
    val activeRotX = if (spinContinuously) sin(shimmerTime) * 8f else 0f
    val faceBrush: Brush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberHoloGoldBrush(shimmerTime)
    } else {
        val sweep = (cos(shimmerTime) + 1f) * 0.5f
        Brush.linearGradient(
            colors = listOf(primaryColor, accentColor, primaryColor.copy(alpha = 0.85f), Color(0xFFB45309)),
            start = Offset(sweep * 140f, 0f),
            end = Offset(140f + sweep * 140f, 220f)
        )
    }

    Box(
        modifier = modifier.size(size + 36.dp),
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
 * Interactive 3D perspective card with touch-driven tilt (rotationX/Y) + diagonal light sweep.
 */
@Composable
fun Holographic3DCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val animTiltX by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "holoTiltX"
    )
    val animTiltY by animateFloatAsState(
        targetValue = tiltY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "holoTiltY"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { _, drag ->
                        tiltY = (tiltY + drag.x * 0.14f).coerceIn(-14f, 14f)
                        tiltX = (tiltX - drag.y * 0.14f).coerceIn(-12f, 12f)
                    },
                    onDragEnd = {
                        tiltX = 0f
                        tiltY = 0f
                    },
                    onDragCancel = {
                        tiltX = 0f
                        tiltY = 0f
                    }
                )
            }
            .graphicsLayer {
                rotationX = animTiltX
                rotationY = animTiltY
                cameraDistance = 14f * density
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
