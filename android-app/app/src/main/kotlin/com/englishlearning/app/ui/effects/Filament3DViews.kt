package com.englishlearning.app.ui.effects

import android.annotation.SuppressLint
import android.view.Choreographer
import android.view.MotionEvent
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.android.UiHelper
import com.google.android.filament.utils.Float3
import com.google.android.filament.utils.Mat4
import com.google.android.filament.utils.ModelViewer
import com.google.android.filament.utils.Utils
import com.google.android.filament.utils.rotation
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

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
 * Real-time Google Filament 1.56.0 3D PBR stage rendering CC0 .glb game assets
 * with transparent background, HDRI studio lighting, skeletal animation & touch orbit.
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun FilamentGlbStage(
    assetFileName: String,
    modifier: Modifier = Modifier,
    autoRotateSpeedDegPerSec: Float = 36f,
    interactive: Boolean = true,
    reducedMotion: Boolean = false
) {
    val context = LocalContext.current
    FilamentBootstrap.ensureInit()

    var glbBuffer by remember(assetFileName) { mutableStateOf<ByteBuffer?>(null) }
    var modelViewerRef by remember { mutableStateOf<ModelViewer?>(null) }

    LaunchedEffect(assetFileName) {
        glbBuffer = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("models/$assetFileName").use { stream ->
                    val bytes = stream.readBytes()
                    ByteBuffer.allocateDirect(bytes.size).apply {
                        put(bytes)
                        rewind()
                    }
                }
            }.getOrNull()
        }
    }

    var baseRootTransform by remember(assetFileName) { mutableStateOf<FloatArray?>(null) }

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
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val tv = TextureView(ctx).apply {
                    isOpaque = false
                }
                val mv = ModelViewer(
                    textureView = tv,
                    uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
                        isOpaque = false
                    }
                ).apply {
                    view.blendMode = com.google.android.filament.View.BlendMode.TRANSLUCENT
                    renderer.clearOptions = Renderer.ClearOptions().apply {
                        clear = true
                        clearColor = floatArrayOf(0f, 0f, 0f, 0f)
                    }
                    // 3-band procedural HDR Studio IBL so PBR metallic/gem surfaces shine naturally
                    val irradianceBands = floatArrayOf(
                        0.95f, 0.96f, 1.00f,
                        0.32f, 0.30f, 0.35f,
                        -0.12f, -0.05f, 0.10f,
                        0.15f, 0.12f, 0.08f,
                        0.08f, 0.08f, 0.10f,
                        0.04f, 0.05f, 0.08f,
                        0.10f, 0.08f, 0.04f,
                        -0.06f, -0.04f, 0.02f,
                        0.12f, 0.10f, 0.05f
                    )
                    scene.indirectLight = IndirectLight.Builder()
                        .irradiance(3, irradianceBands)
                        .intensity(34_000f)
                        .build(engine)

                    // Key directional light
                    val keyLight = engine.entityManager.create()
                    LightManager.Builder(LightManager.Type.DIRECTIONAL)
                        .color(1.0f, 0.96f, 0.88f)
                        .intensity(85_000f)
                        .direction(-0.4f, -0.8f, -0.5f)
                        .castShadows(false)
                        .build(engine, keyLight)
                    scene.addEntity(keyLight)
                    scene.skybox = null
                }
                if (interactive) {
                    tv.setOnTouchListener { v, event ->
                        // Disallow RecyclerView/LazyColumn interception only during active multi-axis orbit drag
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
    }

    DisposableEffect(modelViewerRef, autoRotateSpeedDegPerSec, reducedMotion) {
        val mv = modelViewerRef
        val choreographer = Choreographer.getInstance()
        var startNanos = 0L
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (startNanos == 0L) startNanos = frameTimeNanos
                val elapsedSec = (frameTimeNanos - startNanos) / 1_000_000_000.0f
                mv?.let { viewer ->
                    viewer.asset?.let { asset ->
                        viewer.animator?.let { animator ->
                            if (animator.animationCount > 0) {
                                animator.applyAnimation(0, elapsedSec % animator.getAnimationDuration(0).coerceAtLeast(0.1f))
                                animator.updateBoneMatrices()
                            }
                        }
                        if (!reducedMotion && autoRotateSpeedDegPerSec != 0f) {
                            val base = baseRootTransform
                            if (base != null && base.size == 16) {
                                val rad = Math.toRadians((elapsedSec * autoRotateSpeedDegPerSec).toDouble()).toFloat()
                                val c = cos(rad)
                                val s = sin(rad)
                                // Multiply world Y-axis rotation R_y * baseTransform (column-major 4x4)
                                val out = FloatArray(16)
                                for (col in 0 until 4) {
                                    val b0 = base[col * 4 + 0]
                                    val b1 = base[col * 4 + 1]
                                    val b2 = base[col * 4 + 2]
                                    val b3 = base[col * 4 + 3]
                                    out[col * 4 + 0] = c * b0 + s * b2
                                    out[col * 4 + 1] = b1
                                    out[col * 4 + 2] = -s * b0 + c * b2
                                    out[col * 4 + 3] = b3
                                }
                                val tm = viewer.engine.transformManager
                                val rootInst = tm.getInstance(asset.root)
                                tm.setTransform(rootInst, out)
                            }
                        }
                    }
                    runCatching { viewer.render(frameTimeNanos) }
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
