package com.example.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GpuMesh(
    vertices: FloatArray,
    indices: ShortArray
) {
    private val vaoId: Int
    private val vboId: Int
    private val iboId: Int
    val indexCount: Int = indices.size

    init {
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        val ibos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        GLES30.glGenBuffers(1, ibos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]
        iboId = ibos[0]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vBuf.position(0)

        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        iBuf.position(0)

        GLES30.glBindVertexArray(vaoId)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4 // pos(3) + normal(3) + uv(2)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteBuffers(1, intArrayOf(iboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class WireBoxMesh {
    private val vaoId: Int
    private val vboId: Int

    init {
        val h = 0.5f
        val lines = floatArrayOf(
            -h, -h, -h,  h, -h, -h,
             h, -h, -h,  h, -h,  h,
             h, -h,  h, -h, -h,  h,
            -h, -h,  h, -h, -h, -h,
            -h,  h, -h,  h,  h, -h,
             h,  h, -h,  h,  h,  h,
             h,  h,  h, -h,  h,  h,
            -h,  h,  h, -h,  h, -h,
            -h, -h, -h, -h,  h, -h,
             h, -h, -h,  h,  h, -h,
             h, -h,  h,  h,  h,  h,
            -h, -h,  h, -h,  h,  h
        )
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]

        val buf = ByteBuffer.allocateDirect(lines.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(lines)
        buf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, lines.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 12, 0)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_LINES, 0, 24)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class FullscreenQuad {
    private val vaoId: Int
    private val vboId: Int

    init {
        val data = floatArrayOf(
            -1f, -1f,
             1f, -1f,
            -1f,  1f,
             1f,  1f
        )
        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)
        vaoId = vaos[0]
        vboId = vbos[0]

        val buf = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
        buf.position(0)

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class MeshLibrary {
    val box: GpuMesh = buildBox()
    val torsoArmor: GpuMesh = buildTorsoArmor()
    val sculptedHead: GpuMesh = buildSculptedHead()
    val shoulderPauldron: GpuMesh = buildShoulderPauldron()
    val limb: GpuMesh = buildTaperedLimb()
    val gauntletHand: GpuMesh = buildGauntletHand()
    val bootFoot: GpuMesh = buildBootFoot()
    val capeStrip: GpuMesh = buildCapeStrip()
    val sphere: GpuMesh = buildSphere(16, 12)
    val cylinder: GpuMesh = buildCylinder(16)
    val cone: GpuMesh = buildCone(12)
    val ring: GpuMesh = buildRing(24, 10, 0.85f, 0.14f)
    val slashArc: GpuMesh = buildSlashArc(16)
    val floorPlane: GpuMesh = buildPlane()
    val wireBox: WireBoxMesh = WireBoxMesh()
    val fullscreenQuad: FullscreenQuad = FullscreenQuad()

    fun release() {
        box.release()
        torsoArmor.release()
        sculptedHead.release()
        shoulderPauldron.release()
        limb.release()
        gauntletHand.release()
        bootFoot.release()
        capeStrip.release()
        sphere.release()
        cylinder.release()
        cone.release()
        ring.release()
        slashArc.release()
        floorPlane.release()
        wireBox.release()
        fullscreenQuad.release()
    }

    private fun buildBox(): GpuMesh {
        val verts = ArrayList<Float>(24 * 8)
        val idx = ArrayList<Short>(36)

        fun face(
            nx: Float, ny: Float, nz: Float,
            p0: FloatArray, p1: FloatArray, p2: FloatArray, p3: FloatArray
        ) {
            val base = (verts.size / 8).toShort()
            val pts = arrayOf(p0, p1, p2, p3)
            val uvs = arrayOf(
                floatArrayOf(0f, 0f), floatArrayOf(1f, 0f),
                floatArrayOf(1f, 1f), floatArrayOf(0f, 1f)
            )
            for (i in 0..3) {
                verts.add(pts[i][0]); verts.add(pts[i][1]); verts.add(pts[i][2])
                verts.add(nx); verts.add(ny); verts.add(nz)
                verts.add(uvs[i][0]); verts.add(uvs[i][1])
            }
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
            idx.add(base); idx.add((base + 2).toShort()); idx.add((base + 3).toShort())
        }

        val h = 0.5f
        face(0f, 0f, 1f, floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h))
        face(0f, 0f, -1f, floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h))
        face(-1f, 0f, 0f, floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h))
        face(1f, 0f, 0f, floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h))
        face(0f, 1f, 0f, floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h))
        face(0f, -1f, 0f, floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h))

        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildGauntletHand(): GpuMesh {
        // Tapered clenched fist / gauntlet centered near origin with beveled knuckle guard toward +Z
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val rings = arrayOf(
            floatArrayOf(0.35f, 0.34f, 0.34f),   // wrist cuff top
            floatArrayOf(0.06f, 0.48f, 0.50f),   // knuckle ridge
            floatArrayOf(-0.26f, 0.44f, 0.42f),  // fingers curled
            floatArrayOf(-0.46f, 0.24f, 0.26f)   // lower tip
        )
        val segs = 8
        val ringVerts = segs + 1
        for (r in rings.indices) {
            val y = rings[r][0]
            val rx = rings[r][1]
            val rz = rings[r][2]
            val v = r.toFloat() / (rings.size - 1)
            for (i in 0..segs) {
                val u = i.toFloat() / segs
                val theta = u * Math.PI.toFloat() * 2f
                val cx = cos(theta)
                val cz = sin(theta)
                val zOffset = if (r == 1 && cz > 0f) 0.10f else 0f
                verts.add(cx * rx); verts.add(y); verts.add(cz * rz + zOffset)
                verts.add(cx); verts.add(0.15f); verts.add(cz)
                verts.add(u); verts.add(v)
            }
        }
        for (r in 0 until rings.size - 1) {
            for (i in 0 until segs) {
                val a = (r * ringVerts + i).toShort()
                val b = (r * ringVerts + i + 1).toShort()
                val c = ((r + 1) * ringVerts + i + 1).toShort()
                val d = ((r + 1) * ringVerts + i).toShort()
                idx.add(a); idx.add(b); idx.add(c)
                idx.add(a); idx.add(c); idx.add(d)
            }
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildBootFoot(): GpuMesh {
        // Sculpted combat boot extending forward (+Z) with beveled toe cap and heel block
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val slices = arrayOf(
            floatArrayOf(-0.42f, 0.42f, -0.45f, 0.35f), // heel
            floatArrayOf(0.02f, 0.46f, -0.45f, 0.44f),  // arch/instep
            floatArrayOf(0.36f, 0.44f, -0.45f, 0.28f),  // forefoot
            floatArrayOf(0.60f, 0.28f, -0.45f, 0.08f)   // tapered toe tip
        )
        for (s in slices.indices) {
            val z = slices[s][0]
            val hw = slices[s][1]
            val yBot = slices[s][2]
            val yTop = slices[s][3]
            val u = s.toFloat() / (slices.size - 1)
            val ringPts = arrayOf(
                floatArrayOf(-hw, yBot),
                floatArrayOf(hw, yBot),
                floatArrayOf(hw * 0.88f, yTop),
                floatArrayOf(-hw * 0.88f, yTop)
            )
            for (p in ringPts) {
                verts.add(p[0]); verts.add(p[1]); verts.add(z)
                verts.add(p[0]); verts.add(if (p[1] > 0f) 0.7f else -0.7f); verts.add(0.25f)
                verts.add(u); verts.add(if (p[1] > 0f) 1f else 0f)
            }
        }
        for (s in 0 until slices.size - 1) {
            val baseA = s * 4
            val baseB = (s + 1) * 4
            for (edge in 0..3) {
                val n = (edge + 1) % 4
                idx.add((baseA + edge).toShort()); idx.add((baseA + n).toShort()); idx.add((baseB + n).toShort())
                idx.add((baseA + edge).toShort()); idx.add((baseB + n).toShort()); idx.add((baseB + edge).toShort())
            }
        }
        // Toe & heel end caps
        idx.add(0); idx.add(3); idx.add(2); idx.add(0); idx.add(2); idx.add(1)
        val last = (slices.size - 1) * 4
        idx.add(last.toShort()); idx.add((last + 1).toShort()); idx.add((last + 2).toShort())
        idx.add(last.toShort()); idx.add((last + 2).toShort()); idx.add((last + 3).toShort())
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildCapeStrip(): GpuMesh {
        // Curved multi-segment sash/cape hanging from y=0 down to y=-1.0
        val segsY = 7
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        for (row in 0..segsY) {
            val v = row.toFloat() / segsY
            val y = -v
            val halfW = 0.34f + 0.18f * v
            val curveZ = -0.08f * sin(v * Math.PI.toFloat()) - 0.14f * v * v
            verts.add(-halfW); verts.add(y); verts.add(curveZ)
            verts.add(0f); verts.add(0.15f); verts.add(-0.98f)
            verts.add(0f); verts.add(v)

            verts.add(halfW); verts.add(y); verts.add(curveZ)
            verts.add(0f); verts.add(0.15f); verts.add(-0.98f)
            verts.add(1f); verts.add(v)
        }
        for (row in 0 until segsY) {
            val a = (row * 2).toShort()
            val b = (row * 2 + 1).toShort()
            val c = (row * 2 + 2).toShort()
            val d = (row * 2 + 3).toShort()
            idx.add(a); idx.add(b); idx.add(d)
            idx.add(a); idx.add(d); idx.add(c)
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildTorsoArmor(): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val rings = arrayOf(
            floatArrayOf(-0.50f, 0.34f, 0.28f),
            floatArrayOf(-0.08f, 0.42f, 0.36f),
            floatArrayOf( 0.30f, 0.54f, 0.45f),
            floatArrayOf( 0.50f, 0.48f, 0.36f)
        )
        val segs = 10
        val ringVerts = segs + 1

        for (r in rings.indices) {
            val y = rings[r][0]
            val rx = rings[r][1]
            val rz = rings[r][2]
            val v = r.toFloat() / (rings.size - 1)
            for (i in 0..segs) {
                val u = i.toFloat() / segs
                val theta = u * Math.PI.toFloat() * 2f
                val cx = cos(theta)
                val cz = sin(theta)
                val x = cx * rx
                val z = cz * rz * (if (cz > 0f) 1.05f else 0.88f)
                val nx = cx / rx
                val nz = cz / rz
                val nLen = sqrt(nx * nx + nz * nz + 0.04f).coerceAtLeast(0.001f)
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(nx / nLen); verts.add(0.12f); verts.add(nz / nLen)
                verts.add(u); verts.add(v)
            }
        }
        for (r in 0 until rings.size - 1) {
            for (i in 0 until segs) {
                val a = (r * ringVerts + i).toShort()
                val b = (r * ringVerts + i + 1).toShort()
                val c = ((r + 1) * ringVerts + i + 1).toShort()
                val d = ((r + 1) * ringVerts + i).toShort()
                idx.add(a); idx.add(b); idx.add(c)
                idx.add(a); idx.add(c); idx.add(d)
            }
        }
        val topCenter = (verts.size / 8).toShort()
        verts.add(0f); verts.add(0.50f); verts.add(0f); verts.add(0f); verts.add(1f); verts.add(0f); verts.add(0.5f); verts.add(0.5f)
        val topRingStart = (rings.size - 1) * ringVerts
        for (i in 0 until segs) {
            idx.add(topCenter)
            idx.add((topRingStart + i + 1).toShort())
            idx.add((topRingStart + i).toShort())
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildSculptedHead(): GpuMesh {
        // Tapered heroic head with defined chin/jawline (+Z) and brow silhouette
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val rings = arrayOf(
            // (y, rx, rzBack, rzFront)
            floatArrayOf(-0.46f, 0.24f, 0.22f, 0.22f), // neck base
            floatArrayOf(-0.34f, 0.31f, 0.30f, 0.44f), // chin / jaw
            floatArrayOf(-0.10f, 0.43f, 0.40f, 0.47f), // cheekbones / face
            floatArrayOf( 0.14f, 0.45f, 0.44f, 0.49f), // brow ridge
            floatArrayOf( 0.36f, 0.39f, 0.42f, 0.41f), // upper cranium
            floatArrayOf( 0.49f, 0.19f, 0.21f, 0.20f)  // crown
        )
        val segs = 12
        val ringVerts = segs + 1
        for (r in rings.indices) {
            val y = rings[r][0]
            val rx = rings[r][1]
            val rzBack = rings[r][2]
            val rzFront = rings[r][3]
            val v = r.toFloat() / (rings.size - 1)
            for (i in 0..segs) {
                val u = i.toFloat() / segs
                val theta = u * Math.PI.toFloat() * 2f
                val cx = cos(theta)
                val cz = sin(theta)
                val rz = if (cz >= 0f) rzFront else rzBack
                val x = cx * rx
                val z = cz * rz
                val ny = (y * 0.42f).coerceIn(-0.6f, 0.8f)
                val nLen = sqrt(cx * cx + ny * ny + cz * cz).coerceAtLeast(0.001f)
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(cx / nLen); verts.add(ny / nLen); verts.add(cz / nLen)
                verts.add(u); verts.add(v)
            }
        }
        for (r in 0 until rings.size - 1) {
            for (i in 0 until segs) {
                val a = (r * ringVerts + i).toShort()
                val b = (r * ringVerts + i + 1).toShort()
                val c = ((r + 1) * ringVerts + i + 1).toShort()
                val d = ((r + 1) * ringVerts + i).toShort()
                idx.add(a); idx.add(b); idx.add(c)
                idx.add(a); idx.add(c); idx.add(d)
            }
        }
        val botCenter = (verts.size / 8).toShort()
        verts.add(0f); verts.add(-0.46f); verts.add(0f); verts.add(0f); verts.add(-1f); verts.add(0f); verts.add(0.5f); verts.add(0f)
        for (i in 0 until segs) {
            idx.add(botCenter); idx.add(i.toShort()); idx.add((i + 1).toShort())
        }
        val topCenter = (verts.size / 8).toShort()
        verts.add(0f); verts.add(0.50f); verts.add(0f); verts.add(0f); verts.add(1f); verts.add(0f); verts.add(0.5f); verts.add(1f)
        val topStart = (rings.size - 1) * ringVerts
        for (i in 0 until segs) {
            idx.add(topCenter); idx.add((topStart + i + 1).toShort()); idx.add((topStart + i).toShort())
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildShoulderPauldron(): GpuMesh {
        // Beveled half-dome shoulder guard / layered collar cap
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val stacks = 5
        val slices = 10
        val stride = slices + 1
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * Math.PI.toFloat() * 0.58f
            val y = cos(phi) * 0.45f - 0.10f
            val r = sin(phi) * 0.52f + 0.08f
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * Math.PI.toFloat() * 2f
                val cx = cos(theta)
                val cz = sin(theta)
                val x = cx * r * 1.15f
                val z = cz * r * 0.92f
                val nx = cx * 0.8f
                val ny = 0.55f
                val nz = cz * 0.8f
                val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(nx / nLen); verts.add(ny / nLen); verts.add(nz / nLen)
                verts.add(u); verts.add(v)
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                idx.add(a); idx.add(b); idx.add(d)
                idx.add(b); idx.add(c); idx.add(d)
            }
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildTaperedLimb(): GpuMesh {
        val segs = 10
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val rBot = 0.36f
        val rTop = 0.50f

        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segs) * Math.PI.toFloat() * 2f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val base = (verts.size / 8).toShort()

            verts.add(c0 * rBot); verts.add(-0.5f); verts.add(s0 * rBot); verts.add(c0); verts.add(0f); verts.add(s0); verts.add(0f); verts.add(0f)
            verts.add(c1 * rBot); verts.add(-0.5f); verts.add(s1 * rBot); verts.add(c1); verts.add(0f); verts.add(s1); verts.add(1f); verts.add(0f)
            verts.add(c1 * rTop); verts.add(0.5f); verts.add(s1 * rTop); verts.add(c1); verts.add(0f); verts.add(s1); verts.add(1f); verts.add(1f)
            verts.add(c0 * rTop); verts.add(0.5f); verts.add(s0 * rTop); verts.add(c0); verts.add(0f); verts.add(s0); verts.add(0f); verts.add(1f)

            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
            idx.add(base); idx.add((base + 2).toShort()); idx.add((base + 3).toShort())
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildSlashArc(segs: Int): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val startAngle = -1.25f
        val endAngle = 1.25f

        for (i in 0..segs) {
            val u = i.toFloat() / segs
            val theta = startAngle + (endAngle - startAngle) * u
            val sinT = sin(theta)
            val cosT = cos(theta)
            val width = 0.14f + 0.24f * sin(u * Math.PI.toFloat())
            val innerR = 0.65f
            val outerR = innerR + width

            verts.add(sinT * innerR); verts.add(0f); verts.add(cosT * innerR)
            verts.add(0f); verts.add(1f); verts.add(0f)
            verts.add(u); verts.add(0f)

            verts.add(sinT * outerR); verts.add(0f); verts.add(cosT * outerR)
            verts.add(0f); verts.add(1f); verts.add(0f)
            verts.add(u); verts.add(1f)
        }

        for (i in 0 until segs) {
            val a = (i * 2).toShort()
            val b = (i * 2 + 1).toShort()
            val c = (i * 2 + 2).toShort()
            val d = (i * 2 + 3).toShort()
            idx.add(a); idx.add(b); idx.add(c)
            idx.add(b); idx.add(d); idx.add(c)
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildSphere(slices: Int, stacks: Int): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * Math.PI.toFloat()
            val y = cos(phi) * 0.5f
            val r = sin(phi) * 0.5f
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * Math.PI.toFloat() * 2f
                val x = cos(theta) * r
                val z = sin(theta) * r
                val len = sqrt(x * x + y * y + z * z).coerceAtLeast(0.0001f)
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(x / len); verts.add(y / len); verts.add(z / len)
                verts.add(u); verts.add(v)
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                idx.add(a); idx.add(b); idx.add(d)
                idx.add(b); idx.add(c); idx.add(d)
            }
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildCylinder(segs: Int): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val r = 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segs) * Math.PI.toFloat() * 2f
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val base = (verts.size / 8).toShort()
            verts.add(c0 * r); verts.add(-0.5f); verts.add(s0 * r); verts.add(c0); verts.add(0f); verts.add(s0); verts.add(0f); verts.add(0f)
            verts.add(c1 * r); verts.add(-0.5f); verts.add(s1 * r); verts.add(c1); verts.add(0f); verts.add(s1); verts.add(1f); verts.add(0f)
            verts.add(c1 * r); verts.add(0.5f); verts.add(s1 * r); verts.add(c1); verts.add(0f); verts.add(s1); verts.add(1f); verts.add(1f)
            verts.add(c0 * r); verts.add(0.5f); verts.add(s0 * r); verts.add(c0); verts.add(0f); verts.add(s0); verts.add(0f); verts.add(1f)
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
            idx.add(base); idx.add((base + 2).toShort()); idx.add((base + 3).toShort())
        }
        val topCenter = (verts.size / 8).toShort()
        verts.add(0f); verts.add(0.5f); verts.add(0f); verts.add(0f); verts.add(1f); verts.add(0f); verts.add(0.5f); verts.add(0.5f)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segs) * Math.PI.toFloat() * 2f
            val v1 = (verts.size / 8).toShort()
            verts.add(cos(a0) * r); verts.add(0.5f); verts.add(sin(a0) * r); verts.add(0f); verts.add(1f); verts.add(0f); verts.add(0f); verts.add(0f)
            val v2 = (verts.size / 8).toShort()
            verts.add(cos(a1) * r); verts.add(0.5f); verts.add(sin(a1) * r); verts.add(0f); verts.add(1f); verts.add(0f); verts.add(1f); verts.add(1f)
            idx.add(topCenter); idx.add(v2); idx.add(v1)
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildCone(segs: Int): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val r = 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * Math.PI.toFloat() * 2f
            val a1 = ((i + 1).toFloat() / segs) * Math.PI.toFloat() * 2f
            val mid = (a0 + a1) * 0.5f
            val nx = cos(mid) * 0.89f
            val nz = sin(mid) * 0.89f
            val base = (verts.size / 8).toShort()
            verts.add(cos(a0) * r); verts.add(-0.5f); verts.add(sin(a0) * r); verts.add(nx); verts.add(0.45f); verts.add(nz); verts.add(0f); verts.add(0f)
            verts.add(cos(a1) * r); verts.add(-0.5f); verts.add(sin(a1) * r); verts.add(nx); verts.add(0.45f); verts.add(nz); verts.add(1f); verts.add(0f)
            verts.add(0f); verts.add(0.5f); verts.add(0f); verts.add(nx); verts.add(0.45f); verts.add(nz); verts.add(0.5f); verts.add(1f)
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildRing(majorSegs: Int, minorSegs: Int, majorR: Float, minorR: Float): GpuMesh {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        for (i in 0..majorSegs) {
            val u = i.toFloat() / majorSegs
            val theta = u * Math.PI.toFloat() * 2f
            val ct = cos(theta); val st = sin(theta)
            for (j in 0..minorSegs) {
                val v = j.toFloat() / minorSegs
                val phi = v * Math.PI.toFloat() * 2f
                val cp = cos(phi); val sp = sin(phi)
                val x = (majorR + minorR * cp) * ct
                val y = minorR * sp
                val z = (majorR + minorR * cp) * st
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(cp * ct); verts.add(sp); verts.add(cp * st)
                verts.add(u); verts.add(v)
            }
        }
        val stride = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                idx.add(a); idx.add(b); idx.add(d)
                idx.add(b); idx.add(c); idx.add(d)
            }
        }
        return GpuMesh(verts.toFloatArray(), idx.toShortArray())
    }

    private fun buildPlane(): GpuMesh {
        val verts = floatArrayOf(
            -0.5f, 0f,  0.5f, 0f, 1f, 0f, 0f, 0f,
             0.5f, 0f,  0.5f, 0f, 1f, 0f, 1f, 0f,
             0.5f, 0f, -0.5f, 0f, 1f, 0f, 1f, 1f,
            -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, 1f
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return GpuMesh(verts, idx)
    }
}
