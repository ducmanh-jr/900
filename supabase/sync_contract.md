# TOEIC 990 Offline-First Sync & API Contract

## 1. Outbox Pattern (`sync_queue`)
Mọi sự kiện học tập được ghi đồng thời vào bảng nghiệp vụ Room và `sync_queue` trong 1 database transaction:
- `REVIEW_LOG`: Kết quả ôn FSRS từ vựng (`word_id`, `rating`, `reviewed_at`, `stability`, `difficulty`).
- `TOEIC_ATTEMPT`: Lượt trả lời câu hỏi Part 1–7 (`question_id`, `part`, `is_correct`, `time_spent_ms`, `error_category`, `session_id`).
- `MOCK_SESSION_COMPLETED`: Kết quả thi thử / Diagnostic (`mode`, `estimated_listening`, `estimated_reading`, `estimated_total`).
- `MISTAKE_RESOLVED`: Đánh dấu đã khắc phục câu trong Sổ lỗi.

## 2. REST / Edge Endpoints
- `POST /v1/sync/push`: Nhận batch sự kiện kèm `idempotency_key` để chống ghi trùng.
- `GET /v1/sync/pull?cursor=...`: Kéo thay đổi mới nhất từ thiết bị khác.
- `GET /v1/content/manifest`: Kiểm tra phiên bản `seed_content.db` mới.
- `POST /v1/ai/explain`: Giải thích sâu câu hỏi Part 5–7 / Paraphrasing (kiểm tra quota Free/Pro).
- `GET /v1/subscription/me`: Trả về gói `free` / `pro` và hạn mức lượt AI còn lại.
