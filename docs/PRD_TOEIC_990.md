# Product Requirements Document (PRD): TOEIC 990 – Personalized Learning System

## 1. Mục tiêu Sản phẩm
Xây dựng hệ thống luyện thi TOEIC Listening & Reading cá nhân hóa trên Android (offline-first, đồng bộ Supabase), đưa người học từ nền tảng đến mục tiêu **900/990** thông qua Diagnostic đầu vào, Adaptive Study Planner, FSRS Spaced Repetition, Sổ lỗi phân loại 6 nguyên nhân và Thi thử 200 câu chuẩn cấu trúc.

## 2. Đối tượng & Tiêu chuẩn Thành công
- Người học Việt Nam nhắm mục tiêu 650 -> 800 -> 900+ TOEIC L&R.
- Chỉ số cốt lõi:
  - Hoàn thành Diagnostic Test trong <= 15 phút để có lộ trình ngay lập tức.
  - Theo dõi chính xác % đúng và thời gian/câu cho từng Part (1–7).
  - Tự động giảm tỷ lệ lỗi lặp lại thông qua FSRS và bài luyện câu tương tự từ Sổ lỗi.

## 3. Yêu cầu Chức năng (Functional Requirements)

### FR-1: Diagnostic Test & Level Calibration
- 28 câu (4 câu/Part phân bổ độ khó `400`, `600`, `800`).
- Tính điểm ước tính ban đầu (`Listening`, `Reading`, `Total`), xác định giai đoạn (`Foundation`, `Intermediate`, `Advanced`, `Mastery`) và xếp hạng các Part từ yếu nhất đến mạnh nhất.

### FR-2: Adaptive Learning & Study Planner Engine
- Đầu vào: `ToeicAttempt` (Part, độ khó, đúng/sai, `timeSpentMs`, `errorCategory`), `UserVocabulary` (từ đến hạn), `MistakeEntry` (số lỗi chưa khắc phục).
- Phát hiện "Slow Accuracy Trap": Part có accuracy >= 80% nhưng `avgTimeMs` vượt ngưỡng chuẩn -> gợi ý Speed Drill.
- Sinh tối đa 5 nhiệm vụ học tập ưu tiên mỗi ngày trên Dashboard.

### FR-3: Vocabulary & Paraphrasing + FSRS v5
- Kho 5.000 từ Anh–Việt (IPA US/UK, nghĩa Việt/Anh, ví dụ, WebP minh họa, tag theo 8 chủ đề TOEIC: Office, Business, Travel, Finance, Employment, Marketing, Purchasing, Logistics).
- Ôn tập 4 mức FSRS (`Again`, `Hard`, `Good`, `Easy`) với hiển thị khoảng thời gian ôn tiếp theo (`1m`, `10m`, `1d`, `4d`, ...).
- Kho **Paraphrasing Pairs** phục vụ trực tiếp Part 3, 4, 7.

### FR-4: Listening Practice (Part 1–4) + Shadowing
- Part 1: hiển thị ảnh công sở offline + phát 4 lựa chọn A–D.
- Part 2: câu hỏi + 3 lựa chọn A–C.
- Part 3 & 4: hội thoại/độc白 theo nhóm 3 câu, phân biệt vai `M:` / `W:` bằng tốc độ/cao độ TTS.
- Ẩn transcript trong lúc chọn đáp án (chỉ mở sau khi trả lời), hỗ trợ nghe lại và luyện Shadowing chấm từng từ bằng `WordMatcher`.

### FR-5: Reading Practice (Part 5–7) + Tap-to-Lookup + Evidence Highlighting
- Part 5, Part 6 (nhóm 4 câu), Part 7 (đơn/đôi/ba đoạn).
- Chạm vào từ bất kỳ trong đoạn văn/câu hỏi để tra nghĩa offline từ `seed_content.db` và lưu vào FSRS.
- Highlight câu bằng chứng (`evidence`) trong đoạn văn sau khi nộp đáp án (với các câu có chú thích bằng chứng).
- Tích hợp Grammar Hub theo các chuyên đề trọng tâm TOEIC.

### FR-6: Mistake Notebook (6 Error Categories) & Similar Drill
- Tự động ghi nhận câu trả lời sai vào Sổ lỗi.
- Phân loại theo 6 nguyên nhân: `VOCABULARY`, `GRAMMAR`, `LISTENING_SOUND`, `PARAPHRASING`, `DISTRACTOR`, `TIME_PRESSURE`.
- Cho phép sinh ngay bài luyện tập 5–10 câu cùng Part & chủ điểm để khắc phục.

### FR-7: Mock Test Engine (200 Câu · 120 Phút)
- Xây dựng đề thi 200 câu chuẩn phân bổ: P1(6) + P2(25) + P3(39) + P4(30) + P5(30) + P6(16) + P7(54) không trùng lặp câu và giữ nguyên nhóm đoạn văn.
- Đồng hồ đếm ngược 120 phút, thanh điều hướng câu hỏi, tự động lưu nháp vào Room để **Resume** nếu thoát giữa chừng.
- Báo cáo điểm ước tính Listening + Reading, đối chiếu lịch sử các lần thi.

## 4. Quy định Pháp lý & Nội dung
- Tuyệt đối không sử dụng đề thi thật có bản quyền của ETS.
- Toàn bộ ngân hàng câu hỏi và ảnh Part 1 đi kèm metadata nguồn & giấy phép (MIT / Pexels / CC BY-SA 4.0 / CC0) hiển thị trong mục **Credits & Open Data Licenses**.
