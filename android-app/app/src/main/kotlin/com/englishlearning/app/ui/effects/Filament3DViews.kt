package com.englishlearning.app.ui.effects

import android.annotation.SuppressLint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Skybox
import com.google.android.filament.View
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

private object FilamentBootstrap {
    @Volatile
    private var initialized = false

    fun ensureInit() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    Utils.init()
                    initialized = true
                }
            }
        }
    }
}

/**
 * Real-time Google Filament 1.56.0 3D PBR stage rendering CC0 .glb game assets.
 *
 * Uses an opaque Hardware TextureView + Skybox + 3-point studio lighting + HDR IBL so it
 * renders reliably across all Android GPUs (including inside Compose Dialogs), pivoting strictly
 * around Filament's default unit-cube center (0, 0, -4). Checks downloaded Pro Packs in
 * `filesDir/pro_resources/models/` before falling back to bundled `assets/models/`.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun FilamentGlbStage(
    assetFileName: String,
    modifier: Modifier = Modifier,
    autoRotateSpeedDegPerSec: Float = 38f,
    interactive: Boolean = true,
    reducedMotion: Boolean = false,
    preferredAnimKeywords: List<String> = listOf("Cheer", "Idle", "Unarmed_Idle", "Spellcasting")
) {
    val context = LocalContext.current
    FilamentBootstrap.ensureInit()

    var glbBuffer by remember(assetFileName) { mutableStateOf<ByteBuffer?>(null) }
    var modelViewerRef by remember { mutableStateOf<ModelViewer?>(null) }
    var baseRootTransform by remember(assetFileName) { mutableStateOf<FloatArray?>(null) }
    var selectedAnimIndex by remember(assetFileName) { mutableIntStateOf(-1) }
    var framesRendered by remember(assetFileName) { mutableIntStateOf(0) }

    LaunchedEffect(assetFileName) {
        framesRendered = 0
        baseRootTransform = null
        selectedAnimIndex = -1
        glbBuffer = withContext(Dispatchers.IO) {
            runCatching {
                val proFile = File(context.filesDir, "pro_resources/models/$assetFileName")
                val bytes = if (proFile.exists() && proFile.length() > 0L) {
                    proFile.readBytes()
                } else {
                    context.assets.open("models/$assetFileName").use { it.readBytes() }
                }
                ByteBuffer.allocateDirect(bytes.size).apply {
                    put(bytes)
                    rewind()
                }
            }.getOrNull()
        }
    }

    LaunchedEffect(glbBuffer, modelViewerRef) {
        val buf = glbBuffer ?: return@LaunchedEffect
        val mv = modelViewerRef ?: return@LaunchedEffect
        runCatching {
            buf.rewind()
            mv.loadModelGlb(buf)
            mv.transformToUnitCube()
            mv.asset?.let { asset ->
                val tm = mv.engine.transformManager
                val inst = tm.getInstance(asset.root)
                val mat = FloatArray(16)
                tm.getTransform(inst, mat)
                baseRootTransform = mat
            }
            mv.animator?.let { animator ->
                if (animator.animationCount > 0) {
                    var found = 0
                    for (kw in preferredAnimKeywords) {
                        val match = (0 until animator.animationCount).firstOrNull { i ->
                            animator.getAnimationName(i).contains(kw, ignoreCase = true)
                        }
                        if (match != null) {
                            found = match
                            break
                        }
                    }
                    selectedAnimIndex = found
                }
            }
            framesRendered = 0
        }
    }

    Box(
        modifier = modifier.background(
            Brush.radialGradient(
                listOf(Color(0xFF1F2A54), Color(0xFF101730))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val tv = TextureView(ctx).apply {
                    isOpaque = true
                }
                val mv = ModelViewer(
                    textureView = tv,
                    uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                        isOpaque = true
                    }
                ).apply {
                    view.blendMode = View.BlendMode.OPAQUE

                    // Studio Midnight-Royal Skybox guarantees non-blank opaque composition on all GPUs
                    scene.skybox = Skybox.Builder()
                        .color(0.055f, 0.082f, 0.185f, 1.0f)
                        .build(engine)

                    // 3-band HDR Studio IBL so metallic gold, gems & armor gleam naturally
                    val irradianceBands = floatArrayOf(
                        1.05f, 1.02f, 0.98f,
                        0.38f, 0.35f, 0.42f,
                        -0.14f, -0.06f, 0.12f,
                        0.18f, 0.14f, 0.09f,
                        0.10f, 0.10f, 0.12f,
                        0.06f, 0.07f, 0.10f,
                        0.12f, 0.09f, 0.05f,
                        -0.06f, -0.04f, 0.03f,
                        0.14f, 0.11f, 0.06f
                    )
                    scene.indirectLight = IndirectLight.Builder()
                        .irradiance(3, irradianceBands)
                        .intensity(44_000f)
                        .build(engine)

                    // 1. Warm Key Light (front-top-right)
                    val keyLight = engine.entityManager.create()
                    LightManager.Builder(LightManager.Type.DIRECTIONAL)
                        .color(1.0f, 0.95f, 0.86f)
                        .intensity(110_000f)
                        .direction(-0.45f, -0.75f, -0.50f)
                        .castShadows(false)
                        .build(engine, keyLight)
                    scene.addEntity(keyLight)

                    // 2. Cool Cyan Fill Light (front-left)
                    val fillLight = engine.entityManager.create()
                    LightManager.Builder(LightManager.Type.DIRECTIONAL)
                        .color(0.68f, 0.84f, 1.0f)
                        .intensity(48_000f)
                        .direction(0.75f, -0.25f, -0.55f)
                        .castShadows(false)
                        .build(engine, fillLight)
                    scene.addEntity(fillLight)

                    // 3. Golden Back Rim Light (separates silhouette from studio backdrop)
                    val rimLight = engine.entityManager.create()
                    LightManager.Builder(LightManager.Type.DIRECTIONAL)
                        .color(1.0f, 0.82f, 0.45f)
                        .intensity(65_000f)
                        .direction(0.0f, -0.30f, 0.90f)
                        .castShadows(false)
                        .build(engine, rimLight)
                    scene.addEntity(rimLight)
                }

                if (interactive) {
                    tv.setOnTouchListener { v, event ->
                        if (event.action == MotionEvent.ACTION_DOWN) {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                        mv.onTouchEvent(event)
                        true
                    }
                }
                modelViewerRef = mv
                tv
            }
        )

        AnimatedVisibility(
            visible = framesRendered < 2,
            exit = fadeOut()
        ) {
            LottieFxBadge(
                assetName = "lottie_sparkles.json",
                modifier = Modifier.size(64.dp)
            )
        }
    }

    DisposableEffect(modelViewerRef, autoRotateSpeedDegPerSec, reducedMotion) {
        val mv = modelViewerRef
        val choreographer = Choreographer.getInstance()
        var startNanos = 0L
        val pivotX = 0f
        val pivotY = 0f
        val pivotZ = -4f
        val scaleBoost = 1.28f

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (startNanos == 0L) startNanos = frameTimeNanos
                val elapsedSec = (frameTimeNanos - startNanos) / 1_000_000_000.0f
                mv?.let { viewer ->
                    viewer.asset?.let { asset ->
                        viewer.animator?.let { animator ->
                            val idx = selectedAnimIndex
                            if (idx >= 0 && idx < animator.animationCount) {
                                val dur = animator.getAnimationDuration(idx).coerceAtLeast(0.1f)
                                animator.applyAnimation(idx, elapsedSec % dur)
                                animator.updateBoneMatrices()
                            }
                        }
                        val base = baseRootTransform
                        if (base != null && base.size == 16) {
                            val angleDeg = if (!reducedMotion && autoRotateSpeedDegPerSec != 0f) {
                                elapsedSec * autoRotateSpeedDegPerSec
                            } else {
                                18f
                            }
                            val rad = Math.toRadians(angleDeg.toDouble()).toFloat()
                            val c = cos(rad)
                            val s = sin(rad)

                            // Transform strictly around kDefaultObjectPosition (0, 0, -4) so model
                            // stays dead-center in camera frustum while spinning + scaled cleanly.
                            val out = FloatArray(16)
                            for (col in 0 until 3) {
                                val b0 = base[col * 4 + 0]
                                val b1 = base[col * 4 + 1]
                                val b2 = base[col * 4 + 2]
                                out[col * 4 + 0] = scaleBoost * (c * b0 + s * b2)
                                out[col * 4 + 1] = scaleBoost * b1
                                out[col * 4 + 2] = scaleBoost * (-s * b0 + c * b2)
                                out[col * 4 + 3] = 0f
                            }
                            val dx = base[12] - pivotX
                            val dy = base[13] - pivotY
                            val dz = base[14] - pivotZ
                            out[12] = pivotX + scaleBoost * (c * dx + s * dz)
                            out[13] = pivotY + scaleBoost * dy
                            out[14] = pivotZ + scaleBoost * (-s * dx + c * dz)
                            out[15] = 1f

                            val tm = viewer.engine.transformManager
                            val rootInst = tm.getInstance(asset.root)
                            tm.setTransform(rootInst, out)
                        }
                    }
                    runCatching {
                        viewer.render(frameTimeNanos)
                        if (viewer.asset != null && framesRendered < 4) {
                            framesRendered++
                        }
                    }
                }
                choreographer.postFrameCallback(this)
            }
        }
        if (mv != null) {
            choreographer.postFrameCallback(callback)
        }
        onDispose {
            choreographer.removeFrameCallback(callback)
            modelViewerRef = null
        }
    }
}
