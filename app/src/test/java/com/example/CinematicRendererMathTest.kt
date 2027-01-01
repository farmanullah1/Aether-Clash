package com.example

import com.example.gl.Quaternion
import com.example.gl.VerletClothBanner
import com.example.gl.WindField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

class CinematicRendererMathTest {

    @Test
    fun quaternionFromAxisAngleRotatesAccuratelyAndStaysUnit() {
        val q = Quaternion.fromAxisAngle(0f, 0f, 1f, (PI / 2.0).toFloat())
        assertEquals(1f, q.length(), 1e-4f)

        val rotated = q.rotateVector(1f, 0f, 0f)
        assertEquals(0f, rotated[0], 1e-4f)
        assertEquals(1f, rotated[1], 1e-4f)
        assertEquals(0f, rotated[2], 1e-4f)
    }

    @Test
    fun quaternionSlerpTakesShortestArcAndPreservesUnitNorm() {
        val a = Quaternion.IDENTITY
        val b = Quaternion.fromAxisAngle(0f, 0f, 1f, (PI / 2.0).toFloat())
        // Flip sign to simulate antipodal equivalent representation
        val negatedB = Quaternion(-b.w, -b.x, -b.y, -b.z)
        val mid = a.slerp(negatedB, 0.5f)
        assertEquals(1f, mid.length(), 1e-4f)

        val up = mid.rotateVector(0f, 1f, 0f)
        assertEquals(-0.7071f, up[0], 1e-3f)
        assertEquals(0.7071f, up[1], 1e-3f)
    }

    @Test
    fun quaternionToRotationMatrixMatchesRotateVector() {
        val q = Quaternion.fromEuler(0.35f, -0.62f, 0.24f)
        val mat = FloatArray(16)
        q.toRotationMatrix(mat)

        val v = q.rotateVector(1f, 0f, 0f)
        // Column 0 of column-major matrix equals rotated X basis vector
        assertEquals(v[0], mat[0], 1e-4f)
        assertEquals(v[1], mat[1], 1e-4f)
        assertEquals(v[2], mat[2], 1e-4f)
        assertEquals(1f, mat[15], 1e-4f)
    }

    @Test
    fun windFieldScalesWithWeatherIntensityAndGusts() {
        val calm = FloatArray(3)
        val storm = FloatArray(3)
        WindField.sampleInto(timeSec = 1.2f, weatherIntensity = 0.0f, phaseOffset = 0f, out3 = calm)
        WindField.sampleInto(timeSec = 1.2f, weatherIntensity = 1.0f, phaseOffset = 0f, out3 = storm)

        val calmMag = sqrt(calm[0] * calm[0] + calm[1] * calm[1] + calm[2] * calm[2])
        val stormMag = sqrt(storm[0] * storm[0] + storm[1] * storm[1] + storm[2] * storm[2])
        assertTrue("Storm wind ($stormMag) should exceed calm wind ($calmMag)", stormMag > calmMag * 3.0f)

        val gustLater = FloatArray(3)
        WindField.sampleInto(timeSec = 3.8f, weatherIntensity = 1.0f, phaseOffset = 0f, out3 = gustLater)
        assertTrue("Gusting wind should vary over time", abs(gustLater[0] - storm[0]) > 0.05f)
    }

    @Test
    fun verletClothBannerPinsAnchorAndRespectsSegmentLength() {
        val banner = VerletClothBanner(anchorX = -6.4f, anchorY = 3.25f, anchorZ = -3.85f, nodeCount = 6, segmentLength = 0.28f)
        repeat(30) { idx ->
            banner.step(dtSec = 0.016f, timeSec = idx * 0.016f, weatherIntensity = 0.85f)
        }
        assertEquals(-6.4f, banner.x[0], 1e-5f)
        assertEquals(3.25f, banner.y[0], 1e-5f)
        assertEquals(-3.85f, banner.z[0], 1e-5f)

        for (i in 0 until banner.nodeCount - 1) {
            val dx = banner.x[i + 1] - banner.x[i]
            val dy = banner.y[i + 1] - banner.y[i]
            val dz = banner.z[i + 1] - banner.z[i]
            val segLen = sqrt(dx * dx + dy * dy + dz * dz)
            assertTrue("Segment $i length ($segLen) drifted too far from 0.28f", abs(segLen - 0.28f) < 0.06f)
        }
        // Banner bottom should visibly sway sideways under storm wind
        assertTrue("Banner bottom should sway horizontally in storm", abs(banner.x.last() - banner.anchorX) > 0.01f)
    }
}
