# TOEIC 990 – Personalized Learning System

Hệ thống luyện thi **TOEIC Listening & Reading (Mục tiêu 900/990)** cá nhân hóa trên Android Native (Kotlin + Jetpack Compose), kết hợp thuật toán lặp lại ngắt quãng **FSRS v5**, **Adaptive Study Planner**, **Sổ lỗi 6 nguyên nhân**, **Shadowing**, **Tap-to-Lookup offline** và **Mock Test 200 câu** chuẩn cấu trúc 7 Part.

## Cấu trúc Dự án

- `android-app/` — Ứng dụng Android (Clean Architecture + MVVM + Hilt + Room + Jetpack Compose):
  - `:core:model` — Domain models TOEIC 7 Part, lộ trình 4 giai đoạn, 8 chủ đề công sở, 6 nguyên nhân sai.
  - `:core:srs` — FSRS v5 Spaced Repetition Scheduler + interval previews.
  - `:core:adaptive` — `ToeicScoreEstimator`, `AdaptiveStudyPlanner`, `MockExamBuilder` (200 câu / Diagnostic 28 câu / Mini Reading 50 câu), `WordMatcher` (Shadowing).
  - `:core:database` — Read-only `seed_content.db` (FTS5) + Room `UserDatabase` v2 + Outbox `sync_queue`.
  - `:app` — 6 màn hình trọng tâm: `Dashboard`, `Vocabulary & Paraphrase`, `Listening (Part 1–4)`, `Reading (Part 5–7 & Grammar Hub)`, `Mistake Notebook`, `Mock Test`.
- `content-engine/` — Python Content Pipeline xuất `seed_content.db` (5.000 từ Anh–Việt, 1.107 câu TOEIC Part 1–7, 25 ảnh Part 1, 24 cặp Paraphrase, 10 Grammar Guides, kiểm toán giấy phép).
- `supabase/` — PostgreSQL migrations (`001_init.sql`, `002_toeic_990.sql`) + RLS & sync contract.
- `docs/` & `MASTER_PLAN.md` — Tài liệu PRD và kiến trúc hệ thống.

## Tải APK & Cập nhật OTA (Tự động thông báo trong app)

- **Link tải APK trực tiếp cho điện thoại:** `https://raw.githubusercontent.com/ducmanh-jr/900/main/releases/toeic990-latest.apk`
- **Manifest phiên bản:** `releases/version.json`
- **Cập nhật phiên bản mới (giữ nguyên dữ liệu học trên máy):**
  Mỗi khi chỉnh sửa code và muốn đẩy bản cập nhật mới lên GitHub để điện thoại tự nhận thông báo cập nhật trong app:
  ```powershell
  .\scripts\publish-update.ps1 -VersionName "1.0.1" -Notes "Mô tả thay đổi mới"
  ```
  Ứng dụng sẽ tự động kiểm tra `releases/version.json`, hiển thị thông báo có bản mới trên Dashboard, tải APK và cài đè giữ nguyên dữ liệu học tập (`user_learning.db`).

## Kiểm thử & Build

```bash
# Python Content Engine tests
cd content-engine
python -m unittest discover -s tests -v

# Android Unit Tests & Debug APK
cd android-app
gradle :core:srs:test :core:adaptive:test :app:assembleDebug
```

## Bản quyền & Dữ liệu Mở
Ngân hàng câu hỏi và từ vựng sử dụng nguồn mở hợp lệ (MIT, CC BY-SA 4.0, CC BY 4.0, BSD, Pexels License, CC0) kèm truy xuất nguồn trong ứng dụng. **Không sử dụng đề thi có bản quyền của ETS.**
