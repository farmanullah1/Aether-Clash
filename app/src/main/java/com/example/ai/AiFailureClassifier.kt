package com.example.ai

import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import java.util.Locale

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val NOT_FOUND_HTTP_STATUS_REGEX = Regex("\\b404\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

internal fun isTransientServerMessage(
    rawMessage: String?,
    treatNotFoundAsNonTransient: Boolean = true
): Boolean {
    val message = rawMessage.orEmpty().lowercase(Locale.US)
    if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
    }
    if (treatNotFoundAsNonTransient && NOT_FOUND_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
    }
    return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
}

internal fun isTransientAiFailure(
    e: Exception,
    treatNotFoundAsNonTransient: Boolean = true
): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
    if (e is ServerException) {
        return isTransientServerMessage(
            rawMessage = e.message,
            treatNotFoundAsNonTransient = treatNotFoundAsNonTransient
        )
    }
    return false
}
