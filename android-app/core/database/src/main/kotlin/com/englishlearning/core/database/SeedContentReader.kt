package com.englishlearning.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.englishlearning.core.model.ExerciseItem
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.LessonSummary
import com.englishlearning.core.model.ParaphrasePair
import com.englishlearning.core.model.TacticalCard
import com.englishlearning.core.model.ToeicCollocation
import com.englishlearning.core.model.ToeicPart
import com.englishlearning.core.model.ToeicQuestion
import com.englishlearning.core.model.WordItem
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class LicenseAttribution(
    val sourceName: String,
    val licenseIdentifier: String,
    val attributionText: String,
    val sourceUrl: String
)

data class SentencePairItem(
    val id: Int,
    val enText: String,
    val viText: String,
    val wordCount: Int,
    val difficulty: String
)

/**
 * Opens seed_content.db in read-only mode (refreshes from assets if asset size changes).
 */
@Singleton
class SeedContentReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dbFile: File by lazy {
        val target = File(context.filesDir, "seed_content.db")
        val assetBytes = context.assets.open("seed_content.db").use { it.readBytes() }
        if (!target.exists() || target.length().toInt() != assetBytes.size) {
            target.writeBytes(assetBytes)
        }
        target
    }

    private fun openReadOnly(): SQLiteDatabase =
        SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)

    private fun parseTags(raw: String?): List<String> =
        (raw ?: "")
            .removePrefix("[")
            .removeSuffix("]")
            .split(",")
            .map { it.trim().removeSurrounding("\"") }
            .filter { it.isNotEmpty() }

    private fun parseJsonStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.optString(idx) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getAllWords(limit: Int = 5000): List<WordItem> {
        val result = mutableListOf<WordItem>()
        openReadOnly().use { db ->
            val sql = """
                SELECT w.id, w.lemma, w.pos, w.cefr_level, w.ipa_us, w.ipa_uk, w.topic_tags,
                       COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'vi' LIMIT 1), ''),
                       COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'en' LIMIT 1), ''),
                       COALESCE((SELECT en_text FROM examples e WHERE e.word_id = w.id LIMIT 1), ''),
                       COALESCE((SELECT vi_text FROM examples e WHERE e.word_id = w.id LIMIT 1), ''),
                       w.image_path
                FROM words w
                ORDER BY w.frequency_rank ASC
                LIMIT ?
            """.trimIndent()
            db.rawQuery(sql, arrayOf(limit.toString())).use { cursor ->
                while (cursor.moveToNext()) {
                    result += WordItem(
                        id = cursor.getString(0),
                        lemma = cursor.getString(1),
                        pos = cursor.getString(2),
                        cefrLevel = cursor.getString(3),
                        ipaUs = cursor.getString(4),
                        ipaUk = cursor.getString(5),
                        topicTags = parseTags(cursor.getString(6)),
                        viMeaning = cursor.getString(7),
                        enMeaning = cursor.getString(8),
                        exampleEn = cursor.getString(9),
                        exampleVi = cursor.getString(10),
                        imagePath = cursor.getString(11) ?: ""
                    )
                }
            }
        }
        return result
    }

    /**
     * Looks up a tapped word (handling common inflections like -s/-es/-ed/-ing/-ly) offline.
     */
    fun lookupWordBySurface(rawSurface: String): WordItem? {
        val clean = rawSurface.lowercase().replace(Regex("[^a-z'-]"), "").trim('\'', '-')
        if (clean.length < 2) return null
        val suffixCandidates = linkedSetOf<String>().apply {
            if (clean.endsWith("ies") && clean.length > 4) add(clean.dropLast(3) + "y")
            if (clean.endsWith("es") && clean.length > 3) add(clean.dropLast(2))
            if (clean.endsWith("s") && clean.length > 3) add(clean.dropLast(1))
            if (clean.endsWith("ied") && clean.length > 4) add(clean.dropLast(3) + "y")
            if (clean.endsWith("ed") && clean.length > 3) {
                add(clean.dropLast(2))
                add(clean.dropLast(1))
            }
            if (clean.endsWith("ing") && clean.length > 4) {
                add(clean.dropLast(3))
                add(clean.dropLast(3) + "e")
            }
            if (clean.endsWith("ly") && clean.length > 4) add(clean.dropLast(2))
        }

        openReadOnly().use { db ->
            // 1. Check Openjam 16,735 inflected & irregular word_forms first (before heuristic stripping)
            val orderedCandidates = linkedSetOf(clean)
            try {
                db.rawQuery("SELECT lemma FROM word_forms WHERE form = ?", arrayOf(clean)).use { wfCursor ->
                    while (wfCursor.moveToNext()) {
                        val baseLemma = wfCursor.getString(0)
                        if (baseLemma.isNotBlank()) orderedCandidates.add(baseLemma.lowercase())
                    }
                }
            } catch (_: Exception) {
            }
            orderedCandidates.addAll(suffixCandidates)

            for (cand in orderedCandidates) {
                val sql = """
                    SELECT w.id, w.lemma, w.pos, w.cefr_level, w.ipa_us, w.ipa_uk, w.topic_tags,
                           COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'vi' LIMIT 1), ''),
                           COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'en' LIMIT 1), ''),
                           COALESCE((SELECT en_text FROM examples e WHERE e.word_id = w.id LIMIT 1), ''),
                           COALESCE((SELECT vi_text FROM examples e WHERE e.word_id = w.id LIMIT 1), ''),
                           w.image_path
                    FROM words w
                    WHERE LOWER(w.lemma) = ?
                    ORDER BY w.frequency_rank ASC
                    LIMIT 1
                """.trimIndent()
                db.rawQuery(sql, arrayOf(cand)).use { cursor ->
                    if (cursor.moveToFirst()) {
                        return WordItem(
                            id = cursor.getString(0),
                            lemma = cursor.getString(1),
                            pos = cursor.getString(2),
                            cefrLevel = cursor.getString(3),
                            ipaUs = cursor.getString(4),
                            ipaUk = cursor.getString(5),
                            topicTags = parseTags(cursor.getString(6)),
                            viMeaning = cursor.getString(7),
                            enMeaning = cursor.getString(8),
                            exampleEn = cursor.getString(9),
                            exampleVi = cursor.getString(10),
                            imagePath = cursor.getString(11) ?: ""
                        )
                    }
                }
            }
        }
        return null
    }

    fun getAllToeicQuestions(): List<ToeicQuestion> {
        val result = mutableListOf<ToeicQuestion>()
        openReadOnly().use { db ->
            val sql = """
                SELECT id, part, difficulty, group_id, skill_tag, literacy_skill, prompt, passage,
                       audio_text, image_asset, options_json, correct_index, evidence,
                       evidence_location, explanation_vi, tactic_hint, tags_json
                FROM toeic_questions
                ORDER BY part ASC, group_id ASC, id ASC
            """.trimIndent()
            db.rawQuery(sql, null).use { cursor ->
                while (cursor.moveToNext()) {
                    result += ToeicQuestion(
                        id = cursor.getString(0),
                        part = ToeicPart.fromCode(cursor.getString(1)),
                        difficulty = cursor.getString(2),
                        groupId = cursor.getString(3),
                        skillTag = cursor.getString(4),
                        literacySkill = cursor.getString(5),
                        prompt = cursor.getString(6),
                        passage = cursor.getString(7),
                        audioText = cursor.getString(8),
                        imageAsset = cursor.getString(9),
                        options = parseJsonStringList(cursor.getString(10)),
                        correctIndex = cursor.getInt(11),
                        evidence = cursor.getString(12),
                        evidenceLocation = cursor.getString(13),
                        explanationVi = cursor.getString(14),
                        tacticHint = cursor.getString(15),
                        tags = parseJsonStringList(cursor.getString(16))
                    )
                }
            }
        }
        return result
    }

    fun getParaphrases(): List<ParaphrasePair> {
        val result = mutableListOf<ParaphrasePair>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, term_a, term_b, vi_meaning, part_focus, example_a, example_b FROM paraphrases ORDER BY id ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result += ParaphrasePair(
                        id = cursor.getString(0),
                        termA = cursor.getString(1),
                        termB = cursor.getString(2),
                        viMeaning = cursor.getString(3),
                        partFocus = cursor.getString(4),
                        exampleA = cursor.getString(5),
                        exampleB = cursor.getString(6)
                    )
                }
            }
        }
        return result
    }

    fun getGrammarGuides(): List<GrammarGuide> {
        val result = mutableListOf<GrammarGuide>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, title, level, parts, summary, formula, example_en, example_vi, pitfall, tags FROM grammar_guides",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result += GrammarGuide(
                        id = cursor.getString(0),
                        title = cursor.getString(1),
                        level = cursor.getString(2),
                        parts = cursor.getString(3),
                        summary = cursor.getString(4),
                        formula = cursor.getString(5),
                        exampleEn = cursor.getString(6),
                        exampleVi = cursor.getString(7),
                        pitfall = cursor.getString(8),
                        tags = cursor.getString(9).split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    )
                }
            }
        }
        return result
    }

    fun getCollocations(): List<ToeicCollocation> {
        val result = mutableListOf<ToeicCollocation>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, phrase, vi_meaning, category, pattern, parts, example_en FROM collocations ORDER BY id ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result += ToeicCollocation(
                        id = cursor.getString(0),
                        phrase = cursor.getString(1),
                        viMeaning = cursor.getString(2),
                        category = cursor.getString(3),
                        pattern = cursor.getString(4),
                        parts = cursor.getString(5),
                        exampleEn = cursor.getString(6)
                    )
                }
            }
        }
        return result
    }

    fun getTacticalCards(): List<TacticalCard> {
        val result = mutableListOf<TacticalCard>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, category, title, rule_vi, example_en FROM tactical_cards ORDER BY id ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result += TacticalCard(
                        id = cursor.getString(0),
                        category = cursor.getString(1),
                        title = cursor.getString(2),
                        ruleVi = cursor.getString(3),
                        exampleEn = cursor.getString(4)
                    )
                }
            }
        }
        return result
    }

    fun getLessons(): List<LessonSummary> {
        val result = mutableListOf<LessonSummary>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, topic_id, title, level, estimated_minutes FROM lessons ORDER BY order_index ASC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result += LessonSummary(
                        id = cursor.getString(0),
                        topicId = cursor.getString(1),
                        title = cursor.getString(2),
                        level = cursor.getString(3),
                        estimatedMinutes = cursor.getInt(4)
                    )
                }
            }
        }
        return result
    }

    fun getExercisesForLesson(lessonId: String): List<ExerciseItem> {
        val result = mutableListOf<ExerciseItem>()
        openReadOnly().use { db ->
            db.rawQuery(
                "SELECT id, lesson_id, type, prompt_json, answer_json FROM exercises WHERE lesson_id = ?",
                arrayOf(lessonId)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val promptJson = JSONObject(cursor.getString(3))
                    val answerJson = JSONObject(cursor.getString(4))

                    val question = promptJson.optString("question")
                        .ifBlank { promptJson.optString("sentence") }
                    val audioText = promptJson.optString("audio_text").takeIf { it.isNotBlank() }

                    val options = mutableListOf<String>()
                    answerJson.optJSONArray("options")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            options += arr.optString(i)
                        }
                    }

                    val accepted = mutableListOf<String>()
                    answerJson.optJSONArray("accepted")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            accepted += arr.optString(i)
                        }
                    }

                    result += ExerciseItem(
                        id = cursor.getString(0),
                        lessonId = cursor.getString(1),
                        type = cursor.getString(2),
                        question = question,
                        audioText = audioText,
                        options = options,
                        correctIndex = answerJson.optInt("correct_index", 0),
                        acceptedAnswers = accepted
                    )
                }
            }
        }
        return result
    }

    fun getWordFamily(lemma: String): List<Pair<String, String>> {
        val clean = lemma.trim().lowercase()
        if (clean.isBlank()) return emptyList()
        val forms = mutableListOf<Pair<String, String>>()
        try {
            openReadOnly().use { db ->
                db.rawQuery(
                    "SELECT DISTINCT form, form_type FROM word_forms WHERE LOWER(lemma) = ? ORDER BY form_type ASC, form ASC LIMIT 12",
                    arrayOf(clean)
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val f = cursor.getString(0).orEmpty()
                        val t = cursor.getString(1).orEmpty()
                        if (f.isNotBlank() && !f.equals(clean, ignoreCase = true)) {
                            forms += f to t
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return forms
    }

    fun searchWordIdsFts(rawQuery: String): Set<String> {
        val token = rawQuery.trim().lowercase().replace(Regex("[^a-z0-9_ ]"), " ").trim()
        if (token.length < 2) return emptySet()
        val matchExpr = token.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ") { "$it*" }
        if (matchExpr.isBlank()) return emptySet()
        val ids = mutableSetOf<String>()
        try {
            openReadOnly().use { db ->
                db.rawQuery("SELECT word_id FROM words_fts WHERE words_fts MATCH ? LIMIT 500", arrayOf(matchExpr)).use { cursor ->
                    while (cursor.moveToNext()) {
                        ids += cursor.getString(0)
                    }
                }
            }
        } catch (_: Exception) {
        }
        return ids
    }

    fun getOpenDataAttributions(): List<LicenseAttribution> {
        val list = mutableListOf<LicenseAttribution>()
        openReadOnly().use { db ->
            val sql = """
                SELECT s.name, l.identifier, s.attribution_text, l.source_url
                FROM content_sources s
                JOIN licenses l ON s.license_id = l.id
                ORDER BY s.name ASC
            """.trimIndent()
            db.rawQuery(sql, null).use { cursor ->
                while (cursor.moveToNext()) {
                    list += LicenseAttribution(
                        sourceName = cursor.getString(0),
                        licenseIdentifier = cursor.getString(1),
                        attributionText = cursor.getString(2),
                        sourceUrl = cursor.getString(3)
                    )
                }
            }
        }
        return list
    }

    fun getRandomSentencePairs(difficulty: String? = null, limit: Int = 10): List<SentencePairItem> {
        val list = mutableListOf<SentencePairItem>()
        try {
            openReadOnly().use { db ->
                val sql = if (difficulty.isNullOrBlank()) {
                    "SELECT id, en_text, vi_text, word_count, difficulty FROM sentence_pairs ORDER BY RANDOM() LIMIT ?"
                } else {
                    "SELECT id, en_text, vi_text, word_count, difficulty FROM sentence_pairs WHERE difficulty = ? ORDER BY RANDOM() LIMIT ?"
                }
                val args = if (difficulty.isNullOrBlank()) arrayOf(limit.toString()) else arrayOf(difficulty, limit.toString())
                db.rawQuery(sql, args).use { cursor ->
                    while (cursor.moveToNext()) {
                        list += SentencePairItem(
                            id = cursor.getInt(0),
                            enText = cursor.getString(1),
                            viText = cursor.getString(2),
                            wordCount = cursor.getInt(3),
                            difficulty = cursor.getString(4)
                        )
                    }
                }
            }
        } catch (_: Exception) {
        }
        return list
    }
}
