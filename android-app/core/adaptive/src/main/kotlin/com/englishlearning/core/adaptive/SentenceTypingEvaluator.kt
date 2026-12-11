package com.englishlearning.core.adaptive

import kotlin.math.roundToInt

/**
 * Word-level diff evaluator for Sentence Typing & Listening Dictation (inspired by AIO English).
 * Uses LCS alignment so skipped or inserted words do not shift subsequent words out of sync.
 */
object SentenceTypingEvaluator {

    enum class WordDiffStatus { EXACT, WRONG, MISSING }

    data class WordDiff(
        val expectedWord: String,
        val cleanWord: String,
        val typedWord: String?,
        val status: WordDiffStatus
    )

    data class TypingEvaluation(
        val passed: Boolean,
        val accuracyPercent: Int,
        val exactCount: Int,
        val totalWords: Int,
        val wordDiffs: List<WordDiff>
    )

    private val STRIP_PUNCT_REGEX = Regex("^[^a-zA-Z0-9']+|[^a-zA-Z0-9']+$")

    fun evaluate(expectedSentence: String, typedSentence: String): TypingEvaluation {
        val rawExpected = expectedSentence
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        if (rawExpected.isEmpty()) {
            return TypingEvaluation(
                passed = true,
                accuracyPercent = 100,
                exactCount = 0,
                totalWords = 0,
                wordDiffs = emptyList()
            )
        }

        val expectedClean = rawExpected.map { normalizeToken(it) }
        val typedTokens = typedSentence
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        val typedClean = typedTokens.map { normalizeToken(it) }

        val n = expectedClean.size
        val m = typedClean.size

        // LCS DP table
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (tokensEqual(expectedClean[i], typedClean[j])) {
                    1 + dp[i + 1][j + 1]
                } else {
                    maxOf(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        // Backtrack matched indices
        val matchedPairs = mutableListOf<Pair<Int, Int>>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            if (tokensEqual(expectedClean[i], typedClean[j])) {
                matchedPairs += i to j
                i++
                j++
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                i++
            } else {
                j++
            }
        }

        val diffs = MutableList<WordDiff?>(n) { null }
        var prevExp = -1
        var prevTyp = -1

        val anchors = matchedPairs + (n to m)
        for ((expIdx, typIdx) in anchors) {
            if (expIdx < n && typIdx < m) {
                diffs[expIdx] = WordDiff(
                    expectedWord = rawExpected[expIdx],
                    cleanWord = expectedClean[expIdx],
                    typedWord = typedTokens[typIdx],
                    status = WordDiffStatus.EXACT
                )
            }
            // Fill gap between (prevExp, expIdx) using unmatched typed words in (prevTyp, typIdx)
            val gapExp = (prevExp + 1) until expIdx
            val gapTyp = ((prevTyp + 1) until typIdx).toList()
            gapExp.forEachIndexed { offset, eIdx ->
                val tWord = gapTyp.getOrNull(offset)?.let { typedTokens[it] }
                diffs[eIdx] = WordDiff(
                    expectedWord = rawExpected[eIdx],
                    cleanWord = expectedClean[eIdx],
                    typedWord = tWord,
                    status = if (tWord != null) WordDiffStatus.WRONG else WordDiffStatus.MISSING
                )
            }
            prevExp = expIdx
            prevTyp = typIdx
        }

        val finalDiffs = diffs.filterNotNull()
        val exactCount = finalDiffs.count { it.status == WordDiffStatus.EXACT }
        val accuracy = ((exactCount.toDouble() / n) * 100.0).roundToInt()

        return TypingEvaluation(
            passed = accuracy >= 85,
            accuracyPercent = accuracy,
            exactCount = exactCount,
            totalWords = n,
            wordDiffs = finalDiffs
        )
    }

    /**
     * Reveals the next expected word from [expectedSentence] based on what the user already typed.
     */
    fun revealNextWordHint(expectedSentence: String, currentInput: String): String {
        val expectedWords = expectedSentence.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (expectedWords.isEmpty()) return currentInput

        val typedWords = currentInput.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        var prefixMatchCount = 0
        while (
            prefixMatchCount < expectedWords.size &&
            prefixMatchCount < typedWords.size &&
            tokensEqual(normalizeToken(expectedWords[prefixMatchCount]), normalizeToken(typedWords[prefixMatchCount]))
        ) {
            prefixMatchCount++
        }

        if (prefixMatchCount >= expectedWords.size) {
            return expectedWords.joinToString(" ")
        }

        val completedPrefix = expectedWords.take(prefixMatchCount + 1).joinToString(" ")
        return "$completedPrefix "
    }

    private fun normalizeToken(raw: String): String =
        raw.replace(STRIP_PUNCT_REGEX, "")
            .lowercase()
            .replace("\u2019", "'")

    private fun tokensEqual(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return a == b
    }
}
