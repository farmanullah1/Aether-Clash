package com.example.gl

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-JVM normalized quaternion helper for gimbal-free camera banking/roll tilts,
 * aerial tumbles, and debris spin without heap allocations in hot render paths.
 */
data class Quaternion(
    val w: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f
) {
    fun length(): Float = sqrt(w * w + x * x + y * y + z * z)

    fun normalized(): Quaternion {
        val len = length()
        if (len < 1e-6f) return IDENTITY
        val inv = 1f / len
        return Quaternion(w * inv, x * inv, y * inv, z * inv)
    }

    fun conjugate(): Quaternion = Quaternion(w, -x, -y, -z)

    operator fun times(other: Quaternion): Quaternion = Quaternion(
        w = w * other.w - x * other.x - y * other.y - z * other.z,
        x = w * other.x + x * other.w + y * other.z - z * other.y,
        y = w * other.y - x * other.z + y * other.w + z * other.x,
        z = w * other.z + x * other.y - y * other.x + z * other.w
    )

    /**
     * Shortest-arc spherical linear interpolation between this quaternion and [target].
     */
    fun slerp(target: Quaternion, t: Float): Quaternion {
        val u = t.coerceIn(0f, 1f)
        var dot = w * target.w + x * target.x + y * target.y + z * target.z
        var tw = target.w
        var tx = target.x
        var ty = target.y
        var tz = target.z
        if (dot < 0f) {
            dot = -dot
            tw = -tw
            tx = -tx
            ty = -ty
            tz = -tz
        }
        if (dot > 0.9995f) {
            return Quaternion(
                w = w + (tw - w) * u,
                x = x + (tx - x) * u,
                y = y + (ty - y) * u,
                z = z + (tz - z) * u
            ).normalized()
        }
        val theta0 = acos(dot.coerceIn(-1f, 1f))
        val sinTheta0 = sin(theta0)
        val theta = theta0 * u
        val s0 = cos(theta) - dot * sin(theta) / sinTheta0
        val s1 = sin(theta) / sinTheta0
        return Quaternion(
            w = s0 * w + s1 * tw,
            x = s0 * x + s1 * tx,
            y = s0 * y + s1 * ty,
            z = s0 * z + s1 * tz
        ).normalized()
    }

    /**
     * Rotates vector (vx, vy, vz) by this unit quaternion and writes the result into [out3].
     */
    fun rotateVectorInto(vx: Float, vy: Float, vz: Float, out3: FloatArray) {
        val qx = x
        val qy = y
        val qz = z
        val qw = w
        val uvx = qy * vz - qz * vy
        val uvy = qz * vx - qx * vz
        val uvz = qx * vy - qy * vx
        val uuvx = qy * uvz - qz * uvy
        val uuvy = qz * uvx - qx * uvz
        val uuvz = qx * uvy - qy * uvx
        out3[0] = vx + 2f * (qw * uvx + uuvx)
        out3[1] = vy + 2f * (qw * uvy + uuvy)
        out3[2] = vz + 2f * (qw * uvz + uuvz)
    }

    fun rotateVector(vx: Float, vy: Float, vz: Float): FloatArray {
        val out = FloatArray(3)
        rotateVectorInto(vx, vy, vz, out)
        return out
    }

    /**
     * Writes a column-major OpenGL 4x4 rotation matrix into [out16].
     */
    fun toRotationMatrix(out16: FloatArray) {
        val xx = x * x
        val yy = y * y
        val zz = z * z
        val xy = x * y
        val xz = x * z
        val yz = y * z
        val wx = w * x
        val wy = w * y
        val wz = w * z

        out16[0] = 1f - 2f * (yy + zz)
        out16[1] = 2f * (xy + wz)
        out16[2] = 2f * (xz - wy)
        out16[3] = 0f

        out16[4] = 2f * (xy - wz)
        out16[5] = 1f - 2f * (xx + zz)
        out16[6] = 2f * (yz + wx)
        out16[7] = 0f

        out16[8] = 2f * (xz + wy)
        out16[9] = 2f * (yz - wx)
        out16[10] = 1f - 2f * (xx + yy)
        out16[11] = 0f

        out16[12] = 0f
        out16[13] = 0f
        out16[14] = 0f
        out16[15] = 1f
    }

    companion object {
        val IDENTITY = Quaternion(1f, 0f, 0f, 0f)

        fun fromAxisAngle(axisX: Float, axisY: Float, axisZ: Float, angleRad: Float): Quaternion {
            val len = sqrt(axisX * axisX + axisY * axisY + axisZ * axisZ)
            if (len < 1e-6f) return IDENTITY
            val half = angleRad * 0.5f
            val s = sin(half) / len
            return Quaternion(cos(half), axisX * s, axisY * s, axisZ * s).normalized()
        }

        fun fromEuler(pitchRad: Float, yawRad: Float, rollRad: Float): Quaternion {
            val cy = cos(yawRad * 0.5f)
            val sy = sin(yawRad * 0.5f)
            val cp = cos(pitchRad * 0.5f)
            val sp = sin(pitchRad * 0.5f)
            val cr = cos(rollRad * 0.5f)
            val sr = sin(rollRad * 0.5f)
            return Quaternion(
                w = cr * cp * cy + sr * sp * sy,
                x = sr * cp * cy - cr * sp * sy,
                y = cr * sp * cy + sr * cp * sy,
                z = cr * cp * sy - sr * sp * cy
            ).normalized()
        }
    }
}

/**
 * Unified directional wind field with dual-harmonic gusts synchronizing rain slant,
 * drifting petals/debris, and hanging arena cloth banners.
 */
object WindField {
    /**
     * Writes world-space wind force vector (x, y, z) into [out3].
     */
    fun sampleInto(timeSec: Float, weatherIntensity: Float, phaseOffset: Float = 0f, out3: FloatArray) {
        val w = weatherIntensity.coerceIn(0f, 1.5f)
        val gustPrimary = sin(timeSec * 0.85f + phaseOffset)
        val gustSecondary = sin(timeSec * 2.15f + phaseOffset * 1.7f) * 0.42f
        val gust = 0.55f + 0.45f * (gustPrimary + gustSecondary).coerceIn(-1f, 1f)
        val baseMag = 0.45f + w * 2.35f
        out3[0] = baseMag * (0.72f + gust * 0.85f)
        out3[1] = (sin(timeSec * 1.3f + phaseOffset) * 0.14f) * (0.3f + w * 0.7f)
        out3[2] = (cos(timeSec * 0.62f + phaseOffset) * 0.35f) * (0.25f + w * 0.75f)
    }
}

/**
 * Lightweight Verlet vertical cloth chain for swaying arena banners and pennants.
 */
class VerletClothBanner(
    val anchorX: Float,
    val anchorY: Float,
    val anchorZ: Float,
    val nodeCount: Int = 6,
    val segmentLength: Float = 0.28f,
    private val phaseOffset: Float = 0f
) {
    val x = FloatArray(nodeCount) { anchorX }
    val y = FloatArray(nodeCount) { idx -> anchorY - idx * segmentLength }
    val z = FloatArray(nodeCount) { anchorZ }

    private val prevX = FloatArray(nodeCount) { anchorX }
    private val prevY = FloatArray(nodeCount) { idx -> anchorY - idx * segmentLength }
    private val prevZ = FloatArray(nodeCount) { anchorZ }
    private val windScratch = FloatArray(3)

    fun step(dtSec: Float, timeSec: Float, weatherIntensity: Float) {
        val dt = dtSec.coerceIn(0.001f, 0.04f)
        val dt2 = dt * dt
        val damping = 0.92f
        WindField.sampleInto(timeSec, weatherIntensity, phaseOffset, windScratch)

        // Pin top anchor node
        x[0] = anchorX
        y[0] = anchorY
        z[0] = anchorZ
        prevX[0] = anchorX
        prevY[0] = anchorY
        prevZ[0] = anchorZ

        val gravityY = -9.2f
        for (i in 1 until nodeCount) {
            val flutter = sin(timeSec * 6.5f - i * 0.85f + phaseOffset) * (0.8f + weatherIntensity * 1.8f)
            val vx = (x[i] - prevX[i]) * damping
            val vy = (y[i] - prevY[i]) * damping
            val vz = (z[i] - prevZ[i]) * damping
            prevX[i] = x[i]
            prevY[i] = y[i]
            prevZ[i] = z[i]
            val swayScale = i.toFloat() / nodeCount.toFloat()
            val ax = (windScratch[0] * 3.4f + flutter * 0.55f) * (0.35f + swayScale * 0.95f)
            val ay = gravityY + windScratch[1] * 0.6f
            val az = (windScratch[2] * 2.2f + flutter) * (0.25f + swayScale)
            x[i] += vx + ax * dt2
            y[i] += vy + ay * dt2
            z[i] += vz + az * dt2
        }

        // Two constraint relaxation passes keep cloth taut without stretching
        for (iter in 0 until 2) {
            x[0] = anchorX
            y[0] = anchorY
            z[0] = anchorZ
            for (i in 0 until nodeCount - 1) {
                val dx = x[i + 1] - x[i]
                val dy = y[i + 1] - y[i]
                val dz = z[i + 1] - z[i]
                val dist = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
                val diff = (dist - segmentLength) / dist
                if (i == 0) {
                    x[1] -= dx * diff
                    y[1] -= dy * diff
                    z[1] -= dz * diff
                } else {
                    x[i] += dx * diff * 0.45f
                    y[i] += dy * diff * 0.45f
                    z[i] += dz * diff * 0.45f
                    x[i + 1] -= dx * diff * 0.55f
                    y[i + 1] -= dy * diff * 0.55f
                    z[i + 1] -= dz * diff * 0.55f
                }
            }
        }
    }

    /** Returns tilt angle in degrees around Z axis for segment [i] -> [i+1]. */
    fun segmentTiltZDeg(i: Int): Float {
        val dx = x[i + 1] - x[i]
        val dy = (y[i + 1] - y[i]).coerceAtMost(-0.02f)
        return Math.toDegrees(kotlin.math.atan2(dx.toDouble(), (-dy).toDouble())).toFloat()
    }

    /** Returns tilt angle in degrees around X axis for segment [i] -> [i+1]. */
    fun segmentTiltXDeg(i: Int): Float {
        val dz = z[i + 1] - z[i]
        val dy = (y[i + 1] - y[i]).coerceAtMost(-0.02f)
        return Math.toDegrees(kotlin.math.atan2((-dz).toDouble(), (-dy).toDouble())).toFloat()
    }

    companion object {
        val TWO_PI = (PI * 2.0).toFloat()
    }
}
