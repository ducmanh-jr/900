package com.englishlearning.app.ui.effects

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal class ParsedGlbMesh(
    val vertexCount: Int,
    val triCount: Int,
    val px: FloatArray,
    val py: FloatArray,
    val pz: FloatArray,
    val nx: FloatArray,
    val ny: FloatArray,
    val nz: FloatArray,
    val cr: FloatArray,
    val cg: FloatArray,
    val cb: FloatArray,
    val i0: IntArray,
    val i1: IntArray,
    val i2: IntArray,
    val doubleSided: BooleanArray
)

private object GlbMeshCache {
    private val cache = ConcurrentHashMap<String, ParsedGlbMesh>()

    fun get(key: String): ParsedGlbMesh? = cache[key]
    fun put(key: String, mesh: ParsedGlbMesh) {
        if (cache.size > 24) cache.clear()
        cache[key] = mesh
    }
}

private object GlbBinaryLoader {
    fun load(bytes: ByteArray): ParsedGlbMesh? {
        if (bytes.size < 28) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.getInt(0)
        if (magic != 0x46546C67) return null // "glTF"
        val chunk0Len = buf.getInt(12)
        val chunk0Type = buf.getInt(16)
        if (chunk0Type != 0x4E4F534A || 20 + chunk0Len + 8 > bytes.size) return null

        val jsonStr = String(bytes, 20, chunk0Len, Charsets.UTF_8)
        val gltf = JSONObject(jsonStr)

        val binOffset = 20 + chunk0Len + 8
        val binLen = buf.getInt(20 + chunk0Len)
        if (binOffset + binLen > bytes.size) return null

        val bufferViews = gltf.optJSONArray("bufferViews") ?: JSONArray()
        val accessors = gltf.optJSONArray("accessors") ?: JSONArray()
        val meshes = gltf.optJSONArray("meshes") ?: JSONArray()
        val nodes = gltf.optJSONArray("nodes") ?: JSONArray()
        val scenes = gltf.optJSONArray("scenes") ?: JSONArray()
        val materials = gltf.optJSONArray("materials") ?: JSONArray()
        val textures = gltf.optJSONArray("textures") ?: JSONArray()
        val images = gltf.optJSONArray("images") ?: JSONArray()

        // Decode embedded PNG/JPEG textures from bufferViews
        val bitmaps = HashMap<Int, Bitmap>()
        for (idx in 0 until images.length()) {
            val img = images.optJSONObject(idx) ?: continue
            val bvIdx = img.optInt("bufferView", -1)
            if (bvIdx in 0 until bufferViews.length()) {
                val bv = bufferViews.getJSONObject(bvIdx)
                val off = binOffset + bv.optInt("byteOffset", 0)
                val len = bv.optInt("byteLength", 0)
                if (len > 0 && off + len <= bytes.size) {
                    BitmapFactory.decodeByteArray(bytes, off, len)?.let { bitmaps[idx] = it }
                }
            }
        }

        // Accumulators
        val posList = ArrayList<Float>(4096)
        val normList = ArrayList<Float>(4096)
        val colList = ArrayList<Float>(4096)
        val idx0 = ArrayList<Int>(2048)
        val idx1 = ArrayList<Int>(2048)
        val idx2 = ArrayList<Int>(2048)
        val dblList = ArrayList<Boolean>(2048)

        fun matMul(a: FloatArray, b: FloatArray): FloatArray {
            val o = FloatArray(16)
            for (c in 0 until 4) {
                val b0 = b[c * 4 + 0]
                val b1 = b[c * 4 + 1]
                val b2 = b[c * 4 + 2]
                val b3 = b[c * 4 + 3]
                o[c * 4 + 0] = a[0] * b0 + a[4] * b1 + a[8] * b2 + a[12] * b3
                o[c * 4 + 1] = a[1] * b0 + a[5] * b1 + a[9] * b2 + a[13] * b3
                o[c * 4 + 2] = a[2] * b0 + a[6] * b1 + a[10] * b2 + a[14] * b3
                o[c * 4 + 3] = a[3] * b0 + a[7] * b1 + a[11] * b2 + a[15] * b3
            }
            return o
        }

        fun nodeLocalMatrix(n: JSONObject): FloatArray {
            n.optJSONArray("matrix")?.let { arr ->
                if (arr.length() == 16) return FloatArray(16) { arr.getDouble(it).toFloat() }
            }
            val t = n.optJSONArray("translation")
            val tx = t?.optDouble(0, 0.0)?.toFloat() ?: 0f
            val ty = t?.optDouble(1, 0.0)?.toFloat() ?: 0f
            val tz = t?.optDouble(2, 0.0)?.toFloat() ?: 0f

            val r = n.optJSONArray("rotation")
            val qx = r?.optDouble(0, 0.0)?.toFloat() ?: 0f
            val qy = r?.optDouble(1, 0.0)?.toFloat() ?: 0f
            val qz = r?.optDouble(2, 0.0)?.toFloat() ?: 0f
            val qw = r?.optDouble(3, 1.0)?.toFloat() ?: 1f

            val s = n.optJSONArray("scale")
            val sx = s?.optDouble(0, 1.0)?.toFloat() ?: 1f
            val sy = s?.optDouble(1, 1.0)?.toFloat() ?: 1f
            val sz = s?.optDouble(2, 1.0)?.toFloat() ?: 1f

            val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
            val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
            val wx = qw * qx; val wy = qw * qy; val wz = qw * qz

            return floatArrayOf(
                (1f - 2f * (yy + zz)) * sx, (2f * (xy + wz)) * sx, (2f * (xz - wy)) * sx, 0f,
                (2f * (xy - wz)) * sy, (1f - 2f * (xx + zz)) * sy, (2f * (yz + wx)) * sy, 0f,
                (2f * (xz + wy)) * sz, (2f * (yz - wx)) * sz, (1f - 2f * (xx + yy)) * sz, 0f,
                tx, ty, tz, 1f
            )
        }

        fun accessorSpan(accIdx: Int): Pair<Int, Int>? {
            if (accIdx !in 0 until accessors.length()) return null
            val acc = accessors.getJSONObject(accIdx)
            val bvIdx = acc.optInt("bufferView", -1)
            if (bvIdx !in 0 until bufferViews.length()) return null
            val bv = bufferViews.getJSONObject(bvIdx)
            val start = binOffset + bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
            val stride = bv.optInt("byteStride", 0)
            return start to stride
        }

        val skipNodeNames = setOf("Spellbook", "Spellbook_open", "1H_Wand")

        fun appendMesh(meshIdx: Int, world: FloatArray) {
            if (meshIdx !in 0 until meshes.length()) return
            val mesh = meshes.getJSONObject(meshIdx)
            val prims = mesh.optJSONArray("primitives") ?: return

            for (p in 0 until prims.length()) {
                val prim = prims.getJSONObject(p)
                val attrs = prim.optJSONObject("attributes") ?: continue
                val posAccIdx = attrs.optInt("POSITION", -1)
                if (posAccIdx < 0) continue
                val posAcc = accessors.getJSONObject(posAccIdx)
                val vCount = posAcc.optInt("count", 0)
                if (vCount <= 0) continue
                val (posStart, posStrideRaw) = accessorSpan(posAccIdx) ?: continue
                val posStride = if (posStrideRaw > 0) posStrideRaw else 12

                val normAccIdx = attrs.optInt("NORMAL", -1)
                val normSpan = if (normAccIdx >= 0) accessorSpan(normAccIdx) else null
                val normStride = normSpan?.second?.let { if (it > 0) it else 12 } ?: 12

                val uvAccIdx = attrs.optInt("TEXCOORD_0", -1)
                val uvSpan = if (uvAccIdx >= 0) accessorSpan(uvAccIdx) else null
                val uvStride = uvSpan?.second?.let { if (it > 0) it else 8 } ?: 8

                var baseR = 0.92f; var baseG = 0.85f; var baseB = 0.65f
                var texBitmap: Bitmap? = null
                var isDoubleSided = false
                val matIdx = prim.optInt("material", -1)
                if (matIdx in 0 until materials.length()) {
                    val mat = materials.getJSONObject(matIdx)
                    isDoubleSided = mat.optBoolean("doubleSided", false)
                    val pbr = mat.optJSONObject("pbrMetallicRoughness")
                    if (pbr != null) {
                        val bcf = pbr.optJSONArray("baseColorFactor")
                        if (bcf != null && bcf.length() >= 3) {
                            baseR = bcf.getDouble(0).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f)
                            baseG = bcf.getDouble(1).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f)
                            baseB = bcf.getDouble(2).toFloat().coerceIn(0f, 1f).pow(1f / 2.2f)
                        } else {
                            baseR = 1f; baseG = 1f; baseB = 1f
                        }
                        val bct = pbr.optJSONObject("baseColorTexture")
                        if (bct != null) {
                            val tIdx = bct.optInt("index", -1)
                            if (tIdx in 0 until textures.length()) {
                                val src = textures.getJSONObject(tIdx).optInt("source", -1)
                                texBitmap = bitmaps[src]
                            }
                        }
                    }
                }

                val baseVertexOffset = posList.size / 3
                val bmW = texBitmap?.width ?: 0
                val bmH = texBitmap?.height ?: 0

                for (v in 0 until vCount) {
                    val po = posStart + v * posStride
                    if (po + 12 > bytes.size) break
                    val lx = buf.getFloat(po)
                    val ly = buf.getFloat(po + 4)
                    val lz = buf.getFloat(po + 8)
                    val wx = world[0] * lx + world[4] * ly + world[8] * lz + world[12]
                    val wy = world[1] * lx + world[5] * ly + world[9] * lz + world[13]
                    val wz = world[2] * lx + world[6] * ly + world[10] * lz + world[14]
                    posList.add(wx); posList.add(wy); posList.add(wz)

                    if (normSpan != null && normSpan.first + v * normStride + 12 <= bytes.size) {
                        val no = normSpan.first + v * normStride
                        val nlx = buf.getFloat(no)
                        val nly = buf.getFloat(no + 4)
                        val nlz = buf.getFloat(no + 8)
                        var nwx = world[0] * nlx + world[4] * nly + world[8] * nlz
                        var nwy = world[1] * nlx + world[5] * nly + world[9] * nlz
                        var nwz = world[2] * nlx + world[6] * nly + world[10] * nlz
                        val nLen = sqrt(nwx * nwx + nwy * nwy + nwz * nwz).coerceAtLeast(1e-5f)
                        normList.add(nwx / nLen); normList.add(nwy / nLen); normList.add(nwz / nLen)
                    } else {
                        normList.add(0f); normList.add(0f); normList.add(1f)
                    }

                    var cr = baseR; var cg = baseG; var cb = baseB
                    if (texBitmap != null && uvSpan != null && uvSpan.first + v * uvStride + 8 <= bytes.size) {
                        val uo = uvSpan.first + v * uvStride
                        val uRaw = buf.getFloat(uo)
                        val vRaw = buf.getFloat(uo + 4)
                        val u = ((uRaw % 1f) + 1f) % 1f
                        val vv = ((vRaw % 1f) + 1f) % 1f
                        val pxX = (u * (bmW - 1)).toInt().coerceIn(0, bmW - 1)
                        val pxY = (vv * (bmH - 1)).toInt().coerceIn(0, bmH - 1)
                        val pixel = texBitmap.getPixel(pxX, pxY)
                        cr *= (AndroidColor.red(pixel) / 255f)
                        cg *= (AndroidColor.green(pixel) / 255f)
                        cb *= (AndroidColor.blue(pixel) / 255f)
                    }
                    colList.add(cr); colList.add(cg); colList.add(cb)
                }

                val idxAccIdx = prim.optInt("indices", -1)
                if (idxAccIdx in 0 until accessors.length()) {
                    val iAcc = accessors.getJSONObject(idxAccIdx)
                    val iCount = iAcc.optInt("count", 0)
                    val compType = iAcc.optInt("componentType", 5123)
                    val span = accessorSpan(idxAccIdx)
                    if (span != null) {
                        val iStart = span.first
                        val step = when (compType) {
                            5125 -> 4
                            5121 -> 1
                            else -> 2
                        }
                        var t = 0
                        while (t + 2 < iCount) {
                            fun readIdx(k: Int): Int {
                                val off = iStart + k * step
                                return when (compType) {
                                    5125 -> buf.getInt(off)
                                    5121 -> buf.get(off).toInt() and 0xFF
                                    else -> buf.getShort(off).toInt() and 0xFFFF
                                }
                            }
                            val a = readIdx(t); val b = readIdx(t + 1); val c = readIdx(t + 2)
                            if (a < vCount && b < vCount && c < vCount) {
                                idx0.add(baseVertexOffset + a)
                                idx1.add(baseVertexOffset + b)
                                idx2.add(baseVertexOffset + c)
                                dblList.add(isDoubleSided)
                            }
                            t += 3
                        }
                    }
                } else {
                    var t = 0
                    while (t + 2 < vCount) {
                        idx0.add(baseVertexOffset + t)
                        idx1.add(baseVertexOffset + t + 1)
                        idx2.add(baseVertexOffset + t + 2)
                        dblList.add(isDoubleSided)
                        t += 3
                    }
                }
            }
        }

        fun visitNode(nodeIdx: Int, parentWorld: FloatArray) {
            if (nodeIdx !in 0 until nodes.length()) return
            val node = nodes.getJSONObject(nodeIdx)
            val nodeName = node.optString("name", "")
            if (nodeName in skipNodeNames) return
            val world = matMul(parentWorld, nodeLocalMatrix(node))
            val meshIdx = node.optInt("mesh", -1)
            if (meshIdx >= 0) appendMesh(meshIdx, world)
            val children = node.optJSONArray("children")
            if (children != null) {
                for (i in 0 until children.length()) {
                    visitNode(children.getInt(i), world)
                }
            }
        }

        val identity = floatArrayOf(
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f
        )
        val sceneIdx = gltf.optInt("scene", 0).coerceIn(0, (scenes.length() - 1).coerceAtLeast(0))
        if (scenes.length() > 0) {
            val rootNodes = scenes.getJSONObject(sceneIdx).optJSONArray("nodes")
            if (rootNodes != null) {
                for (i in 0 until rootNodes.length()) {
                    visitNode(rootNodes.getInt(i), identity)
                }
            }
        } else {
            for (i in 0 until nodes.length()) visitNode(i, identity)
        }

        bitmaps.values.forEach { runCatching { it.recycle() } }

        val vTotal = posList.size / 3
        val tTotal = idx0.size
        if (vTotal == 0 || tTotal == 0) return null

        // Normalize bounding sphere to center (0, 0, 0), radius ~ 1.0
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (i in 0 until vTotal) {
            val x = posList[i * 3]; val y = posList[i * 3 + 1]; val z = posList[i * 3 + 2]
            if (x < minX) minX = x; if (x > maxX) maxX = x
            if (y < minY) minY = y; if (y > maxY) maxY = y
            if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
        }
        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val halfExtent = max(maxX - minX, max(maxY - minY, maxZ - minZ)) * 0.5f
        val invScale = 1f / halfExtent.coerceAtLeast(1e-4f)

        val px = FloatArray(vTotal)
        val py = FloatArray(vTotal)
        val pz = FloatArray(vTotal)
        val nx = FloatArray(vTotal)
        val ny = FloatArray(vTotal)
        val nz = FloatArray(vTotal)
        val cr = FloatArray(vTotal)
        val cg = FloatArray(vTotal)
        val cb = FloatArray(vTotal)

        for (i in 0 until vTotal) {
            px[i] = (posList[i * 3] - cx) * invScale
            py[i] = (posList[i * 3 + 1] - cy) * invScale
            pz[i] = (posList[i * 3 + 2] - cz) * invScale
            nx[i] = normList[i * 3]
            ny[i] = normList[i * 3 + 1]
            nz[i] = normList[i * 3 + 2]
            cr[i] = colList[i * 3]
            cg[i] = colList[i * 3 + 1]
            cb[i] = colList[i * 3 + 2]
        }

        return ParsedGlbMesh(
            vertexCount = vTotal,
            triCount = tTotal,
            px = px, py = py, pz = pz,
            nx = nx, ny = ny, nz = nz,
            cr = cr, cg = cg, cb = cb,
            i0 = idx0.toIntArray(),
            i1 = idx1.toIntArray(),
            i2 = idx2.toIntArray(),
            doubleSided = dblList.toBooleanArray()
        )
    }
}

private fun quickSortDepth(depths: FloatArray, order: IntArray, low: Int, high: Int) {
    if (low >= high) return
    val pivot = depths[(low + high) ushr 1]
    var i = low
    var j = high
    while (i <= j) {
        while (depths[i] < pivot) i++
        while (depths[j] > pivot) j--
        if (i <= j) {
            val td = depths[i]; depths[i] = depths[j]; depths[j] = td
            val to = order[i]; order[i] = order[j]; order[j] = to
            i++; j--
        }
    }
    if (low < j) quickSortDepth(depths, order, low, j)
    if (i < high) quickSortDepth(depths, order, i, high)
}

/**
 * Pure Hardware-Accelerated Skia GPU 3D GLB Mesh Renderer (works seamlessly inside Compose
 * LazyColumn, Cards, and Dialogs on every Android GPU with transparent background, Blinn-Phong
 * metallic specular lighting, Z-sorted triangles, and 360° finger drag rotation).
 */
@Composable
fun FilamentGlbStage(
    assetFileName: String,
    modifier: Modifier = Modifier,
    autoRotateSpeedDegPerSec: Float = 38f,
    interactive: Boolean = true,
    reducedMotion: Boolean = false,
    preferredAnimKeywords: List<String> = emptyList()
) {
    val context = LocalContext.current
    var mesh by remember(assetFileName) { mutableStateOf(GlbMeshCache.get(assetFileName)) }
    var dragYawDeg by remember(assetFileName) { mutableFloatStateOf(-22f) }
    var dragPitchDeg by remember(assetFileName) { mutableFloatStateOf(-14f) }
    var autoYawDeg by remember(assetFileName) { mutableFloatStateOf(0f) }
    var inertiaYawVel by remember(assetFileName) { mutableFloatStateOf(0f) }

    LaunchedEffect(assetFileName) {
        val cached = GlbMeshCache.get(assetFileName)
        if (cached != null) {
            mesh = cached
        } else {
            mesh = withContext(Dispatchers.IO) {
                runCatching {
                    val proFile = File(context.filesDir, "pro_resources/models/$assetFileName")
                    val bytes = if (proFile.exists() && proFile.length() > 0L) {
                        proFile.readBytes()
                    } else {
                        context.assets.open("models/$assetFileName").use { it.readBytes() }
                    }
                    GlbBinaryLoader.load(bytes)?.also { GlbMeshCache.put(assetFileName, it) }
                }.getOrNull()
            }
        }
    }

    LaunchedEffect(mesh, autoRotateSpeedDegPerSec, reducedMotion) {
        if (mesh == null) return@LaunchedEffect
        var prevNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (prevNanos != 0L) {
                    val dt = ((frameNanos - prevNanos) / 1_000_000_000.0f).coerceIn(0f, 0.05f)
                    if (!reducedMotion && autoRotateSpeedDegPerSec != 0f) {
                        autoYawDeg = (autoYawDeg + autoRotateSpeedDegPerSec * dt) % 360f
                    }
                    if (abs(inertiaYawVel) > 0.05f) {
                        dragYawDeg = (dragYawDeg + inertiaYawVel * dt * 60f) % 360f
                        inertiaYawVel *= 0.92f
                    } else {
                        inertiaYawVel = 0f
                    }
                }
                prevNanos = frameNanos
            }
        }
    }

    val activeMesh = mesh
    if (activeMesh == null) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            LottieFxBadge(
                assetName = "lottie_sparkles.json",
                modifier = Modifier.size(56.dp)
            )
        }
        return
    }

    val sx = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val sy = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val sz = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val litR = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val litG = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val litB = remember(activeMesh) { FloatArray(activeMesh.vertexCount) }
    val triDepth = remember(activeMesh) { FloatArray(activeMesh.triCount) }
    val triOrder = remember(activeMesh) { IntArray(activeMesh.triCount) }
    val drawVerts = remember(activeMesh) { FloatArray(activeMesh.triCount * 6) }
    val drawColors = remember(activeMesh) { IntArray(activeMesh.triCount * 3) }
    val vertexPaint = remember { AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG) }

    val dragModifier = if (interactive) {
        Modifier.pointerInput(assetFileName) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                val stepYaw = dragAmount.x * 0.55f
                dragYawDeg = (dragYawDeg + stepYaw) % 360f
                dragPitchDeg = (dragPitchDeg + dragAmount.y * 0.45f).coerceIn(-52f, 35f)
                inertiaYawVel = stepYaw.coerceIn(-12f, 12f)
            }
        }
    } else Modifier

    Canvas(modifier = modifier.then(dragModifier)) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        val minDim = min(w, h)
        val cx = w * 0.5f
        val cy = h * 0.47f
        val yawRad = ((dragYawDeg + autoYawDeg) * PI / 180.0).toFloat()
        val pitchRad = (dragPitchDeg * PI / 180.0).toFloat()
        val cyYaw = cos(yawRad); val syYaw = sin(yawRad)
        val cxPit = cos(pitchRad); val sxPit = sin(pitchRad)

        val bobY = if (!reducedMotion) sin(yawRad * 2f) * 0.035f else 0f

        // Ground contact 3D shadow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx, cy + minDim * 0.38f),
                radius = minDim * 0.34f
            ),
            topLeft = Offset(cx - minDim * 0.34f, cy + minDim * 0.29f),
            size = Size(minDim * 0.68f, minDim * 0.18f)
        )

        val camDist = 3.2f
        val focalScale = minDim * 1.12f

        // Warm key light, half-vector for specular metallic shine, cool fill light
        val kx = 0.42f; val ky = 0.72f; val kz = 0.55f
        val hx = 0.24f; val hy = 0.41f; val hz = 0.88f
        val fx = -0.75f; val fy = 0.25f; val fz = 0.50f

        for (i in 0 until activeMesh.vertexCount) {
            val x0 = activeMesh.px[i]
            val y0 = activeMesh.py[i] + bobY
            val z0 = activeMesh.pz[i]

            val rx = x0 * cyYaw + z0 * syYaw
            val rz1 = -x0 * syYaw + z0 * cyYaw
            val ry = y0 * cxPit - rz1 * sxPit
            val rz = y0 * sxPit + rz1 * cxPit

            val invD = focalScale / (camDist - rz).coerceAtLeast(0.4f)
            sx[i] = cx + rx * invD
            sy[i] = cy - ry * invD
            sz[i] = rz

            val nx0 = activeMesh.nx[i]
            val ny0 = activeMesh.ny[i]
            val nz0 = activeMesh.nz[i]
            val nrx = nx0 * cyYaw + nz0 * syYaw
            val nrz1 = -nx0 * syYaw + nz0 * cyYaw
            val nry = ny0 * cxPit - nrz1 * sxPit
            val nrz = ny0 * sxPit + nrz1 * cxPit

            val diffKey = max(0f, nrx * kx + nry * ky + nrz * kz)
            val diffFill = max(0f, nrx * fx + nry * fy + nrz * fz)
            val ndh = max(0f, nrx * hx + nry * hy + nrz * hz)
            val spec = ndh * ndh * ndh * ndh * ndh * ndh * ndh * ndh * 0.48f
            val rim = (1f - abs(nrz)).let { it * it } * 0.22f

            val lR = (0.38f + 0.68f * diffKey + 0.14f * diffFill + spec + rim * 1.1f).coerceIn(0f, 1.35f)
            val lG = (0.38f + 0.65f * diffKey + 0.18f * diffFill + spec * 0.96f + rim * 0.95f).coerceIn(0f, 1.35f)
            val lB = (0.40f + 0.58f * diffKey + 0.28f * diffFill + spec * 0.85f + rim * 0.80f).coerceIn(0f, 1.35f)

            litR[i] = (activeMesh.cr[i] * lR).coerceIn(0f, 1f)
            litG[i] = (activeMesh.cg[i] * lG).coerceIn(0f, 1f)
            litB[i] = (activeMesh.cb[i] * lB).coerceIn(0f, 1f)
        }

        var visCount = 0
        for (t in 0 until activeMesh.triCount) {
            val a = activeMesh.i0[t]
            val b = activeMesh.i1[t]
            val c = activeMesh.i2[t]
            val x0 = sx[a]; val y0 = sy[a]
            val x1 = sx[b]; val y1 = sy[b]
            val x2 = sx[c]; val y2 = sy[c]
            val cross = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0)
            if (activeMesh.doubleSided[t] || cross < -0.05f) {
                triDepth[visCount] = (sz[a] + sz[b] + sz[c]) * 0.333333f
                triOrder[visCount] = t
                visCount++
            }
        }
        if (visCount == 0) return@Canvas

        quickSortDepth(triDepth, triOrder, 0, visCount - 1)

        var vOut = 0
        var cOut = 0
        for (k in 0 until visCount) {
            val t = triOrder[k]
            val a = activeMesh.i0[t]
            val b = activeMesh.i1[t]
            val c = activeMesh.i2[t]

            drawVerts[vOut++] = sx[a]; drawVerts[vOut++] = sy[a]
            drawVerts[vOut++] = sx[b]; drawVerts[vOut++] = sy[b]
            drawVerts[vOut++] = sx[c]; drawVerts[vOut++] = sy[c]

            drawColors[cOut++] = AndroidColor.rgb((litR[a] * 255f).toInt(), (litG[a] * 255f).toInt(), (litB[a] * 255f).toInt())
            drawColors[cOut++] = AndroidColor.rgb((litR[b] * 255f).toInt(), (litG[b] * 255f).toInt(), (litB[b] * 255f).toInt())
            drawColors[cOut++] = AndroidColor.rgb((litR[c] * 255f).toInt(), (litG[c] * 255f).toInt(), (litB[c] * 255f).toInt())
        }

        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawVertices(
                android.graphics.Canvas.VertexMode.TRIANGLES,
                cOut,
                drawVerts,
                0,
                null,
                0,
                drawColors,
                0,
                null,
                0,
                0,
                vertexPaint
            )
        }
    }
}
