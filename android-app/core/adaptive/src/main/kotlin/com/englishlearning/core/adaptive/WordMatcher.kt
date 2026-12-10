package com.englishlearning.core.adaptive

import kotlin.math.abs

/**
 * Position-independent fuzzy word matcher for Shadowing & Speaking practice.
 * Evaluates spoken STT transcription against an expected TOEIC sentence without
 * cascading failures when a single word is missed.
 */
object WordMatcher {

    data class MatchResult(
        val passed: Boolean,
        val accuracyPercent: Int,
        val origWords: List<String>,
        val origMatched: BooleanArray
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is MatchResult) return false
            return passed == other.passed &&
                accuracyPercent == other.accuracyPercent &&
                origWords == other.origWords &&
                origMatched.contentEquals(other.origMatched)
        }

        override fun hashCode(): Int {
            var res = passed.hashCode()
            res = 31 * res + accuracyPercent
            res = 31 * res + origWords.hashCode()
            res = 31 * res + origMatched.contentHashCode()
            return res
        }
    }

    private val NON_WORD_REGEX = Regex("[^a-z0-9\\s']")
    private val FILLERS = setOf("um", "uh", "er", "erm", "hmm", "ah")
    private val ALTERNATES = setOf(
        "were" to "was", "was" to "were",
        "gotten" to "got", "got" to "gotten",
        "to" to "too", "too" to "to",
        "to" to "two", "two" to "to",
        "im" to "i'm", "i'm" to "im"
    )

    fun match(expected: String, spoken: String): MatchResult {
        val orig = normalize(expected)
        val trans = normalize(spoken)
        if (orig.isEmpty()) {
            return MatchResult(true, 100, emptyList(), BooleanArray(0))
        }
        if (trans.isEmpty()) {
            return MatchResult(false, 0, orig, BooleanArray(orig.size))
        }

        val origMatched = BooleanArray(orig.size)
        val transUsed = BooleanArray(trans.size)
        for (i in orig.indices) {
            for (j in trans.indices) {
                if (!transUsed[j] && fuzzyEqual(orig[i], trans[j])) {
                    origMatched[i] = true
                    transUsed[j] = true
                    break
                }
            }
        }
        val matchedCount = origMatched.count { it }
        val pct = (matchedCount * 100) / orig.size
        return MatchResult(
            passed = pct >= 80,
            accuracyPercent = pct,
            origWords = orig,
            origMatched = origMatched
        )
    }

    private fun fuzzyEqual(a: String, b: String): Boolean {
        if (a == b) return true
        if ((a to b) in ALTERNATES) return true
        val maxLen = maxOf(a.length, b.length)
        val threshold = when {
            maxLen <= 3 -> 0
            maxLen <= 5 -> 1
            else -> 2
        }
        if (threshold == 0 || abs(a.length - b.length) > threshold) return false
        return levenshtein(a, b) <= threshold
    }

    private fun levenshtein(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }

    private fun normalize(text: String): List<String> =
        text.lowercase()
            .replace(NON_WORD_REGEX, " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in FILLERS }
}
