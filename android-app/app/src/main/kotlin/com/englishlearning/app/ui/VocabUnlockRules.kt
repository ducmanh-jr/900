package com.englishlearning.app.ui

import com.englishlearning.core.model.ToeicTopic

/**
 * Shared progressive unlock thresholds for the Vocabulary Roadmap Tree (Option B).
 *
 * Each threshold represents the minimum [unlockedVocabUnitMax] (0-based index, where 0 = Unit 1
 * unlocked, 1 = Unit 2 unlocked, etc.) required when [ToeicUiState.strictUnlockEnabled] is active.
 */
object VocabUnlockRules {
    const val REQ_TOPIC_MIN = 1
    const val REQ_CEFR_A1 = 1
    const val REQ_CEFR_A2 = 2
    const val REQ_CEFR_B1 = 4
    const val REQ_CEFR_B2 = 7
    const val REQ_CEFR_C1 = 10

    const val REQ_POS_NOUN = 1
    const val REQ_POS_VERB = 2
    const val REQ_POS_ADJ = 3
    const val REQ_POS_ADV = 4

    const val REQ_STUDIO_BASIC = 1
    const val REQ_COLLOCATIONS = 2
    const val REQ_PARAPHRASE = 3

    val orderedTopics: List<ToeicTopic> by lazy {
        ToeicTopic.entries.filter { it != ToeicTopic.ALL }
    }

    fun requiredUnitMaxForTopic(topicIndex: Int): Int {
        if (topicIndex < 0) return 0
        // Progressively unlock 2 topics per completed unit milestone: 1, 1, 2, 2, 3, 3, 4, 4
        return 1 + (topicIndex / 2)
    }

    fun requiredUnitMaxForTopic(topic: ToeicTopic): Int {
        if (topic == ToeicTopic.ALL) return 0
        val idx = orderedTopics.indexOf(topic)
        return if (idx >= 0) requiredUnitMaxForTopic(idx) else REQ_TOPIC_MIN
    }

    fun requiredUnitMaxForCefr(cefr: String?): Int = when (cefr?.uppercase()) {
        "A1", "A1-A2" -> REQ_CEFR_A1
        "A2" -> REQ_CEFR_A2
        "B1", "B1-B2" -> REQ_CEFR_B1
        "B2" -> REQ_CEFR_B2
        "C1" -> REQ_CEFR_C1
        else -> 0
    }

    fun requiredUnitMaxForPos(pos: String?): Int = when {
        pos.isNullOrBlank() -> 0
        pos.contains("noun", ignoreCase = true) -> REQ_POS_NOUN
        pos.contains("verb", ignoreCase = true) -> REQ_POS_VERB
        pos.contains("adj", ignoreCase = true) -> REQ_POS_ADJ
        pos.contains("adv", ignoreCase = true) -> REQ_POS_ADV
        else -> REQ_POS_NOUN
    }

    fun requiredUnitMaxForBranch(topic: ToeicTopic, cefr: String?, pos: String?): Int =
        maxOf(
            requiredUnitMaxForTopic(topic),
            requiredUnitMaxForCefr(cefr),
            requiredUnitMaxForPos(pos)
        )

    fun isUnlocked(
        strictUnlockEnabled: Boolean,
        unlockedUnitMax: Int,
        requiredUnitMax: Int
    ): Boolean = !strictUnlockEnabled || unlockedUnitMax >= requiredUnitMax

    fun lockHint(requiredUnitMax: Int): String = "Mở sau Unit $requiredUnitMax"

    fun lockToastMessage(requiredUnitMax: Int, featureLabel: String): String =
        "Hãy vượt qua Unit $requiredUnitMax (mở Unit ${requiredUnitMax + 1} bằng Kiểm tra hoặc Xu) để mở $featureLabel!"
}
