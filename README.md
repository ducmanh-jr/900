# TOEIC 990 – Personalized Learning System

[![Download APK](https://img.shields.io/badge/T%E1%BA%A3i_APK_Android-v1.3.0_(28.5_MB)-0078D4?style=for-the-badge&logo=android&logoColor=white)](https://github.com/ducmanh-jr/900/raw/main/releases/toeic990-latest.apk)
[![Version](https://img.shields.io/badge/Version-v1.3.0_(Build_10)-107C10?style=for-the-badge)](https://raw.githubusercontent.com/ducmanh-jr/900/main/releases/version.json)

Hệ thống luyện thi **TOEIC Listening & Reading (Mục tiêu 900/990)** cá nhân hóa trên Android Native (Kotlin + Jetpack Compose), kết hợp thuật toán lặp lại ngắt quãng **FSRS v5**, **Adaptive Study Planner**, **Sổ lỗi 6 nguyên nhân**, **Shadowing**, **Tap-to-Lookup offline** và **Mock Test 200 câu** chuẩn cấu trúc 7 Part.

---

## Tải về & Cài đặt trên Điện thoại Android

👉 **[Bấm vào đây để tải file cài đặt TOEIC 990 (toeic990-latest.apk · v1.3.0)](https://github.com/ducmanh-jr/900/raw/main/releases/toeic990-latest.apk)**

- Hỗ trợ **Android 8.0+ (API 26+)**, chạy hoàn toàn **offline** sau khi cài đặt.
- **Tự động cập nhật OTA trong app:** Mỗi lần có phiên bản mới trên GitHub (`releases/version.json`), ứng dụng tự hiện thông báo cập nhật ngay trên màn hình Dashboard, tải về và cài đè **giữ nguyên toàn bộ dữ liệu học tập**.

---

## Cấu trúc Dự án

- `android-app/` — Ứng dụng Android (Clean Architecture + MVVM + Hilt + Room + Jetpack Compose):
  - `:core:model` — Domain models TOEIC 7 Part, lộ trình 4 giai đoạn, 8 chủ đề công sở, 6 nguyên nhân sai.
  - `:core:srs` — FSRS v5 Spaced Repetition Scheduler + interval previews.
  - `:core:adaptive` — `ToeicScoreEstimator`, `AdaptiveStudyPlanner`, `MockExamBuilder` (200 câu / Diagnostic 28 câu / Mini Reading 50 câu), `WordMatcher` (Shadowing).
  - `:core:database` — Read-only `seed_content.db` (FTS5 + `word_forms` tra cứu bất quy tắc) + Room `UserDatabase` v2 + Outbox `sync_queue`.
  - `:app` — 6 màn hình trọng tâm (`Dashboard`, `Vocabulary & Collocations`, `Listening Part 1–4`, `Reading Part 5–7 & Grammar/Chiến thuật`, `Mistake Notebook`, `Mock Test`) + `AppUpdateManager` OTA.
- `content-engine/` — Python Content Pipeline xuất `seed_content.db` (5.000 từ Anh–Việt, 16.735 `word_forms`, 1.107 câu TOEIC Part 1–7, 25 ảnh Part 1, 24 cặp Paraphrase, 48 Collocations, 10 Grammar Guides, 22 Thẻ chiến thuật & từ dễ nhầm).
- `supabase/` — PostgreSQL migrations (`001_init.sql`, `002_toeic_990.sql`) + RLS & sync contract.
- `docs/` & `MASTER_PLAN.md` — Tài liệu PRD và kiến trúc hệ thống.

## Quy trình phát hành bản cập nhật mới (OTA)

Mỗi khi chỉnh sửa code và muốn đẩy bản cập nhật mới lên GitHub để điện thoại tự nhận thông báo trong app:

```powershell
.\scripts\publish-update.ps1 -VersionName "1.0.2" -Notes "Mô tả thay đổi mới"
```

Script sẽ tự động tăng `APP_VERSION_CODE`, chạy unit tests, build APK, cập nhật `releases/toeic990-latest.apk` & `releases/version.json`, rồi commit và push lên `origin main`.

## Kiểm thử & Build thủ công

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
