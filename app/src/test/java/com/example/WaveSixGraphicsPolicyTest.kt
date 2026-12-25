package com.example

import com.example.model.GraphicsQuality
import com.example.model.GraphicsQualityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveSixGraphicsPolicyTest {

    @Test
    fun hardwareTiersScaleLightingBloomAndFxaaMonotonically() {
        val perf = GraphicsQualityPolicy.resolve(GraphicsQuality.PERFORMANCE, isSoftwareRenderer = false)
        val bal = GraphicsQualityPolicy.resolve(GraphicsQuality.BALANCED, isSoftwareRenderer = false)
        val high = GraphicsQualityPolicy.resolve(GraphicsQuality.HIGH, isSoftwareRenderer = false)

        assertEquals(0, perf.shadowFilterMode)
        assertEquals(1, bal.shadowFilterMode)
        assertEquals(2, high.shadowFilterMode)

        assertFalse(perf.enablePlanarReflections)
        assertTrue(bal.enablePlanarReflections)
        assertTrue(high.enablePlanarReflections)
        assertTrue(perf.reflectionAlphaScale < bal.reflectionAlphaScale)
        assertTrue(bal.reflectionAlphaScale < high.reflectionAlphaScale)

        assertFalse(perf.enableQuarterBloom)
        assertTrue(bal.enableQuarterBloom)
        assertTrue(high.enableQuarterBloom)
        assertTrue(perf.bloomSpreadScale < bal.bloomSpreadScale)
        assertTrue(bal.bloomSpreadScale < high.bloomSpreadScale)

        assertEquals(0, perf.fxaaMode)
        assertEquals(1, bal.fxaaMode)
        assertEquals(2, high.fxaaMode)

        assertTrue(perf.lightShaftStrength < bal.lightShaftStrength)
        assertTrue(bal.lightShaftStrength < high.lightShaftStrength)
        assertTrue(perf.groundAoStrength < bal.groundAoStrength)
        assertTrue(bal.groundAoStrength < high.groundAoStrength)
        assertTrue(perf.rimBoostScale < bal.rimBoostScale)
        assertTrue(bal.rimBoostScale < high.rimBoostScale)

        assertFalse(perf.sparkStreakEnabled)
        assertTrue(bal.sparkStreakEnabled)
        assertTrue(high.sparkStreakEnabled)
    }

    @Test
    fun softwareRendererCapsExpensiveModesGracefully() {
        val swHigh = GraphicsQualityPolicy.resolve(GraphicsQuality.HIGH, isSoftwareRenderer = true)
        val hwHigh = GraphicsQualityPolicy.resolve(GraphicsQuality.HIGH, isSoftwareRenderer = false)
        val swBal = GraphicsQualityPolicy.resolve(GraphicsQuality.BALANCED, isSoftwareRenderer = true)
        val swPerf = GraphicsQualityPolicy.resolve(GraphicsQuality.PERFORMANCE, isSoftwareRenderer = true)

        assertTrue(swHigh.shadowFilterMode <= 1)
        assertTrue(swHigh.fxaaMode <= 1)
        assertTrue(swHigh.reflectionAlphaScale < hwHigh.reflectionAlphaScale)
        assertTrue(swHigh.lightShaftStrength < hwHigh.lightShaftStrength)

        assertFalse(swBal.enablePlanarReflections)
        assertFalse(swBal.enableQuarterBloom)
        assertEquals(1, swBal.fxaaMode)

        assertEquals(0, swPerf.shadowFilterMode)
        assertEquals(0, swPerf.fxaaMode)
        assertFalse(swPerf.sparkStreakEnabled)
    }

    @Test
    fun outlineWidthScalesWithDistanceAndClampsBounds() {
        val close = GraphicsQualityPolicy.computeOutlineWidth(1.5f)
        val near = GraphicsQualityPolicy.computeOutlineWidth(3.6f)
        val mid = GraphicsQualityPolicy.computeOutlineWidth(6.2f)
        val far = GraphicsQualityPolicy.computeOutlineWidth(9.0f)
        val extreme = GraphicsQualityPolicy.computeOutlineWidth(25.0f)

        assertTrue(close in 0.010f..0.028f)
        assertTrue(extreme in 0.010f..0.028f)
        assertTrue(near < mid)
        assertTrue(mid < far)
        assertEquals(0.017f, mid, 0.0005f)
        assertEquals(GraphicsQualityPolicy.computeOutlineWidth(2.8f), close, 0.0001f)
        assertEquals(GraphicsQualityPolicy.computeOutlineWidth(11.0f), extreme, 0.0001f)
    }

    @Test
    fun floorAlphaStaysOpaqueWhenReflectionsDisabledOrLowReflectivity() {
        val perf = GraphicsQualityPolicy.resolve(GraphicsQuality.PERFORMANCE, isSoftwareRenderer = false)
        val bal = GraphicsQualityPolicy.resolve(GraphicsQuality.BALANCED, isSoftwareRenderer = false)
        val high = GraphicsQualityPolicy.resolve(GraphicsQuality.HIGH, isSoftwareRenderer = false)
        val swBal = GraphicsQualityPolicy.resolve(GraphicsQuality.BALANCED, isSoftwareRenderer = true)

        assertEquals(1.0f, GraphicsQualityPolicy.computeFloorAlpha(0.84f, perf), 0.0001f)
        assertEquals(1.0f, GraphicsQualityPolicy.computeFloorAlpha(0.84f, swBal), 0.0001f)
        assertEquals(1.0f, GraphicsQualityPolicy.computeFloorAlpha(0.35f, high), 0.0001f)
        assertEquals(1.0f, GraphicsQualityPolicy.computeFloorAlpha(0.45f, high), 0.0001f)

        val balRefl = GraphicsQualityPolicy.computeFloorAlpha(0.75f, bal)
        val highRefl = GraphicsQualityPolicy.computeFloorAlpha(0.75f, high)
        assertTrue(highRefl < balRefl)
        assertTrue(balRefl < 1.0f)
        assertTrue(highRefl >= 0.72f)
    }
}
