package com.example.ai

import androidx.annotation.DrawableRes
import com.example.R

/**
 * Maps built-in, pre-bundled high-resolution artwork drawables for offline-ready
 * display and optional AI Art Studio inspection/editing. Never used as an error
 * fallback when a live Nano Banana 3 generation or edit request fails.
 */
object BundledArtCatalog {
    const val FEATURED_P1_ID = "seraph"
    const val FEATURED_P2_ID = "titan"
    const val FEATURED_STAGE_ID = "ruined_sector"

    val FEATURED_FIGHTER_IDS: Set<String> = setOf(FEATURED_P1_ID, FEATURED_P2_ID)

    @DrawableRes
    fun heroKeyArtRes(): Int = R.drawable.img_clash_hero_1797428214737

    @DrawableRes
    fun vsClashBgRes(): Int = R.drawable.img_vs_clash_arena_bg_1798016241982

    @DrawableRes
    fun tournamentBannerRes(): Int = R.drawable.img_banner_tournament_1798016242755

    @DrawableRes
    fun trainingLabBannerRes(): Int = R.drawable.img_banner_training_lab_1798016241142

    @DrawableRes
    fun towerSpireBannerRes(): Int = R.drawable.img_banner_tower_spire_1798368804403

    @DrawableRes
    fun replayArchiveBannerRes(): Int = R.drawable.img_banner_replay_archive_1798451451692

    @DrawableRes
    fun cloudNexusBannerRes(): Int = R.drawable.img_banner_cloud_nexus_1798451451824

    @DrawableRes
    fun customizeArmoryBannerRes(): Int = R.drawable.img_banner_customize_armory_1798451688546

    @DrawableRes
    fun ghostLabBannerRes(): Int = R.drawable.img_banner_ghost_lab_1798558015655

    @DrawableRes
    fun stageDestructionBannerRes(): Int = R.drawable.img_banner_stage_destruction_1798633758902

    @DrawableRes
    fun apexDynamicsBannerRes(): Int = R.drawable.img_banner_apex_dynamics_1798634555962
    fun sovereignImpactBannerRes(): Int = R.drawable.img_banner_sovereign_impact_1798635612061

    @DrawableRes
    fun fighterPortraitRes(fighterId: String): Int? = when (fighterId) {
        FEATURED_P1_ID -> R.drawable.img_portrait_seraph_1797428216657
        FEATURED_P2_ID -> R.drawable.img_portrait_titan_1797428219631
        "kaelen" -> R.drawable.img_portrait_kaelen
        "mira" -> R.drawable.img_portrait_mira
        "drax" -> R.drawable.img_portrait_drax
        "sable" -> R.drawable.img_portrait_sable
        "rook" -> R.drawable.img_portrait_rook
        "lyn" -> R.drawable.img_portrait_lyn
        "gor" -> R.drawable.img_portrait_gor
        "nyx" -> R.drawable.img_portrait_nyx
        else -> null
    }

    @DrawableRes
    fun stageBackdropRes(stageId: String): Int? = when (stageId) {
        FEATURED_STAGE_ID -> R.drawable.img_stage_ruins_1797428220663
        "neon_rooftop" -> R.drawable.img_stage_neon_rooftop
        "fight_club" -> R.drawable.img_stage_fight_club
        "ancient_temple" -> R.drawable.img_stage_ancient_temple
        "cyber_street" -> R.drawable.img_stage_cyber_street
        "desert_ruins" -> R.drawable.img_stage_desert_ruins
        "arctic_base" -> R.drawable.img_stage_arctic_base
        "volcanic_forge" -> R.drawable.img_stage_volcanic_forge
        "sky_dojo" -> R.drawable.img_stage_sky_dojo
        "industrial_factory" -> R.drawable.img_stage_industrial_factory
        "jungle_shrine" -> R.drawable.img_stage_jungle_shrine
        "space_station" -> R.drawable.img_stage_space_station
        "final_throne" -> R.drawable.img_stage_final_throne
        else -> null
    }

    @DrawableRes
    fun bundledArtRes(mode: ArtMode, targetId: String): Int? = when (mode) {
        ArtMode.KEY_ART -> heroKeyArtRes()
        ArtMode.FIGHTER_PORTRAIT -> fighterPortraitRes(targetId)
        ArtMode.ARENA_CONCEPT -> stageBackdropRes(targetId)
        ArtMode.VICTORY_POSTER -> null
    }
}
