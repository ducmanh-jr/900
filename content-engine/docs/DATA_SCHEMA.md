# SEED CONTENT DATABASE SCHEMA (v2.0 - TOEIC 990)

`seed_content.db` là cơ sở dữ liệu SQLite **chỉ đọc (Read-Only)** đóng gói cùng ứng dụng Android.

## Bảng dữ liệu
- `words`, `definitions`, `examples`, `words_fts` (FTS5): 5.000+ từ vựng Anh–Việt kèm IPA US/UK, CEFR, ảnh WebP minh họa và thẻ chủ đề TOEIC (`toeic_office`, `toeic_business`, `toeic_travel`, `toeic_finance`, `toeic_employment`, `toeic_marketing`, `toeic_purchasing`, `toeic_logistics`).
- `toeic_questions`: 1.107 câu hỏi mô phỏng TOEIC Part 1–7 (MIT License từ `kdeppaei/toeic-question-ocean`), kèm `difficulty` (`400`/`600`/`800`), `group_id`, `skill_tag`, `passage`, `audio_text`, `image_asset`, `evidence`, `explanation_vi`, `tactic_hint`.
- `paraphrases`: Các cặp diễn đạt tương đương trọng tâm Part 3, 4, 7 (`purchase = buy`, `postpone = delay`, ...).
- `grammar_guides`: Chuyên đề ngữ pháp Part 5–6 kèm công thức, ví dụ Anh–Việt và bẫy thường gặp.
- `lessons`, `exercises`: Các micro-lesson nền tảng.
- `licenses`, `content_sources`, `content_provenance`: Truy xuất bản quyền phục vụ màn hình **Credits & Open Data Licenses**.
