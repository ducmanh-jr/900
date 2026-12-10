# TOEIC 990 – PERSONALIZED LEARNING SYSTEM
## Product & Technical Master Blueprint v2.0

> **Định hướng cốt lõi:** Không xây dựng một app chia 7 tab thụ động. Hệ thống trả lời liên tục 3 câu hỏi cho từng người học:
> 1. **Hiện tại người học đang ở trình độ nào?** (Diagnostic Test + Estimated Score + 4-Stage Mastery Roadmap)
> 2. **Những kỹ năng và nguyên nhân sai nào đang cản trở họ đạt 900 TOEIC?** (Adaptive Engine theo Part 1–7, tốc độ làm bài, và 6 nhóm lỗi sai)
> 3. **Hôm nay cần học gì để tiến gần mục tiêu 900 nhất?** (Dynamic Study Planner + FSRS Spaced Repetition + Targeted Drills)

---

## 1. Cấu trúc mục tiêu TOEIC 900 Listening & Reading

- **Thang điểm:** Listening `5–495` (100 câu · 45 phút) + Reading `5–495` (100 câu · 75 phút) = Tổng `10–990`.
- **Mục tiêu chuẩn:** `900 / 990` (gợi ý phân bổ tham khảo: Listening `460/495` + Reading `440/495`, có thể bù trừ linh hoạt theo thế mạnh).
- **Cấu trúc 7 Part (200 câu · 120 phút):**

| Phần | Nội dung | Số câu đề chuẩn | Thời gian mục tiêu / câu |
|---|---|---|---|
| Part 1 | Mô tả hình ảnh (Photographs) | 6 | ~15–20s |
| Part 2 | Hỏi & Đáp (Question-Response) | 25 | ~12–15s |
| Part 3 | Hội thoại (Conversations) | 39 | ~25s / câu |
| Part 4 | Bài nói ngắn (Short Talks) | 30 | ~25s / câu |
| Part 5 | Hoàn thành câu (Incomplete Sentences) | 30 | ~20–25s |
| Part 6 | Hoàn thành đoạn văn (Text Completion) | 16 | ~30s / câu |
| Part 7 | Đọc hiểu (Reading Comprehension) | 54 | ~55–65s / câu |
| **Tổng** | **Listening 100 + Reading 100** | **200** | **120 phút** |

> **Lưu ý quy đổi điểm:** Điểm TOEIC chính thức được quy đổi theo phương pháp thống kê (equating). Điểm số trong ứng dụng là **điểm ước tính thực hành (Estimated Practice Score)** dựa trên độ chính xác theo từng Part, độ khó (`400` / `600` / `800`) và tốc độ xử lý.

---

## 2. Lộ trình 4 Giai đoạn theo Năng lực (Mastery-Based)

Chuyển giai đoạn dựa trên năng lực thực tế từ Diagnostic / Practice / Mock Test:

1. **Stage 1 – Foundation (`0–550`):**
   - 8 chủ đề từ vựng công sở cốt lõi: `Office`, `Business`, `Travel`, `Finance`, `Employment`, `Marketing`, `Purchasing`, `Logistics`.
   - Ngữ pháp nền tảng (từ loại, thì, chủ động/bị động, mệnh đề quan hệ, giới từ/liên từ, so sánh, V-ing/to-V).
   - Listening âm, trọng âm, nối âm/nuốt âm, Part 1 & Part 2 ngắn.
   - *Tiêu chí vượt cấp:* ≥70% câu mức `400` + hoàn thành Diagnostic Test.
2. **Stage 2 – Intermediate (`550–650`):**
   - Làm chủ toàn bộ 7 Part.
   - Trọng tâm **Paraphrasing** (`purchase = buy`, `postpone = delay`, `complimentary = free`, `inquire = ask`, `vacancy = job opening`).
   - *Tiêu chí vượt cấp:* ≥70% trên cả Listening & Reading ở mức `400–600`.
3. **Stage 3 – Advanced (`650–800`):**
   - Listening: hội thoại nhiều người, ý định người nói (speaker intent), kết hợp biểu đồ/lịch trình, từ đồng âm & bẫy gây nhiễu.
   - Reading: đọc 2–3 đoạn văn liên kết (double/triple passages), suy luận chéo, chèn câu (sentence insertion), đọc lướt tìm bằng chứng.
   - *Tiêu chí vượt cấp:* ≥78% tổng thể, Part 7 ≥72%, đạt tốc độ chuẩn ở Part 5 & Part 7.
4. **Stage 4 – Mastery (`800–900+`):**
   - Thi thử 200 câu (120 phút), phân tích 6 nhóm nguyên nhân sai, ôn FSRS hằng ngày, tối ưu tốc độ từng Part.
   - *Mục tiêu:* Điểm ước tính ≥ 900/990 ổn định qua các lần thi thử.

---

## 3. Adaptive Learning & 6 Nguyên nhân Sai (Mistake Taxonomy)

Mỗi lượt làm bài (`LearningAttempt`) lưu: `question_id`, `part`, `difficulty`, `selected_answer`, `is_correct`, `time_spent_ms`, `error_category`.

**6 nguyên nhân sai cốt lõi:**
1. `VOCABULARY` — Không biết nghĩa từ / collocation
2. `GRAMMAR` — Nhầm cấu trúc ngữ pháp / từ loại / đảo ngữ
3. `LISTENING_SOUND` — Không nhận diện được âm / nối âm / đồng âm
4. `PARAPHRASING` — Không nhận ra cách diễn đạt tương đương
5. `DISTRACTOR` — Bị đáp án gây nhiễu đánh lừa
6. `TIME_PRESSURE` — Thiếu thời gian / xử lý quá chậm

**Quy tắc Adaptive:**
- Theo dõi cả **Độ chính xác (Accuracy)** và **Thời gian phản hồi trung bình (`avg_time_ms`)**. Nếu đúng ≥80% nhưng vượt ngưỡng thời gian chuẩn Part 5 (>30s/câu) hoặc Part 7 (>75s/câu), hệ thống vẫn xếp vào diện cần **Speed Drill**.
- Sinh `StudyMission` hằng ngày trên Dashboard: ưu tiên từ đến hạn FSRS -> Diagnostic Test (nếu chưa làm) -> Part yếu nhất -> Sổ lỗi (tạo bài luyện câu tương tự) -> Speed Drill / Mock Test.

---

## 4. Kiến trúc Kỹ thuật & Kiểm toán Bản quyền Nguồn Tham khảo

| Thành phần | Công nghệ / Nguồn | Ghi chú bản quyền |
|---|---|---|
| **Android Native** | Kotlin + Jetpack Compose + Material 3 | Clean Architecture + MVVM + Hilt |
| **Modules** | `:app`, `:core:model`, `:core:srs`, `:core:adaptive`, `:core:database` | Tách biệt logic FSRS & Adaptive để unit test trên JVM |
| **Offline Seed DB** | `seed_content.db` (Read-only SQLite + FTS5) | 5.000 từ Anh–Việt + 1.107 câu TOEIC Part 1–7 + 25 ảnh Part 1 + Paraphrases + Grammar |
| **User DB** | Room SQLite (`user_learning.db`) | FSRS state, ReviewLogs, ToeicAttempts, MistakeBook, MockSessions, Outbox SyncQueue |
| **Audio & STT** | Android `TextToSpeech` (role-aware M/W + tốc độ) + `SpeechRecognizer` + `WordMatcher` | Shadowing & chấm phát âm theo từng từ |
| **Cloud Backend** | Supabase PostgreSQL + Auth + RLS (`001_init.sql` + `002_toeic_990.sql`) | Đồng bộ đa thiết bị qua Outbox + Pull Cursor |

### Kiểm toán GitHub References (`references/`)
- **`kdeppaei/toeic-question-ocean` (MIT License):** Tái sử dụng 1.107 câu hỏi mô phỏng TOEIC tự biên soạn (Part 1–7), 25 ảnh Part 1 (Pexels License + OpenAI generated), logic `mock-exam-builder` và `question-quality-audit`. Toàn bộ hướng dẫn & phân loại được bản địa hóa sang Tiếng Việt + Tiếng Anh.
- **`ryming213/EchoLing` (MIT License):** Tham khảo kiến trúc Clean Architecture + MVVM + Room + Compose và thuật toán đối chiếu phát âm không phụ thuộc vị trí (`WordMatcher`).
- **`amirj4m/openjam` (MIT License) & `TDict` (MIT) & `CMUdict` (BSD):** Tham khảo cấu trúc từ vựng đa nghĩa, IPA, CEFR và kho 5.000 từ Anh–Việt.
- **`LisandroDiMeo/kado-app` (GPL-3.0):** Chỉ tham khảo trải nghiệm FSRS UX; **không sao chép mã nguồn GPL-3.0** (app dùng `:core:srs` viết mới độc lập).
- **`seikaikyo/toeic-practice` (Proprietary code / CC BY-SA 4.0 NGSL-TSL):** Không sử dụng mã nguồn hoặc câu hỏi độc quyền của repo này; chỉ tuân thủ chính sách bản quyền ETS nghiêm ngặt (không sử dụng đề thi thật của ETS).

---

## 5. 6 Màn hình Trọng tâm trên Android App

1. **Dashboard (`Home`):** Điểm ước tính (`L + R / 900`), Giai đoạn hiện tại & tiến độ, Kế hoạch học hôm nay (Adaptive Missions), Nút mở Diagnostic Test / Quick 10 / 4-Stage Roadmap / Credits & Licenses.
2. **Vocabulary (`Từ vựng`):** Lọc 8 chủ đề TOEIC & CEFR, tra cứu FTS5, Flashcard FSRS 4 mức (`Again`/`Hard`/`Good`/`Easy`) kèm dự đoán ngày ôn, Paraphrasing Studio.
3. **Listening (`Nghe`):** Part 1–4 với ảnh offline Part 1, phát âm phân biệt giọng Nam/Nữ + tốc độ (`0.85x`/`1.0x`/`1.15x`), mở Transcript sau khi chọn đáp án, Replay & Shadowing với `WordMatcher`.
4. **Reading (`Đọc`):** Part 5–7 (cả bài đọc đơn/đôi/ba đoạn), chạm vào bất kỳ từ nào trong bài để tra nghĩa offline & thêm vào FSRS, Highlight bằng chứng (Evidence Highlighting), bấm giờ từng câu & Grammar Hub.
5. **Mistakes (`Sổ lỗi`):** Lọc theo 6 nguyên nhân sai & Part 1–7, gán/chỉnh nguyên nhân sai, xem giải thích, nút **"Luyện câu tương tự"** sinh bài tập nhắm đúng điểm yếu.
6. **Mock Test (`Thi thử`):** Diagnostic Test (28 câu), Full Mock Test (200 câu · 120 phút), Mini-Test Reading (50 câu), lưu trạng thái làm dở để tiếp tục bất cứ lúc nào, chấm điểm ước tính L+R & so sánh lịch sử thi.
