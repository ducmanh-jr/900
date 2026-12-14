package com.englishlearning.app.ai

import com.englishlearning.core.database.LearningRepository
import com.englishlearning.core.model.AdaptiveDashboard
import com.englishlearning.core.model.GrammarGuide
import com.englishlearning.core.model.ParaphrasePair
import com.englishlearning.core.model.TacticalCard
import com.englishlearning.core.model.ToeicCollocation
import com.englishlearning.core.model.WordItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

enum class TutorMode(val id: String, val labelVi: String, val hintVi: String) {
    CHAT("chat", "Gia sư", "Hỏi từ vựng, ngữ pháp, dịch câu hoặc TOEIC..."),
    GRAMMAR_CHECK("grammar_check", "Sửa câu", "Nhập câu tiếng Anh để sửa lỗi & nâng band..."),
    SENTENCE_ANALYZER("analyze", "Phân tích", "Dán câu tiếng Anh để phân tích cấu trúc & từ loại..."),
    ROLEPLAY("roleplay", "Hội thoại", "Nói hoặc gõ tiếng Anh để đối đáp công sở..."),
    QUIZ_GEN("quiz", "Tạo Quiz", "Gõ từ vựng hoặc chủ đề (vd: passive, postpone)..."),
    ROADMAP("roadmap", "Lộ trình", "Hỏi điểm yếu, mục tiêu hoặc kế hoạch 7 ngày...")
}

enum class AiProviderMode(val id: String, val labelVi: String) {
    AUTO_FREE("AUTO_FREE", "Tức thì (Offline ưu tiên + AI)"),
    FREE_CLOUD("FREE_CLOUD", "Free Cloud AI (Online)"),
    OFFLINE_ONLY("OFFLINE_ONLY", "Chỉ Offline 100%"),
    GEMINI_KEY("GEMINI_KEY", "Gemini 2.5 Flash (Free Key)"),
    CUSTOM_ENDPOINT("CUSTOM_ENDPOINT", "Kaggle / HuggingFace / Local LLM");

    companion object {
        fun fromId(id: String): AiProviderMode =
            entries.firstOrNull { it.id == id } ?: AUTO_FREE
    }
}

data class TutorQuizItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationVi: String,
    val selectedIndex: Int? = null
)

data class TutorChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val badge: String? = null,
    val englishAudioText: String? = null,
    val quiz: TutorQuizItem? = null
)

data class TutorReply(
    val text: String,
    val badge: String,
    val englishAudioText: String? = null,
    val quiz: TutorQuizItem? = null
)

@Singleton
class AiTutorEngine @Inject constructor(
    private val repository: LearningRepository
) {
    suspend fun reply(
        userQuery: String,
        mode: TutorMode,
        providerMode: AiProviderMode,
        geminiApiKey: String,
        customEndpoint: String,
        history: List<TutorChatMessage>,
        dashboard: AdaptiveDashboard,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>,
        forceCloudAi: Boolean = false
    ): TutorReply = withContext(Dispatchers.IO) {
        val trimmed = userQuery.trim()
        if (trimmed.isBlank()) {
            return@withContext TutorReply(
                text = "Bạn hãy nhập câu hỏi tiếng Anh, câu cần sửa lỗi hoặc yêu cầu tạo Quiz nhé!",
                badge = "Gia sư Offline"
            )
        }

        // Quiz mode always generates interactive A/B/C/D cards instantly from local TOEIC bank
        if (mode == TutorMode.QUIZ_GEN && !forceCloudAi) {
            return@withContext generateInteractiveQuiz(trimmed, words, grammarGuides, collocations)
        }

        // Instant Local-First in AUTO_FREE / OFFLINE_ONLY so common lookups & modes have ~0ms latency
        if (!forceCloudAi && (providerMode == AiProviderMode.OFFLINE_ONLY || providerMode == AiProviderMode.AUTO_FREE)) {
            val instant = tryAnswerInstantOffline(
                query = trimmed,
                mode = mode,
                dashboard = dashboard,
                words = words,
                grammarGuides = grammarGuides,
                collocations = collocations,
                paraphrases = paraphrases,
                tacticalCards = tacticalCards
            )
            if (instant != null || providerMode == AiProviderMode.OFFLINE_ONLY) {
                return@withContext instant ?: answerOffline(
                    query = trimmed,
                    mode = mode,
                    dashboard = dashboard,
                    words = words,
                    grammarGuides = grammarGuides,
                    collocations = collocations,
                    paraphrases = paraphrases,
                    tacticalCards = tacticalCards
                )
            }
        }

        val systemPrompt = buildSystemPrompt(mode, dashboard)
        val recentHistory = history.takeLast(6)

        if (providerMode == AiProviderMode.CUSTOM_ENDPOINT ||
            ((providerMode == AiProviderMode.AUTO_FREE || forceCloudAi) && customEndpoint.isNotBlank())
        ) {
            callCustomEndpoint(trimmed, systemPrompt, recentHistory, customEndpoint)?.let { reply ->
                return@withContext TutorReply(
                    text = reply,
                    badge = "Kaggle / Custom AI",
                    englishAudioText = extractFirstEnglishSentence(reply)
                )
            }
        }

        if (providerMode == AiProviderMode.GEMINI_KEY ||
            ((providerMode == AiProviderMode.AUTO_FREE || forceCloudAi) && geminiApiKey.isNotBlank())
        ) {
            callGeminiFreeApi(trimmed, systemPrompt, recentHistory, geminiApiKey)?.let { reply ->
                return@withContext TutorReply(
                    text = reply,
                    badge = "Gemini 2.5 Flash (Free)",
                    englishAudioText = extractFirstEnglishSentence(reply)
                )
            }
        }

        if (providerMode == AiProviderMode.FREE_CLOUD || providerMode == AiProviderMode.AUTO_FREE || forceCloudAi) {
            callPollinationsFreeAi(trimmed, systemPrompt, recentHistory)?.let { reply ->
                return@withContext TutorReply(
                    text = reply,
                    badge = "Free Cloud AI (Tiếng Anh)",
                    englishAudioText = extractFirstEnglishSentence(reply)
                )
            }
        }

        answerOffline(
            query = trimmed,
            mode = mode,
            dashboard = dashboard,
            words = words,
            grammarGuides = grammarGuides,
            collocations = collocations,
            paraphrases = paraphrases,
            tacticalCards = tacticalCards
        )
    }

    private fun tryAnswerInstantOffline(
        query: String,
        mode: TutorMode,
        dashboard: AdaptiveDashboard,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>
    ): TutorReply? {
        if (mode != TutorMode.CHAT) {
            return answerOffline(query, mode, dashboard, words, grammarGuides, collocations, paraphrases, tacticalCards)
        }
        val q = query.lowercase()
        val isRoadmap = q.contains("học gì") || q.contains("lộ trình") || q.contains("điểm yếu") || q.contains("bao nhiêu điểm") || q.contains("900")
        val hasGrammar = grammarGuides.any { g ->
            q.contains(g.title.lowercase().substringBefore("(").trim()) ||
                g.tags.any { tag -> q.contains(tag.lowercase()) }
        }
        val hasTactical = tacticalCards.any { c ->
            c.title.split("/", ",", " ").any { tok -> tok.length >= 4 && q.contains(tok.lowercase()) }
        }
        val englishTokens = Regex("[A-Za-z']{3,}").findAll(query).map { it.value.lowercase() }.toList()
        val hasWord = englishTokens.size >= 4 || englishTokens.any { repository.lookupWordBySurface(it) != null }
        return if (isRoadmap || hasGrammar || hasTactical || hasWord) {
            answerGeneralChatOffline(query, dashboard, grammarGuides, collocations, paraphrases, tacticalCards)
        } else null
    }

    private fun buildSystemPrompt(mode: TutorMode, dashboard: AdaptiveDashboard): String {
        val score = dashboard.estimatedScore
        val weakParts = score.partPerformances
            .filter { it.totalAttempts > 0 && it.accuracyPercent < 75 }
            .sortedBy { it.accuracyPercent }
            .take(3)
            .joinToString(", ") { "Part ${it.part.code} (${it.accuracyPercent}%)" }
        val modeInstruction = when (mode) {
            TutorMode.CHAT -> "Trả lời ngắn gọn, dễ hiểu bằng tiếng Việt kèm ví dụ tiếng Anh chuẩn TOEIC."
            TutorMode.GRAMMAR_CHECK -> "Kiểm tra ngữ pháp câu tiếng Anh của học viên: chỉ ra từng lỗi sai, viết lại câu đúng chuẩn B2/C1, và gợi ý 1 phiên bản nâng cấp trang trọng (TOEIC Business)."
            TutorMode.SENTENCE_ANALYZER -> "Dịch nghĩa tiếng Việt tự nhiên, sau đó phân tích Chủ ngữ/Động từ/Tân ngữ/Mệnh đề và giải thích từ vựng quan trọng."
            TutorMode.ROLEPLAY -> "Đóng vai đồng nghiệp/đối tác công sở TOEIC. Trả lời tự nhiên bằng tiếng Anh (2-3 câu ngắn), sau đó ghi 1 dòng '[Gợi ý trả lời]: ...' và '[Sửa nhẹ nếu có]: ...' bằng tiếng Việt."
            TutorMode.QUIZ_GEN -> "Tạo 1 câu hỏi trắc nghiệm TOEIC 4 đáp án A/B/C/D kèm đáp án và giải thích."
            TutorMode.ROADMAP -> "Dựa vào điểm hiện tại của học viên để lập kế hoạch học TOEIC 7 ngày cụ thể."
        }
        return "Bạn là Gia sư AI chuyên Tiếng Anh & luyện thi TOEIC 990. " +
            "PHẠM VI NGHIÊM NGẶT: Chỉ hỗ trợ học Tiếng Anh (từ vựng, ngữ pháp, phát âm, dịch thuật, viết email, hội thoại, chiến lược TOEIC). " +
            "Nếu câu hỏi không liên quan đến tiếng Anh, hãy từ chối lịch sự và mời học viên quay lại bài học. " +
            "Hồ sơ học viên: Điểm ước tính ${score.totalScore}/${score.targetScore}, từ đến hạn FSRS: ${dashboard.dueVocabCount}" +
            (if (weakParts.isNotBlank()) ", Part yếu: $weakParts. " else ". ") +
            "Chế độ hiện tại: $modeInstruction"
    }

    private fun callPollinationsFreeAi(
        prompt: String,
        systemPrompt: String,
        history: List<TutorChatMessage>
    ): String? = try {
        val url = URL("https://text.pollinations.ai/")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json")
            connectTimeout = 3_500
            readTimeout = 7_000
            doOutput = true
        }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.forEach { msg ->
                put(JSONObject().put("role", if (msg.isUser) "user" else "assistant").put("content", msg.text))
            }
            put(JSONObject().put("role", "user").put("content", prompt))
        }
        val payload = JSONObject()
            .put("messages", messages)
            .put("model", "openai")
            .put("seed", 42)
        conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val raw = conn.inputStream.bufferedReader().use { it.readText() }.trim()
            raw.takeIf { it.isNotBlank() && !it.startsWith("<!DOCTYPE", ignoreCase = true) }
        } else null
    } catch (_: Exception) {
        null
    }

    private fun callCustomEndpoint(
        prompt: String,
        systemPrompt: String,
        history: List<TutorChatMessage>,
        endpoint: String
    ): String? {
        val cleanUrl = endpoint.trim()
        if (cleanUrl.isBlank()) return null
        return try {
            val url = URL(cleanUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 8_000
                readTimeout = 20_000
                doOutput = true
            }
            val messages = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                history.forEach { msg ->
                    put(JSONObject().put("role", if (msg.isUser) "user" else "assistant").put("content", msg.text))
                }
                put(JSONObject().put("role", "user").put("content", prompt))
            }
            // Compatible with OpenAI /v1/chat/completions, Ollama /api/chat, and simple Gradio/FastAPI {prompt}
            val payload = JSONObject()
                .put("messages", messages)
                .put("prompt", "$systemPrompt\n\nUser: $prompt")
                .put("max_tokens", 512)
                .put("temperature", 0.4)
                .put("stream", false)
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                val resp = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                parseCustomResponse(resp)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCustomResponse(resp: String): String? {
        if (resp.isBlank()) return null
        return try {
            val json = JSONObject(resp)
            json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.takeIf { it.isNotBlank() }
                ?: json.optJSONObject("message")?.optString("content")?.takeIf { it.isNotBlank() }
                ?: json.optString("response").takeIf { it.isNotBlank() }
                ?: json.optString("text").takeIf { it.isNotBlank() }
                ?: json.optString("reply").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            resp.takeIf { it.isNotBlank() }
        }
    }

    private fun callGeminiFreeApi(
        prompt: String,
        systemPrompt: String,
        history: List<TutorChatMessage>,
        apiKey: String
    ): String? {
        if (apiKey.isBlank()) return null
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 10_000
                readTimeout = 16_000
                doOutput = true
            }
            val contents = JSONArray().apply {
                history.forEach { msg ->
                    put(
                        JSONObject()
                            .put("role", if (msg.isUser) "user" else "model")
                            .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    )
                }
                put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            }
            val payload = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                .put("contents", contents)
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.takeIf { it.isNotBlank() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun generateInteractiveQuiz(
        query: String,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>
    ): TutorReply {
        val q = query.lowercase()
        val matchedWord = words.firstOrNull {
            q.contains(it.lemma.lowercase()) || q.contains(it.viMeaning.lowercase())
        } ?: words.filter { it.viMeaning.isNotBlank() }.randomOrNull()

        if (matchedWord != null && (q.contains("từ") || q.contains("vocab") || words.any { q.contains(it.lemma.lowercase()) } || !q.contains("ngữ pháp"))) {
            val distractors = words
                .filter { it.id != matchedWord.id && it.viMeaning.isNotBlank() }
                .shuffled()
                .take(3)
                .map { it.viMeaning.substringBefore(";").trim() }
            if (distractors.size == 3) {
                val correctText = matchedWord.viMeaning.substringBefore(";").trim()
                val combined = (distractors + correctText).shuffled()
                val correctIdx = combined.indexOf(correctText)
                val questionText = if (matchedWord.exampleEn.isNotBlank()) {
                    "Nghĩa chính xác của \"${matchedWord.lemma}\" (${matchedWord.pos}) trong câu:\n\"${matchedWord.exampleEn}\" là gì?"
                } else {
                    "Từ \"${matchedWord.lemma}\" (${matchedWord.pos} · ${matchedWord.ipaUs.ifBlank { matchedWord.ipaUk }}) có nghĩa là gì?"
                }
                return TutorReply(
                    text = "Mini-Quiz Từ vựng TOEIC:",
                    badge = "Quiz Tương tác (Offline)",
                    englishAudioText = matchedWord.exampleEn.ifBlank { matchedWord.lemma },
                    quiz = TutorQuizItem(
                        question = questionText,
                        options = combined,
                        correctIndex = correctIdx,
                        explanationVi = "${matchedWord.lemma} (${matchedWord.cefrLevel}): $correctText." +
                            if (matchedWord.exampleVi.isNotBlank()) " Dịch câu: ${matchedWord.exampleVi}" else ""
                    )
                )
            }
        }

        val guide = grammarGuides.firstOrNull { g ->
            q.contains(g.title.lowercase().substringBefore("(").trim()) ||
                g.tags.any { q.contains(it.lowercase()) }
        } ?: grammarGuides.randomOrNull()

        val col = collocations.randomOrNull()
        val fallbackQuiz = if (col != null) {
            val wordsInPhrase = col.phrase.split(" ").filter { it.isNotBlank() }
            val blankWord = wordsInPhrase.lastOrNull() ?: "schedule"
            val masked = col.phrase.replace(blankWord, "______", ignoreCase = true)
            val options = (listOf(blankWord) + listOf("postpone", "require", "cancel", "submit").filter { !it.equals(blankWord, true) }.take(3)).shuffled()
            TutorQuizItem(
                question = "Chọn từ phù hợp hoàn thành cụm TOEIC:\n\"$masked\" (${col.viMeaning})",
                options = options,
                correctIndex = options.indexOf(blankWord),
                explanationVi = "Cụm chuẩn TOEIC là \"${col.phrase}\" = ${col.viMeaning}."
            )
        } else {
            TutorQuizItem(
                question = "The marketing report must be ______ by Friday afternoon.",
                options = listOf("submit", "submitted", "submitting", "submission"),
                correctIndex = 1,
                explanationVi = "Sau 'must be' cần phân từ hai (V3/ed) tạo thể bị động: must be submitted."
            )
        }

        return TutorReply(
            text = if (guide != null) "Mini-Quiz Ngữ pháp (${guide.title}):" else "Mini-Quiz TOEIC:",
            badge = "Quiz Tương tác (Offline)",
            englishAudioText = guide?.exampleEn,
            quiz = fallbackQuiz
        )
    }

    private fun answerOffline(
        query: String,
        mode: TutorMode,
        dashboard: AdaptiveDashboard,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>
    ): TutorReply {
        return when (mode) {
            TutorMode.GRAMMAR_CHECK -> checkEnglishGrammarOffline(query)
            TutorMode.SENTENCE_ANALYZER -> analyzeSentenceOffline(query, collocations, paraphrases)
            TutorMode.ROLEPLAY -> runRoleplayOffline(query)
            TutorMode.ROADMAP -> buildRoadmapReply(dashboard)
            TutorMode.QUIZ_GEN -> generateInteractiveQuiz(query, words, grammarGuides, collocations)
            TutorMode.CHAT -> answerGeneralChatOffline(query, dashboard, grammarGuides, collocations, paraphrases, tacticalCards)
        }
    }

    private fun answerGeneralChatOffline(
        query: String,
        dashboard: AdaptiveDashboard,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>
    ): TutorReply {
        val q = query.lowercase()
        if (q.contains("học gì") || q.contains("lộ trình") || q.contains("điểm yếu") || q.contains("bao nhiêu điểm") || q.contains("900")) {
            return buildRoadmapReply(dashboard)
        }

        val grammarHit = grammarGuides.firstOrNull { g ->
            q.contains(g.title.lowercase().substringBefore("(").trim()) ||
                g.tags.any { tag -> q.contains(tag.lowercase()) }
        }
        if (grammarHit != null) {
            val text = buildString {
                appendLine("[Chuyên đề] ${grammarHit.title} (${grammarHit.level})")
                appendLine("• Công thức: ${grammarHit.formula}")
                appendLine("• Ví dụ: ${grammarHit.exampleEn}")
                appendLine("  → ${grammarHit.exampleVi}")
                if (grammarHit.pitfall.isNotBlank()) append("[Lưu ý bẫy hay gặp] ${grammarHit.pitfall}")
            }.trim()
            return TutorReply(text = text, badge = "Gia sư Ngữ pháp (Offline)", englishAudioText = grammarHit.exampleEn)
        }

        val tacticalHit = tacticalCards.firstOrNull { c ->
            c.title.split("/", ",", " ").any { tok -> tok.length >= 4 && q.contains(tok.lowercase()) }
        }
        if (tacticalHit != null) {
            return TutorReply(
                text = "[Chiến thuật] ${tacticalHit.title} (${tacticalHit.category}):\n${tacticalHit.ruleVi}\nVD: ${tacticalHit.exampleEn}",
                badge = "Chiến thuật TOEIC (Offline)",
                englishAudioText = tacticalHit.exampleEn
            )
        }

        val englishTokens = Regex("[A-Za-z']{3,}").findAll(query).map { it.value.lowercase() }.toList()
        if (englishTokens.size >= 4) {
            return analyzeSentenceOffline(query, collocations, paraphrases)
        }

        for (tok in englishTokens.reversed()) {
            val w = repository.lookupWordBySurface(tok)
            if (w != null) {
                val fam = repository.getWordFamily(w.lemma).take(4).joinToString(", ") { (f, p) -> "$f ($p)" }
                val col = collocations.firstOrNull { it.phrase.contains(w.lemma, true) }
                val para = paraphrases.firstOrNull { it.termA.contains(w.lemma, true) || it.termB.contains(w.lemma, true) }
                val text = buildString {
                    appendLine("[Từ vựng] ${w.lemma} (${w.pos}) · ${w.cefrLevel}")
                    appendLine("• IPA: US ${w.ipaUs.ifBlank { w.ipaUk }} | UK ${w.ipaUk.ifBlank { w.ipaUs }}")
                    appendLine("• Nghĩa: ${w.viMeaning}")
                    if (w.exampleEn.isNotBlank()) appendLine("• VD: ${w.exampleEn} (${w.exampleVi})")
                    if (fam.isNotBlank()) appendLine("• Gia đình từ: $fam")
                    if (col != null) appendLine("• Collocation: ${col.phrase} — ${col.viMeaning}")
                    if (para != null) append("• Đồng nghĩa/Paraphrase: ${para.termA} ↔ ${para.termB}")
                }.trim()
                return TutorReply(
                    text = text,
                    badge = "Từ điển TOEIC (Offline)",
                    englishAudioText = w.exampleEn.ifBlank { w.lemma }
                )
            }
        }

        return TutorReply(
            text = buildString {
                appendLine("Tôi có thể hỗ trợ bạn 100% miễn phí với 6 chế độ phía trên:")
                appendLine("• Gia sư: Tra từ (vd: \"postpone\"), hỏi ngữ pháp (vd: \"bị động\").")
                appendLine("• Sửa câu: Dán câu tiếng Anh để kiểm tra lỗi sai & nâng cấp từ vựng.")
                appendLine("• Phân tích: Dán câu dài để mổ xẻ từ loại, cấu trúc & collocation.")
                appendLine("• Hội thoại / Tạo Quiz / Lộ trình 7 ngày cá nhân hóa.")
            }.trim(),
            badge = "Gia sư Offline"
        )
    }

    private fun checkEnglishGrammarOffline(sentence: String): TutorReply {
        val issues = mutableListOf<String>()
        var corrected = sentence.trim()

        if (corrected.isNotEmpty() && corrected.first().isLowerCase()) {
            issues.add("Chữ cái đầu câu nên viết hoa.")
            corrected = corrected.replaceFirstChar { it.uppercase() }
        }
        if (corrected.isNotEmpty() && corrected.last() !in listOf('.', '!', '?')) {
            issues.add("Thiếu dấu kết câu (., ?, !).")
            corrected += "."
        }

        val rules = listOf(
            Regex("\\bdespite of\\b", RegexOption.IGNORE_CASE) to
                ("Không dùng 'despite of' → dùng 'despite' hoặc 'in spite of'." to "despite"),
            Regex("\\blook forward to\\s+(meet|see|hear|work|go|receive)\\b", RegexOption.IGNORE_CASE) to
                ("Sau 'look forward to' phải dùng V-ing (gerund)." to "look forward to $1ing"),
            Regex("\\b(enjoy|avoid|suggest|finish|consider)\\s+to\\s+([a-z]+)\\b", RegexOption.IGNORE_CASE) to
                ("Động từ này đi với V-ing chứ không đi với 'to V'." to "$1 $2ing"),
            Regex("\\ba\\s+([aeiou][a-z]+)\\b", RegexOption.IGNORE_CASE) to
                ("Trước danh từ bắt đầu bằng nguyên âm (trừ âm /juː/) thường dùng 'an'." to "an $1"),
            Regex("\\b(every|each)\\s+([a-z]+s)\\b", RegexOption.IGNORE_CASE) to
                ("Sau 'every / each' dùng danh từ số ít." to "$1 $2")
        )

        rules.forEach { (regex, fix) ->
            if (regex.containsMatchIn(corrected)) {
                issues.add(fix.first)
                if (!fix.second.contains("$2") || fix.first.contains("to V")) {
                    corrected = regex.replace(corrected, fix.second)
                }
            }
        }

        val upgrades = mapOf(
            "buy" to "purchase",
            "help" to "assist",
            "ask" to "inquire",
            "fix" to "resolve",
            "tell" to "inform",
            "show" to "demonstrate",
            "need" to "require",
            "get" to "obtain",
            "use" to "utilize",
            "start" to "commence"
        )
        val upgradeHints = upgrades.entries
            .filter { Regex("\\b${it.key}\\b", RegexOption.IGNORE_CASE).containsMatchIn(corrected) }
            .map { "${it.key} → ${it.value}" }

        val replyText = buildString {
            appendLine("[Kiểm tra câu]")
            if (issues.isEmpty()) {
                appendLine("• Cấu trúc cơ bản ổn, không phát hiện lỗi ngữ pháp phổ biến.")
            } else {
                issues.forEachIndexed { i, err -> appendLine("${i + 1}. Lưu ý: $err") }
                appendLine("• Câu gợi ý: \"$corrected\"")
            }
            if (upgradeHints.isNotEmpty()) {
                append("• Nâng band TOEIC Business: ${upgradeHints.joinToString(", ")}")
            }
        }.trim()

        return TutorReply(
            text = replyText,
            badge = "Sửa lỗi Writing (Offline)",
            englishAudioText = corrected
        )
    }

    private fun analyzeSentenceOffline(
        sentence: String,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>
    ): TutorReply {
        val tokens = Regex("[A-Za-z']+").findAll(sentence).map { it.value }.distinct().toList()
        val vocabBreakdown = tokens.mapNotNull { tok ->
            repository.lookupWordBySurface(tok.lowercase())?.let { w ->
                "• ${w.lemma} (${w.pos} · ${w.ipaUs.ifBlank { w.ipaUk }}): ${w.viMeaning.substringBefore(";")}"
            }
        }.take(6)

        val patterns = mutableListOf<String>()
        val lower = sentence.lowercase()
        if (Regex("\\b(is|are|was|were|be|been)\\s+[a-z]+(ed|en)\\b").containsMatchIn(lower)) {
            patterns.add("Thể bị động (Passive Voice)")
        }
        if (Regex("\\b(which|who|whom|whose|that)\\b").containsMatchIn(lower)) {
            patterns.add("Mệnh đề quan hệ (Relative Clause)")
        }
        if (Regex("\\b(if|unless|provided that)\\b").containsMatchIn(lower)) {
            patterns.add("Câu điều kiện (Conditional)")
        }
        if (Regex("\\b(must|should|could|would|might|will)\\b").containsMatchIn(lower)) {
            patterns.add("Động từ khuyết thiếu (Modal Verb)")
        }

        val hitCol = collocations.firstOrNull { lower.contains(it.phrase.lowercase()) }
        val hitPara = paraphrases.firstOrNull { lower.contains(it.termA.lowercase()) || lower.contains(it.termB.lowercase()) }

        val text = buildString {
            appendLine("[Phân tích câu] \"$sentence\"")
            if (patterns.isNotEmpty()) appendLine("• Cấu trúc phát hiện: ${patterns.joinToString(", ")}")
            if (vocabBreakdown.isNotEmpty()) {
                appendLine("• Từ vựng trọng tâm:")
                vocabBreakdown.forEach { appendLine("  $it") }
            }
            if (hitCol != null) appendLine("• Collocation TOEIC: ${hitCol.phrase} — ${hitCol.viMeaning}")
            if (hitPara != null) append("• Paraphrase hay gặp: ${hitPara.termA} ↔ ${hitPara.termB}")
        }.trim()

        return TutorReply(
            text = text,
            badge = "Phân tích Câu (Offline)",
            englishAudioText = sentence
        )
    }

    private fun runRoleplayOffline(userInput: String): TutorReply {
        val lower = userInput.lowercase()
        val (aiEn, hintVi, suggestEn) = when {
            lower.contains("interview") || lower.contains("job") || lower.contains("experience") -> Triple(
                "Thank you for coming in today. Could you tell me about a challenging project you handled recently?",
                "Gợi ý trả lời phỏng vấn (dùng thì Quá khứ đơn + kết quả cụ thể):",
                "In my previous role, I led a three-person team and reduced delivery delays by 20 percent."
            )
            lower.contains("hotel") || lower.contains("room") || lower.contains("reservation") -> Triple(
                "Certainly! Let me check your reservation details. Would you prefer a quiet room on a higher floor?",
                "Gợi ý xác nhận đặt phòng TOEIC:",
                "Yes, please. Could you also confirm whether breakfast is included in the rate?"
            )
            lower.contains("order") || lower.contains("refund") || lower.contains("damaged") || lower.contains("late") -> Triple(
                "I sincerely apologize for the inconvenience. Could you share your invoice number so I can arrange a replacement?",
                "Gợi ý phản hồi khiếu nại chuyên nghiệp:",
                "Here is my invoice number, and I would appreciate receiving the replacement by Friday."
            )
            else -> Triple(
                "That sounds like a solid plan! When do you think the marketing team can submit the quarterly budget report?",
                "Gợi ý đối đáp họp văn phòng TOEIC:",
                "We are scheduled to finalize the figures tomorrow and submit the report before 5 p.m."
            )
        }
        return TutorReply(
            text = "Partner: \"$aiEn\"\n\nGợi ý: $hintVi\n\"$suggestEn\"",
            badge = "Hội thoại Công sở (Offline)",
            englishAudioText = aiEn
        )
    }

    private fun buildRoadmapReply(dashboard: AdaptiveDashboard): TutorReply {
        val score = dashboard.estimatedScore
        val weakParts = score.partPerformances
            .filter { it.totalAttempts > 0 && it.accuracyPercent < 75 }
            .sortedBy { it.accuracyPercent }
            .take(3)
            .joinToString(", ") { "Part ${it.part.code} (${it.accuracyPercent}%)" }
        val text = buildString {
            appendLine("[Lộ trình cá nhân hóa của bạn]")
            appendLine("• Điểm ước tính: ${score.totalScore} / ${score.targetScore} (${score.stage.labelVi})")
            appendLine("• Từ đến hạn ôn FSRS: ${dashboard.dueVocabCount} từ · Lỗi chưa xử lý: ${dashboard.unresolvedMistakesCount} câu")
            if (weakParts.isNotBlank()) appendLine("• Part ưu tiên cải thiện: $weakParts")
            dashboard.topErrorCategory?.let {
                appendLine("• Lỗi hay gặp nhất: ${it.labelVi} — ${it.adviceVi}")
            }
            appendLine("[Kế hoạch 7 ngày gợi ý]")
            appendLine("  - Ngày 1–2: Quét hết ${dashboard.dueVocabCount.coerceAtLeast(15)} từ FSRS + Sổ tay lỗi sai.")
            appendLine("  - Ngày 3–5: Luyện sâu Part yếu (${weakParts.ifBlank { "Part 5 & Part 7" }}) mỗi ngày 20 câu.")
            append("  - Ngày 6–7: Thi Mini Test 30 phút để đo lại tiến độ (${dashboard.recommendationHeadline}).")
        }.trim()
        return TutorReply(text = text, badge = "Lộ trình Cá nhân (Offline)")
    }

    private fun extractFirstEnglishSentence(text: String): String? {
        val quoted = Regex("\"([A-Za-z][^\"]{8,140})\"").find(text)?.groupValues?.getOrNull(1)
        if (quoted != null) return quoted
        val line = text.lines()
            .map { it.trim() }
            .firstOrNull { l -> l.length in 10..140 && l.count { it in 'a'..'z' || it in 'A'..'Z' } > l.length * 0.65 }
        return line
    }
}
