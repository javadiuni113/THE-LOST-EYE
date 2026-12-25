package com.example.game.story

enum class MabelMood(val statusHintFa: String, val statusHintEn: String) {
    WARM("میبل با آرامشی مرموز دنبالت نگاه می‌کند...", "Mabel watches over you with an eerie calm..."),
    NEUTRAL("نگاه تک‌چشم میبل بی‌حس و سنجشگر است.", "Mabel's single eye studies you without emotion."),
    DISTANT("میبل سکوت کرده؛ انگار چیزی را پنهان می‌کند.", "Mabel has gone quiet, as if hiding something."),
    UNSETTLING("صدای خش‌دار میبل ناپایدار و تهدیدآمیز شده است.", "Mabel's static voice sounds unstable and unsettling.");

    fun statusHint(isFa: Boolean): String = if (isFa) statusHintFa else statusHintEn
}

data class TrustChangeEvent(
    val reason: String,
    val delta: Int,
    val resultingScore: Int
)

/**
 * Internal trust metric (0..100, default 50).
 * Never exposed as a raw percentage on the gameplay HUD; reflected strictly through
 * Mabel's tone, reliability, and branching reactions.
 */
class TrustManager(initialScore: Int = DEFAULT_TRUST) {
    var score: Int = initialScore.coerceIn(MIN_TRUST, MAX_TRUST)
        private set

    private val _history = mutableListOf<TrustChangeEvent>()
    val history: List<TrustChangeEvent> get() = _history.toList()

    fun reset(newScore: Int = DEFAULT_TRUST) {
        score = newScore.coerceIn(MIN_TRUST, MAX_TRUST)
        _history.clear()
    }

    fun applyDelta(delta: Int, reason: String): Int {
        if (delta == 0) return score
        score = (score + delta).coerceIn(MIN_TRUST, MAX_TRUST)
        _history.add(TrustChangeEvent(reason = reason, delta = delta, resultingScore = score))
        return score
    }

    fun currentMood(): MabelMood = when {
        score >= 68 -> MabelMood.WARM
        score >= 45 -> MabelMood.NEUTRAL
        score >= 25 -> MabelMood.DISTANT
        else -> MabelMood.UNSETTLING
    }

    /**
     * Determines whether Mabel gives a helpful warning or an ambiguous/misleading whisper
     * when The Watcher draws near.
     */
    fun isWarningReliable(): Boolean = score >= 40

    companion object {
        const val MIN_TRUST = 0
        const val MAX_TRUST = 100
        const val DEFAULT_TRUST = 50
    }
}
