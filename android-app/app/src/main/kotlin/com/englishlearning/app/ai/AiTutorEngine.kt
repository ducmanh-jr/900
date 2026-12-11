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

data class TutorChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val badge: String? = null
)

@Singleton
class AiTutorEngine @Inject constructor(
    private val repository: LearningRepository
) {
    suspend fun reply(
        userQuery: String,
        geminiApiKey: String,
        dashboard: AdaptiveDashboard,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val trimmed = userQuery.trim()
        if (trimmed.isBlank()) {
            return@withContext "Bạn hãy nhập câu hỏi về từ vựng, ngữ pháp, dịch câu hoặc lộ trình TOEIC nhé!" to "Offline Tutor"
        }

        if (geminiApiKey.isNotBlank()) {
            val cloudReply = callGeminiFreeApi(trimmed, geminiApiKey, dashboard)
            if (cloudReply != null) {
                return@withContext cloudReply to "Gemini AI (Free Key)"
            }
        }

        val offlineReply = answerOffline(
            query = trimmed,
            dashboard = dashboard,
            words = words,
            grammarGuides = grammarGuides,
            collocations = collocations,
            paraphrases = paraphrases,
            tacticalCards = tacticalCards
        )
        offlineReply to "Gia sư Offline (Miễn phí 100%)"
    }

    private fun answerOffline(
        query: String,
        dashboard: AdaptiveDashboard,
        words: List<WordItem>,
        grammarGuides: List<GrammarGuide>,
        collocations: List<ToeicCollocation>,
        paraphrases: List<ParaphrasePair>,
        tacticalCards: List<TacticalCard>
    ): String {
        val q = query.lowercase()

        // 1. Personal progress / roadmap / what to study today
        if (q.contains("học gì") || q.contains("lộ trình") || q.contains("điểm yếu") || q.contains("bao nhiêu điểm") || q.contains("900")) {
            val score = dashboard.estimatedScore
            val weakParts = score.partPerformances
                .filter { it.totalAttempts > 0 && it.accuracyPercent < 75 }
                .sortedBy { it.accuracyPercent }
                .take(3)
                .joinToString(", ") { "Part ${it.part.code} (${it.accuracyPercent}%)" }
            return buildString {
                appendLine("📊 Tình trạng hiện tại của bạn:")
                appendLine("• Điểm ước tính: ${score.totalScore} / ${score.targetScore} (${score.stage.labelVi})")
                appendLine("• Từ đến hạn ôn FSRS: ${dashboard.dueVocabCount} từ · Lỗi chưa xử lý: ${dashboard.unresolvedMistakesCount} câu")
                if (weakParts.isNotBlank()) {
                    appendLine("• Part cần ưu tiên cải thiện: $weakParts")
                }
                dashboard.topErrorCategory?.let {
                    appendLine("• Nguyên nhân sai nhiều nhất: ${it.labelVi} — ${it.adviceVi}")
                }
                append("👉 Gợi ý hôm nay: ${dashboard.recommendationHeadline}")
            }
        }

        // 2. Grammar lookup
        val grammarHit = grammarGuides.firstOrNull { g ->
            q.contains(g.title.lowercase().substringBefore("(").trim()) ||
                g.tags.any { tag -> q.contains(tag.lowercase()) }
        }
        if (grammarHit != null) {
            return buildString {
                appendLine("📘 Chuyên đề: ${grammarHit.title} (${grammarHit.level})")
                appendLine("• Công thức: ${grammarHit.formula}")
                appendLine("• Ví dụ: ${grammarHit.exampleEn}")
                appendLine("  → ${grammarHit.exampleVi}")
                if (grammarHit.pitfall.isNotBlank()) {
                    append("⚠️ Bẫy hay gặp: ${grammarHit.pitfall}")
                }
            }
        }

        // 3. Tactical / Confusable pairs
        val tacticalHit = tacticalCards.firstOrNull { c ->
            c.title.split("/", ",", " ").any { tok -> tok.length >= 4 && q.contains(tok.lowercase()) }
        }
        if (tacticalHit != null) {
            return "🎯 ${tacticalHit.title} (${tacticalHit.category}):\n${tacticalHit.ruleVi}\nVD: ${tacticalHit.exampleEn}"
        }

        // 4. Dictionary / Word lookup (extract English words >= 3 chars)
        val englishTokens = Regex("[A-Za-z']{3,}").findAll(query).map { it.value.lowercase() }.toList()
        for (tok in englishTokens.reversed()) {
            val w = repository.lookupWordBySurface(tok)
            if (w != null) {
                val fam = repository.getWordFamily(w.lemma).take(4).joinToString(", ") { (f, p) -> "$f ($p)" }
                val col = collocations.firstOrNull { it.phrase.contains(w.lemma, true) }
                val para = paraphrases.firstOrNull { it.termA.contains(w.lemma, true) || it.termB.contains(w.lemma, true) }
                return buildString {
                    appendLine("📖 ${w.lemma} (${w.pos}) · ${w.cefrLevel}")
                    appendLine("• IPA: US ${w.ipaUs.ifBlank { w.ipaUk }} | UK ${w.ipaUk.ifBlank { w.ipaUs }}")
                    appendLine("• Nghĩa: ${w.viMeaning}")
                    if (w.exampleEn.isNotBlank()) appendLine("• VD: ${w.exampleEn} (${w.exampleVi})")
                    if (fam.isNotBlank()) appendLine("• Gia đình từ: $fam")
                    if (col != null) appendLine("• Collocation: ${col.phrase} — ${col.viMeaning}")
                    if (para != null) append("• Đồng nghĩa/Paraphrase: ${para.termA} ↔ ${para.termB}")
                }.trim()
            }
        }

        return buildString {
            appendLine("Tôi có thể giúp bạn 100% miễn phí & offline:")
            appendLine("1. Tra từ chuyên sâu: Gõ bất kỳ từ tiếng Anh nào (vd: \"postpone\", \"invoice\").")
            appendLine("2. Hỏi ngữ pháp TOEIC: Gõ \"bị động\", \"câu điều kiện\", \"mệnh đề quan hệ\", \"giới từ\"...")
            appendLine("3. Phân tích cá nhân: Hỏi \"hôm nay học gì\" hoặc \"điểm yếu của tôi\".")
            append("💡 Hoặc bạn có thể dán Gemini API Key miễn phí (Google AI Studio) ở biểu tượng Cài đặt góc trên để trò chuyện AI mở rộng!")
        }
    }

    private fun callGeminiFreeApi(
        prompt: String,
        apiKey: String,
        dashboard: AdaptiveDashboard
    ): String? {
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey.trim()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
            }
            val systemContext = "Bạn là gia sư TOEIC 990 thân thiện, trả lời ngắn gọn bằng tiếng Việt (kèm ví dụ tiếng Anh chuẩn). " +
                "Học viên hiện ước tính ${dashboard.estimatedScore.totalScore}/${dashboard.estimatedScore.targetScore} điểm. " +
                "Câu hỏi của học viên: $prompt"
            val payload = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemContext))
                    )
                )
            )
            conn.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            if (conn.responseCode in 200..299) {
                val respStr = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(respStr)
                val candidates = json.optJSONArray("candidates") ?: return null
                val first = candidates.optJSONObject(0) ?: return null
                val content = first.optJSONObject("content") ?: return null
                val parts = content.optJSONArray("parts") ?: return null
                parts.optJSONObject(0)?.optString("text")?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
