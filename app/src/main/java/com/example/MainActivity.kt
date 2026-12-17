package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.ArtMode
import com.example.ai.ArtStudioViewModel
import com.example.ai.ArtStylePreset
import com.example.ai.BundledArtCatalog
import com.example.ai.FEATURED_ANDROID_CLASH_PROMPT
import com.example.ai.FightCoachViewModel
import com.example.ai.configureAppCheck
import com.example.ai.launchArtworkShareChooser
import com.example.gl.CombatGLSurfaceView
import com.example.gl.RenderSceneMode
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.MatchPhase
import com.example.model.ScreenRoute
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.ui.components.ArtStudioModal
import com.example.ui.components.LaunchSplashOverlay
import com.example.ui.components.TimedFloatingText
import com.example.ui.components.VsClashBannerOverlay
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.CombatHudOverlay
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PostMatchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StageSelectScreen
import com.example.ui.screens.computeMatchGrade
import com.example.ui.theme.AetherClashTheme
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }

        setContent {
            AetherClashTheme {
                AetherClashRoot()
            }
        }
    }
}

private data class ArtStudioLaunch(
    val mode: ArtMode,
    val fighter: FighterSpec,
    val stage: StageSpec,
    val matchGrade: String? = null,
    val isArcadeChampion: Boolean = false,
    val initialPrompt: String = "",
    val initialStyle: ArtStylePreset = ArtStylePreset.ARCADE_KEY_ART
)

private data class VsClashRequest(
    val id: Long,
    val p1: FighterSpec,
    val p2: FighterSpec,
    val stage: StageSpec,
    val gameMode: GameMode,
    val arcadeStageIndex: Int,
    val onComplete: () -> Unit
)

@Composable
private fun AetherClashRoot(
    gameVm: GameViewModel = viewModel(),
    coachVm: FightCoachViewModel = viewModel(),
    artVm: ArtStudioViewModel = viewModel()
) {
    val route by gameVm.route.collectAsStateWithLifecycle()
    val settingsReturnRoute by gameVm.settingsReturnRoute.collectAsStateWithLifecycle()
    val gameMode by gameVm.gameMode.collectAsStateWithLifecycle()
    val settings by gameVm.settings.collectAsStateWithLifecycle()
    val fighterRecords by gameVm.fighterRecords.collectAsStateWithLifecycle()
    val arcadeProgress by gameVm.arcadeProgress.collectAsStateWithLifecycle()
    val clearedTrials by gameVm.clearedComboTrials.collectAsStateWithLifecycle()
    val p1 by gameVm.selectedP1.collectAsStateWithLifecycle()
    val p2 by gameVm.selectedP2.collectAsStateWithLifecycle()
    val stage by gameVm.selectedStage.collectAsStateWithLifecycle()
    val arcadeStageIndex by gameVm.arcadeStageIndex.collectAsStateWithLifecycle()
    val completedArcadeScore by gameVm.lastCompletedArcadeScore.collectAsStateWithLifecycle()
    val completedArcadeStreak by gameVm.lastCompletedArcadeStreak.collectAsStateWithLifecycle()
    val trainingDummyPreset by gameVm.trainingDummyPreset.collectAsStateWithLifecycle()
    val snapshot by gameVm.combatSnapshot.collectAsStateWithLifecycle()
    val telemetry by gameVm.lastTelemetry.collectAsStateWithLifecycle()
    val coachState by coachVm.uiState.collectAsStateWithLifecycle()
    val scoutingState by coachVm.scoutingState.collectAsStateWithLifecycle()
    val turntablePreviewAction by gameVm.turntablePreviewAction.collectAsStateWithLifecycle()
    val turntablePreviewFrame by gameVm.turntablePreviewFrame.collectAsStateWithLifecycle()
    val artUiState by artVm.uiState.collectAsStateWithLifecycle()
    val artStatusBanner by artVm.statusBanner.collectAsStateWithLifecycle()
    val customPortraits by artVm.fighterPortraits.collectAsStateWithLifecycle()
    val customStageArt by artVm.stageArt.collectAsStateWithLifecycle()
    val customKeyArt by artVm.customKeyArt.collectAsStateWithLifecycle()

    var turntableFighter by remember { mutableStateOf(p1) }
    var artStudioLaunch by remember { mutableStateOf<ArtStudioLaunch?>(null) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    var pendingVsClash by remember { mutableStateOf<VsClashRequest?>(null) }
    var lastVsClash by remember { mutableStateOf<VsClashRequest?>(null) }
    var vsRequestSeq by remember { mutableLongStateOf(0L) }

    fun launchVsClash(
        f1: FighterSpec,
        f2: FighterSpec,
        stg: StageSpec,
        mode: GameMode,
        arcIdx: Int,
        onComplete: () -> Unit
    ) {
        if (pendingVsClash != null) return
        val next = VsClashRequest(
            id = ++vsRequestSeq,
            p1 = f1,
            p2 = f2,
            stage = stg,
            gameMode = mode,
            arcadeStageIndex = arcIdx,
            onComplete = onComplete
        )
        lastVsClash = next
        pendingVsClash = next
    }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glView = remember {
        CombatGLSurfaceView(context).apply {
            updateScene(RenderSceneMode.MenuShowcase(p1, stage))
        }
    }
    val floatingTexts = remember { mutableStateListOf<TimedFloatingText>() }
    var floatingClockMs by remember { mutableLongStateOf(0L) }

    // Keyboard state tracking for desktop/emulator play
    val keyLeft = remember { mutableStateOf(false) }
    val keyRight = remember { mutableStateOf(false) }
    val keyDown = remember { mutableStateOf(false) }
    val keyUp = remember { mutableStateOf(false) }
    val keyShift = remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val clearKeyboardFlags = remember {
        {
            keyLeft.value = false
            keyRight.value = false
            keyDown.value = false
            keyUp.value = false
            keyShift.value = false
        }
    }

    LaunchedEffect(snapshot?.isPaused) {
        if (snapshot?.isPaused == true) {
            clearKeyboardFlags()
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        glView.onProjectedFloatingText = { projected ->
            val now = System.currentTimeMillis()
            floatingClockMs = now
            floatingTexts.add(
                TimedFloatingText(
                    projected = projected,
                    createdAtMs = now,
                    expiresAtMs = now + 720L
                )
            )
            if (floatingTexts.size > 8) {
                floatingTexts.removeAt(0)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    glView.onPause()
                    clearKeyboardFlags()
                    gameVm.clearLiveInputs()
                    val snap = gameVm.combatSnapshot.value
                    if (gameVm.route.value == ScreenRoute.COMBAT &&
                        snap != null &&
                        !snap.isPaused &&
                        snap.phase != MatchPhase.MATCH_OVER
                    ) {
                        gameVm.togglePause()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            glView.onProjectedFloatingText = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.releaseGl()
        }
    }

    LaunchedEffect(floatingTexts.size) {
        while (floatingTexts.isNotEmpty()) {
            val now = System.currentTimeMillis()
            floatingClockMs = now
            floatingTexts.removeAll { it.expiresAtMs <= now }
            if (floatingTexts.isEmpty()) break
            delay(32L)
        }
    }

    LaunchedEffect(Unit) {
        gameVm.sparkEvents.collect { spark ->
            glView.enqueueHitSpark(spark)
        }
    }

    LaunchedEffect(Unit) {
        gameVm.vfxEvents.collect { vfx ->
            glView.enqueueVfxEvent(vfx)
        }
    }

    LaunchedEffect(settings.graphicsQuality) {
        glView.updateQuality(settings.graphicsQuality)
    }

    LaunchedEffect(settings.visualStyle) {
        glView.updateVisualStyle(settings.visualStyle)
    }

    // Pause continuous GL rendering under opaque full-screen overlays, keeping it active behind the VS banner to warm shaders
    LaunchedEffect(
        route,
        artStudioLaunch != null,
        showLaunchSplash,
        settings.menuCinematicBackdrop,
        pendingVsClash != null
    ) {
        val glActive = artStudioLaunch == null &&
            route != ScreenRoute.POST_MATCH &&
            route != ScreenRoute.SETTINGS &&
            !showLaunchSplash &&
            !(route == ScreenRoute.MAIN_MENU && settings.menuCinematicBackdrop && pendingVsClash == null)
        glView.setRenderActive(glActive)
        if (route == ScreenRoute.COMBAT && artStudioLaunch == null && !showLaunchSplash && pendingVsClash == null) {
            runCatching { focusRequester.requestFocus() }
        } else {
            clearKeyboardFlags()
            floatingTexts.clear()
        }
    }

    LaunchedEffect(
        route,
        p1,
        p2,
        stage,
        snapshot,
        turntableFighter,
        turntablePreviewAction,
        turntablePreviewFrame,
        pendingVsClash
    ) {
        val vs = pendingVsClash
        val sceneMode = when {
            route == ScreenRoute.COMBAT -> snapshot?.let { RenderSceneMode.LiveCombat(it) }
                ?: RenderSceneMode.MenuShowcase(p1, stage)
            vs != null -> RenderSceneMode.MenuShowcase(vs.p1, vs.stage)
            route == ScreenRoute.CHARACTER_SELECT -> RenderSceneMode.CharacterTurntable(
                fighter = turntableFighter,
                stage = stage,
                previewAction = turntablePreviewAction,
                previewFrame = turntablePreviewFrame
            )
            else -> RenderSceneMode.MenuShowcase(p1, stage)
        }
        glView.updateScene(sceneMode)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (route != ScreenRoute.COMBAT || artStudioLaunch != null || showLaunchSplash || pendingVsClash != null) return@onPreviewKeyEvent false
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false
                val isFreshDown = isDown && event.nativeKeyEvent.repeatCount == 0

                if (event.key == Key.Escape) {
                    if (isFreshDown) {
                        clearKeyboardFlags()
                        gameVm.togglePause()
                    }
                    return@onPreviewKeyEvent true
                }
                if (snapshot?.isPaused == true) {
                    if (isUp) {
                        when (event.key) {
                            Key.A, Key.DirectionLeft -> keyLeft.value = false
                            Key.D, Key.DirectionRight -> keyRight.value = false
                            Key.S, Key.DirectionDown -> keyDown.value = false
                            Key.W, Key.DirectionUp -> keyUp.value = false
                            Key.ShiftLeft, Key.ShiftRight -> keyShift.value = false
                            else -> {}
                        }
                    }
                    return@onPreviewKeyEvent true
                }

                when (event.key) {
                    Key.A, Key.DirectionLeft -> {
                        keyLeft.value = isDown
                        val mx = (if (keyRight.value) 1f else 0f) - (if (keyLeft.value) 1f else 0f)
                        gameVm.setJoystickAxis(mx, keyDown.value, keyUp.value)
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        keyRight.value = isDown
                        val mx = (if (keyRight.value) 1f else 0f) - (if (keyLeft.value) 1f else 0f)
                        gameVm.setJoystickAxis(mx, keyDown.value, keyUp.value)
                        true
                    }
                    Key.S, Key.DirectionDown -> {
                        val wasHeld = keyDown.value
                        keyDown.value = isDown
                        if (isDown && !wasHeld && keyShift.value) {
                            gameVm.triggerSidestep(1f)
                        } else {
                            val mx = (if (keyRight.value) 1f else 0f) - (if (keyLeft.value) 1f else 0f)
                            gameVm.setJoystickAxis(mx, keyDown.value, keyUp.value)
                        }
                        true
                    }
                    Key.W, Key.DirectionUp -> {
                        val wasHeld = keyUp.value
                        keyUp.value = isDown
                        if (isDown && !wasHeld && keyShift.value) {
                            gameVm.triggerSidestep(-1f)
                        } else {
                            gameVm.setUpHeld(isDown)
                            if (isDown && !wasHeld) gameVm.triggerJump()
                        }
                        true
                    }
                    Key.Spacebar -> {
                        if (isFreshDown) gameVm.triggerJump()
                        true
                    }
                    Key.ShiftLeft, Key.ShiftRight -> {
                        keyShift.value = isDown
                        if (isFreshDown) {
                            when {
                                keyUp.value -> gameVm.triggerSidestep(-1f)
                                keyDown.value -> gameVm.triggerSidestep(1f)
                                else -> gameVm.triggerDodge()
                            }
                        }
                        true
                    }
                    Key.Q, Key.Z -> {
                        if (isFreshDown) gameVm.triggerSidestep(-1f)
                        true
                    }
                    Key.E, Key.C -> {
                        if (isFreshDown) gameVm.triggerSidestep(1f)
                        true
                    }
                    Key.J -> {
                        if (isFreshDown) gameVm.triggerLight()
                        true
                    }
                    Key.K -> {
                        if (isFreshDown) gameVm.triggerHeavy()
                        true
                    }
                    Key.L -> {
                        if (isFreshDown) gameVm.triggerSpecial()
                        true
                    }
                    Key.R -> {
                        if (isFreshDown) gameVm.triggerExSpecial()
                        true
                    }
                    Key.I -> {
                        gameVm.setBlockHeld(isDown)
                        true
                    }
                    Key.O -> {
                        if (isFreshDown) gameVm.triggerGrab()
                        true
                    }
                    Key.B -> {
                        if (isFreshDown) gameVm.triggerBurst()
                        true
                    }
                    Key.U -> {
                        if (isFreshDown) gameVm.triggerUltimate()
                        true
                    }
                    Key.Tab -> {
                        if (gameMode == GameMode.TRAINING) {
                            if (isFreshDown) gameVm.resetTrainingLab()
                            true
                        } else {
                            false
                        }
                    }
                    else -> false
                }
            }
    ) {
        // Persistent OpenGL ES 3.0 3D Viewport
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        // Compose Screen Overlay
        when (route) {
            ScreenRoute.MAIN_MENU -> {
                MainMenuScreen(
                    showcaseFighter = p1,
                    showcaseStage = stage,
                    arcadeProgress = arcadeProgress,
                    fighterRecords = fighterRecords,
                    clearedTrials = clearedTrials,
                    customPortraits = customPortraits,
                    menuCinematicBackdrop = settings.menuCinematicBackdrop,
                    customKeyArt = customKeyArt,
                    onToggleBackdrop = { gameVm.toggleMenuCinematicBackdrop(!settings.menuCinematicBackdrop) },
                    onPlayFeaturedClash = {
                        coachVm.resetSession()
                        coachVm.clearScouting()
                        gameVm.prepareFeaturedClash()
                        val seraph = FighterCatalog.byId(BundledArtCatalog.FEATURED_P1_ID)
                        val titan = FighterCatalog.byId(BundledArtCatalog.FEATURED_P2_ID)
                        val ruins = StageCatalog.byId(BundledArtCatalog.FEATURED_STAGE_ID)
                        launchVsClash(seraph, titan, ruins, GameMode.VERSUS, 0) {
                            gameVm.startMatch()
                        }
                    },
                    onEditKeyArt = {
                        artStudioLaunch = ArtStudioLaunch(
                            mode = ArtMode.KEY_ART,
                            fighter = p1,
                            stage = stage,
                            initialPrompt = FEATURED_ANDROID_CLASH_PROMPT,
                            initialStyle = ArtStylePreset.UE5_CINEMATIC
                        )
                    },
                    onSelectMode = { mode ->
                        turntableFighter = p1
                        gameVm.openMode(mode)
                    },
                    onContinueArcade = {
                        coachVm.resetSession()
                        val resumeIdx = arcadeProgress.stageIndex.coerceIn(1, GameViewModel.ARCADE_STAGE_INDICES.lastIndex)
                        val resumeP1 = if (arcadeProgress.fighterId.isNotBlank()) FighterCatalog.byId(arcadeProgress.fighterId) else p1
                        val (foe, stg) = gameVm.previewArcadeMatchup(resumeP1, resumeIdx)
                        launchVsClash(resumeP1, foe, stg, GameMode.ARCADE, resumeIdx) {
                            gameVm.continueArcadeRun()
                        }
                    },
                    onCycleShowcase = { gameVm.cycleMenuShowcase() },
                    onOpenArtStudio = {
                        artStudioLaunch = ArtStudioLaunch(
                            mode = ArtMode.KEY_ART,
                            fighter = p1,
                            stage = stage,
                            initialPrompt = FEATURED_ANDROID_CLASH_PROMPT,
                            initialStyle = ArtStylePreset.UE5_CINEMATIC
                        )
                    },
                    onOpenSettings = { gameVm.openSettings() }
                )
            }
            ScreenRoute.CHARACTER_SELECT -> {
                CharacterSelectScreen(
                    gameMode = gameMode,
                    p1 = p1,
                    p2 = p2,
                    difficulty = settings.difficulty,
                    records = fighterRecords,
                    clearedTrials = clearedTrials,
                    customPortraits = customPortraits,
                    previewAction = turntablePreviewAction,
                    scoutingState = scoutingState,
                    onSelectP1 = { gameVm.selectP1Fighter(it) },
                    onSelectP2 = { gameVm.selectP2Fighter(it) },
                    onSwapFighters = { gameVm.swapFighters() },
                    onChangeDifficulty = { gameVm.updateDifficulty(it) },
                    onTurntableFocus = { turntableFighter = it },
                    onRequestScouting = { coachVm.scoutMatchup(p1, p2, stage, settings.difficulty) },
                    onDismissScouting = { coachVm.clearScouting() },
                    onOpenArtStudio = { targetFighter ->
                        artStudioLaunch = ArtStudioLaunch(
                            mode = ArtMode.FIGHTER_PORTRAIT,
                            fighter = targetFighter,
                            stage = stage
                        )
                    },
                    onPreviewMove = { gameVm.triggerTurntablePreview() },
                    onProceed = {
                        coachVm.resetSession()
                        if (gameMode == GameMode.ARCADE) {
                            coachVm.clearScouting()
                            val (foe, stg) = gameVm.previewArcadeMatchup(p1, 0)
                            launchVsClash(p1, foe, stg, GameMode.ARCADE, 0) {
                                gameVm.proceedFromCharacterSelect()
                            }
                        } else {
                            gameVm.proceedFromCharacterSelect()
                        }
                    },
                    onBack = {
                        coachVm.clearScouting()
                        gameVm.navigateTo(ScreenRoute.MAIN_MENU)
                    }
                )
            }
            ScreenRoute.STAGE_SELECT -> {
                StageSelectScreen(
                    selectedStage = stage,
                    p1 = p1,
                    p2 = p2,
                    customStageArt = customStageArt,
                    scoutingState = scoutingState,
                    onSelectStage = { gameVm.selectStage(it) },
                    onRequestScouting = { coachVm.scoutMatchup(p1, p2, stage, settings.difficulty) },
                    onDismissScouting = { coachVm.clearScouting() },
                    onOpenArtStudio = { targetStage ->
                        artStudioLaunch = ArtStudioLaunch(
                            mode = ArtMode.ARENA_CONCEPT,
                            fighter = p1,
                            stage = targetStage
                        )
                    },
                    onStartFight = {
                        coachVm.resetSession()
                        coachVm.clearScouting()
                        launchVsClash(p1, p2, stage, gameMode, arcadeStageIndex) {
                            gameVm.startMatch()
                        }
                    },
                    onBack = {
                        coachVm.clearScouting()
                        gameVm.navigateTo(ScreenRoute.CHARACTER_SELECT)
                    }
                )
            }
            ScreenRoute.COMBAT -> {
                snapshot?.let { snap ->
                    CombatHudOverlay(
                        snapshot = snap,
                        gameMode = gameMode,
                        arcadeStageIndex = arcadeStageIndex,
                        settings = settings,
                        customPortraits = customPortraits,
                        trainingDummyPreset = trainingDummyPreset,
                        projectedTexts = floatingTexts,
                        floatingClockMs = floatingClockMs,
                        onJoystickMove = { mx, crouch, up -> gameVm.setJoystickAxis(mx, crouch, up) },
                        onJump = { gameVm.triggerJump() },
                        onDodge = { gameVm.triggerDodge() },
                        onSidestep = { dir -> gameVm.triggerSidestep(dir) },
                        onBlockChanged = { held -> gameVm.setBlockHeld(held) },
                        onLight = { gameVm.triggerLight() },
                        onHeavy = { gameVm.triggerHeavy() },
                        onSpecial = { gameVm.triggerSpecial() },
                        onExSpecial = { gameVm.triggerExSpecial() },
                        onGrab = { gameVm.triggerGrab() },
                        onBurst = { gameVm.triggerBurst() },
                        onUltimate = { gameVm.triggerUltimate() },
                        onTrainingPresetChange = { preset -> gameVm.setTrainingDummyPreset(preset) },
                        onToggleHitboxes = { enabled -> gameVm.toggleTrainingHitboxes(enabled) },
                        onCycleComboTrial = { gameVm.cycleComboTrial() },
                        onResetTraining = { gameVm.resetTrainingLab() },
                        clearedTrials = clearedTrials,
                        onVisualStyleChange = { style -> gameVm.updateVisualStyle(style) },
                        onTogglePause = { gameVm.togglePause() },
                        onOpenSettings = { gameVm.openSettingsFromPause() },
                        onRestart = {
                            coachVm.prepareForRematch()
                            gameVm.startMatch()
                        },
                        onExitToMenu = {
                            coachVm.resetSession()
                            gameVm.navigateTo(ScreenRoute.MAIN_MENU)
                        }
                    )
                }
            }
            ScreenRoute.POST_MATCH -> {
                telemetry?.let { tel ->
                    PostMatchScreen(
                        telemetry = tel,
                        arcadeStageIndex = arcadeStageIndex,
                        arcadeProgress = arcadeProgress,
                        completedArcadeScore = completedArcadeScore,
                        completedArcadeStreak = completedArcadeStreak,
                        fighterRecords = fighterRecords,
                        customPortraits = customPortraits,
                        coachState = coachState,
                        onAnalyzeMatch = { coachVm.analyzeMatch(it) },
                        onAskFollowUp = { coachVm.askFollowUp(it) },
                        onOpenPosterStudio = { grade, champion ->
                            artStudioLaunch = ArtStudioLaunch(
                                mode = ArtMode.VICTORY_POSTER,
                                fighter = p1,
                                stage = stage,
                                matchGrade = grade,
                                isArcadeChampion = champion
                            )
                        },
                        onRematchOrNext = {
                            coachVm.prepareForRematch()
                            if (gameMode == GameMode.ARCADE) {
                                val nextIdx = if (tel.p1Won && arcadeStageIndex < 3) arcadeStageIndex + 1 else 0
                                val (foe, stg) = gameVm.previewArcadeMatchup(p1, nextIdx)
                                launchVsClash(p1, foe, stg, GameMode.ARCADE, nextIdx) {
                                    gameVm.advanceArcadeOrRematch()
                                }
                            } else {
                                launchVsClash(p1, p2, stage, gameMode, arcadeStageIndex) {
                                    gameVm.advanceArcadeOrRematch()
                                }
                            }
                        },
                        onPracticeMatchup = {
                            coachVm.prepareForRematch()
                            launchVsClash(p1, p2, stage, GameMode.TRAINING, 0) {
                                gameVm.practiceMatchup()
                            }
                        },
                        onCharacterSelect = {
                            turntableFighter = p1
                            coachVm.resetSession()
                            gameVm.navigateTo(ScreenRoute.CHARACTER_SELECT)
                        },
                        onMainMenu = {
                            coachVm.resetSession()
                            gameVm.navigateTo(ScreenRoute.MAIN_MENU)
                        }
                    )
                }
            }
            ScreenRoute.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    isFromPause = settingsReturnRoute == ScreenRoute.COMBAT,
                    onDifficultyChange = { gameVm.updateDifficulty(it) },
                    onQualityChange = { gameVm.updateGraphicsQuality(it) },
                    onVisualStyleChange = { gameVm.updateVisualStyle(it) },
                    onSfxVolumeChange = { gameVm.updateSfxVolume(it) },
                    onSfxVolumeFinished = { gameVm.playUiClick() },
                    onMusicVolumeChange = { gameVm.updateMusicVolume(it) },
                    onAnnouncerToggle = { gameVm.toggleAnnouncer(it) },
                    onHapticsToggle = { gameVm.toggleHaptics(it) },
                    onDedicatedDodgeToggle = { gameVm.toggleDedicatedDodge(it) },
                    onStageHazardsToggle = { gameVm.toggleStageHazards(it) },
                    onTrainingHitboxesToggle = { gameVm.toggleTrainingHitboxes(it) },
                    onMenuBackdropToggle = { gameVm.toggleMenuCinematicBackdrop(it) },
                    onHudScaleChange = { gameVm.updateHudScale(it) },
                    onHudOpacityChange = { gameVm.updateHudOpacity(it) },
                    onResetDefaults = { gameVm.resetSettingsToDefaults() },
                    onBack = { gameVm.closeSettings() }
                )
            }
        }

        artStudioLaunch?.let { launch ->
            ArtStudioModal(
                initialMode = launch.mode,
                initialFighter = launch.fighter,
                initialStage = launch.stage,
                initialPrompt = launch.initialPrompt,
                initialStyle = launch.initialStyle,
                hasSavedKeyArt = customKeyArt != null,
                telemetry = telemetry,
                matchGrade = launch.matchGrade ?: telemetry?.let { computeMatchGrade(it) },
                isArcadeChampion = launch.isArcadeChampion,
                uiState = artUiState,
                statusBanner = artStatusBanner,
                savedPortraits = customPortraits,
                savedStageArt = customStageArt,
                onInspectTarget = { mode, id, caption, bundledRes ->
                    artVm.inspectSavedArt(mode, id, caption, bundledRes)
                },
                onGenerateKeyArt = { style, prompt -> artVm.generateKeyArt(style, prompt) },
                onGeneratePortrait = { fighter, style, twist -> artVm.generateFighterPortrait(fighter, style, twist) },
                onGenerateArena = { targetStage, style, twist -> artVm.generateArenaConcept(targetStage, style, twist) },
                onGeneratePoster = { tel, grade, champion, style, twist ->
                    artVm.generateVictoryPoster(tel, grade, champion, style, twist)
                },
                onEditArt = { instruction -> artVm.editCurrentArt(instruction) },
                onUndoEdit = { artVm.undoLastEdit() },
                onSaveArt = { artVm.saveCurrentArtToRoster() },
                onShareArt = {
                    artVm.shareCurrentArt { uri, caption ->
                        if (!launchArtworkShareChooser(context, uri, caption)) {
                            artVm.showStatusMessage("Could not open a share app on this device.")
                        }
                    }
                },
                onClearSavedArt = { mode, id ->
                    artVm.clearSavedArt(mode, id, BundledArtCatalog.bundledArtRes(mode, id))
                },
                onCancelGeneration = { artVm.cancelActiveGeneration() },
                onClose = {
                    artVm.clearStatusBanner()
                    artStudioLaunch = null
                }
            )
        }

        AnimatedVisibility(
            visible = pendingVsClash != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220))
        ) {
            val req = pendingVsClash ?: lastVsClash
            if (req != null) {
                key(req.id) {
                    VsClashBannerOverlay(
                        p1 = req.p1,
                        p2 = req.p2,
                        stage = req.stage,
                        gameMode = req.gameMode,
                        arcadeStageIndex = req.arcadeStageIndex,
                        customKeyArt = customKeyArt,
                        customPortraits = customPortraits,
                        onFinished = {
                            if (pendingVsClash?.id == req.id) {
                                pendingVsClash = null
                                req.onComplete()
                            }
                        }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showLaunchSplash,
            exit = fadeOut(tween(340))
        ) {
            LaunchSplashOverlay(
                customKeyArt = customKeyArt,
                onFinished = { showLaunchSplash = false }
            )
        }
    }
}
