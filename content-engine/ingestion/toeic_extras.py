"""MIT-licensed TOEIC Collocations, Tactical Sprint Cards, and Openjam Word Forms."""

from __future__ import annotations

import json
from pathlib import Path

TOEIC_COLLOCATIONS: list[dict] = [
    {"id": "col_01", "phrase": "schedule a meeting", "vi_meaning": "lên lịch cuộc họp", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "We scheduled a meeting with the regional managers."},
    {"id": "col_02", "phrase": "attend a meeting", "vi_meaning": "tham dự cuộc họp", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 2, 3, 5", "example_en": "All department heads must attend the meeting."},
    {"id": "col_03", "phrase": "hold a meeting", "vi_meaning": "tổ chức cuộc họp", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "The committee will hold a meeting on Thursday."},
    {"id": "col_04", "phrase": "take minutes", "vi_meaning": "ghi biên bản cuộc họp", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Ms. Lin volunteered to take minutes during the meeting."},
    {"id": "col_05", "phrase": "reach an agreement", "vi_meaning": "đạt được thỏa thuận", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "The two companies reached an agreement yesterday."},
    {"id": "col_06", "phrase": "make a decision", "vi_meaning": "đưa ra quyết định", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 2, 5, 7", "example_en": "The board will make a final decision next week."},
    {"id": "col_07", "phrase": "give a presentation", "vi_meaning": "thuyết trình", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 4, 5", "example_en": "The analyst will give a presentation on sales trends."},
    {"id": "col_08", "phrase": "meet a deadline", "vi_meaning": "kịp thời hạn", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "The design team worked late to meet the deadline."},
    {"id": "col_09", "phrase": "place an order", "vi_meaning": "đặt hàng", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Customers can place an order through the mobile app."},
    {"id": "col_10", "phrase": "process an order", "vi_meaning": "xử lý đơn hàng", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 3, 4, 7", "example_en": "The warehouse processed the order this morning."},
    {"id": "col_11", "phrase": "cancel an order", "vi_meaning": "hủy đơn hàng", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "Contact customer service to cancel an order."},
    {"id": "col_12", "phrase": "conduct an inspection", "vi_meaning": "tiến hành kiểm tra", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "A safety officer will conduct an inspection on Monday."},
    {"id": "col_13", "phrase": "perform maintenance", "vi_meaning": "thực hiện bảo trì", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Technicians perform maintenance every three months."},
    {"id": "col_14", "phrase": "file a report", "vi_meaning": "nộp/lập báo cáo", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "Employees must file a report after a safety incident."},
    {"id": "col_15", "phrase": "reduce costs", "vi_meaning": "cắt giảm chi phí", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "The automated system should reduce operating costs."},
    {"id": "col_16", "phrase": "increase efficiency", "vi_meaning": "tăng hiệu suất", "category": "Vận hành", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "The new workflow increased production efficiency."},
    {"id": "col_17", "phrase": "apply for a position", "vi_meaning": "ứng tuyển một vị trí", "category": "Nhân sự", "pattern": "verb + prep + noun", "parts": "Part 5, 7", "example_en": "Candidates may apply for the position online."},
    {"id": "col_18", "phrase": "meet the qualifications", "vi_meaning": "đáp ứng đủ tiêu chuẩn", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "Applicants must meet the qualifications listed in the notice."},
    {"id": "col_19", "phrase": "gain experience", "vi_meaning": "tích lũy kinh nghiệm", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "The internship helps students gain practical experience."},
    {"id": "col_20", "phrase": "submit an application", "vi_meaning": "nộp hồ sơ ứng tuyển", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Submit an application before the end of the month."},
    {"id": "col_21", "phrase": "conduct an interview", "vi_meaning": "tiến hành phỏng vấn", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 3, 5", "example_en": "The hiring manager will conduct the interview."},
    {"id": "col_22", "phrase": "hire additional staff", "vi_meaning": "tuyển thêm nhân viên", "category": "Nhân sự", "pattern": "verb + adj + noun", "parts": "Part 4, 7", "example_en": "The branch plans to hire additional staff for the summer."},
    {"id": "col_23", "phrase": "attend a training session", "vi_meaning": "tham gia buổi đào tạo", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 4, 7", "example_en": "New employees must attend a training session."},
    {"id": "col_24", "phrase": "take leave", "vi_meaning": "nghỉ phép", "category": "Nhân sự", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Staff members should notify their manager before taking leave."},
    {"id": "col_25", "phrase": "issue an invoice", "vi_meaning": "xuất hóa đơn", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "The supplier will issue an invoice after delivery."},
    {"id": "col_26", "phrase": "make a payment", "vi_meaning": "thanh toán", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Customers can make a payment by credit card."},
    {"id": "col_27", "phrase": "submit an expense report", "vi_meaning": "nộp báo cáo chi phí", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "Submit an expense report within ten business days."},
    {"id": "col_28", "phrase": "receive a refund", "vi_meaning": "nhận tiền hoàn lại", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "You will receive a refund within one week."},
    {"id": "col_29", "phrase": "annual budget", "vi_meaning": "ngân sách hằng năm", "category": "Tài chính", "pattern": "adj + noun", "parts": "Part 3, 5, 7", "example_en": "The committee approved the annual budget."},
    {"id": "col_30", "phrase": "sales figures", "vi_meaning": "số liệu doanh thu", "category": "Tài chính", "pattern": "noun + noun", "parts": "Part 3, 4, 7", "example_en": "The analyst reviewed the quarterly sales figures."},
    {"id": "col_31", "phrase": "offer a discount", "vi_meaning": "giảm giá / ưu đãi", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 4, 7", "example_en": "The store offers a discount to members."},
    {"id": "col_32", "phrase": "cover the cost", "vi_meaning": "chi trả chi phí", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "The company will cover the cost of transportation."},
    {"id": "col_33", "phrase": "handle a complaint", "vi_meaning": "xử lý khiếu nại", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "The supervisor handled the complaint professionally."},
    {"id": "col_34", "phrase": "provide assistance", "vi_meaning": "hỗ trợ / giúp đỡ", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Staff members are available to provide assistance."},
    {"id": "col_35", "phrase": "confirm a reservation", "vi_meaning": "xác nhận đặt chỗ", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "Please call the restaurant to confirm your reservation."},
    {"id": "col_36", "phrase": "respond to an inquiry", "vi_meaning": "phản hồi thắc mắc", "category": "Khách hàng", "pattern": "verb + prep + noun", "parts": "Part 5, 7", "example_en": "Our support team responds to inquiries within one day."},
    {"id": "col_37", "phrase": "request a replacement", "vi_meaning": "yêu cầu đổi sản phẩm thay thế", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "The customer requested a replacement for the damaged unit."},
    {"id": "col_38", "phrase": "return an item", "vi_meaning": "trả lại hàng", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 4, 7", "example_en": "Use the original packaging to return an item."},
    {"id": "col_39", "phrase": "customer satisfaction", "vi_meaning": "sự hài lòng của khách hàng", "category": "Khách hàng", "pattern": "noun + noun", "parts": "Part 4, 5, 7", "example_en": "The survey measures customer satisfaction."},
    {"id": "col_40", "phrase": "service charge", "vi_meaning": "phí dịch vụ", "category": "Khách hàng", "pattern": "noun + noun", "parts": "Part 3, 7", "example_en": "A ten-percent service charge is included in the bill."},
    {"id": "col_41", "phrase": "book a flight", "vi_meaning": "đặt vé máy bay", "category": "Công tác & Du lịch", "pattern": "verb + noun", "parts": "Part 2, 3", "example_en": "The assistant booked a flight for the sales director."},
    {"id": "col_42", "phrase": "catch a train", "vi_meaning": "bắt tàu hỏa", "category": "Công tác & Du lịch", "pattern": "verb + noun", "parts": "Part 2, 3", "example_en": "We need to leave now to catch the train."},
    {"id": "col_43", "phrase": "boarding pass", "vi_meaning": "thẻ lên máy bay", "category": "Công tác & Du lịch", "pattern": "noun + noun", "parts": "Part 4, 7", "example_en": "Passengers should show their boarding pass at the gate."},
    {"id": "col_44", "phrase": "departure time", "vi_meaning": "giờ khởi hành", "category": "Công tác & Du lịch", "pattern": "noun + noun", "parts": "Part 3, 4, 7", "example_en": "Check the departure time before leaving the hotel."},
    {"id": "col_45", "phrase": "check in", "vi_meaning": "làm thủ tục nhận phòng/chuyến bay", "category": "Công tác & Du lịch", "pattern": "phrasal verb", "parts": "Part 3, 4, 7", "example_en": "Conference attendees can check in at the lobby kiosk."},
    {"id": "col_46", "phrase": "baggage claim", "vi_meaning": "khu vực nhận hành lý", "category": "Công tác & Du lịch", "pattern": "noun + noun", "parts": "Part 3, 4", "example_en": "Meet the driver outside the baggage claim area."},
    {"id": "col_47", "phrase": "travel itinerary", "vi_meaning": "lịch trình chuyến đi", "category": "Công tác & Du lịch", "pattern": "noun + noun", "parts": "Part 3, 7", "example_en": "The updated travel itinerary was sent by email."},
    {"id": "col_48", "phrase": "arrange transportation", "vi_meaning": "sắp xếp phương tiện đi lại", "category": "Công tác & Du lịch", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "The hotel can arrange transportation to the airport."},
]

TOEIC_TACTICAL_CARDS: list[dict] = [
    # Part 1 key visual verbs/states
    {"id": "tac_01", "category": "Part 1 · Hình ảnh", "title": "lean against vs. lean on", "rule_vi": "lean against = tựa lưng/dựa vào (tường/cột); lean on = chống tay/tỳ lực lên bề mặt.", "example_en": "A ladder is leaning against the wall."},
    {"id": "tac_02", "category": "Part 1 · Hình ảnh", "title": "be stacked / be piled up", "rule_vi": "be stacked = được xếp chồng ngay ngắn; be piled up = chất đống; be scattered = rải rác.", "example_en": "Boxes are stacked neatly beside the loading dock."},
    {"id": "tac_03", "category": "Part 1 · Hình ảnh", "title": "be lined up / be displayed", "rule_vi": "be lined up = xếp thành hàng; be displayed = được trưng bày (tại cửa hàng/triển lãm).", "example_en": "Merchandise is displayed on shelves."},
    {"id": "tac_04", "category": "Part 1 · Hình ảnh", "title": "reach for vs. hold", "rule_vi": "reach for = vươn tay tới để lấy (chưa cầm chắc); hold = đang cầm trên tay.", "example_en": "A customer is reaching for a brochure."},
    # Part 2 traps
    {"id": "tac_05", "category": "Part 2 · Hỏi Đáp", "title": "Câu trả lời gián tiếp (Indirect Response)", "rule_vi": "Đáp án đúng mức 700–900 thường không trả lời thẳng Yes/No mà đưa ra lý do hoặc giải pháp thay thế.", "example_en": "Where is Tom? — His car is parked outside."},
    {"id": "tac_06", "category": "Part 2 · Hỏi Đáp", "title": "Câu hỏi phủ định (Haven't you...?)", "rule_vi": "Đừng bị rối bởi 'Haven't you sent it?': trả lời dựa vào sự thật ('Not yet.' hoặc 'I sent it this morning.').", "example_en": "Haven't you reviewed the draft? — Actually, I just emailed my notes."},
    {"id": "tac_07", "category": "Part 2 · Hỏi Đáp", "title": "Đề nghị & Yêu cầu (Would you...? / Why don't we...?)", "rule_vi": "Why don't we...? là lời đề nghị ('That sounds good.') chứ không phải hỏi lý do 'Because...'.", "example_en": "Why don't we review the budget after lunch? — That works for me."},
    # Part 3/4 signal markers
    {"id": "tac_08", "category": "Part 3 & 4 · Nghe", "title": "Từ khóa chuyển hướng & sửa thông tin", "rule_vi": "Sau 'actually', 'however', 'I mean', 'instead', thông tin ban đầu thường bị thay đổi — đáp án nằm ngay phía sau.", "example_en": "We booked Room B, actually let's move to the main auditorium."},
    {"id": "tac_09", "category": "Part 3 & 4 · Nghe", "title": "Bẫy số đếm & ngày giờ", "rule_vi": "Phân biệt rõ fifteen (15) vs fifty (50), Tuesday vs Thursday, và đọc trước đơn vị trên biểu đồ.", "example_en": "The discount applies until Thursday, not Tuesday."},
    # Part 5 quick formulas
    {"id": "tac_10", "category": "Part 5 · Nhanh", "title": "Mạo từ / Sở hữu + ____ + Danh từ", "rule_vi": "Vị trí giữa mạo từ/tính từ sở hữu và danh từ thường là Tính từ (hoặc Danh từ ghép).", "example_en": "an annual report; our updated policy"},
    {"id": "tac_11", "category": "Part 5 · Nhanh", "title": "____ + Tính từ / Trạng từ", "rule_vi": "Đứng ngay trước Tính từ hoặc Trạng từ khác để bổ nghĩa mức độ là Trạng từ (-ly).", "example_en": "a highly competitive market"},
    {"id": "tac_12", "category": "Part 5 · Nhanh", "title": "Giới từ + ____", "rule_vi": "Sau giới từ (by, for, despite, upon, without) chỉ dùng Danh từ, Đại từ hoặc V-ing (không dùng mệnh đề).", "example_en": "Despite the weather delay, the flight departed."},
    # Confusable TOEIC words (card-094..103)
    {"id": "tac_13", "category": "Từ dễ nhầm (900+)", "title": "affect (v.) vs. effect (n.)", "rule_vi": "affect là động từ (ảnh hưởng đến); effect là danh từ (tác động/hiệu quả).", "example_en": "The delay will affect shipping; it had a positive effect."},
    {"id": "tac_14", "category": "Từ dễ nhầm (900+)", "title": "complimentary vs. complementary", "rule_vi": "complimentary = miễn phí / khen ngợi; complementary = bổ sung cho nhau.", "example_en": "Guests receive complimentary parking."},
    {"id": "tac_15", "category": "Từ dễ nhầm (900+)", "title": "economic vs. economical", "rule_vi": "economic = thuộc về kinh tế; economical = tiết kiệm, ít tốn kém.", "example_en": "Fuel-efficient vans are more economical to operate."},
    {"id": "tac_16", "category": "Từ dễ nhầm (900+)", "title": "personnel vs. personal", "rule_vi": "personnel = nhân sự / phòng nhân sự; personal = thuộc cá nhân.", "example_en": "All personnel must attend the safety briefing."},
    {"id": "tac_17", "category": "Từ dễ nhầm (900+)", "title": "respectively vs. respectfully", "rule_vi": "respectively = tương ứng theo thứ tự; respectfully = một cách kính trọng.", "example_en": "Sales rose 10% and 15% in May and June, respectively."},
    {"id": "tac_18", "category": "Từ dễ nhầm (900+)", "title": "stationary vs. stationery", "rule_vi": "stationary (adj) = đứng yên, cố định; stationery (n) = văn phòng phẩm.", "example_en": "Order paper and envelopes from the stationery supplier."},
    {"id": "tac_19", "category": "Từ dễ nhầm (900+)", "title": "assure vs. ensure", "rule_vi": "assure + người (trấn an ai); ensure + sự việc (đảm bảo điều gì xảy ra).", "example_en": "I assure you we will ensure timely delivery."},
    {"id": "tac_20", "category": "Từ dễ nhầm (900+)", "title": "rise vs. raise", "rule_vi": "rise (nội động từ, không tân ngữ: rose/risen) = tự tăng lên; raise (ngoại động từ + O) = nâng/tăng cái gì.", "example_en": "Costs rose sharply; the company raised prices."},
    {"id": "tac_21", "category": "Từ dễ nhầm (900+)", "title": "beside vs. besides", "rule_vi": "beside = bên cạnh (vị trí); besides = ngoài ra, bên cạnh đó.", "example_en": "Sit beside the window; besides, the fee is waived."},
    {"id": "tac_22", "category": "Từ dễ nhầm (900+)", "title": "later vs. latter", "rule_vi": "later = sau này (thời gian); the latter = cái/người được nhắc sau trong 2 lựa chọn.", "example_en": "Between rail and air freight, the latter is faster."},
]


def load_openjam_word_forms(words_en_path: Path, word_forms_path: Path) -> list[tuple[str, str, str]]:
    """Load MIT-licensed inflected word forms (form, base_lemma, form_type) from Openjam."""
    if not words_en_path.exists() or not word_forms_path.exists():
        return []
    words_en = json.loads(words_en_path.read_text(encoding="utf-8"))
    id_to_lemma = {
        str(w["id"]): str(w["english"]).strip().lower()
        for w in words_en
        if w.get("id") and w.get("english")
    }
    raw_forms = json.loads(word_forms_path.read_text(encoding="utf-8"))
    seen: set[str] = set()
    rows: list[tuple[str, str, str]] = []
    for item in raw_forms:
        form = str(item.get("form") or "").strip().lower()
        lemma = id_to_lemma.get(str(item.get("word_id") or ""), "")
        form_type = str(item.get("form_type") or "").strip()
        if not form or not lemma or form == lemma or form in seen:
            continue
        seen.add(form)
        rows.append((form, lemma, form_type))
    return rows
