package com.example

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.KeyEvent as AndroidKeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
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
import com.example.data.PlayerPrefsRepository
import com.example.engine.SurvivalDifficultyScaler
import com.example.gl.CombatGLSurfaceView
import com.example.gl.ProjectedFloatingText
import com.example.gl.RenderSceneMode
import com.example.model.ControlBindings
import com.example.model.CustomMatchRuleset
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterSpec
import com.example.model.GameMode
import com.example.model.GameSettings
import com.example.model.MatchPhase
import com.example.model.PlayerCustomization
import com.example.model.ScreenRoute
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.model.TrainingDummyPreset
import com.example.ui.components.ArtStudioModal
import com.example.ui.components.LaunchSplashOverlay
import com.example.ui.components.TimedFloatingText
import com.example.ui.components.TouchLayoutEditorOverlay
import com.example.ui.components.VsClashBannerOverlay
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.CloudHubScreen
import com.example.ui.screens.TournamentBracketScreen
import com.example.ui.screens.CombatHudOverlay
import com.example.ui.screens.CustomizeStudioScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PostMatchScreen
import com.example.ui.screens.ReplayTheaterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StageSelectScreen
import com.example.ui.screens.computeMatchGrade
import com.example.ui.theme.AetherClashTheme
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.CombatKeyboardController
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.GamepadInputRouter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
    private val gamepadRouter = GamepadInputRouter()
    private var activeGameVm: GameViewModel? = null
    private var combatInputRouteActive: Boolean = false
    private var combatPaused: Boolean = false
    private var combatP2Human: Boolean = false
    private var combatBindings: ControlBindings = ControlBindings()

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
            val appVmFactory = remember(application) {
                ViewModelProvider.AndroidViewModelFactory(application)
            }
            val gameVm: GameViewModel = viewModel(factory = appVmFactory)
            val customization by gameVm.customization.collectAsStateWithLifecycle()
            val uiConfig by gameVm.uiConfig.collectAsStateWithLifecycle()
            AetherClashTheme(
                accentTheme = customization.uiAccentTheme,
                colorblindPalette = customization.colorblindPalette,
                uiConfig = uiConfig
            ) {
                AetherClashRoot(
                    gameVm = gameVm,
                    coachVm = viewModel(),
                    artVm = viewModel(factory = appVmFactory),
                    onCombatInputStateChanged = { vm, routeActive, paused, p2Human, bindings ->
                        if (!routeActive && combatInputRouteActive) {
                            gamepadRouter.reset(clearDeviceSlots = true)
                        } else if (paused && !combatPaused) {
                            gamepadRouter.reset(clearDeviceSlots = false)
                        }
                        activeGameVm = vm
                        combatInputRouteActive = routeActive
                        combatPaused = paused
                        combatP2Human = p2Human
                        combatBindings = bindings
                    },
                    onResetGamepad = { clearDevices ->
                        gamepadRouter.reset(clearDeviceSlots = clearDevices)
                    }
                )
            }
        }
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
        val vm = activeGameVm
        if (
            combatInputRouteActive &&
            vm != null &&
            gamepadRouter.onKeyEvent(event, combatP2Human, vm, combatPaused, combatBindings)
        ) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val vm = activeGameVm
        if (
            combatInputRouteActive &&
            !combatPaused &&
            vm != null &&
            gamepadRouter.onGenericMotionEvent(event, combatP2Human, vm)
        ) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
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
    val survivalWave: Int = 1,
    val isP2Human: Boolean = false,
    val survivalDifficulty: Difficulty = Difficulty.NORMAL,
    val survivalTierEscalated: Boolean = false,
    val onComplete: () -> Unit
)

@Composable
private fun AetherClashRoot(
    onCombatInputStateChanged: (GameViewModel?, Boolean, Boolean, Boolean, ControlBindings) -> Unit = { _, _, _, _, _ -> },
    onResetGamepad: (Boolean) -> Unit = {},
    gameVm: GameViewModel = viewModel(),
    coachVm: FightCoachViewModel = viewModel(),
    artVm: ArtStudioViewModel = viewModel()
) {
    val route by gameVm.route.collectAsStateWithLifecycle()
    val settingsReturnRoute by gameVm.settingsReturnRoute.collectAsStateWithLifecycle()
    val gameMode by gameVm.gameMode.collectAsStateWithLifecycle()
    val settings by gameVm.settings.collectAsStateWithLifecycle()
    val uiConfig by gameVm.uiConfig.collectAsStateWithLifecycle()
    val savedUiProfiles by gameVm.savedUiProfiles.collectAsStateWithLifecycle()
    val fighterRecords by gameVm.fighterRecords.collectAsStateWithLifecycle()
    val headToHeadRecords by gameVm.headToHeadRecords.collectAsStateWithLifecycle()
    val arcadeProgress by gameVm.arcadeProgress.collectAsStateWithLifecycle()
    val survivalProgress by gameVm.survivalProgress.collectAsStateWithLifecycle()
    val clearedTrials by gameVm.clearedComboTrials.collectAsStateWithLifecycle()
    val fighterMasteryXp by gameVm.fighterMasteryXp.collectAsStateWithLifecycle()
    val lastMasteryXpAwarded by gameVm.lastMasteryXpAwarded.collectAsStateWithLifecycle()
    val tutorialCompleted by gameVm.tutorialCompleted.collectAsStateWithLifecycle()
    val unlockedCodexEndings by gameVm.unlockedCodexEndings.collectAsStateWithLifecycle()
    val towerStars by gameVm.towerStars.collectAsStateWithLifecycle()
    val isSpectatorMode by gameVm.isSpectatorMode.collectAsStateWithLifecycle()
    val aiRivalStyle by gameVm.aiRivalStyle.collectAsStateWithLifecycle()
    val p1AiRivalStyle by gameVm.p1AiRivalStyle.collectAsStateWithLifecycle()
    val dailyTowerBounty by gameVm.dailyTowerBounty.collectAsStateWithLifecycle()
    val dailyTowerBountyClaimedDate by gameVm.dailyTowerBountyClaimedDate.collectAsStateWithLifecycle()
    val loadoutPresets by gameVm.loadoutPresets.collectAsStateWithLifecycle()
    val enforceMasteryLocks by gameVm.enforceMasteryLocks.collectAsStateWithLifecycle()
    val towerBestTimes by gameVm.towerBestTimes.collectAsStateWithLifecycle()
    val drillBestStreaks by gameVm.drillBestStreaks.collectAsStateWithLifecycle()
    val replayBookmarks by gameVm.replayBookmarks.collectAsStateWithLifecycle()
    val weeklyQuestRaw by gameVm.weeklyQuestRaw.collectAsStateWithLifecycle()
    val favoriteStageIds by gameVm.favoriteStageIds.collectAsStateWithLifecycle()
    val lastMatchPersonalBests by gameVm.lastMatchPersonalBests.collectAsStateWithLifecycle()
    val activeTowerFloor by gameVm.activeTowerFloor.collectAsStateWithLifecycle()
    val lastTowerStarsEarned by gameVm.lastTowerStarsEarned.collectAsStateWithLifecycle()
    val p1 by gameVm.selectedP1.collectAsStateWithLifecycle()
    val p2 by gameVm.selectedP2.collectAsStateWithLifecycle()
    val stage by gameVm.selectedStage.collectAsStateWithLifecycle()
    val isP2Human by gameVm.isP2Human.collectAsStateWithLifecycle()
    val arcadeStageIndex by gameVm.arcadeStageIndex.collectAsStateWithLifecycle()
    val completedArcadeScore by gameVm.lastCompletedArcadeScore.collectAsStateWithLifecycle()
    val completedArcadeStreak by gameVm.lastCompletedArcadeStreak.collectAsStateWithLifecycle()
    val survivalWave by gameVm.survivalWave.collectAsStateWithLifecycle()
    val survivalLastClearedStreak by gameVm.survivalLastClearedStreak.collectAsStateWithLifecycle()
    val survivalCarryHealthFraction by gameVm.survivalCarryHealthFraction.collectAsStateWithLifecycle()
    val activeSurvivalDifficulty by gameVm.activeSurvivalDifficulty.collectAsStateWithLifecycle()
    val trainingDummyPreset by gameVm.trainingDummyPreset.collectAsStateWithLifecycle()
    val telemetry by gameVm.lastTelemetry.collectAsStateWithLifecycle()
    val coachState by coachVm.uiState.collectAsStateWithLifecycle()
    val scoutingState by coachVm.scoutingState.collectAsStateWithLifecycle()
    val highlightRecapState by coachVm.highlightRecapState.collectAsStateWithLifecycle()
    val turntablePreviewAction by gameVm.turntablePreviewAction.collectAsStateWithLifecycle()
    val turntablePreviewFrame by gameVm.turntablePreviewFrame.collectAsStateWithLifecycle()
    val artUiState by artVm.uiState.collectAsStateWithLifecycle()
    val artStatusBanner by artVm.statusBanner.collectAsStateWithLifecycle()
    val customPortraits by artVm.fighterPortraits.collectAsStateWithLifecycle()
    val customStageArt by artVm.stageArt.collectAsStateWithLifecycle()
    val customKeyArt by artVm.customKeyArt.collectAsStateWithLifecycle()
    val savedPosters by artVm.savedPosters.collectAsStateWithLifecycle()
    val filteredPosters by artVm.filteredPosters.collectAsStateWithLifecycle()
    val posterFilter by artVm.posterFilter.collectAsStateWithLifecycle()
    val dailyChallenge by gameVm.dailyChallenge.collectAsStateWithLifecycle()
    val dailyProgress by gameVm.dailyProgress.collectAsStateWithLifecycle()
    val savedReplays by gameVm.savedReplays.collectAsStateWithLifecycle()
    val ghostDnaList by gameVm.ghostDnaList.collectAsStateWithLifecycle()
    val ghostRivalRecords by gameVm.ghostRivalRecords.collectAsStateWithLifecycle()
    val ghostLeagueState by gameVm.ghostLeagueState.collectAsStateWithLifecycle()
    val pendingPerkDraft by gameVm.pendingPerkDraft.collectAsStateWithLifecycle()
    val altPalettes by gameVm.altPalettes.collectAsStateWithLifecycle()
    val selectedGearModId by gameVm.selectedGearModId.collectAsStateWithLifecycle()
    val dailyBountyState by gameVm.dailyBountyState.collectAsStateWithLifecycle()
    val photoModeState by gameVm.photoModeState.collectAsStateWithLifecycle()
    val activeEpilogue by gameVm.activeEpilogue.collectAsStateWithLifecycle()
    val previousMatchTelemetry by gameVm.previousMatchTelemetry.collectAsStateWithLifecycle()
    val lastMatchReplaySaved by gameVm.lastMatchReplaySaved.collectAsStateWithLifecycle()
    val showTouchEditor by gameVm.showTouchEditor.collectAsStateWithLifecycle()
    val customization by gameVm.customization.collectAsStateWithLifecycle()
    val tournamentBracket by gameVm.tournamentBracket.collectAsStateWithLifecycle()
    val tournamentCrowns by gameVm.tournamentCrowns.collectAsStateWithLifecycle()
    val tournamentChampionStreak by gameVm.tournamentChampionStreak.collectAsStateWithLifecycle()
    val tournamentBestChampionStreak by gameVm.tournamentBestChampionStreak.collectAsStateWithLifecycle()
    val lastMatchH2HDelta by gameVm.lastMatchH2HDelta.collectAsStateWithLifecycle()
    val milestones by gameVm.milestones.collectAsStateWithLifecycle()

    var turntableFighter by remember { mutableStateOf(p1) }
    var customizePreviewFighter by remember { mutableStateOf(p1) }
    var artStudioLaunch by remember { mutableStateOf<ArtStudioLaunch?>(null) }
    var showLaunchSplash by remember { mutableStateOf(true) }
    var pendingVsClash by remember { mutableStateOf<VsClashRequest?>(null) }
    var lastVsClash by remember { mutableStateOf<VsClashRequest?>(null) }
    var vsRequestSeq by remember { mutableLongStateOf(0L) }
    var isCombatPaused by remember { mutableStateOf(false) }

    fun launchVsClash(
        f1: FighterSpec,
        f2: FighterSpec,
        stg: StageSpec,
        mode: GameMode,
        arcIdx: Int,
        wave: Int = 1,
        p2Human: Boolean = false,
        onComplete: () -> Unit
    ) {
        if (pendingVsClash != null) return
        val effDiff = if (mode == GameMode.SURVIVAL) {
            SurvivalDifficultyScaler.resolve(settings.difficulty, wave, settings.survivalDifficultyRamp)
        } else {
            settings.difficulty
        }
        val prevDiff = if (mode == GameMode.SURVIVAL && wave > 1) {
            SurvivalDifficultyScaler.resolve(settings.difficulty, wave - 1, settings.survivalDifficultyRamp)
        } else {
            effDiff
        }
        val next = VsClashRequest(
            id = ++vsRequestSeq,
            p1 = f1,
            p2 = f2,
            stage = stg,
            gameMode = mode,
            arcadeStageIndex = arcIdx,
            survivalWave = wave,
            isP2Human = p2Human,
            survivalDifficulty = effDiff,
            survivalTierEscalated = mode == GameMode.SURVIVAL && wave > 1 && effDiff != prevDiff,
            onComplete = onComplete
        )
        lastVsClash = next
        pendingVsClash = next
    }
    val context = LocalContext.current
    val resources = LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val floatingTexts = remember { mutableStateListOf<TimedFloatingText>() }
    var floatingClockMs by remember { mutableLongStateOf(0L) }
    var menuContentReady by remember { mutableStateOf(false) }
    var hasMountedGl by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        menuContentReady = true
    }

    // Keyboard state tracking for desktop/emulator and local 2-player play
    val keyboardController = remember { CombatKeyboardController() }
    val focusRequester = remember { FocusRequester() }
    val clearKeyboardFlags = remember { { keyboardController.clearAll() } }

    LaunchedEffect(isP2Human) {
        if (!isP2Human) {
            keyboardController.clearP2()
        }
    }

    LaunchedEffect(gameVm) {
        gameVm.combatSnapshot
            .map { it?.isPaused == true }
            .distinctUntilChanged()
            .collect { paused ->
                isCombatPaused = paused
                if (paused) {
                    clearKeyboardFlags()
                }
            }
    }

    LaunchedEffect(gameVm, context, resources) {
        gameVm.dailyToastStreak.collect { streak ->
            Toast.makeText(
                context,
                resources.getString(R.string.daily_completed_toast, streak),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val combatRouteNoOverlay = route == ScreenRoute.COMBAT &&
        artStudioLaunch == null &&
        !showLaunchSplash &&
        !showTouchEditor &&
        pendingVsClash == null

    LaunchedEffect(gameVm, combatRouteNoOverlay, isCombatPaused, isP2Human, gameMode, settings.controlBindings) {
        onCombatInputStateChanged(
            gameVm,
            combatRouteNoOverlay,
            isCombatPaused,
            isP2Human && gameMode == GameMode.VERSUS,
            settings.controlBindings
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            onCombatInputStateChanged(null, false, false, false, ControlBindings())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                clearKeyboardFlags()
                onResetGamepad(false)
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
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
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

    val glActive = artStudioLaunch == null &&
        !showTouchEditor &&
        route != ScreenRoute.POST_MATCH &&
        route != ScreenRoute.SETTINGS &&
        route != ScreenRoute.REPLAY_THEATER &&
        route != ScreenRoute.CLOUD_HUB &&
        route != ScreenRoute.TOURNAMENT_BRACKET &&
        route != ScreenRoute.CHALLENGE_TOWER &&
        route != ScreenRoute.CAREER_HUB &&
        !showLaunchSplash &&
        !(route == ScreenRoute.MAIN_MENU && settings.menuCinematicBackdrop && pendingVsClash == null)

    val needsGlNow = !showLaunchSplash &&
        route != ScreenRoute.REPLAY_THEATER &&
        route != ScreenRoute.CLOUD_HUB &&
        route != ScreenRoute.TOURNAMENT_BRACKET &&
        route != ScreenRoute.CHALLENGE_TOWER &&
        route != ScreenRoute.CAREER_HUB && (
            pendingVsClash != null ||
                route != ScreenRoute.MAIN_MENU ||
                !settings.menuCinematicBackdrop
            )
    LaunchedEffect(needsGlNow) {
        if (needsGlNow) hasMountedGl = true
    }
    val shouldMountGl = hasMountedGl || needsGlNow

    val activeSceneMode = when {
        route == ScreenRoute.COMBAT -> gameVm.combatSnapshot.value?.let { RenderSceneMode.LiveCombat(it) }
            ?: RenderSceneMode.MenuShowcase(p1, stage)
        pendingVsClash != null -> pendingVsClash?.let { RenderSceneMode.MenuShowcase(it.p1, it.stage) }
            ?: RenderSceneMode.MenuShowcase(p1, stage)
        route == ScreenRoute.CHARACTER_SELECT -> RenderSceneMode.CharacterTurntable(
            fighter = turntableFighter,
            stage = stage,
            previewAction = turntablePreviewAction,
            previewFrame = turntablePreviewFrame
        )
        route == ScreenRoute.CUSTOMIZE_STUDIO -> RenderSceneMode.CharacterTurntable(
            fighter = customizePreviewFighter,
            stage = stage,
            previewAction = turntablePreviewAction,
            previewFrame = turntablePreviewFrame
        )
        else -> RenderSceneMode.MenuShowcase(p1, stage)
    }

    // Manage combat keyboard focus and clear transient overlays when leaving active combat
    LaunchedEffect(route, artStudioLaunch != null, showLaunchSplash, pendingVsClash != null) {
        if (route == ScreenRoute.COMBAT && artStudioLaunch == null && !showLaunchSplash && pendingVsClash == null) {
            runCatching { focusRequester.requestFocus() }
        } else {
            clearKeyboardFlags()
            floatingTexts.clear()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (!combatRouteNoOverlay) return@onPreviewKeyEvent false
                keyboardController.onKeyEvent(
                    event = event,
                    gameMode = gameMode,
                    isP2Human = isP2Human && gameMode == GameMode.VERSUS,
                    isPaused = gameVm.combatSnapshot.value?.isPaused == true,
                    gameVm = gameVm,
                    bindings = settings.controlBindings
                )
            }
    ) {
        // Persistent OpenGL ES 3.0 3D Viewport (deferred past launch splash to avoid blocking initial SurfaceSyncGroup)
        if (shouldMountGl) {
            PersistentGlViewport(
                gameVm = gameVm,
                glActive = glActive,
                sceneMode = activeSceneMode,
                settings = settings,
                customization = customization,
                altPalettes = altPalettes,
                photoModeState = photoModeState,
                onProjectedText = { projected ->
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
            )
        }

        // Compose Screen Overlay (deferred 1 frame behind opaque splash so first frame completes SurfaceSyncGroup fast)
        if (menuContentReady || !showLaunchSplash) {
        AnimatedContent(
            targetState = route,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                if (initialState == ScreenRoute.COMBAT || targetState == ScreenRoute.COMBAT) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
            label = "screen_route_transition"
        ) { currentRoute ->
            when (currentRoute) {
                ScreenRoute.MAIN_MENU -> {
                    MainMenuScreen(
                        showcaseFighter = p1,
                        showcaseStage = stage,
                        arcadeProgress = arcadeProgress,
                        survivalProgress = survivalProgress,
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
                            val resumeIdx = arcadeProgress.stageIndex.coerceIn(1, GameViewModel.ARCADE_LADDER_SIZE - 1)
                            val resumeP1 = if (arcadeProgress.fighterId.isNotBlank()) FighterCatalog.byId(arcadeProgress.fighterId) else p1
                            val (foe, stg) = gameVm.previewArcadeMatchup(resumeP1, resumeIdx)
                            launchVsClash(resumeP1, foe, stg, GameMode.ARCADE, resumeIdx) {
                                gameVm.continueArcadeRun()
                            }
                        },
                        onContinueSurvival = {
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            val resumeP1 = FighterCatalog.byId(survivalProgress.activeFighterId)
                            val (foe, stg) = gameVm.prepareNextSurvivalMatchup(resumeP1, resetRun = false)
                            launchVsClash(
                                f1 = resumeP1,
                                f2 = foe,
                                stg = stg,
                                mode = GameMode.SURVIVAL,
                                arcIdx = 0,
                                wave = survivalProgress.activeWave.coerceAtLeast(2)
                            ) {
                                gameVm.continueSurvivalRun()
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
                        onOpenSettings = { gameVm.openSettings() },
                        dailyChallenge = dailyChallenge,
                        dailyProgress = dailyProgress,
                        onRunDailyCombo = { gameVm.startDailyComboTrial() },
                        onRunDailySurvival = { gameVm.startDailySurvivalWave() },
                        onOpenReplays = { gameVm.openReplayTheater() },
                        onOpenCloud = { gameVm.openCloudHub() },
                        customization = customization,
                        onOpenCustomize = {
                            customizePreviewFighter = p1
                            gameVm.openCustomizeStudio()
                        },
                        tournamentCrowns = tournamentCrowns,
                        activeTournamentRoundLabel = if (tournamentBracket.isActive) tournamentBracket.currentRound.label else null,
                        onContinueTournament = { gameVm.openTournamentBracket() },
                        tutorialCompleted = tutorialCompleted,
                        onCompleteTutorial = { gameVm.markTutorialCompleted() },
                        towerStarsCount = com.example.model.ChallengeTowerCatalog.totalStars(towerStars),
                        onOpenChallengeTower = { gameVm.openChallengeTower() },
                        onOpenCareerHub = { gameVm.openCareerHub() },
                        onQuickMatch = {
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            val (f1, f2, stg) = gameVm.prepareQuickMatch()
                            launchVsClash(f1, f2, stg, GameMode.VERSUS, 0) {
                                gameVm.startMatch()
                            }
                        },
                        hasSavedGhost = savedReplays.isNotEmpty() || ghostDnaList.isNotEmpty(),
                        onChallengeLatestGhost = {
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            gameVm.launchLatestShadowGhost()
                        },
                        continueLabel = when {
                            tournamentBracket.isActive -> "CONTINUE TOURNEY"
                            arcadeProgress.stageIndex in 1 until GameViewModel.ARCADE_LADDER_SIZE -> "ARCADE ${arcadeProgress.stageIndex + 1}/4"
                            survivalProgress.activeWave > 1 -> "SURVIVAL W${survivalProgress.activeWave}"
                            else -> null
                        },
                        onContinueActive = {
                            when {
                                tournamentBracket.isActive -> gameVm.openTournamentBracket()
                                arcadeProgress.stageIndex in 1 until GameViewModel.ARCADE_LADDER_SIZE -> {
                                    coachVm.resetSession()
                                    val resumeIdx = arcadeProgress.stageIndex.coerceIn(1, GameViewModel.ARCADE_LADDER_SIZE - 1)
                                    val resumeP1 = if (arcadeProgress.fighterId.isNotBlank()) FighterCatalog.byId(arcadeProgress.fighterId) else p1
                                    val (foe, stg) = gameVm.previewArcadeMatchup(resumeP1, resumeIdx)
                                    launchVsClash(resumeP1, foe, stg, GameMode.ARCADE, resumeIdx) {
                                        gameVm.continueArcadeRun()
                                    }
                                }
                                survivalProgress.activeWave > 1 -> {
                                    coachVm.resetSession()
                                    coachVm.clearScouting()
                                    val resumeP1 = FighterCatalog.byId(survivalProgress.activeFighterId)
                                    val (foe, stg) = gameVm.prepareNextSurvivalMatchup(resumeP1, resetRun = false)
                                    launchVsClash(resumeP1, foe, stg, GameMode.SURVIVAL, 0, wave = survivalProgress.activeWave.coerceAtLeast(2)) {
                                        gameVm.continueSurvivalRun()
                                    }
                                }
                            }
                        },
                        dailyBountyFloorNumber = dailyTowerBounty.floorSpec.floor,
                        dailyBountyClaimed = dailyTowerBountyClaimedDate == com.example.model.DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis()),
                        onOpenDailyBounty = {
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            val floorSpec = dailyTowerBounty.floorSpec
                            val opp = FighterCatalog.byId(floorSpec.opponentId)
                            val stg = StageCatalog.byId(floorSpec.stageId)
                            launchVsClash(p1, opp, stg, GameMode.CHALLENGE_TOWER, 0) {
                                gameVm.startTowerFloor(floorSpec)
                            }
                        },
                        loadoutPresets = loadoutPresets,
                        onApplyLoadoutPreset = { preset -> gameVm.applyLoadoutPreset(preset, p1.id) },
                        unclaimedWeeklyQuestsCount = remember(weeklyQuestRaw) {
                            val wk = com.example.model.WeeklyQuestCatalog.utcWeekKeyFromEpochMillis(System.currentTimeMillis())
                            val state = com.example.model.WeeklyQuestState.decode(weeklyQuestRaw, wk)
                            com.example.model.computeWeeklyXpTotals(wk, state).second
                        },
                        onLaunchDojoLesson = { lesson ->
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            gameVm.launchDojoLesson(lesson)
                        }
                    )
                }
                ScreenRoute.CHARACTER_SELECT -> {
                    CharacterSelectScreen(
                        gameMode = gameMode,
                        p1 = p1,
                        p2 = p2,
                        difficulty = settings.difficulty,
                        isP2Human = isP2Human,
                        isSpectatorMode = isSpectatorMode,
                        records = fighterRecords,
                        survivalPerFighterBest = survivalProgress.perFighterBest,
                        clearedTrials = clearedTrials,
                        fighterMasteryXp = fighterMasteryXp,
                        customPortraits = customPortraits,
                        previewAction = turntablePreviewAction,
                        scoutingState = scoutingState,
                        onSelectP1 = { gameVm.selectP1Fighter(it) },
                        onSelectP2 = { gameVm.selectP2Fighter(it) },
                        onSwapFighters = { gameVm.swapFighters() },
                        onToggleP2Human = { gameVm.setP2Human(it) },
                        onToggleSpectatorMode = { gameVm.setSpectatorMode(it) },
                        aiRivalStyle = aiRivalStyle,
                        onSelectAiRivalStyle = { gameVm.setAiRivalStyle(it) },
                        p1AiRivalStyle = p1AiRivalStyle,
                        onSelectP1AiRivalStyle = { gameVm.setP1AiRivalStyle(it) },
                        loadoutPresets = loadoutPresets,
                        onApplyLoadoutPreset = { gameVm.applyLoadoutPreset(it, p1.id) },
                        onGenerateChallengeCode = { gameVm.generateMatchupChallengeCode() },
                        onImportChallengeCode = { gameVm.applyMatchupChallengeCode(it) },
                        onChangeDifficulty = { gameVm.updateDifficulty(it) },
                        onTurntableFocus = { turntableFighter = it },
                        onRequestScouting = {
                            coachVm.scoutMatchup(
                                p1 = p1,
                                p2 = p2,
                                stage = stage,
                                difficulty = settings.difficulty,
                                p1Record = fighterRecords[p1.id],
                                headToHead = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(p1.id, p2.id)]
                            )
                        },
                        onDismissScouting = { coachVm.clearScouting() },
                        onOpenArtStudio = { targetFighter ->
                            artStudioLaunch = ArtStudioLaunch(
                                mode = ArtMode.FIGHTER_PORTRAIT,
                                fighter = targetFighter,
                                stage = stage
                            )
                        },
                        onPreviewMove = { gameVm.triggerTurntablePreview() },
                        strikerId = settings.preferredStrikerId,
                        onCycleStriker = { gameVm.cyclePreferredStriker() },
                        altPalettes = altPalettes,
                        onSelectAltPalette = { fId, pId -> gameVm.selectAltPalette(fId, pId) },
                        selectedGearModId = selectedGearModId,
                        onSelectGearMod = { modId -> gameVm.selectGearMod(modId) },
                        onProceed = {
                            coachVm.resetSession()
                            when (gameMode) {
                                GameMode.ARCADE -> {
                                    coachVm.clearScouting()
                                    val (foe, stg) = gameVm.prepareNewArcadeRun(p1)
                                    launchVsClash(p1, foe, stg, GameMode.ARCADE, 0) {
                                        gameVm.proceedFromCharacterSelect()
                                    }
                                }
                                GameMode.SURVIVAL -> {
                                    coachVm.clearScouting()
                                    val (foe, stg) = gameVm.prepareNextSurvivalMatchup(p1, resetRun = true)
                                    launchVsClash(p1, foe, stg, GameMode.SURVIVAL, 0, wave = 1) {
                                        gameVm.proceedFromCharacterSelect()
                                    }
                                }
                                GameMode.TOURNAMENT -> {
                                    coachVm.clearScouting()
                                    gameVm.proceedFromCharacterSelect()
                                }
                                GameMode.CHALLENGE_TOWER -> {
                                    coachVm.clearScouting()
                                    gameVm.openChallengeTower()
                                }
                                GameMode.VERSUS, GameMode.TRAINING -> {
                                    gameVm.proceedFromCharacterSelect()
                                }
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
                        onRequestScouting = {
                            coachVm.scoutMatchup(
                                p1 = p1,
                                p2 = p2,
                                stage = stage,
                                difficulty = settings.difficulty,
                                p1Record = fighterRecords[p1.id],
                                headToHead = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(p1.id, p2.id)]
                            )
                        },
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
                            launchVsClash(
                                f1 = p1,
                                f2 = p2,
                                stg = stage,
                                mode = gameMode,
                                arcIdx = arcadeStageIndex,
                                p2Human = isP2Human && gameMode == GameMode.VERSUS
                            ) {
                                gameVm.startMatch()
                            }
                        },
                        onBack = {
                            coachVm.clearScouting()
                            gameVm.navigateTo(ScreenRoute.CHARACTER_SELECT)
                        },
                        favoriteStageIds = favoriteStageIds,
                        onToggleFavoriteStage = { id -> gameVm.toggleFavoriteStage(id) },
                        stageHazardsEnabled = settings.stageHazardsEnabled,
                        onToggleStageHazards = { enabled -> gameVm.toggleStageHazards(enabled) }
                    )
                }
                ScreenRoute.COMBAT -> {
                    CombatRouteOverlay(
                        gameVm = gameVm,
                        coachVm = coachVm,
                        gameMode = gameMode,
                        arcadeStageIndex = arcadeStageIndex,
                        survivalWave = survivalWave,
                        survivalDifficulty = activeSurvivalDifficulty,
                        settings = settings,
                        customPortraits = customPortraits,
                        trainingDummyPreset = trainingDummyPreset,
                        projectedTexts = floatingTexts,
                        floatingClockMs = floatingClockMs,
                        clearedTrials = clearedTrials,
                        customRuleset = customization.matchRuleset,
                        tournamentRoundLabel = if (gameMode == GameMode.TOURNAMENT) tournamentBracket.currentRound.label else null
                    )
                }
                ScreenRoute.POST_MATCH -> {
                    telemetry?.let { tel ->
                        PostMatchScreen(
                            telemetry = tel,
                            arcadeStageIndex = arcadeStageIndex,
                            arcadeProgress = arcadeProgress,
                            completedArcadeScore = completedArcadeScore,
                            completedArcadeStreak = completedArcadeStreak,
                            survivalProgress = survivalProgress,
                            survivalWave = survivalWave,
                            survivalLastClearedStreak = survivalLastClearedStreak,
                            survivalCarryHealthFraction = survivalCarryHealthFraction,
                            fighterRecords = fighterRecords,
                            customPortraits = customPortraits,
                            coachState = coachState,
                            highlightRecapState = highlightRecapState,
                            onGenerateHighlightRecap = { coachVm.generateHighlightRecap(it) },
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
                                when (gameMode) {
                                    GameMode.ARCADE -> {
                                        val advance = tel.p1Won && arcadeStageIndex < GameViewModel.ARCADE_LADDER_SIZE - 1
                                        val nextIdx = if (advance) arcadeStageIndex + 1 else 0
                                        val (foe, stg) = if (advance) {
                                            gameVm.previewArcadeMatchup(p1, nextIdx)
                                        } else {
                                            gameVm.prepareNewArcadeRun(p1)
                                        }
                                        launchVsClash(p1, foe, stg, GameMode.ARCADE, nextIdx) {
                                            gameVm.advanceArcadeOrRematch()
                                        }
                                    }
                                    GameMode.SURVIVAL -> {
                                        val won = tel.p1Won
                                        val nextWave = if (won) survivalWave + 1 else 1
                                        val (foe, stg) = gameVm.prepareNextSurvivalMatchup(p1, resetRun = !won)
                                        launchVsClash(p1, foe, stg, GameMode.SURVIVAL, 0, wave = nextWave) {
                                            gameVm.advanceArcadeOrRematch()
                                        }
                                    }
                                    GameMode.TOURNAMENT -> {
                                        gameVm.openTournamentBracket()
                                    }
                                    GameMode.CHALLENGE_TOWER -> {
                                        val nextFloor = if (tel.p1Won && activeTowerFloor.floor < com.example.model.ChallengeTowerCatalog.floors.size) {
                                            com.example.model.ChallengeTowerCatalog.floors[activeTowerFloor.floor]
                                        } else {
                                            activeTowerFloor
                                        }
                                        val opp = FighterCatalog.byId(nextFloor.opponentId)
                                        val stg = StageCatalog.byId(nextFloor.stageId)
                                        launchVsClash(p1, opp, stg, GameMode.CHALLENGE_TOWER, 0) {
                                            gameVm.startTowerFloor(nextFloor)
                                        }
                                    }
                                    GameMode.VERSUS, GameMode.TRAINING -> {
                                        launchVsClash(
                                            f1 = p1,
                                            f2 = p2,
                                            stg = stage,
                                            mode = gameMode,
                                            arcIdx = arcadeStageIndex,
                                            p2Human = isP2Human && gameMode == GameMode.VERSUS
                                        ) {
                                            gameVm.advanceArcadeOrRematch()
                                        }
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
                            },
                            replaySaved = lastMatchReplaySaved,
                            onSaveReplay = { grade -> gameVm.saveLastMatchReplay(grade) },
                            onViewBracket = { gameVm.openTournamentBracket() },
                            playerCallsign = customization.playerCallsign,
                            playerTitleLabel = customization.titleId.displayLabel,
                            tournamentCrowns = tournamentCrowns,
                            p1MasteryXp = fighterMasteryXp[tel.p1FighterId] ?: 0,
                            masteryXpAwarded = lastMasteryXpAwarded,
                            activeTowerFloorNumber = activeTowerFloor.floor,
                            lastTowerStarsEarned = lastTowerStarsEarned,
                            onOpenTower = { gameVm.openChallengeTower() },
                            isDailyTowerBounty = activeTowerFloor.floor == dailyTowerBounty.floorSpec.floor,
                            onRetryTowerBounty = {
                                coachVm.prepareForRematch()
                                val bountyFloor = dailyTowerBounty.floorSpec
                                val opp = FighterCatalog.byId(bountyFloor.opponentId)
                                val stg = StageCatalog.byId(bountyFloor.stageId)
                                launchVsClash(p1, opp, stg, GameMode.CHALLENGE_TOWER, 0) {
                                    gameVm.startTowerFloor(bountyFloor)
                                }
                            },
                            personalBests = lastMatchPersonalBests,
                            h2hDelta = lastMatchH2HDelta,
                            previousTelemetry = previousMatchTelemetry,
                            onLaunchPrescribedDrill = { preset ->
                                coachVm.prepareForRematch()
                                gameVm.launchTrainingWithPreset(preset)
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
                        onSfxVolumeFinished = {
                            gameVm.persistSettings()
                            gameVm.playUiClick()
                        },
                        onMusicVolumeChange = { gameVm.updateMusicVolume(it) },
                        onMusicVolumeFinished = { gameVm.persistSettings() },
                        onAnnouncerToggle = { gameVm.toggleAnnouncer(it) },
                        onHapticsToggle = { gameVm.toggleHaptics(it) },
                        onDedicatedDodgeToggle = { gameVm.toggleDedicatedDodge(it) },
                        onAutoComboToggle = { gameVm.toggleAutoCombo(it) },
                        onStageHazardsToggle = { gameVm.toggleStageHazards(it) },
                        onTrainingHitboxesToggle = { gameVm.toggleTrainingHitboxes(it) },
                        onMenuBackdropToggle = { gameVm.toggleMenuCinematicBackdrop(it) },
                        onHudScaleChange = { gameVm.updateHudScale(it) },
                        onHudScaleFinished = { gameVm.persistSettings() },
                        onHudOpacityChange = { gameVm.updateHudOpacity(it) },
                        onHudOpacityFinished = { gameVm.persistSettings() },
                        onSurvivalRampToggle = { gameVm.toggleSurvivalDifficultyRamp(it) },
                        onTouchLayoutPresetChange = { gameVm.updateTouchLayoutPreset(it) },
                        onTouchEdgeInsetChange = { gameVm.updateTouchEdgeInset(it) },
                        onRebindAction = { profile, action, code ->
                            gameVm.updateControlBinding(profile, action, code)
                        },
                        onResetBindingProfile = { profile -> gameVm.resetControlBindings(profile) },
                        onResetDefaults = { gameVm.resetSettingsToDefaults() },
                        onResetProgress = { clearRecords, clearArcade, clearTrials ->
                            gameVm.resetSavedProgress(clearRecords, clearArcade, clearTrials)
                        },
                        onOpenTouchEditor = { gameVm.openTouchEditor() },
                        onOpenCustomizeStudio = {
                            customizePreviewFighter = p1
                            gameVm.openCustomizeStudio()
                        },
                        onOpenCloudHub = { gameVm.openCloudHub() },
                        customization = customization,
                        uiConfig = uiConfig,
                        savedProfiles = savedUiProfiles,
                        onUpdateCustomization = { transform -> gameVm.updateCustomization(transform) },
                        onUpdateUiConfig = { transform -> gameVm.updateUiConfig(transform) },
                        onApplyPresetPack = { pack -> gameVm.applyUiPresetPack(pack) },
                        onSaveProfile = { name -> gameVm.saveNamedUiProfile(name) },
                        onApplyProfile = { profile -> gameVm.applyNamedUiProfile(profile) },
                        onDeleteProfile = { id -> gameVm.deleteNamedUiProfile(id) },
                        onExportJson = { gameVm.exportUiBackupJson() },
                        onImportJson = { raw -> gameVm.importUiBackupJson(raw) },
                        onResetUiConfig = { gameVm.resetUiConfigDefaults() },
                        onPreviewVoice = { gameVm.previewAnnouncerVoice() },
                        onPreviewSfx = { gameVm.playCustomizationSampleSfx() },
                        onBack = { gameVm.closeSettings() }
                    )
                }
                ScreenRoute.REPLAY_THEATER -> {
                    ReplayTheaterScreen(
                        replays = savedReplays,
                        onWatchReplay = { replayId -> gameVm.startReplayPlayback(replayId) },
                        onDeleteReplay = { replayId -> gameVm.deleteReplay(replayId) },
                        onToggleFavorite = { replayId -> gameVm.toggleReplayFavorite(replayId) },
                        replayBookmarks = replayBookmarks,
                        onClearNonFavorites = { gameVm.clearNonFavoriteReplays() },
                        onFightGhost = { meta ->
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            gameVm.launchShadowGhostFromReplay(meta.id, useP1 = true)
                        },
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
                ScreenRoute.CLOUD_HUB -> {
                    CloudHubScreen(
                        localSnapshot = gameVm.buildLocalCloudSnapshot(),
                        onApplyMerged = { merged -> gameVm.applyMergedCloudSnapshot(merged) },
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) },
                        milestones = milestones,
                        tournamentCrowns = tournamentCrowns,
                        towerBestTimes = towerBestTimes,
                        drillBestStreaks = drillBestStreaks,
                        onOpenCareer = { gameVm.navigateTo(ScreenRoute.CAREER_HUB) }
                    )
                }
                ScreenRoute.CUSTOMIZE_STUDIO -> {
                    CustomizeStudioScreen(
                        customization = customization,
                        previewFighter = customizePreviewFighter,
                        onSelectPreviewFighter = { customizePreviewFighter = it },
                        onUpdate = { transform -> gameVm.updateCustomization(transform) },
                        onPreviewSfx = { gameVm.playCustomizationSampleSfx() },
                        onPreviewVoice = { gameVm.previewAnnouncerVoice() },
                        onOpenCloudHub = { gameVm.openCloudHub() },
                        peakMasteryLevel = com.example.model.MasteryRewardCatalog.totalMasterySummary(fighterMasteryXp).highestLevel,
                        enforceMasteryLocks = enforceMasteryLocks,
                        onToggleEnforceMasteryLocks = { gameVm.setEnforceMasteryLocks(it) },
                        loadoutPresets = loadoutPresets,
                        onSaveLoadoutPreset = { label -> gameVm.saveCurrentLoadoutPreset(label, customizePreviewFighter.id) },
                        onApplyLoadoutPreset = { preset -> gameVm.applyLoadoutPreset(preset, customizePreviewFighter.id) },
                        onDeleteLoadoutPreset = { id -> gameVm.deleteLoadoutPreset(id) },
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
                ScreenRoute.TOURNAMENT_BRACKET -> {
                    TournamentBracketScreen(
                        bracket = tournamentBracket,
                        tournamentCrowns = tournamentCrowns,
                        customPortraits = customPortraits,
                        onFightNext = {
                            val next = gameVm.prepareCurrentTournamentMatch() ?: return@TournamentBracketScreen
                            val (f1, f2, stg) = next
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            launchVsClash(f1, f2, stg, GameMode.TOURNAMENT, 0) {
                                gameVm.startMatch()
                            }
                        },
                        onNewBracket = {
                            gameVm.startTournament(p1.id)
                        },
                        onToggleBestOfFinal = { enabled ->
                            gameVm.setTournamentBestOfFinal(enabled)
                        },
                        championStreak = tournamentChampionStreak,
                        bestChampionStreak = tournamentBestChampionStreak,
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
                ScreenRoute.CHALLENGE_TOWER -> {
                    com.example.ui.screens.ChallengeTowerScreen(
                        selectedFighter = p1,
                        towerStars = towerStars,
                        customPortraits = customPortraits,
                        onStartFloor = { floorSpec ->
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            val opp = FighterCatalog.byId(floorSpec.opponentId)
                            val stg = StageCatalog.byId(floorSpec.stageId)
                            launchVsClash(p1, opp, stg, GameMode.CHALLENGE_TOWER, 0) {
                                gameVm.startTowerFloor(floorSpec)
                            }
                        },
                        onSelectFighter = { gameVm.selectP1Fighter(it) },
                        dailyBounty = dailyTowerBounty,
                        dailyBountyClaimed = dailyTowerBountyClaimedDate == com.example.model.DailyChallengeCatalog.utcDateKeyFromEpochMillis(System.currentTimeMillis()),
                        towerBestTimes = towerBestTimes,
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
                ScreenRoute.CAREER_HUB -> {
                    com.example.ui.screens.CareerHubScreen(
                        fighterRecords = fighterRecords,
                        headToHeadRecords = headToHeadRecords,
                        fighterMasteryXp = fighterMasteryXp,
                        unlockedCodexEndings = unlockedCodexEndings,
                        towerStars = towerStars,
                        tournamentCrowns = tournamentCrowns,
                        clearedTrialsCount = clearedTrials.size,
                        survivalBestStreak = survivalProgress.bestStreak,
                        customPortraits = customPortraits,
                        playerCallsign = customization.playerCallsign,
                        weeklyQuestRaw = weeklyQuestRaw,
                        onClaimWeeklyQuest = { spec -> gameVm.claimWeeklyQuest(spec, p1.id) },
                        towerBestTimes = towerBestTimes,
                        drillBestStreaks = drillBestStreaks,
                        onClaimAllWeeklyQuests = { gameVm.claimAllWeeklyQuests(p1.id) },
                        tournamentChampionStreak = tournamentChampionStreak,
                        tournamentBestChampionStreak = tournamentBestChampionStreak,
                        onOpenCustomize = { gameVm.navigateTo(ScreenRoute.CUSTOMIZE_STUDIO) },
                        onOpenCloud = { gameVm.openCloudHub() },
                        ghostDnaList = ghostDnaList,
                        ghostRivalRecords = ghostRivalRecords,
                        ghostLeagueState = ghostLeagueState,
                        dailyBountyState = dailyBountyState,
                        onClaimDailyBounty = { id -> gameVm.claimDailyBounty(id) },
                        onClaimSeasonTier = { tier -> gameVm.claimSeasonTier(tier) },
                        onImportGhostCode = { raw -> gameVm.importGhostCode(raw) },
                        onChallengeGhost = { dna ->
                            coachVm.resetSession()
                            coachVm.clearScouting()
                            gameVm.launchShadowGhost(dna)
                        },
                        onBack = { gameVm.navigateTo(ScreenRoute.MAIN_MENU) }
                    )
                }
            }
        }
        }

        if (pendingPerkDraft.isNotEmpty()) {
            com.example.ui.components.RunPerkDraftModal(
                choices = pendingPerkDraft,
                onSelectPerk = { perkId -> gameVm.selectRunPerk(perkId) },
                onSkip = { gameVm.skipPerkDraft() }
            )
        }

        if (photoModeState.enabled) {
            com.example.ui.components.PhotoModeOverlay(
                state = photoModeState,
                onUpdate = { next -> gameVm.updatePhotoMode(next) },
                onExit = { gameVm.exitPhotoMode() }
            )
        }

        activeEpilogue?.let { epilogue ->
            com.example.ui.components.ArcadeEpilogueDialog(
                epilogue = epilogue,
                onDismiss = { gameVm.dismissArcadeEpilogue() }
            )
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
                savedPosters = filteredPosters,
                posterFilter = posterFilter,
                totalPosterCount = savedPosters.size,
                onSelectPosterFilter = { artVm.setPosterFilter(it) },
                onInspectPoster = { artVm.inspectPoster(it) },
                onDeletePoster = { artVm.deletePoster(it) },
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
                            artVm.showStatusMessage("Could not open a share app on this device.", isWarning = true)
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
                        survivalWave = req.survivalWave,
                        isP2Human = req.isP2Human,
                        survivalDifficulty = req.survivalDifficulty,
                        survivalTierEscalated = req.survivalTierEscalated,
                        headToHead = headToHeadRecords[PlayerPrefsRepository.headToHeadKey(req.p1.id, req.p2.id)],
                        tournamentRoundLabel = if (req.gameMode == GameMode.TOURNAMENT) tournamentBracket.currentRound.label else null,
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

        if (showTouchEditor) {
            TouchLayoutEditorOverlay(
                initialLayout = settings.customTouchLayout,
                preset = settings.touchLayoutPreset,
                hudOpacity = settings.hudOpacity,
                onSave = { layout -> gameVm.saveCustomTouchLayout(layout) },
                onDismiss = { gameVm.closeTouchEditor() }
            )
        }
    }
}

// Non-inline host confines 60 Hz combatSnapshot recompositions to CombatHudOverlay instead of AetherClashRoot.
@Composable
private fun CombatRouteOverlay(
    gameVm: GameViewModel,
    coachVm: FightCoachViewModel,
    gameMode: GameMode,
    arcadeStageIndex: Int,
    survivalWave: Int,
    survivalDifficulty: Difficulty,
    settings: GameSettings,
    customPortraits: Map<String, Bitmap>,
    trainingDummyPreset: TrainingDummyPreset,
    projectedTexts: List<TimedFloatingText>,
    floatingClockMs: Long,
    clearedTrials: Set<String>,
    customRuleset: CustomMatchRuleset = CustomMatchRuleset.STANDARD,
    tournamentRoundLabel: String? = null
) {
    val snapshot by gameVm.combatSnapshot.collectAsStateWithLifecycle()
    val replayPaused by gameVm.replayPaused.collectAsStateWithLifecycle()
    val replaySpeed by gameVm.replaySpeed.collectAsStateWithLifecycle()
    val replayFrameIndex by gameVm.replayFrameIndex.collectAsStateWithLifecycle()
    val replayTotalFrames by gameVm.replayTotalFrames.collectAsStateWithLifecycle()
    val replayRoundCount by gameVm.replayRoundCount.collectAsStateWithLifecycle()
    val drillBestStreaks by gameVm.drillBestStreaks.collectAsStateWithLifecycle()
    val replayBookmarks by gameVm.replayBookmarks.collectAsStateWithLifecycle()
    val replayHighlightReel by gameVm.replayHighlightReel.collectAsStateWithLifecycle()
    val photoMode by gameVm.photoModeState.collectAsStateWithLifecycle()
    if (photoMode.enabled) return
    snapshot?.let { snap ->
        CombatHudOverlay(
            snapshot = snap,
            gameMode = gameMode,
            arcadeStageIndex = arcadeStageIndex,
            survivalWave = survivalWave,
            survivalDifficulty = survivalDifficulty,
            settings = settings,
            customPortraits = customPortraits,
            trainingDummyPreset = trainingDummyPreset,
            projectedTexts = projectedTexts,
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
            onSelectComboTrial = { idx -> gameVm.selectComboTrial(idx) },
            onResetTraining = { gameVm.resetTrainingLab() },
            onToggleTrainingRecord = { gameVm.toggleTrainingRecord() },
            onToggleTrainingPlayback = { gameVm.toggleTrainingPlayback() },
            onSelectTrainingSlot = { slot -> gameVm.selectTrainingSlot(slot) },
            onToggleTrainingRandomPlayback = { gameVm.toggleTrainingRandomPlayback() },
            onClearTrainingSlot = { gameVm.clearTrainingSlot() },
            tournamentRoundLabel = tournamentRoundLabel,
            clearedTrials = clearedTrials,
            onVisualStyleChange = { style -> gameVm.updateVisualStyle(style) },
            onTogglePause = { gameVm.togglePause() },
            onToggleSpectatorSpeed = { gameVm.toggleSpectatorSpeed() },
            onOpenSettings = { gameVm.openSettingsFromPause() },
            onOpenTouchEditor = { gameVm.openTouchEditor() },
            onRestart = {
                coachVm.prepareForRematch()
                gameVm.startMatch()
            },
            onExitToMenu = {
                coachVm.resetSession()
                gameVm.navigateTo(ScreenRoute.MAIN_MENU)
            },
            replayPaused = replayPaused,
            replaySpeed = replaySpeed,
            replayCurrentFrame = replayFrameIndex,
            replayTotalFrames = replayTotalFrames,
            replayRoundCount = replayRoundCount,
            onToggleReplayPause = { gameVm.toggleReplayPause() },
            onReplayStepFrame = { gameVm.stepReplayFrame() },
            onReplaySelectSpeed = { speed -> gameVm.setReplaySpeed(speed) },
            onReplayJumpRound = { roundIdx -> gameVm.jumpReplayRound(roundIdx) },
            onExitReplay = { gameVm.exitReplayPlayback() },
            customRuleset = customRuleset,
            drillBestStreaks = drillBestStreaks,
            replayBookmarks = replayBookmarks[gameVm.activeReplayId()].orEmpty(),
            onToggleReplayBookmark = { gameVm.toggleCurrentReplayBookmark() },
            onReplaySeekFrame = { frame -> gameVm.seekReplayToFrame(frame) },
            onResetDrillScorecard = { gameVm.resetCurrentDrillScorecard() },
            onResetAllDrillBestStreaks = { gameVm.resetAllDrillBestStreaks() },
            onSwapFighter = { gameVm.openCharacterSelectFromPause() },
            onSwapStage = { gameVm.openStageSelectFromPause() },
            onToggleDummyRegen = { enabled -> gameVm.toggleTrainingDummyRegen(enabled) },
            onRefillMeters = { gameVm.refillTrainingMeters() },
            replayHighlightReelActive = replayHighlightReel,
            onToggleReplayHighlightReel = { gameVm.toggleReplayHighlightReel() },
            onJumpNextReplayBookmark = { gameVm.jumpNextReplayBookmark() },
            onDriveCancel = { gameVm.triggerDriveCancel() },
            onAssist = { gameVm.triggerAssist() },
            onToggleAutoCombo = { gameVm.toggleAutoCombo(it) },
            onOpenPhotoMode = { gameVm.enterPhotoMode() }
        )
    }
}

@Composable
private fun PersistentGlViewport(
    gameVm: GameViewModel,
    glActive: Boolean,
    sceneMode: RenderSceneMode,
    settings: GameSettings,
    customization: PlayerCustomization,
    altPalettes: Map<String, String> = emptyMap(),
    photoModeState: com.example.model.PhotoModeState = com.example.model.PhotoModeState(),
    onProjectedText: (ProjectedFloatingText) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glView = remember {
        CombatGLSurfaceView(context).apply {
            updateQuality(settings.graphicsQuality)
            updateVisualStyle(settings.visualStyle)
            updateCustomization(customization)
            updateAltPalettes(altPalettes)
            updatePhotoMode(photoModeState)
            updateScene(sceneMode)
            setRenderActive(glActive)
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        glView.onProjectedFloatingText = onProjectedText
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            glView.onProjectedFloatingText = null
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.releaseGl()
        }
    }

    LaunchedEffect(glView, onProjectedText) {
        glView.onProjectedFloatingText = onProjectedText
    }

    LaunchedEffect(glView, gameVm) {
        gameVm.sparkEvents.collect { spark ->
            glView.enqueueHitSpark(spark)
        }
    }

    LaunchedEffect(glView, gameVm) {
        gameVm.vfxEvents.collect { vfx ->
            glView.enqueueVfxEvent(vfx)
        }
    }

    LaunchedEffect(glView, settings.graphicsQuality) {
        glView.updateQuality(settings.graphicsQuality)
    }

    LaunchedEffect(glView, settings.visualStyle) {
        glView.updateVisualStyle(settings.visualStyle)
    }

    LaunchedEffect(glView, customization) {
        glView.updateCustomization(customization)
    }

    LaunchedEffect(glView, altPalettes) {
        glView.updateAltPalettes(altPalettes)
    }

    LaunchedEffect(glView, photoModeState) {
        glView.updatePhotoMode(photoModeState)
    }

    LaunchedEffect(glView, glActive) {
        glView.setRenderActive(glActive)
    }

    LaunchedEffect(glView, sceneMode) {
        glView.updateScene(sceneMode)
    }

    LaunchedEffect(glView, gameVm) {
        gameVm.combatSnapshot.collect { snap ->
            if (gameVm.route.value == ScreenRoute.COMBAT && snap != null) {
                glView.updateScene(RenderSceneMode.LiveCombat(snap))
            }
        }
    }

    AndroidView(
        factory = { glView },
        modifier = Modifier.fillMaxSize()
    )
}

