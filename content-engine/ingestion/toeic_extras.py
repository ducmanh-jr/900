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
    {"id": "col_49", "phrase": "comply with regulations", "vi_meaning": "tuân thủ quy định", "category": "Vận hành", "pattern": "verb + prep + noun", "parts": "Part 5, 7", "example_en": "Every contractor must comply with safety regulations."},
    {"id": "col_50", "phrase": "extend a deadline", "vi_meaning": "gia hạn thời hạn", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Management agreed to extend the submission deadline by three days."},
    {"id": "col_51", "phrase": "sign a contract", "vi_meaning": "ký hợp đồng", "category": "Kinh doanh", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Both executives will sign the distribution contract on Friday."},
    {"id": "col_52", "phrase": "negotiate terms", "vi_meaning": "đàm phán điều khoản", "category": "Kinh doanh", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Our legal team is negotiating payment terms with the vendor."},
    {"id": "col_53", "phrase": "launch a campaign", "vi_meaning": "khởi động chiến dịch", "category": "Marketing", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "The agency will launch a digital campaign next quarter."},
    {"id": "col_54", "phrase": "attract customers", "vi_meaning": "thu hút khách hàng", "category": "Marketing", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Loyalty rewards help attract repeat customers."},
    {"id": "col_55", "phrase": "conduct a survey", "vi_meaning": "tiến hành khảo sát", "category": "Marketing", "pattern": "verb + noun", "parts": "Part 3, 4, 7", "example_en": "The research group conducted a survey among 500 buyers."},
    {"id": "col_56", "phrase": "boost sales", "vi_meaning": "thúc đẩy doanh số", "category": "Marketing", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Bundle pricing helped boost holiday sales by 18%."},
    {"id": "col_57", "phrase": "offer a warranty", "vi_meaning": "cung cấp bảo hành", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "All kitchen appliances offer a two-year warranty."},
    {"id": "col_58", "phrase": "claim a refund", "vi_meaning": "yêu cầu hoàn tiền", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 3, 7", "example_en": "Buyers may claim a full refund with the original receipt."},
    {"id": "col_59", "phrase": "in stock / out of stock", "vi_meaning": "còn hàng / hết hàng", "category": "Vận hành", "pattern": "prep + noun", "parts": "Part 2, 3, 7", "example_en": "The ergonomic keyboard is temporarily out of stock."},
    {"id": "col_60", "phrase": "in charge of", "vi_meaning": "phụ trách, chịu trách nhiệm", "category": "Nhân sự", "pattern": "prep + noun + prep", "parts": "Part 3, 5, 7", "example_en": "Mr. Kim is in charge of regional logistics."},
    {"id": "col_61", "phrase": "on schedule", "vi_meaning": "đúng tiến độ", "category": "Vận hành", "pattern": "prep + noun", "parts": "Part 2, 5, 7", "example_en": "Construction of the annex remains on schedule."},
    {"id": "col_62", "phrase": "prior to departure", "vi_meaning": "trước giờ khởi hành", "category": "Công tác & Du lịch", "pattern": "prep + noun", "parts": "Part 4, 7", "example_en": "Check gate monitors thirty minutes prior to departure."},
    {"id": "col_63", "phrase": "obtain approval", "vi_meaning": "xin phê duyệt", "category": "Tài chính", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "Purchases above $500 must obtain director approval."},
    {"id": "col_64", "phrase": "allocate resources", "vi_meaning": "phân bổ nguồn lực", "category": "Kinh doanh", "pattern": "verb + noun", "parts": "Part 5, 7", "example_en": "Management allocated extra resources to software testing."},
    {"id": "col_65", "phrase": "implement a policy", "vi_meaning": "triển khai chính sách", "category": "Kinh doanh", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "The firm implemented a remote-work policy in March."},
    {"id": "col_66", "phrase": "exceed expectations", "vi_meaning": "vượt kỳ vọng", "category": "Kinh doanh", "pattern": "verb + noun", "parts": "Part 4, 5, 7", "example_en": "Quarterly revenue exceeded analysts' expectations."},
    {"id": "col_67", "phrase": "be eligible for", "vi_meaning": "đủ điều kiện hưởng", "category": "Nhân sự", "pattern": "adj + prep", "parts": "Part 5, 7", "example_en": "Full-time staff are eligible for health benefits."},
    {"id": "col_68", "phrase": "be exempt from", "vi_meaning": "được miễn trừ khỏi", "category": "Tài chính", "pattern": "adj + prep", "parts": "Part 5, 7", "example_en": "Registered charities are exempt from local sales tax."},
    {"id": "col_69", "phrase": "take into account", "vi_meaning": "xem xét, tính đến", "category": "Kinh doanh", "pattern": "verb + prep + noun", "parts": "Part 5, 7", "example_en": "Planners took weather forecasts into account."},
    {"id": "col_70", "phrase": "make an appointment", "vi_meaning": "đặt lịch hẹn", "category": "Cuộc họp", "pattern": "verb + noun", "parts": "Part 2, 3", "example_en": "Call the clinic to make an appointment with Dr. Ortiz."},
    {"id": "col_71", "phrase": "renew a subscription", "vi_meaning": "gia hạn gói đăng ký", "category": "Marketing", "pattern": "verb + noun", "parts": "Part 4, 7", "example_en": "Renew your annual subscription before Friday to keep the rate."},
    {"id": "col_72", "phrase": "address an issue", "vi_meaning": "giải quyết vấn đề", "category": "Khách hàng", "pattern": "verb + noun", "parts": "Part 3, 5, 7", "example_en": "Technicians arrived promptly to address the network issue."},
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
    # Chiến lược chẩn đoán & Part 1-7 nâng cao (từ handbook)
    {"id": "tac_23", "category": "Tổng chiến lược", "title": "Phân loại 6 lỗi sai (V/G/L/P/D/T)", "rule_vi": "Mỗi câu sai chỉ gắn 1 nguyên nhân chính để bước tiếp theo đi đúng hướng (Thiếu từ -> FSRS; Ngữ pháp -> Grammar Hub; Nghe âm -> Shadowing).", "example_en": "invoice (V) · because/because of (G) · 15/50 (L)"},
    {"id": "tac_24", "category": "Part 1 · Hình ảnh", "title": "Phân biệt 'being V3' (đang diễn ra) vs 'V3' (trạng thái)", "rule_vi": "Nếu trong ảnh KHÔNG có người tác động, loại ngay các câu có 'is/are being + V3' — chỉ chọn 'is/are + V3' chỉ trạng thái sẵn có.", "example_en": "Chairs are arranged (trạng thái) vs Chairs are being moved (phải có người đang bê)."},
    {"id": "tac_25", "category": "Part 1 · Hình ảnh", "title": "Cảnh giác bẫy danh từ xuất hiện trong ảnh", "rule_vi": "Đáp án sai hay ghép danh từ có thật trong ảnh (computer, desk) với động từ hoàn toàn sai (repairing -> looking at).", "example_en": "A woman is looking at a monitor (✔) vs repairing a printer (✘)."},
    {"id": "tac_26", "category": "Part 2 · Hỏi Đáp", "title": "Loại câu có từ lặp âm / đồng âm (Homophone Trap)", "rule_vi": "Nếu đáp án Part 2 lặp lại đúng từ khóa trong câu hỏi (coffee -> coffee shop, copy -> photocopy), 80% đó là bẫy gây nhiễu.", "example_en": "Where can I make copies? — Ask Ms. Lin on floor 2 (không nhắc 'copy')."},
    {"id": "tac_27", "category": "Part 2 · Hỏi Đáp", "title": "Câu hỏi lựa chọn (A or B)", "rule_vi": "Với 'Would you prefer A or B?', KHÔNG bao giờ chọn câu bắt đầu bằng 'Yes' hay 'No'. Đáp án đúng chọn A, chọn B, 'Either', hoặc 'Neither'.", "example_en": "Morning or afternoon? — Actually, either works for me."},
    {"id": "tac_28", "category": "Part 2 · Hỏi Đáp", "title": "Câu trần thuật (Statement Response)", "rule_vi": "Không bắt đầu bằng Wh-word hay trợ động từ (e.g. 'The projector isn't working.'). Đáp án đúng là câu phản hồi tự nhiên hoặc đề nghị hỗ trợ.", "example_en": "My badge won't scan. — Let me print a temporary pass for you."},
    {"id": "tac_29", "category": "Part 3 & 4 · Nghe", "title": "Nhịp đọc trước 3 câu hỏi (3-Question Preview)", "rule_vi": "Tận dụng thời gian đọc hướng dẫn đầu Part 3/4 để quét sẵn 3 câu hỏi kế tiếp; gạch thầm từ khóa ai nói (Who) và biểu đồ cần nhìn (Graphic).", "example_en": "Look at the graphic -> đọc ngay cột/dòng khác nhau trên bảng trước khi audio chạy."},
    {"id": "tac_30", "category": "Part 3 & 4 · Nghe", "title": "Câu hỏi trích dẫn ý định (\"What does the speaker mean when he says...\")", "rule_vi": "Nghe ngữ điệu và 1–2 câu ngay trước/sau câu trích dẫn để hiểu hàm ý thực tế (từ chối khéo, đồng ý, hay nhờ làm việc khác).", "example_en": "\"Is it Friday already?\" -> The deadline is closer than expected."},
    {"id": "tac_31", "category": "Part 3 & 4 · Nghe", "title": "Đối chiếu bảng biểu (Graphic Questions)", "rule_vi": "Audio thường KHÔNG đọc tên đáp án trên bảng mà đọc thông số/giá trị ở cột bên cạnh (giờ, giá tiền, tầng lầu) -> dò ngược sang tên mục.", "example_en": "Audio: 'We'll go with the $950 space' -> Đáp án trên bảng: Zone B."},
    {"id": "tac_32", "category": "Part 5 · Nhanh", "title": "Động từ to be + ____", "rule_vi": "Sau 'be' có thể là Tính từ (is effective), V3/ed (bị động: is revised), V-ing (tiếp diễn), hoặc Danh từ định nghĩa.", "example_en": "The policy is remarkably effective."},
    {"id": "tac_33", "category": "Part 5 · Nhanh", "title": "Động từ thường + ____", "rule_vi": "Nếu động từ có tân ngữ đứng sau chỗ trống -> Trạng từ chen giữa; nếu động từ cần tân ngữ mà phía sau chưa có -> Danh từ.", "example_en": "reviewed the file carefully / carefully reviewed the file."},
    {"id": "tac_34", "category": "Part 5 · Nhanh", "title": "Mạo từ + ____ (không có danh từ sau)", "rule_vi": "Nếu ngay sau chỗ trống là giới từ hoặc hết câu, chỗ trống bắt buộc là Danh từ làm trung tâm ngữ.", "example_en": "reach an agreement on Friday."},
    {"id": "tac_35", "category": "Part 5 · Nhanh", "title": "Đếm động từ chia thì để tránh bẫy 2 động từ", "rule_vi": "Một câu đơn không có liên từ chỉ có DUY NHẤT 1 động từ chính chia thì. Nếu câu đã có động từ chính, chỗ trống thường là Phân từ (V-ing / V3-ed) hoặc To-V.", "example_en": "Applicants (hoping) to join must apply online."},
    {"id": "tac_36", "category": "Part 5 · Nhanh", "title": "Phân biệt Giới từ thời gian (by vs until)", "rule_vi": "by + mốc thời gian = hạn chót hoàn thành hành động (submit by Friday); until + mốc = hành động kéo dài liên tục tới lúc đó (stay open until 8 P.M.).", "example_en": "Submit the form by noon; the desk remains open until 6 P.M."},
    {"id": "tac_37", "category": "Part 5 · Nhanh", "title": "Trong vòng (within) vs Trong suốt (during/for)", "rule_vi": "within + khoảng thời gian = hoàn tất trước khi hết khoảng đó; for + khoảng thời gian = kéo dài; during + tên sự kiện/giai đoạn (during the meeting).", "example_en": "Deliver within three days / during the renovation."},
    {"id": "tac_38", "category": "Part 6 · Đoạn văn", "title": "Câu điền cả câu (Sentence Insertion)", "rule_vi": "Luôn kiểm tra đại từ quy chiếu (they, this, such, these items) và từ nối chuyển ý (However, Additionally) giữa câu trước và câu sau chỗ trống.", "example_en": "...must remove items by Friday. Items left behind will be stored off-site."},
    {"id": "tac_39", "category": "Part 6 · Đoạn văn", "title": "Chú ý thì & chủ thể xuyên suốt văn bản", "rule_vi": "Đừng dịch rời rạc 1 câu Part 6: ngày gửi memo (Date: March 15) quyết định sự kiện tháng 4 là thì tương lai còn tháng 2 là quá khứ.", "example_en": "Date: March 15 -> The upgrade will start on April 1."},
    {"id": "tac_40", "category": "Part 7 · Đọc hiểu", "title": "Câu hỏi NOT / TRUE: Đọc quét đối chiếu từng đáp án", "rule_vi": "Với 'Which is NOT mentioned...', dùng kỹ thuật loại trừ 3 phương án có thật trong bài bằng cách định vị nhanh tên riêng, con số, danh từ chính.", "example_en": "Tìm 3 quyền lợi được liệt kê rồi chọn phương án duy nhất không có."},
    {"id": "tac_41", "category": "Part 7 · Đọc hiểu", "title": "Double / Triple Passage: Tìm câu nối chéo 2 văn bản", "rule_vi": "Thường có 1–2 câu hỏi bắt buộc ghép 1 dữ kiện ở Email 1 (ví dụ tên gói hoặc ngày hết hạn) với bảng giá/thông báo ở Văn bản 2.", "example_en": "Email nói mua ngày 12 -> đối chiếu Bảng giá hạn 15 để tính tiền."},
    {"id": "tac_42", "category": "Part 7 · Đọc hiểu", "title": "Chèn câu vào [1] [2] [3] [4]", "rule_vi": "So khớp chủ ngữ/tân ngữ và cụm 'this/that/the latter' trong câu cần chèn với câu đứng liền trước vị trí [1]–[4].", "example_en": "Câu cần chèn có 'This fee' -> đặt ngay sau câu nhắc mức phí."},
    {"id": "tac_43", "category": "Part 7 · Đọc hiểu", "title": "Quản lý thời gian vàng Reading 75 phút", "rule_vi": "Part 5 (30 câu) ≤ 10 phút; Part 6 (16 câu) ≤ 8 phút; dành trọn ~55 phút cho 54 câu Part 7 để không phải đánh lụi 15 câu cuối.", "example_en": "Mục tiêu 20s/câu Part 5, 30s/câu Part 6, 60s/câu Part 7."},
    {"id": "tac_44", "category": "Từ dễ nhầm (900+)", "title": "considerable vs. considerate", "rule_vi": "considerable = đáng kể, lớn (considerable savings); considerate = chu đáo, ân cần với người khác.", "example_en": "The redesign led to considerable cost reductions."},
    {"id": "tac_45", "category": "Từ dễ nhầm (900+)", "title": "reliable vs. reliant", "rule_vi": "reliable = đáng tin cậy (a reliable supplier); reliant (on) = phụ thuộc vào.", "example_en": "We need a reliable courier rather than relying on one driver."},
    {"id": "tac_46", "category": "Từ dễ nhầm (900+)", "title": "hardly vs. hard", "rule_vi": "hard (adj/adv) = chăm chỉ / khó / mạnh; hardly (adv) = hầu như không (mang nghĩa phủ định!).", "example_en": "Sales hardly changed despite working hard."},
    {"id": "tac_47", "category": "Từ dễ nhầm (900+)", "title": "shortly vs. short", "rule_vi": "shortly = chẳng bao lâu nữa (trong ít phút tới); short = ngắn / thiếu (run short of).", "example_en": "The keynote speaker will arrive shortly."},
    {"id": "tac_48", "category": "Từ dễ nhầm (900+)", "title": "comprehensive vs. comprehensible", "rule_vi": "comprehensive = toàn diện, bao quát (comprehensive report); comprehensible = dễ hiểu.", "example_en": "HR published a comprehensive benefits guide."},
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
