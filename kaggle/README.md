# Hướng dẫn Huấn luyện Gia sư AI TOEIC 990 trên Kaggle (Miễn phí 100%)

1. Mở [Kaggle](https://www.kaggle.com/) -> **Create -> New Notebook** -> **File -> Import Notebook** và tải file `toeic_ai_tutor_finetune.ipynb` lên.
2. (Khuyên dùng) Upload file `android-app/app/src/main/assets/toeic_content.sqlite` thành một Kaggle Dataset riêng và bấm **Add Input** vào notebook để mô hình học toàn bộ từ vựng + cặp câu EN–VI thật của ứng dụng.
3. Ở thanh bên phải Kaggle Notebook:
   - **Accelerator**: chọn `GPU T4 x2` hoặc `GPU P100` (miễn phí 30 giờ/tuần).
   - **Internet**: bật `On`.
4. Chạy lần lượt các cell để fine-tune **Qwen2.5-1.5B-Instruct** bằng QLoRA 4-bit (~15–20 phút).
5. Kết nối mô hình với App Android `TOEIC 990`:
   - Mở FastAPI server ở cell cuối (kèm `cloudflared` / `ngrok`) hoặc deploy lên HuggingFace Space miễn phí.
   - Trong app `TOEIC 990`, mở **Gia sư AI** -> biểu tượng **Cài đặt** -> chọn **Kaggle / HuggingFace / Local LLM** -> dán URL `https://<domain>/v1/chat/completions` -> **Lưu cấu hình AI**.
