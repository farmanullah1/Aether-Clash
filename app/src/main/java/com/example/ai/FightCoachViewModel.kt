package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.HeadToHeadRecord
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "FightCoachViewModel"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L
private const val MAX_FOLLOW_UP_PAIRS = 6
private const val INITIAL_TELEMETRY_CONTENT_COUNT = 2
private const val MAX_HISTORY_ITEMS = INITIAL_TELEMETRY_CONTENT_COUNT + (MAX_FOLLOW_UP_PAIRS * 2)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String, val messages: List<CoachMessage>) : CoachUiState
    data class Success(val messages: List<CoachMessage>) : CoachUiState
    data class Error(val message: String, val messages: List<CoachMessage>) : CoachUiState
}

sealed interface ScoutingUiState {
    data object Idle : ScoutingUiState
    data object Loading : ScoutingUiState
    data class Streaming(val text: String) : ScoutingUiState
    data class Success(val text: String) : ScoutingUiState
    data class Error(val message: String) : ScoutingUiState
}

data class CoachMessage(
    val isUser: Boolean,
    val text: String
)

class FightCoachViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            "You are the Aether Clash Tactical Fight Coach, an elite 3D fighting game analyst. " +
                "Given exact match telemetry (fighter matchup, stage, damage, combos, blocks, perfect blocks, " +
                "whiffs, grabs, and specials), deliver crisp, actionable coaching in 3 short sections: " +
                "1) Match Verdict & Habit Read, 2) Matchup Adjustments (how to counter the opponent's style), " +
                "3) Next-Match Drill. Always cite the player's exact MatchTelemetry numbers inline " +
                "(such as whiff rate %, Damage Dealt, Max Combo, Perfect Blocks, and Specials Hit/Used) " +
                "to justify every recommendation. Keep advice concrete, tactical, and concise."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        // High thinking enabled for deep matchup & telemetry analysis (maxOutputTokens omitted)
        createModel(modelName = "gemini-4-carbon", level = ThinkingLevel.HIGH)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    private val _scoutingState = MutableStateFlow<ScoutingUiState>(ScoutingUiState.Idle)
    val scoutingState: StateFlow<ScoutingUiState> = _scoutingState.asStateFlow()

    private val history = mutableListOf<Content>()
    private val displayMessages = mutableListOf<CoachMessage>()
    private var lastAnalyzedMatchKey: String? = null
    private var lastTelemetrySnapshot: MatchTelemetry? = null
    private var priorMatchTelemetry: MatchTelemetry? = null
    private var activeCoachJob: Job? = null
    private var activeScoutJob: Job? = null
    private var lastScoutKey: String? = null

    fun resetSession() {
        activeCoachJob?.cancel()
        history.clear()
        displayMessages.clear()
        lastAnalyzedMatchKey = null
        lastTelemetrySnapshot = null
        priorMatchTelemetry = null
        _uiState.value = CoachUiState.Idle
    }

    fun prepareForRematch() {
        activeCoachJob?.cancel()
        priorMatchTelemetry = lastTelemetrySnapshot ?: priorMatchTelemetry
        lastAnalyzedMatchKey = null
        _uiState.value = CoachUiState.Idle
    }

    fun clearScouting() {
        activeScoutJob?.cancel()
        lastScoutKey = null
        _scoutingState.value = ScoutingUiState.Idle
    }

    fun scoutMatchup(
        p1: FighterSpec,
        p2: FighterSpec,
        stage: StageSpec,
        difficulty: Difficulty,
        p1Record: FighterRecord? = null,
        headToHead: HeadToHeadRecord? = null
    ) {
        val scoutKey = buildScoutKey(p1, p2, stage, difficulty, p1Record, headToHead)
        if (scoutKey == lastScoutKey &&
            (_scoutingState.value is ScoutingUiState.Success || _scoutingState.value is ScoutingUiState.Streaming)
        ) {
            return
        }
        lastScoutKey = scoutKey
        activeScoutJob?.cancel()
        activeScoutJob = viewModelScope.launch {
            _scoutingState.value = ScoutingUiState.Loading
            val prompt = buildScoutingPrompt(p1, p2, stage, difficulty, p1Record, headToHead)
            try {
                val replyText = runWithFallback { model ->
                    _scoutingState.value = ScoutingUiState.Loading
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _scoutingState.value = ScoutingUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    _scoutingState.value = ScoutingUiState.Success(replyText)
                } else {
                    _scoutingState.value = ScoutingUiState.Error("Scouting briefing returned empty.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Scouting request timed out", e)
                _scoutingState.value = ScoutingUiState.Error("Scouting timed out. Tap Retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scouting request failed", e)
                _scoutingState.value = ScoutingUiState.Error(e.localizedMessage ?: "Scouting failed.")
            }
        }
    }

    fun analyzeMatch(telemetry: MatchTelemetry) {
        val matchKey = buildCoachMatchKey(telemetry)
        if (matchKey == lastAnalyzedMatchKey && _uiState.value !is CoachUiState.Error) return
        lastAnalyzedMatchKey = matchKey
        lastTelemetrySnapshot = telemetry

        val p1 = FighterCatalog.byId(telemetry.p1FighterId)
        val p2 = FighterCatalog.byId(telemetry.p2FighterId)
        val stage = StageCatalog.byId(telemetry.stageId)

        val totalSwings = telemetry.p1LightHits + telemetry.p1HeavyHits + telemetry.p1SpecialsHit + telemetry.p1WhiffedAttacks
        val whiffRatePct = if (totalSwings > 0) ((telemetry.p1WhiffedAttacks * 100f) / totalSwings).toInt() else 0

        val prompt = buildString {
            appendLine("Analyze this Aether Clash match and coach Player 1 (${p1.name}):")
            val modeDetail = if (telemetry.isP2Human) {
                "Mode: ${telemetry.gameMode.label} (Local 2-Player Versus)"
            } else {
                "Mode: ${telemetry.gameMode.label}, AI Difficulty: ${telemetry.difficulty.label}"
            }
            appendLine("- $modeDetail")
            appendLine("- Arena: ${stage.name} (${stage.subtitle}) | Mechanic: ${stage.mechanic.description}")
            appendLine("- Player 1: ${p1.name} (${p1.style}, Special: ${p1.signatureSpecialName}, Reach ${p1.statReach}/10, Speed ${p1.statSpeed}/10)")
            appendLine("- Opponent: ${p2.name} (${p2.style}, Special: ${p2.signatureSpecialName}, Reach ${p2.statReach}/10, Speed ${p2.statSpeed}/10)")
            appendLine("- Outcome: ${if (telemetry.p1Won) "VICTORY" else "DEFEAT"} (${telemetry.p1RoundsWon}-${telemetry.p2RoundsWon} rounds in ${telemetry.totalMatchSeconds}s, Time Bonus: ${telemetry.timeBonus})")
            appendLine("- P1 Damage Dealt: ${telemetry.p1DamageDealt.toInt()} | P1 Damage Taken: ${telemetry.p2DamageDealt.toInt()}")
            appendLine("- P1 Max Combo: ${telemetry.p1MaxCombo} hits | Light Hits: ${telemetry.p1LightHits} | Heavy Hits: ${telemetry.p1HeavyHits} | Counter-Hits: ${telemetry.p1CounterHits}")
            appendLine("- P1 Specials Used/Hit: ${telemetry.p1SpecialsUsed}/${telemetry.p1SpecialsHit} | EX Specials: ${telemetry.p1ExSpecialsUsed} | Grabs Landed: ${telemetry.p1GrabsLanded} | Ultimates: ${telemetry.p1UltimatesUsed}")
            appendLine("- P1 Blocks Succeeded: ${telemetry.p1BlocksSucceeded} (Perfect Parries: ${telemetry.p1PerfectBlocks}) | Whiffed Attacks: ${telemetry.p1WhiffedAttacks} (Whiff Rate: $whiffRatePct%)")
            appendLine("- Opponent (${p2.name}) Habits: Light Hits ${telemetry.p2LightHits}, Heavy Hits ${telemetry.p2HeavyHits}, Specials Hit/Used ${telemetry.p2SpecialsHit}/${telemetry.p2SpecialsUsed}, Blocks ${telemetry.p2BlocksSucceeded}, Whiffs ${telemetry.p2WhiffedAttacks}")
            priorMatchTelemetry?.let { prev ->
                val prevSwings = prev.p1LightHits + prev.p1HeavyHits + prev.p1SpecialsHit + prev.p1WhiffedAttacks
                val prevWhiffPct = if (prevSwings > 0) ((prev.p1WhiffedAttacks * 100f) / prevSwings).toInt() else 0
                appendLine("- PRIOR REMATCH BASELINE for comparison: ${if (prev.p1Won) "WIN" else "LOSS"} vs ${FighterCatalog.byId(prev.p2FighterId).name}, Damage ${prev.p1DamageDealt.toInt()}, Max Combo ${prev.p1MaxCombo}, Parries ${prev.p1PerfectBlocks}, Whiff Rate $prevWhiffPct%.")
                appendLine("  Explicitly compare Player 1's habit changes since that prior match.")
            }
            appendLine("Cite exact metrics inline (e.g., '${whiffRatePct}% whiff rate', '${telemetry.p1PerfectBlocks} perfect parries', '${telemetry.p1CounterHits} counter-hits', '${telemetry.p1MaxCombo}-hit max combo').")
        }

        val isFreshSession = priorMatchTelemetry == null
        if (isFreshSession) {
            history.clear()
            displayMessages.clear()
        }
        streamTurn(
            userPrompt = prompt,
            userVisibleText = if (isFreshSession) null else "Rematch Telemetry (${if (telemetry.p1Won) "WIN" else "LOSS"} • ${telemetry.p1DamageDealt.toInt()} DMG)",
            replaceInitialTurn = isFreshSession
        )
    }

    fun askFollowUp(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        streamTurn(userPrompt = trimmed, userVisibleText = trimmed, replaceInitialTurn = false)
    }

    private fun clampHistory() {
        while (history.size > MAX_HISTORY_ITEMS && history.size >= 4) {
            // Preserve the initial telemetry prompt + response at [0..1] and drop oldest follow-up pairs
            history.removeAt(2)
            history.removeAt(2)
        }
    }

    private fun streamTurn(
        userPrompt: String,
        userVisibleText: String?,
        replaceInitialTurn: Boolean
    ) {
        activeCoachJob?.cancel()
        activeCoachJob = viewModelScope.launch {
            if (userVisibleText != null) {
                displayMessages.add(CoachMessage(isUser = true, text = userVisibleText))
            }
            _uiState.value = CoachUiState.Loading
            try {
                clampHistory()
                val replyText = runWithFallback { model ->
                    _uiState.value = CoachUiState.Loading
                    val chat = model.startChat(history = history.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(userPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = CoachUiState.Streaming(
                                text = buffer.toString(),
                                messages = displayMessages.toList()
                            )
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    if (replaceInitialTurn) {
                        history.clear()
                    }
                    history.add(content("user") { text(userPrompt) })
                    history.add(content("model") { text(replyText) })
                    clampHistory()
                    displayMessages.add(CoachMessage(isUser = false, text = replyText))
                    _uiState.value = CoachUiState.Success(displayMessages.toList())
                } else {
                    _uiState.value = CoachUiState.Error(
                        "AI Coach returned an empty analysis.",
                        displayMessages.toList()
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach request timed out after fallback", e)
                _uiState.value = CoachUiState.Error(
                    "AI Coach timed out. Tap Retry to analyze again.",
                    displayMessages.toList()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach generation failed", e)
                _uiState.value = CoachUiState.Error(
                    e.localizedMessage ?: "AI Coach failed to respond.",
                    displayMessages.toList()
                )
            }
        }
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}

internal fun buildCoachMatchKey(telemetry: MatchTelemetry): String =
    "${telemetry.p1FighterId}_${telemetry.p2FighterId}_${telemetry.stageId}_${telemetry.p1Won}_${telemetry.totalMatchSeconds}_${telemetry.p1DamageDealt}_${telemetry.p1WhiffedAttacks}"

internal fun buildScoutKey(
    p1: FighterSpec,
    p2: FighterSpec,
    stage: StageSpec,
    difficulty: Difficulty,
    p1Record: FighterRecord? = null,
    headToHead: HeadToHeadRecord? = null
): String {
    val recPart = p1Record?.let { "${it.wins}-${it.losses}-${it.highestCombo}" } ?: "0-0-0"
    val h2hPart = headToHead?.let { "${it.wins}-${it.losses}" } ?: "0-0"
    return "${p1.id}_${p2.id}_${stage.id}_${difficulty.name}_${recPart}_${h2hPart}"
}

internal fun buildScoutingPrompt(
    p1: FighterSpec,
    p2: FighterSpec,
    stage: StageSpec,
    difficulty: Difficulty,
    p1Record: FighterRecord? = null,
    headToHead: HeadToHeadRecord? = null
): String = buildString {
    appendLine("Pre-Match Scouting Briefing for Aether Clash:")
    appendLine("- Player 1: ${p1.name} (${p1.style}, Special: ${p1.signatureSpecialName} - ${p1.signatureSpecialDesc}, Ultimate: ${p1.ultimateName}, Health ${p1.statHealth}/10, Power ${p1.statPower}/10, Speed ${p1.statSpeed}/10, Reach ${p1.statReach}/10)")
    appendLine("- Opponent CPU (${difficulty.label}): ${p2.name} (${p2.style}, Special: ${p2.signatureSpecialName} - ${p2.signatureSpecialDesc}, Health ${p2.statHealth}/10, Power ${p2.statPower}/10, Speed ${p2.statSpeed}/10, Reach ${p2.statReach}/10)")
    appendLine("- Arena: ${stage.name} (${stage.subtitle}) | Mechanic: ${stage.mechanic.description}")
    val careerTotal = (p1Record?.wins ?: 0) + (p1Record?.losses ?: 0)
    if (p1Record != null && careerTotal > 0) {
        appendLine("- Player 1 Career Record with ${p1.name}: ${p1Record.wins}W-${p1Record.losses}L (Best Combo: ${p1Record.highestCombo} hits)")
    }
    if (headToHead != null && headToHead.totalMatches > 0) {
        val trend = when {
            headToHead.losses > headToHead.wins -> "Player 1 is trailing — emphasize matchup adaptation and safer defense."
            headToHead.wins > headToHead.losses -> "Player 1 leads — highlight how to close out cleanly against ${p2.name}."
            else -> "Series is tied — spotlight the decisive edge."
        }
        appendLine("- Head-to-Head History (${p1.name} vs ${p2.name}): ${headToHead.wins}W-${headToHead.losses}L. $trend")
    }
    appendLine("Give a tight 3-bullet tactical gameplan: 1) Key Neutral/Spacing Rule, 2) How to Counter ${p2.name}'s ${p2.signatureSpecialName}, 3) How to Leverage ${stage.name}'s conditions or frame traps (Low Sweep / Anti-Air Launcher).")
}
