package com.example.model

/**
 * Pure-JVM quality-tier rendering policy translating [GraphicsQuality] and renderer
 * capability flags into concrete shader feature switches and target budgets.
 * Zero Android / OpenGL dependencies so it is directly unit-testable.
 */
data class GraphicsQualityPolicy(
    val shadowFilterMode: Int, // 0 = 2x2 PCF, 1 = 5-tap rotated PCF, 2 = 9-tap rotated PCF
    val enablePlanarReflections: Boolean,
    val reflectionAlphaScale: Float,
    val enableQuarterBloom: Boolean,
    val bloomSpreadScale: Float,
    val fxaaMode: Int, // 0 = off, 1 = fast, 2 = full luminance-aware
    val lightShaftStrength: Float,
    val groundAoStrength: Float,
    val rimBoostScale: Float,
    val sparkStreakEnabled: Boolean
) {
    companion object {
        fun resolve(
            quality: GraphicsQuality,
            isSoftwareRenderer: Boolean = false
        ): GraphicsQualityPolicy {
            if (isSoftwareRenderer) {
                return when (quality) {
                    GraphicsQuality.HIGH -> GraphicsQualityPolicy(
                        shadowFilterMode = 1,
                        enablePlanarReflections = true,
                        reflectionAlphaScale = 0.70f,
                        enableQuarterBloom = true,
                        bloomSpreadScale = 1.0f,
                        fxaaMode = 1,
                        lightShaftStrength = 0.65f,
                        groundAoStrength = 0.85f,
                        rimBoostScale = 1.0f,
                        sparkStreakEnabled = true
                    )
                    GraphicsQuality.BALANCED -> GraphicsQualityPolicy(
                        shadowFilterMode = 1,
                        enablePlanarReflections = false,
                        reflectionAlphaScale = 0f,
                        enableQuarterBloom = false,
                        bloomSpreadScale = 0.90f,
                        fxaaMode = 1,
                        lightShaftStrength = 0.45f,
                        groundAoStrength = 0.75f,
                        rimBoostScale = 0.95f,
                        sparkStreakEnabled = true
                    )
                    GraphicsQuality.PERFORMANCE -> performancePolicy()
                }
            }
            return when (quality) {
                GraphicsQuality.HIGH -> GraphicsQualityPolicy(
                    shadowFilterMode = 2,
                    enablePlanarReflections = true,
                    reflectionAlphaScale = 1.0f,
                    enableQuarterBloom = true,
                    bloomSpreadScale = 1.25f,
                    fxaaMode = 2,
                    lightShaftStrength = 1.0f,
                    groundAoStrength = 1.0f,
                    rimBoostScale = 1.08f,
                    sparkStreakEnabled = true
                )
                GraphicsQuality.BALANCED -> GraphicsQualityPolicy(
                    shadowFilterMode = 1,
                    enablePlanarReflections = true,
                    reflectionAlphaScale = 0.62f,
                    enableQuarterBloom = true,
                    bloomSpreadScale = 1.0f,
                    fxaaMode = 1,
                    lightShaftStrength = 0.70f,
                    groundAoStrength = 0.85f,
                    rimBoostScale = 1.0f,
                    sparkStreakEnabled = true
                )
                GraphicsQuality.PERFORMANCE -> performancePolicy()
            }
        }

        private fun performancePolicy() = GraphicsQualityPolicy(
            shadowFilterMode = 0,
            enablePlanarReflections = false,
            reflectionAlphaScale = 0f,
            enableQuarterBloom = false,
            bloomSpreadScale = 0.85f,
            fxaaMode = 0,
            lightShaftStrength = 0.25f,
            groundAoStrength = 0.65f,
            rimBoostScale = 0.92f,
            sparkStreakEnabled = false
        )

        /**
         * Normalizes cel-outline thickness by camera distance so ink silhouettes stay crisp
         * during both tight ultimate cut-ins and wide neutral spacing.
         */
        fun computeOutlineWidth(cameraDistance: Float, baseWidth: Float = 0.017f): Float {
            val clampedDist = cameraDistance.coerceIn(2.8f, 11.0f)
            return (baseWidth * (clampedDist / 6.2f)).coerceIn(0.010f, 0.028f)
        }

        /**
         * Computes arena floor alpha so planar reflections blend smoothly on Balanced/High
         * while Performance (or non-reflective stages) keep a completely opaque floor.
         */
        fun computeFloorAlpha(floorReflectivity: Float, policy: GraphicsQualityPolicy): Float {
            if (!policy.enablePlanarReflections || floorReflectivity <= 0.45f) return 1.0f
            return (1.0f - 0.24f * policy.reflectionAlphaScale.coerceIn(0f, 1f)).coerceIn(0.72f, 1.0f)
        }
    }
}
