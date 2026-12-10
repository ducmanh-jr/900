"""MIT/Self-authored TOEIC 990 curriculum lessons (Stages 1-4) and Graphic/400-level supplementary items."""

from __future__ import annotations

import re

CURATED_EXTRA_TOEIC_QUESTIONS: list[dict] = [
    # Part 3 Graphic Set 1 (P3-GR1): Conference Room Schedule (600/400)
    {
        "id": "P3-GR1-Q1",
        "part": "3",
        "difficulty": "400",
        "group_id": "P3-GR1",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Đọc hiểu bảng biểu / số liệu",
        "prompt": "Why does the woman want to move the quarterly budget review?",
        "passage": "[TABLE: Room Schedule - Floor 4]\nRoom 4A | 09:00 - 10:30 | Product Design Team\nRoom 4B | 10:00 - 11:30 | Client Orientation\nRoom 4C | 11:00 - 12:30 | Budget Review (Booked)\nRoom 4D | 13:30 - 15:00 | Available",
        "audio_text": "W: Hi Marcus, our quarterly budget review is currently scheduled for 11:00 A.M., right before lunch. Could we push it back to the afternoon? Our regional finance director won't land until noon. M: Let me check the fourth-floor calendar. Room 4D is open from 1:30 to 3:00 P.M. W: Perfect. Let's reserve that one so she has time to settle in.",
        "image_asset": "",
        "options": [
            "A projector in Room 4C is broken.",
            "An executive's flight arrives at noon.",
            "The client orientation ran late.",
            "Lunch was moved to 11:00 A.M.",
        ],
        "correct_index": 1,
        "evidence": "Our regional finance director won't land until noon.",
        "evidence_location": "Lượt thoại đầu tiên",
        "explanation_vi": "Đáp án đúng: \"An executive's flight arrives at noon.\". Người phụ nữ xin dời lịch vì giám đốc tài chính khu vực trưa mới hạ cánh (land until noon).",
        "tactic_hint": "Part 3 Graphic: Nghe lý do thay đổi trước rồi đối chiếu với tên phòng/giờ trống trên bảng.",
        "tags": ["part3", "graphic", "schedule"],
        "source_id": "curated",
    },
    {
        "id": "P3-GR1-Q2",
        "part": "3",
        "difficulty": "600",
        "group_id": "P3-GR1",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Đọc hiểu bảng biểu / số liệu",
        "prompt": "Look at the graphic. Which room will the speakers use for the budget review?",
        "passage": "[TABLE: Room Schedule - Floor 4]\nRoom 4A | 09:00 - 10:30 | Product Design Team\nRoom 4B | 10:00 - 11:30 | Client Orientation\nRoom 4C | 11:00 - 12:30 | Budget Review (Booked)\nRoom 4D | 13:30 - 15:00 | Available",
        "audio_text": "W: Hi Marcus, our quarterly budget review is currently scheduled for 11:00 A.M., right before lunch. Could we push it back to the afternoon? Our regional finance director won't land until noon. M: Let me check the fourth-floor calendar. Room 4D is open from 1:30 to 3:00 P.M. W: Perfect. Let's reserve that one so she has time to settle in.",
        "image_asset": "",
        "options": ["Room 4A", "Room 4B", "Room 4C", "Room 4D"],
        "correct_index": 3,
        "evidence": "Room 4D is open from 1:30 to 3:00 P.M.",
        "evidence_location": "Bảng lịch phòng · Dòng 4",
        "explanation_vi": "Đáp án đúng: \"Room 4D\". Hai người chốt đặt phòng trống vào buổi chiều (1:30–3:00 P.M.), trên bảng chính là Room 4D.",
        "tactic_hint": "Part 3 Graphic: Cẩn thận bẫy nhắc tên phòng cũ (Room 4C lúc 11:00) vs phòng mới chọn.",
        "tags": ["part3", "graphic", "schedule"],
        "source_id": "curated",
    },
    {
        "id": "P3-GR1-Q3",
        "part": "3",
        "difficulty": "600",
        "group_id": "P3-GR1",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Mục đích & Ý định",
        "prompt": "What does the woman imply about the finance director?",
        "passage": "[TABLE: Room Schedule - Floor 4]\nRoom 4A | 09:00 - 10:30 | Product Design Team\nRoom 4B | 10:00 - 11:30 | Client Orientation\nRoom 4C | 11:00 - 12:30 | Budget Review (Booked)\nRoom 4D | 13:30 - 15:00 | Available",
        "audio_text": "W: Hi Marcus, our quarterly budget review is currently scheduled for 11:00 A.M., right before lunch. Could we push it back to the afternoon? Our regional finance director won't land until noon. M: Let me check the fourth-floor calendar. Room 4D is open from 1:30 to 3:00 P.M. W: Perfect. Let's reserve that one so she has time to settle in.",
        "image_asset": "",
        "options": [
            "She will need a little time after arriving.",
            "She prefers presenting in the morning.",
            "She has already visited Room 4D.",
            "She is leading the client orientation.",
        ],
        "correct_index": 0,
        "evidence": "Let's reserve that one so she has time to settle in.",
        "evidence_location": "Lượt thoại cuối",
        "explanation_vi": "Đáp án đúng: \"She will need a little time after arriving.\". Cụm \"have time to settle in\" tương ứng với cần thời gian ổn định sau khi hạ cánh.",
        "tactic_hint": "Part 3: Câu hỏi ngụ ý (imply) luôn nằm gần cuối đoạn thoại với cách diễn đạt paraphrase.",
        "tags": ["part3", "paraphrase", "intent"],
        "source_id": "curated",
    },
    # Part 4 Graphic Set 1 (P4-GR1): Express Shipping Rate Chart
    {
        "id": "P4-GR1-Q1",
        "part": "4",
        "difficulty": "400",
        "group_id": "P4-GR1",
        "skill_tag": "Bài nói & Bảng biểu (Part 4 Graphic)",
        "literacy_skill": "Mục đích & Ý định",
        "prompt": "What is the main topic of this announcement?",
        "passage": "[TABLE: Courier Delivery Options]\nStandard Ground | 3-5 days | $12\nPriority Two-Day | 2 business days | $24\nOvernight Air | Next morning | $42\nSame-Day City | Within 4 hours | $55",
        "audio_text": "M: Attention, warehouse coordinators. Because a major snowstorm has delayed highway freight across the northern corridor, we are temporarily waiving the upgrade fee for orders weighing under five kilograms. Any package that needs to reach clients within 48 business hours should be routed using the second option on your dispatch chart rather than standard ground. Please scan each parcel's barcode before 4 P.M.",
        "image_asset": "",
        "options": [
            "A seasonal discount for online shoppers",
            "Adjusted shipping procedures due to weather",
            "Hiring new courier drivers",
            "Relocating the northern warehouse",
        ],
        "correct_index": 1,
        "evidence": "Because a major snowstorm has delayed highway freight across the northern corridor",
        "evidence_location": "Câu mở đầu bài nói",
        "explanation_vi": "Đáp án đúng: \"Adjusted shipping procedures due to weather\". Bão tuyết làm chậm vận tải đường bộ nên kho điều chỉnh phương thức gửi hàng.",
        "tactic_hint": "Part 4 Graphic: Nắm nguyên nhân và hành động ngay 2 câu đầu của bài thông báo.",
        "tags": ["part4", "graphic", "logistics"],
        "source_id": "curated",
    },
    {
        "id": "P4-GR1-Q2",
        "part": "4",
        "difficulty": "600",
        "group_id": "P4-GR1",
        "skill_tag": "Bài nói & Bảng biểu (Part 4 Graphic)",
        "literacy_skill": "Đọc hiểu bảng biểu / số liệu",
        "prompt": "Look at the graphic. Which rate normally applies to the shipping tier the speaker recommends?",
        "passage": "[TABLE: Courier Delivery Options]\nStandard Ground | 3-5 days | $12\nPriority Two-Day | 2 business days | $24\nOvernight Air | Next morning | $42\nSame-Day City | Within 4 hours | $55",
        "audio_text": "M: Attention, warehouse coordinators. Because a major snowstorm has delayed highway freight across the northern corridor, we are temporarily waiving the upgrade fee for orders weighing under five kilograms. Any package that needs to reach clients within 48 business hours should be routed using the second option on your dispatch chart rather than standard ground. Please scan each parcel's barcode before 4 P.M.",
        "image_asset": "",
        "options": ["$12", "$24", "$42", "$55"],
        "correct_index": 1,
        "evidence": "routed using the second option on your dispatch chart",
        "evidence_location": "Bảng cước vận chuyển · Dòng 2",
        "explanation_vi": "Đáp án đúng: \"$24\". Người nói gợi ý gói giao trong 48 giờ làm việc (2 business days) — tương ứng dòng thứ 2 Priority Two-Day ($24).",
        "tactic_hint": "Part 4 Graphic: Kết hợp thông tin '48 business hours' / 'second option' với cột giá bên phải.",
        "tags": ["part4", "graphic", "logistics"],
        "source_id": "curated",
    },
    {
        "id": "P4-GR1-Q3",
        "part": "4",
        "difficulty": "600",
        "group_id": "P4-GR1",
        "skill_tag": "Bài nói & Bảng biểu (Part 4 Graphic)",
        "literacy_skill": "Điều kiện & Mốc thời gian",
        "prompt": "What are listeners instructed to do before 4 P.M.?",
        "passage": "[TABLE: Courier Delivery Options]\nStandard Ground | 3-5 days | $12\nPriority Two-Day | 2 business days | $24\nOvernight Air | Next morning | $42\nSame-Day City | Within 4 hours | $55",
        "audio_text": "M: Attention, warehouse coordinators. Because a major snowstorm has delayed highway freight across the northern corridor, we are temporarily waiving the upgrade fee for orders weighing under five kilograms. Any package that needs to reach clients within 48 business hours should be routed using the second option on your dispatch chart rather than standard ground. Please scan each parcel's barcode before 4 P.M.",
        "image_asset": "",
        "options": [
            "Contact northern highway dispatchers",
            "Scan every package's barcode",
            "Weigh all trucks at the gate",
            "Collect upgrade fees from clients",
        ],
        "correct_index": 1,
        "evidence": "Please scan each parcel's barcode before 4 P.M.",
        "evidence_location": "Câu kết bài nói",
        "explanation_vi": "Đáp án đúng: \"Scan every package's barcode\". \"parcel\" được paraphrase thành \"package\".",
        "tactic_hint": "Part 4: Câu cuối thường chứa yêu cầu hành động (action item) kèm hạn giờ.",
        "tags": ["part4", "paraphrase"],
        "source_id": "curated",
    },
    # Part 3 Graphic Set 2 (P3-GR2): Trade Fair Booth Floor Plan
    {
        "id": "P3-GR2-Q1",
        "part": "3",
        "difficulty": "600",
        "group_id": "P3-GR2",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Đọc hiểu bảng biểu / số liệu",
        "prompt": "What does the man ask the woman to check?",
        "passage": "[TABLE: Exhibition Booth Pricing]\nZone A (Main Entrance) | 18 sqm | $1,400\nZone B (Central Aisles) | 12 sqm | $950\nZone C (Demo Stage) | 15 sqm | $1,150\nZone D (Corner Lounge) | 9 sqm | $700",
        "audio_text": "M: Have we finalized our booth reservation for next month's Tech Expo? Our marketing budget cap for floor space is $1,000. W: Yes, I looked at the floor plan this morning. Zone A near the entrance is well over budget, and Zone C by the stage is $150 above our limit too. M: Then let's book the central aisle space—it still gets heavy foot traffic.",
        "image_asset": "",
        "options": [
            "Hotel availability near the expo",
            "Whether their booth reservation is finalized",
            "The weight limit for display banners",
            "Ticket prices for guest speakers",
        ],
        "correct_index": 1,
        "evidence": "Have we finalized our booth reservation for next month's Tech Expo?",
        "evidence_location": "Lượt thoại mở đầu",
        "explanation_vi": "Đáp án đúng: \"Whether their booth reservation is finalized\". Nam nhân viên hỏi về tình trạng đặt gian hàng triển lãm.",
        "tactic_hint": "Part 3: Chú ý câu hỏi mở đầu xác định bối cảnh.",
        "tags": ["part3", "marketing"],
        "source_id": "curated",
    },
    {
        "id": "P3-GR2-Q2",
        "part": "3",
        "difficulty": "600",
        "group_id": "P3-GR2",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Đọc hiểu bảng biểu / số liệu",
        "prompt": "Look at the graphic. Which booth zone will the company probably reserve?",
        "passage": "[TABLE: Exhibition Booth Pricing]\nZone A (Main Entrance) | 18 sqm | $1,400\nZone B (Central Aisles) | 12 sqm | $950\nZone C (Demo Stage) | 15 sqm | $1,150\nZone D (Corner Lounge) | 9 sqm | $700",
        "audio_text": "M: Have we finalized our booth reservation for next month's Tech Expo? Our marketing budget cap for floor space is $1,000. W: Yes, I looked at the floor plan this morning. Zone A near the entrance is well over budget, and Zone C by the stage is $150 above our limit too. M: Then let's book the central aisle space—it still gets heavy foot traffic.",
        "image_asset": "",
        "options": ["Zone A", "Zone B", "Zone C", "Zone D"],
        "correct_index": 1,
        "evidence": "let's book the central aisle space",
        "evidence_location": "Bảng giá gian hàng · Dòng 2",
        "explanation_vi": "Đáp án đúng: \"Zone B\". Ngân sách $1,000 loại Zone A ($1,400) và Zone C ($1,150); người đàn ông chọn \"central aisle space\" chính là Zone B ($950).",
        "tactic_hint": "Part 3 Graphic: Khớp cụm mô tả vị trí (central aisle) hoặc số tiền chênh lệch với dòng trong bảng.",
        "tags": ["part3", "graphic", "marketing"],
        "source_id": "curated",
    },
    {
        "id": "P3-GR2-Q3",
        "part": "3",
        "difficulty": "800",
        "group_id": "P3-GR2",
        "skill_tag": "Hội thoại & Bảng biểu (Part 3 Graphic)",
        "literacy_skill": "Chi tiết định vị",
        "prompt": "Why does the man favor the central aisle space?",
        "passage": "[TABLE: Exhibition Booth Pricing]\nZone A (Main Entrance) | 18 sqm | $1,400\nZone B (Central Aisles) | 12 sqm | $950\nZone C (Demo Stage) | 15 sqm | $1,150\nZone D (Corner Lounge) | 9 sqm | $700",
        "audio_text": "M: Have we finalized our booth reservation for next month's Tech Expo? Our marketing budget cap for floor space is $1,000. W: Yes, I looked at the floor plan this morning. Zone A near the entrance is well over budget, and Zone C by the stage is $150 above our limit too. M: Then let's book the central aisle space—it still gets heavy foot traffic.",
        "image_asset": "",
        "options": [
            "It includes complimentary power outlets.",
            "Many visitors walk past it.",
            "It is the largest booth available.",
            "It sits right beside the demo stage.",
        ],
        "correct_index": 1,
        "evidence": "it still gets heavy foot traffic",
        "evidence_location": "Lượt thoại cuối",
        "explanation_vi": "Đáp án đúng: \"Many visitors walk past it.\". \"heavy foot traffic\" là cách nói quen thuộc chỉ nhiều lượt khách qua lại.",
        "tactic_hint": "Part 3: Học thuộc idiom công sở 'heavy foot traffic' = nhiều người đi ngang qua.",
        "tags": ["part3", "paraphrase"],
        "source_id": "curated",
    },
    # Part 6 Mức 400 (1 group x 4 Qs) to guarantee Level-400 coverage for Part 6
    {
        "id": "P6-F400-Q1",
        "part": "6",
        "difficulty": "400",
        "group_id": "P6-F400",
        "skill_tag": "Từ loại (Word Form)",
        "literacy_skill": "",
        "prompt": "Choose the best word or phrase for blank [1].",
        "passage": "MEMO\nTo: All Office Staff\nFrom: Operations Team\nDate: October 4\n\nPlease note that our building's main elevator will undergo _____ [1] maintenance this Saturday morning from 8:00 A.M. to 11:30 A.M. _____ [2] this period, employees visiting the third floor are asked to use the east staircase. _____ [3]. Once the inspection is finished, normal service _____ [4] by noon.",
        "audio_text": "",
        "image_asset": "",
        "options": ["schedule", "scheduled", "schedules", "scheduling"],
        "correct_index": 1,
        "evidence": "will undergo scheduled maintenance",
        "evidence_location": "Câu 1 đoạn 1",
        "explanation_vi": "Đáp án đúng: \"scheduled\". Cần tính từ/quá khứ phân từ bổ nghĩa cho danh từ \"maintenance\" -> scheduled maintenance (bảo trì theo lịch).",
        "tactic_hint": "Part 6 mức 400: Xét ngay danh từ đứng sau chỗ trống để chọn tính từ bổ nghĩa phù hợp.",
        "tags": ["word-form", "adjective"],
        "source_id": "curated",
    },
    {
        "id": "P6-F400-Q2",
        "part": "6",
        "difficulty": "400",
        "group_id": "P6-F400",
        "skill_tag": "Giới từ (Preposition)",
        "literacy_skill": "",
        "prompt": "Choose the best word or phrase for blank [2].",
        "passage": "MEMO\nTo: All Office Staff\nFrom: Operations Team\nDate: October 4\n\nPlease note that our building's main elevator will undergo _____ [1] maintenance this Saturday morning from 8:00 A.M. to 11:30 A.M. _____ [2] this period, employees visiting the third floor are asked to use the east staircase. _____ [3]. Once the inspection is finished, normal service _____ [4] by noon.",
        "audio_text": "",
        "image_asset": "",
        "options": ["During", "While", "Although", "Because"],
        "correct_index": 0,
        "evidence": "During this period",
        "evidence_location": "Câu 2 đoạn 1",
        "explanation_vi": "Đáp án đúng: \"During\". Phía sau là cụm danh từ \"this period\" (không có động từ chia thì) -> phải dùng giới từ During (trong suốt khoảng thời gian), loại các liên từ While/Although/Because.",
        "tactic_hint": "Part 6: Sau chỗ trống là cụm danh từ -> loại ngay liên từ (While/Although/Because).",
        "tags": ["preposition", "conjunction"],
        "source_id": "curated",
    },
    {
        "id": "P6-F400-Q3",
        "part": "6",
        "difficulty": "400",
        "group_id": "P6-F400",
        "skill_tag": "Hoàn thành đoạn văn (Part 6)",
        "literacy_skill": "",
        "prompt": "Choose the best sentence for blank [3].",
        "passage": "MEMO\nTo: All Office Staff\nFrom: Operations Team\nDate: October 4\n\nPlease note that our building's main elevator will undergo _____ [1] maintenance this Saturday morning from 8:00 A.M. to 11:30 A.M. _____ [2] this period, employees visiting the third floor are asked to use the east staircase. _____ [3]. Once the inspection is finished, normal service _____ [4] by noon.",
        "audio_text": "",
        "image_asset": "",
        "options": [
            "Clear directional signs will be posted near the lobby.",
            "The annual picnic has been canceled because of rain.",
            "Free coffee mugs are available in the cafeteria.",
            "Our Tokyo branch hired ten new accountants.",
        ],
        "correct_index": 0,
        "evidence": "use the east staircase",
        "evidence_location": "Câu 2–3 đoạn 1",
        "explanation_vi": "Đáp án đúng: \"Clear directional signs will be posted near the lobby.\". Câu trước hướng dẫn dùng cầu thang phía đông nên câu tiếp theo nói biển chỉ dẫn sẽ được dán ở sảnh là mạch lạc nhất.",
        "tactic_hint": "Part 6 câu điền cả câu: Giữ đúng chủ đề cầu thang/biển chỉ đường ở câu liền trước.",
        "tags": ["part6", "sentence-insertion"],
        "source_id": "curated",
    },
    {
        "id": "P6-F400-Q4",
        "part": "6",
        "difficulty": "400",
        "group_id": "P6-F400",
        "skill_tag": "Thì động từ (Tense)",
        "literacy_skill": "",
        "prompt": "Choose the best verb form for blank [4].",
        "passage": "MEMO\nTo: All Office Staff\nFrom: Operations Team\nDate: October 4\n\nPlease note that our building's main elevator will undergo _____ [1] maintenance this Saturday morning from 8:00 A.M. to 11:30 A.M. _____ [2] this period, employees visiting the third floor are asked to use the east staircase. _____ [3]. Once the inspection is finished, normal service _____ [4] by noon.",
        "audio_text": "",
        "image_asset": "",
        "options": ["resumed", "resuming", "will resume", "to resume"],
        "correct_index": 2,
        "evidence": "Once the inspection is finished, normal service will resume by noon.",
        "evidence_location": "Câu cuối đoạn 1",
        "explanation_vi": "Đáp án đúng: \"will resume\". Mệnh đề \"Once + Hiện tại đơn\" chỉ sự kiện sắp tới thứ Bảy tuần này nên mệnh đề chính dùng thì tương lai đơn \"will resume\".",
        "tactic_hint": "Part 5/6: Sau dấu phẩy của mệnh đề 'Once/When + Hiện tại đơn', mệnh đề chính cần động từ chia thì tương lai.",
        "tags": ["tense", "future"],
        "source_id": "curated",
    },
    # Part 7 Mức 400 (2 sets x 2 Qs = 4 Qs) to guarantee Level-400 Part 7 coverage
    {
        "id": "P7-F401-Q1",
        "part": "7",
        "difficulty": "400",
        "group_id": "P7-F401",
        "skill_tag": "Đọc hiểu 1 đoạn (Part 7)",
        "literacy_skill": "Mục đích & Ý định",
        "prompt": "What is the purpose of this notice?",
        "passage": "NOTICE — PARKING LOT GATE REPAIR\n\nThe south staff parking gate will be painted and fitted with a new card reader on Tuesday, May 12, from 7:00 A.M. to 2:00 P.M. Drivers may enter through the north gate on Maple Street during those hours. Remember to display your employee parking permit on the dashboard.",
        "audio_text": "",
        "image_asset": "",
        "options": [
            "To announce an increase in monthly parking fees",
            "To inform drivers of temporary gate work",
            "To advertise new apartments on Maple Street",
            "To ask employees to return old keycards",
        ],
        "correct_index": 1,
        "evidence": "The south staff parking gate will be painted and fitted with a new card reader",
        "evidence_location": "Câu 1",
        "explanation_vi": "Đáp án đúng: \"To inform drivers of temporary gate work\". Thông báo sửa/sơn cổng bãi xe phía nam trong khung giờ 7:00–14:00 thứ Ba.",
        "tactic_hint": "Part 7: Câu hỏi mục đích thường nằm ở tiêu đề và câu đầu tiên.",
        "tags": ["part7", "single-passage", "notice"],
        "source_id": "curated",
    },
    {
        "id": "P7-F401-Q2",
        "part": "7",
        "difficulty": "400",
        "group_id": "P7-F401",
        "skill_tag": "Đọc hiểu 1 đoạn (Part 7)",
        "literacy_skill": "Định vị chi tiết",
        "prompt": "What are employees reminded to display?",
        "passage": "NOTICE — PARKING LOT GATE REPAIR\n\nThe south staff parking gate will be painted and fitted with a new card reader on Tuesday, May 12, from 7:00 A.M. to 2:00 P.M. Drivers may enter through the north gate on Maple Street during those hours. Remember to display your employee parking permit on the dashboard.",
        "audio_text": "",
        "image_asset": "",
        "options": [
            "Their driver's license",
            "A receipt from Maple Street",
            "Their staff parking permit",
            "A maintenance schedule",
        ],
        "correct_index": 2,
        "evidence": "Remember to display your employee parking permit on the dashboard.",
        "evidence_location": "Câu cuối",
        "explanation_vi": "Đáp án đúng: \"Their staff parking permit\". \"employee parking permit\" được paraphrase thành \"staff parking permit\".",
        "tactic_hint": "Part 7: Từ khóa 'reminded' tương đương với 'Remember to...'.",
        "tags": ["part7", "single-passage", "paraphrase"],
        "source_id": "curated",
    },
    {
        "id": "P7-F402-Q1",
        "part": "7",
        "difficulty": "400",
        "group_id": "P7-F402",
        "skill_tag": "Đọc hiểu 1 đoạn (Part 7)",
        "literacy_skill": "Định vị chi tiết",
        "prompt": "How long will the print shop's weekend discount last?",
        "passage": "ADVERTISEMENT — CEDAR PRINT SHOP\n\nNeed business cards, flyers, or conference posters? Visit Cedar Print Shop this weekend (Saturday and Sunday) to receive 20% off all color printing orders. Orders placed through our website before Sunday at 9:00 P.M. also qualify for free local delivery within two business days.",
        "audio_text": "",
        "image_asset": "",
        "options": ["One day", "Two days", "Five business days", "One month"],
        "correct_index": 1,
        "evidence": "this weekend (Saturday and Sunday) to receive 20% off",
        "evidence_location": "Câu 2",
        "explanation_vi": "Đáp án đúng: \"Two days\". Khuyến mãi diễn ra vào cuối tuần này (Thứ Bảy và Chủ Nhật = 2 ngày).",
        "tactic_hint": "Part 7: Quy đổi nhanh Saturday and Sunday -> Two days, tránh nhầm 'two business days' của giao hàng.",
        "tags": ["part7", "single-passage", "marketing"],
        "source_id": "curated",
    },
    {
        "id": "P7-F402-Q2",
        "part": "7",
        "difficulty": "400",
        "group_id": "P7-F402",
        "skill_tag": "Đọc hiểu 1 đoạn (Part 7)",
        "literacy_skill": "Điều kiện & Mốc thời gian",
        "prompt": "How can customers get free local delivery?",
        "passage": "ADVERTISEMENT — CEDAR PRINT SHOP\n\nNeed business cards, flyers, or conference posters? Visit Cedar Print Shop this weekend (Saturday and Sunday) to receive 20% off all color printing orders. Orders placed through our website before Sunday at 9:00 P.M. also qualify for free local delivery within two business days.",
        "audio_text": "",
        "image_asset": "",
        "options": [
            "By ordering online before 9:00 P.M. Sunday",
            "By picking up posters in person",
            "By printing only black-and-white cards",
            "By spending at least $100 in store",
        ],
        "correct_index": 0,
        "evidence": "Orders placed through our website before Sunday at 9:00 P.M. also qualify for free local delivery",
        "evidence_location": "Câu cuối",
        "explanation_vi": "Đáp án đúng: \"By ordering online before 9:00 P.M. Sunday\". \"placed through our website\" = \"ordering online\".",
        "tactic_hint": "Part 7: Để ý các cặp paraphrase công nghệ: 'through our website' <-> 'online'.",
        "tags": ["part7", "single-passage", "paraphrase"],
        "source_id": "curated",
    },
]


def _word_vi(w) -> str:
    if hasattr(w, "definitions") and w.definitions:
        return next((d.get("meaning", "").strip() for d in w.definitions if d.get("lang") == "vi"), "")
    return str(getattr(w, "vi_meaning", "") or "").strip()


def _word_ex_en(w) -> str:
    exs = getattr(w, "examples", []) or []
    if not exs:
        return ""
    first = exs[0]
    return str(first.get("en_text") or first.get("en") or "").strip()


def _pick_topic_words(words: list, topic_tag: str | None, cefr_set: set[str], count: int) -> list:
    chosen = []
    seen = set()
    for w in words:
        lemma = getattr(w, "lemma", "").strip()
        vi = _word_vi(w)
        tags = getattr(w, "topic_tags", []) or []
        cefr = getattr(w, "cefr_level", "")
        if not lemma or not vi or len(lemma) < 4 or " " in lemma or lemma.lower() in seen:
            continue
        if topic_tag and topic_tag not in tags:
            continue
        if cefr_set and cefr not in cefr_set:
            continue
        chosen.append(w)
        seen.add(lemma.lower())
        if len(chosen) >= count:
            break
    return chosen


def build_toeic_lessons(
    words: list,
    paraphrases: list[dict],
    collocations: list[dict],
) -> list[dict]:
    """
    Builds 14 structured TOEIC 990 micro-lessons mapped across Stages 1-4 (6 exercises per lesson = 84 exercises).
    Eliminates trivial stopword slices like 'the, of, and...' in favor of real TOEIC office & test skills.
    """
    specs = [
        ("toeic_l01", "office", "GĐ1 · Văn phòng & Hội họp", "A1", 1, 6, "toeic_office", {"A1", "A2", "B1"}),
        ("toeic_l02", "business", "GĐ1 · Kinh doanh & Hợp đồng", "A2", 2, 6, "toeic_business", {"A1", "A2", "B1"}),
        ("toeic_l03", "travel", "GĐ1 · Công tác & Sân bay", "A2", 3, 6, "toeic_travel", {"A1", "A2", "B1"}),
        ("toeic_l04", "finance", "GĐ1 · Tài chính & Hóa đơn", "A2", 4, 6, "toeic_finance", {"A2", "B1"}),
        ("toeic_l05", "employment", "GĐ2 · Tuyển dụng & Nhân sự", "B1", 5, 6, "toeic_employment", {"A2", "B1", "B2"}),
        ("toeic_l06", "marketing", "GĐ2 · Marketing & Chiến dịch", "B1", 6, 6, "toeic_marketing", {"A2", "B1", "B2"}),
        ("toeic_l07", "purchasing", "GĐ2 · Mua sắm & Đơn hàng", "B1", 7, 6, "toeic_purchasing", {"B1", "B2"}),
        ("toeic_l08", "logistics", "GĐ2 · Kho vận & Giao nhận", "B1", 8, 6, "toeic_logistics", {"B1", "B2"}),
        ("toeic_l09", "paraphrase", "GĐ3 · Paraphrasing Part 3 & 7 (Phần 1)", "B2", 9, 6, None, {"B1", "B2"}),
        ("toeic_l10", "paraphrase", "GĐ3 · Paraphrasing Part 3 & 7 (Phần 2)", "B2", 10, 6, None, {"B1", "B2"}),
        ("toeic_l11", "collocation", "GĐ3 · Collocations Công sở (Phần 1)", "B2", 11, 6, None, {"B2"}),
        ("toeic_l12", "collocation", "GĐ4 · Collocations Chuyên sâu (Phần 2)", "C1", 12, 6, None, {"B2", "C1"}),
        ("toeic_l13", "part5", "GĐ4 · Bẫy Từ loại & Cấu trúc 800+", "C1", 13, 6, "toeic_business", {"B2", "C1"}),
        ("toeic_l14", "part5", "GĐ4 · Động từ & Giới từ học thuật", "C1", 14, 6, "toeic_finance", {"B2", "C1"}),
    ]

    all_clean_words = _pick_topic_words(words, None, {"A2", "B1", "B2", "C1"}, 200)
    lessons: list[dict] = []

    for lesson_id, topic_key, title, level, order_idx, est_min, vocab_tag, cefr_set in specs:
        exercises: list[dict] = []
        if topic_key == "paraphrase" and paraphrases:
            offset = 0 if order_idx == 9 else 12
            slice_p = paraphrases[offset : offset + 6] or paraphrases[:6]
            for i, p in enumerate(slice_p):
                other_bs = [x["term_b"] for x in paraphrases if x["id"] != p["id"]][:3]
                opts = [p["term_b"]] + other_bs
                shift = i % len(opts)
                rotated = opts[shift:] + opts[:shift]
                ans_idx = rotated.index(p["term_b"])
                exercises.append(
                    {
                        "id": f"{lesson_id}_ex{i+1}",
                        "type": "multiple_choice",
                        "prompt": {"question": f"Cụm nào đồng nghĩa (Paraphrase) với '{p['term_a']}' ({p['vi_meaning']})?", "audio_text": p["example_a"]},
                        "answer": {"options": rotated, "correct_index": ans_idx},
                    }
                )
        elif topic_key == "collocation" and collocations:
            offset = 0 if order_idx == 11 else 12
            slice_c = collocations[offset : offset + 6] or collocations[:6]
            for i, col in enumerate(slice_c):
                phrase = col["phrase"]
                parts = phrase.split()
                key_word = parts[-1]
                masked = col["example_en"]
                if re.search(rf"\b{re.escape(key_word)}\b", masked, re.IGNORECASE):
                    masked = re.sub(rf"\b{re.escape(key_word)}\w*\b", "_____", masked, count=1, flags=re.IGNORECASE)
                else:
                    masked = " ".join(parts[:-1]) + " _____"
                exercises.append(
                    {
                        "id": f"{lesson_id}_ex{i+1}",
                        "type": "fill_blank",
                        "prompt": {"question": f"Điền từ hoàn thành cụm '{phrase}' ({col['vi_meaning']}): {masked}", "audio_text": col["example_en"]},
                        "answer": {"accepted": [key_word, phrase], "correct_index": 0},
                    }
                )
        else:
            pool = _pick_topic_words(words, vocab_tag, cefr_set, 8)
            if len(pool) < 6:
                pool = all_clean_words[(order_idx * 6) % max(1, len(all_clean_words) - 6) :][:6]
            for i, w in enumerate(pool[:6]):
                vi = _word_vi(w)
                ex_text = _word_ex_en(w)
                if i % 2 == 0:
                    distractors = [_word_vi(x) for x in all_clean_words if x.lemma != w.lemma and _word_vi(x) != vi][:3]
                    opts = [vi] + distractors
                    shift = i % len(opts)
                    rotated = opts[shift:] + opts[:shift]
                    ans_idx = rotated.index(vi)
                    exercises.append(
                        {
                            "id": f"{lesson_id}_ex{i+1}",
                            "type": "multiple_choice",
                            "prompt": {"question": f"[{w.cefr_level} · {w.pos}] Nghĩa của '{w.lemma}' là gì?", "audio_text": ex_text or w.lemma},
                            "answer": {"options": rotated, "correct_index": ans_idx},
                        }
                    )
                else:
                    if ex_text and re.search(rf"\b{re.escape(w.lemma)}\w*\b", ex_text, re.IGNORECASE):
                        blanked = re.sub(rf"\b{re.escape(w.lemma)}\w*\b", "_____", ex_text, count=1, flags=re.IGNORECASE)
                    else:
                        blanked = f"Điền từ tiếng Anh ({w.pos}, bắt đầu bằng '{w.lemma[:2]}...') cho nghĩa: {vi}"
                    exercises.append(
                        {
                            "id": f"{lesson_id}_ex{i+1}",
                            "type": "fill_blank",
                            "prompt": {"question": f"Điền từ đúng ({vi}): {blanked}", "audio_text": ex_text or w.lemma},
                            "answer": {"accepted": [w.lemma], "correct_index": 0},
                        }
                    )

        lessons.append(
            {
                "id": lesson_id,
                "topic_id": topic_key,
                "title": title,
                "level": level,
                "order_index": order_idx,
                "estimated_minutes": est_min,
                "exercises": exercises,
            }
        )
    return lessons
