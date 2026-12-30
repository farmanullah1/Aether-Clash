package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.Difficulty
import com.example.model.FighterCatalog
import com.example.model.FighterRecord
import com.example.model.FighterSpec
import com.example.model.HeadToHeadRecord
import com.example.model.MatchDeltaSummary
import com.example.model.MatchTelemetry
import com.example.model.StageCatalog
import com.example.model.StageSpec
import com.example.model.HighlightRecapUiState
import com.example.model.MatchHighlightCard
import com.example.model.MatchupScoutingCard
import com.example.model.TrainingDrillPrescription
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import org.json.JSONObject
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
    data class Success(val text: String, val card: MatchupScoutingCard? = null) : ScoutingUiState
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
    private val scoutCache = LinkedHashMap<String, MatchupScoutingCard>(12, 0.75f, true)

    private val scoutingCardSchema = Schema.obj(
        mapOf(
            "winCondition" to Schema.string("Concise 1-sentence primary win condition"),
            "keyPunish" to Schema.string("Specific attack or habit to punish"),
            "dangerRange" to Schema.string("Compact range warning e.g. Mid-Screen (2.5m-4.0m)"),
            "recommendedStriker" to Schema.string("Suggested assist archetype or fighter name"),
            "openingTip" to Schema.string("Actionable round-start tip under 18 words")
        )
    )

    private fun createScoutingCardModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scoutingCardSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the Aether Clash Tactical Scouting Analyst. " +
                        "Return crisp, factual pre-fight matchup advice grounded in the fighters' stats, specials, and stage."
                )
            }
        )

    private val scoutPrimaryModel by lazy {
        createScoutingCardModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val scoutFallbackModel by lazy {
        createScoutingCardModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientScoutingError(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(msg) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "deadline exceeded").any { it in msg }
        }
        return false
    }

    private val highlightRecapSchema = Schema.obj(
        mapOf(
            "highlights" to Schema.array(
                Schema.obj(
                    mapOf(
                        "phaseLabel" to Schema.string("Short uppercase phase label such as OPENING READ, TURNING POINT, or FINISHER"),
                        "timestampLabel" to Schema.string("Compact estimated timestamp such as 0:12 or 0:44"),
                        "headline" to Schema.string("Punchy play-by-play headline under 8 words"),
                        "detail" to Schema.string("One concrete sentence citing exact telemetry numbers")
                    )
                ),
                description = "Exactly 3 chronological match highlight recap cards"
            )
        )
    )

    private fun createRecapModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = highlightRecapSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the Aether Clash Ringside Play-by-Play Commentator. " +
                        "Produce exactly 3 exciting, factual highlight recap cards (OPENING READ, TURNING POINT, FINISHER) " +
                        "strictly grounded in the provided MatchTelemetry JSON fields."
                )
            }
        )

    private val recapPrimaryModel by lazy {
        createRecapModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val recapFallbackModel by lazy {
        createRecapModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _highlightRecapState = MutableStateFlow<HighlightRecapUiState>(HighlightRecapUiState.Idle)
    val highlightRecapState: StateFlow<HighlightRecapUiState> = _highlightRecapState.asStateFlow()
    private var activeRecapJob: Job? = null

    fun resetSession() {
        activeCoachJob?.cancel()
        activeRecapJob?.cancel()
        history.clear()
        displayMessages.clear()
        lastAnalyzedMatchKey = null
        lastTelemetrySnapshot = null
        priorMatchTelemetry = null
        _uiState.value = CoachUiState.Idle
        _highlightRecapState.value = HighlightRecapUiState.Idle
    }

    fun generateHighlightRecap(telemetry: MatchTelemetry) {
        activeRecapJob?.cancel()
        _highlightRecapState.value = HighlightRecapUiState.Loading
        val p1 = FighterCatalog.byId(telemetry.p1FighterId)
        val p2 = FighterCatalog.byId(telemetry.p2FighterId)
        val stage = StageCatalog.byId(telemetry.stageId)
        val prompt = buildString {
            appendLine("Generate 3 play-by-play highlight recap cards for this Aether Clash match:")
            appendLine("P1: ${p1.name} vs P2: ${p2.name} on ${stage.name} (${telemetry.gameMode.label}, ${telemetry.difficulty.label})")
            appendLine("Outcome: ${if (telemetry.p1Won) "P1 WIN" else "P2 WIN"} (${telemetry.p1RoundsWon}-${telemetry.p2RoundsWon}) in ${telemetry.totalMatchSeconds}s")
            appendLine("Damage Dealt: P1 ${telemetry.p1DamageDealt.toInt()} | P2 ${telemetry.p2DamageDealt.toInt()}")
            appendLine("Max Combo: ${telemetry.p1MaxCombo} hits | Lights: ${telemetry.p1LightHits} | Heavies: ${telemetry.p1HeavyHits}")
            appendLine("Specials: ${telemetry.p1SpecialsHit}/${telemetry.p1SpecialsUsed} hit | Grabs: ${telemetry.p1GrabsLanded} | Ultimates: ${telemetry.p1UltimatesUsed}")
            appendLine("Blocks: ${telemetry.p1BlocksSucceeded} | Perfect Blocks: ${telemetry.p1PerfectBlocks} | Whiffs: ${telemetry.p1WhiffedAttacks}")
        }
        activeRecapJob = viewModelScope.launch {
            try {
                val rawJson = try {
                    withTimeout(25_000L) {
                        val sb = StringBuilder()
                        recapPrimaryModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { sb.append(it) }
                        }
                        sb.toString()
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Recap primary timed out; falling back", e)
                    withTimeout(35_000L) {
                        val sb = StringBuilder()
                        recapFallbackModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { sb.append(it) }
                        }
                        sb.toString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Recap primary failed; falling back", e)
                    withTimeout(35_000L) {
                        val sb = StringBuilder()
                        recapFallbackModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { sb.append(it) }
                        }
                        sb.toString()
                    }
                }
                val parsed = parseHighlightRecapJson(rawJson)
                if (parsed.isEmpty()) {
                    _highlightRecapState.value = HighlightRecapUiState.Error("Highlight recap returned no cards. Tap Retry.")
                } else {
                    _highlightRecapState.value = HighlightRecapUiState.Success(parsed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Highlight recap timed out", e)
                _highlightRecapState.value = HighlightRecapUiState.Error("Highlight recap timed out. Check connection and retry.")
            } catch (e: Exception) {
                Log.e(TAG, "Highlight recap failed", e)
                _highlightRecapState.value = HighlightRecapUiState.Error(e.message ?: "Unable to generate highlight recap right now.")
            }
        }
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
        scoutCache[scoutKey]?.let { cached ->
            activeScoutJob?.cancel()
            lastScoutKey = scoutKey
            _scoutingState.value = ScoutingUiState.Success(
                text = "${cached.winCondition}\n• ${cached.keyPunish}\n• ${cached.openingTip}",
                card = cached
            )
            return
        }
        lastScoutKey = scoutKey
        activeScoutJob?.cancel()
        activeScoutJob = viewModelScope.launch {
            _scoutingState.value = ScoutingUiState.Loading
            val prompt = buildScoutingPrompt(p1, p2, stage, difficulty, p1Record, headToHead)
            try {
                val rawJson = try {
                    withTimeout(25_000L) {
                        val sb = StringBuilder()
                        scoutPrimaryModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { delta ->
                                if (delta.isNotEmpty()) sb.append(delta)
                            }
                        }
                        sb.toString()
                    }
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Scouting primary timed out; falling back", e)
                    withTimeout(35_000L) {
                        val sb = StringBuilder()
                        scoutFallbackModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { delta ->
                                if (delta.isNotEmpty()) sb.append(delta)
                            }
                        }
                        sb.toString()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientScoutingError(e)) throw e
                    Log.w(TAG, "Scouting primary hit transient error; falling back", e)
                    withTimeout(35_000L) {
                        val sb = StringBuilder()
                        scoutFallbackModel.generateContentStream(prompt).collect { chunk ->
                            chunk.text?.let { delta ->
                                if (delta.isNotEmpty()) sb.append(delta)
                            }
                        }
                        sb.toString()
                    }
                }
                val card = parseMatchupScoutingCardJson(rawJson)
                if (card != null) {
                    scoutCache[scoutKey] = card
                    if (scoutCache.size > 12) {
                        val eldest = scoutCache.entries.iterator().next().key
                        scoutCache.remove(eldest)
                    }
                    _scoutingState.value = ScoutingUiState.Success(
                        text = "${card.winCondition}\n• ${card.keyPunish}\n• ${card.openingTip}",
                        card = card
                    )
                } else {
                    _scoutingState.value = ScoutingUiState.Error("Scouting tip card returned empty. Tap Retry.")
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
                val delta = MatchDeltaSummary.compute(telemetry, prev)
                val prevSwings = prev.p1LightHits + prev.p1HeavyHits + prev.p1SpecialsHit + prev.p1WhiffedAttacks
                val prevWhiffPct = if (prevSwings > 0) ((prev.p1WhiffedAttacks * 100f) / prevSwings).toInt() else 0
                appendLine("- PRIOR REMATCH BASELINE for comparison: ${if (prev.p1Won) "WIN" else "LOSS"} vs ${FighterCatalog.byId(prev.p2FighterId).name}, Damage ${prev.p1DamageDealt.toInt()}, Max Combo ${prev.p1MaxCombo}, Parries ${prev.p1PerfectBlocks}, Whiff Rate $prevWhiffPct%.")
                appendLine("- COMPUTED MATCH DELTA: DMG ${if (delta.damageDelta >= 0) "+" else ""}${delta.damageDelta}, Max Combo ${if (delta.maxComboDelta >= 0) "+" else ""}${delta.maxComboDelta}, Parries ${if (delta.perfectBlockDelta >= 0) "+" else ""}${delta.perfectBlockDelta}, Whiff Rate ${if (delta.whiffRateDeltaPct >= 0) "+" else ""}${delta.whiffRateDeltaPct}%, Specials Hit ${if (delta.specialHitDelta >= 0) "+" else ""}${delta.specialHitDelta}.")
                appendLine("  Explicitly compare Player 1's habit changes since that prior match.")
            }
            val drill = TrainingDrillPrescription.recommend(telemetry)
            appendLine("- RECOMMENDED TRAINING DRILL: ${drill.label} (${drill.preset.name}) — ${drill.reason}. Mention this drill in Section 3.")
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

internal fun parseHighlightRecapJson(rawJson: String): List<MatchHighlightCard> {
    val root = JSONObject(rawJson.trim())
    val arr = root.optJSONArray("highlights") ?: return emptyList()
    val result = ArrayList<MatchHighlightCard>(arr.length())
    for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val phase = obj.optString("phaseLabel").trim()
        val ts = obj.optString("timestampLabel").trim()
        val head = obj.optString("headline").trim()
        val det = obj.optString("detail").trim()
        if (head.isNotEmpty() && det.isNotEmpty()) {
            result.add(
                MatchHighlightCard(
                    phaseLabel = phase.ifBlank { "HIGHLIGHT ${i + 1}" },
                    timestampLabel = ts.ifBlank { "--:--" },
                    headline = head,
                    detail = det
                )
            )
        }
    }
    return result
}

internal fun parseMatchupScoutingCardJson(rawJson: String): MatchupScoutingCard? {
    val trimmed = rawJson.trim()
    if (trimmed.isEmpty()) return null
    val obj = JSONObject(trimmed)
    val win = obj.optString("winCondition").trim()
    val punish = obj.optString("keyPunish").trim()
    val range = obj.optString("dangerRange").trim()
    val striker = obj.optString("recommendedStriker").trim()
    val tip = obj.optString("openingTip").trim()
    if (win.isEmpty() && punish.isEmpty()) return null
    return MatchupScoutingCard(
        winCondition = win.ifBlank { "Control center spacing and punish unsafe approaches." },
        keyPunish = punish.ifBlank { "Watch recovery frames on heavy specials." },
        dangerRange = range.ifBlank { "Mid-Range" },
        recommendedStriker = striker.ifBlank { "Balanced Striker" },
        openingTip = tip.ifBlank { "Check opponent's round-start option with a fast jab or guard." }
    )
}

