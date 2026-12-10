package com.englishlearning.core.adaptive

import kotlin.math.abs
import kotlin.math.max

/**
 * Order-aware fuzzy word matcher for Shadowing & Pronunciation practice.
 * Evaluates spoken STT transcription against an expected TOEIC sentence, allowing
 * brief filler words and minor phonetic variants while penalizing scrambled word order
 * or excessive hallucinated insertions.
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
    private val CONTRACTION_EXPANSIONS = mapOf(
        "i'm" to "i am",
        "im" to "i am",
        "you're" to "you are",
        "we're" to "we are",
        "they're" to "they are",
        "it's" to "it is",
        "that's" to "that is",
        "don't" to "do not",
        "doesn't" to "does not",
        "didn't" to "did not",
        "won't" to "will not",
        "can't" to "cannot",
        "couldn't" to "could not",
        "shouldn't" to "should not",
        "haven't" to "have not",
        "hasn't" to "has not",
        "we'll" to "we will",
        "i'll" to "i will"
    )
    private val ALTERNATES = setOf(
        "to" to "too", "too" to "to",
        "to" to "two", "two" to "to",
        "for" to "four", "four" to "for",
        "there" to "their", "their" to "there",
        "our" to "hour", "hour" to "our",
        "gotten" to "got", "got" to "gotten",
        "cannot" to "can",
        "e-mail" to "email", "email" to "e-mail"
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
        val matchedTransIndices = mutableListOf<Int>()
        val transUsed = BooleanArray(trans.size)

        // Track forward position cursor so in-order matches are preferred
        var searchStart = 0
        for (i in orig.indices) {
            var foundIdx = -1
            for (j in searchStart until trans.size) {
                if (!transUsed[j] && fuzzyEqual(orig[i], trans[j])) {
                    foundIdx = j
                    break
                }
            }
            if (foundIdx < 0) {
                for (j in 0 until searchStart) {
                    if (!transUsed[j] && fuzzyEqual(orig[i], trans[j])) {
                        foundIdx = j
                        break
                    }
                }
            }
            if (foundIdx >= 0) {
                origMatched[i] = true
                transUsed[foundIdx] = true
                matchedTransIndices += foundIdx
                searchStart = (foundIdx + 1).coerceAtMost(trans.size)
            }
        }

        val matchedCount = origMatched.count { it }
        val recallScore = matchedCount.toDouble() / orig.size

        // Measure relative order consistency (Longest Increasing Subsequence of matched positions)
        val orderFactor = if (matchedTransIndices.size <= 1) {
            1.0
        } else {
            val lis = longestIncreasingSubsequenceLength(matchedTransIndices)
            0.55 + 0.45 * (lis.toDouble() / matchedTransIndices.size)
        }

        // Penalize heavy hallucinated/unrelated extra words when spoken >> expected
        val extraWords = (trans.size - orig.size).coerceAtLeast(0)
        val extraPenalty = if (extraWords > max(2, orig.size / 2)) {
            ((extraWords - orig.size / 2) * 0.05).coerceAtMost(0.25)
        } else {
            0.0
        }

        val pct = (((recallScore * orderFactor) - extraPenalty) * 100.0)
            .toInt()
            .coerceIn(0, 100)

        return MatchResult(
            passed = pct >= 80,
            accuracyPercent = pct,
            origWords = orig,
            origMatched = origMatched
        )
    }

    private fun longestIncreasingSubsequenceLength(nums: List<Int>): Int {
        val tails = mutableListOf<Int>()
        for (n in nums) {
            val pos = tails.binarySearch(n).let { if (it < 0) -(it + 1) else it }
            if (pos == tails.size) tails.add(n) else tails[pos] = n
        }
        return tails.size
    }

    private fun fuzzyEqual(a: String, b: String): Boolean {
        if (a == b) return true
        if ((a to b) in ALTERNATES) return true
        // Simple plural inflection tolerance (e.g., reservation vs reservations)
        if ((a + "s") == b || (b + "s") == a) return true
        val maxLen = maxOf(a.length, b.length)
        val threshold = when {
            maxLen <= 3 -> 0
            maxLen <= 7 -> 1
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

    private fun normalize(text: String): List<String> {
        val tokens = text.lowercase()
            .replace(NON_WORD_REGEX, " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in FILLERS }

        val expanded = mutableListOf<String>()
        for (tok in tokens) {
            val exp = CONTRACTION_EXPANSIONS[tok]
            if (exp != null) {
                expanded += exp.split(' ')
            } else {
                expanded += tok.trim('\'')
            }
        }
        return expanded.filter { it.isNotBlank() }
    }
}
