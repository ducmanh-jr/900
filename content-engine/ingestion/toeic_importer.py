"""Ingest and localize TOEIC 990 datasets:
1. Existing 5,000 English-Vietnamese words (tagged with 8 TOEIC Business Topics) + Essential TOEIC Lexicon.
2. Original MIT-licensed Part 1-7 TOEIC simulation questions from kdeppaei/toeic-question-ocean.
3. Curated TOEIC Paraphrasing Pairs & Grammar Guides (Vietnamese + English).
"""

from __future__ import annotations

import json
import sqlite3
from pathlib import Path

TOEIC_TOPIC_KEYWORDS: dict[str, tuple[str, ...]] = {
    "office": (
        "office", "desk", "printer", "document", "report", "file", "meeting", "schedule",
        "agenda", "colleague", "memo", "equipment", "conference", "secretary", "stationery",
        "calendar", "chair", "table", "cabinet", "notice", "facility", "badge",
    ),
    "business": (
        "business", "company", "corporate", "client", "customer", "contract", "agreement",
        "negotiate", "partner", "merger", "policy", "executive", "director", "branch",
        "headquarters", "enterprise", "proposal", "strategy", "project", "service",
    ),
    "travel": (
        "travel", "hotel", "flight", "airport", "ticket", "reservation", "itinerary",
        "passenger", "station", "train", "luggage", "baggage", "departure", "arrival",
        "accommodation", "trip", "tour", "commute", "vehicle", "transit",
    ),
    "finance": (
        "finance", "bank", "budget", "account", "payment", "invoice", "receipt", "tax",
        "revenue", "profit", "expense", "reimburse", "cost", "fee", "price", "fund",
        "audit", "credit", "loan", "salary", "refund", "currency",
    ),
    "employment": (
        "employ", "hire", "recruit", "applicant", "resume", "interview", "vacancy",
        "candidate", "staff", "worker", "manager", "supervisor", "training", "workshop",
        "promotion", "retire", "salary", "position", "career", "intern", "department",
    ),
    "marketing": (
        "market", "advertise", "campaign", "brand", "product", "launch", "promote",
        "survey", "feedback", "brochure", "catalog", "exhibition", "trade", "display",
        "consumer", "sales", "discount", "coupon", "subscriber", "newsletter",
    ),
    "purchasing": (
        "purchase", "buy", "order", "vendor", "supplier", "quote", "warranty",
        "merchandise", "retail", "store", "exchange", "defective", "catalog", "bulk",
        "discount", "procurement", "checkout", "pay", "shop",
    ),
    "logistics": (
        "ship", "deliver", "warehouse", "inventory", "stock", "cargo", "freight",
        "package", "parcel", "courier", "dispatch", "customs", "loading", "dock",
        "truck", "van", "supply", "transport", "track", "delay", "export", "import",
    ),
}

# Essential TOEIC 900 words guaranteed to be present in seed_content.db
ESSENTIAL_TOEIC_WORDS: list[dict] = [
    {
        "lemma": "reimburse",
        "pos": "verb",
        "cefr_level": "B2",
        "frequency_rank": 420,
        "ipa_us": "/ˌriːɪmˈbɜːrs/",
        "ipa_uk": "/ˌriːɪmˈbɜːs/",
        "topic_tags": ["toeic_finance", "toeic_business"],
        "source_id": "curated",
        "vi_meaning": "hoàn trả, bồi hoàn (chi phí)",
        "en_meaning": "to pay back money to someone who has spent it for work or suffered a loss",
        "examples": [{"en": "The company will reimburse employees for travel expenses.", "vi": "Công ty sẽ hoàn trả chi phí công tác cho nhân viên.", "source_id": "curated"}],
    },
    {
        "lemma": "itinerary",
        "pos": "noun",
        "cefr_level": "B2",
        "frequency_rank": 430,
        "ipa_us": "/aɪˈtɪnəreri/",
        "ipa_uk": "/aɪˈtɪnərəri/",
        "topic_tags": ["toeic_travel", "toeic_business"],
        "source_id": "curated",
        "vi_meaning": "lịch trình chuyến đi",
        "en_meaning": "a detailed plan or route of a journey",
        "examples": [{"en": "Please review your flight itinerary before leaving for the airport.", "vi": "Vui lòng kiểm tra kỹ lịch trình bay trước khi ra sân bay.", "source_id": "curated"}],
    },
    {
        "lemma": "complimentary",
        "pos": "adjective",
        "cefr_level": "B2",
        "frequency_rank": 440,
        "ipa_us": "/ˌkɑːmplɪˈmentri/",
        "ipa_uk": "/ˌkɒmplɪˈmentəri/",
        "topic_tags": ["toeic_marketing", "toeic_travel"],
        "source_id": "curated",
        "vi_meaning": "miễn phí (quà tặng/dịch vụ kèm theo)",
        "en_meaning": "given free of charge as a courtesy or promotion",
        "examples": [{"en": "Hotel guests receive complimentary breakfast every morning.", "vi": "Khách lưu trú được phục vụ bữa sáng miễn phí mỗi sáng.", "source_id": "curated"}],
    },
    {
        "lemma": "postpone",
        "pos": "verb",
        "cefr_level": "B1",
        "frequency_rank": 445,
        "ipa_us": "/poʊstˈpoʊn/",
        "ipa_uk": "/pəʊstˈpəʊn/",
        "topic_tags": ["toeic_office", "toeic_business"],
        "source_id": "curated",
        "vi_meaning": "hoãn lại",
        "en_meaning": "to arrange for an event to take place at a later time",
        "examples": [{"en": "Management decided to postpone the product launch until May.", "vi": "Ban giám đốc quyết định hoãn buổi ra mắt sản phẩm sang tháng Năm.", "source_id": "curated"}],
    },
    {
        "lemma": "vacancy",
        "pos": "noun",
        "cefr_level": "B2",
        "frequency_rank": 450,
        "ipa_us": "/ˈveɪkənsi/",
        "ipa_uk": "/ˈveɪkənsi/",
        "topic_tags": ["toeic_employment", "toeic_travel"],
        "source_id": "curated",
        "vi_meaning": "vị trí tuyển dụng trống; phòng trống",
        "en_meaning": "an unoccupied position, job opening, or available room",
        "examples": [{"en": "There is an immediate vacancy in the accounting department.", "vi": "Hiện có một vị trí tuyển dụng gấp tại phòng kế toán.", "source_id": "curated"}],
    },
    {
        "lemma": "inquire",
        "pos": "verb",
        "cefr_level": "B2",
        "frequency_rank": 455,
        "ipa_us": "/ɪnˈkwaɪər/",
        "ipa_uk": "/ɪnˈkwaɪə/",
        "topic_tags": ["toeic_business", "toeic_purchasing"],
        "source_id": "curated",
        "vi_meaning": "hỏi thăm, yêu cầu thông tin",
        "en_meaning": "to ask for information formally",
        "examples": [{"en": "She called to inquire about the bulk order discount.", "vi": "Cô ấy gọi điện để hỏi về mức chiết khấu cho đơn hàng số lượng lớn.", "source_id": "curated"}],
    },
    {
        "lemma": "procurement",
        "pos": "noun",
        "cefr_level": "C1",
        "frequency_rank": 460,
        "ipa_us": "/prəˈkjʊrmənt/",
        "ipa_uk": "/prəˈkjʊəmənt/",
        "topic_tags": ["toeic_purchasing", "toeic_logistics"],
        "source_id": "curated",
        "vi_meaning": "việc thu mua, mua sắm vật tư",
        "en_meaning": "the process of obtaining goods or services for business use",
        "examples": [{"en": "Send the signed purchase order to the procurement office.", "vi": "Hãy gửi đơn đặt hàng đã ký cho phòng thu mua.", "source_id": "curated"}],
    },
    {
        "lemma": "discrepancy",
        "pos": "noun",
        "cefr_level": "C1",
        "frequency_rank": 465,
        "ipa_us": "/dɪˈskrepənsi/",
        "ipa_uk": "/dɪˈskrepənsi/",
        "topic_tags": ["toeic_finance", "toeic_logistics"],
        "source_id": "curated",
        "vi_meaning": "sự chênh lệch, sai khác (số liệu)",
        "en_meaning": "an unexpected difference between two figures or facts",
        "examples": [{"en": "The auditor noticed a discrepancy between the invoice and the receipt.", "vi": "Kiểm toán viên phát hiện sự chênh lệch giữa hóa đơn và biên lai.", "source_id": "curated"}],
    },
    {
        "lemma": "mandatory",
        "pos": "adjective",
        "cefr_level": "B2",
        "frequency_rank": 470,
        "ipa_us": "/ˈmændətɔːri/",
        "ipa_uk": "/ˈmændətəri/",
        "topic_tags": ["toeic_office", "toeic_employment"],
        "source_id": "curated",
        "vi_meaning": "bắt buộc",
        "en_meaning": "required by law or rules; compulsory",
        "examples": [{"en": "Attendance at Friday's safety briefing is mandatory for all staff.", "vi": "Tất cả nhân viên bắt buộc phải tham dự buổi phổ biến an toàn vào thứ Sáu.", "source_id": "curated"}],
    },
    {
        "lemma": "expedite",
        "pos": "verb",
        "cefr_level": "C1",
        "frequency_rank": 475,
        "ipa_us": "/ˈekspədaɪt/",
        "ipa_uk": "/ˈekspədaɪt/",
        "topic_tags": ["toeic_logistics", "toeic_purchasing"],
        "source_id": "curated",
        "vi_meaning": "xúc tiến, đẩy nhanh tiến độ",
        "en_meaning": "to make an action or process happen sooner or faster",
        "examples": [{"en": "We paid extra to expedite the shipment of replacement parts.", "vi": "Chúng tôi trả thêm phí để đẩy nhanh việc giao linh kiện thay thế.", "source_id": "curated"}],
    },
    {
        "lemma": "stipulate",
        "pos": "verb",
        "cefr_level": "C1",
        "frequency_rank": 480,
        "ipa_us": "/ˈstɪpjuleɪt/",
        "ipa_uk": "/ˈstɪpjuleɪt/",
        "topic_tags": ["toeic_business", "toeic_finance"],
        "source_id": "curated",
        "vi_meaning": "quy định rõ (trong hợp đồng)",
        "en_meaning": "to demand or specify a requirement as part of an agreement",
        "examples": [{"en": "The contract stipulates that payment is due within 30 days.", "vi": "Hợp đồng quy định rõ thanh toán phải hoàn tất trong vòng 30 ngày.", "source_id": "curated"}],
    },
    {
        "lemma": "subsidiary",
        "pos": "noun",
        "cefr_level": "C1",
        "frequency_rank": 485,
        "ipa_us": "/səbˈsɪdieri/",
        "ipa_uk": "/səbˈsɪdiəri/",
        "topic_tags": ["toeic_business", "toeic_finance"],
        "source_id": "curated",
        "vi_meaning": "công ty con",
        "en_meaning": "a company controlled by a larger holding company",
        "examples": [{"en": "Our Tokyo subsidiary will oversee Asia-Pacific sales.", "vi": "Công ty con tại Tokyo sẽ phụ trách doanh số khu vực Châu Á - Thái Bình Dương.", "source_id": "curated"}],
    },
]

TOEIC_PARAPHRASES: list[dict] = [
    {"id": "para_01", "term_a": "purchase", "term_b": "buy / acquire", "vi_meaning": "mua sắm, thu mua", "part_focus": "Part 3, 4, 7", "example_a": "Customers who purchase a laptop receive a case.", "example_b": "Buyers of portable computers get a complimentary bag."},
    {"id": "para_02", "term_a": "postpone", "term_b": "delay / put off / reschedule", "vi_meaning": "trì hoãn, dời lịch", "part_focus": "Part 2, 3, 7", "example_a": "The board postponed the vote until next Tuesday.", "example_b": "The decision has been delayed by one week."},
    {"id": "para_03", "term_a": "complimentary", "term_b": "free of charge / at no cost", "vi_meaning": "miễn phí", "part_focus": "Part 3, 4, 7", "example_a": "Complimentary refreshments will be served.", "example_b": "Snacks and drinks are provided at no charge."},
    {"id": "para_04", "term_a": "inquire", "term_b": "ask / request information", "vi_meaning": "hỏi thông tin", "part_focus": "Part 3, 7", "example_a": "Call our desk to inquire about membership rates.", "example_b": "Contact staff to ask about pricing plans."},
    {"id": "para_05", "term_a": "vacancy", "term_b": "job opening / available position", "vi_meaning": "vị trí còn trống", "part_focus": "Part 3, 7", "example_a": "We are advertising a vacancy in Marketing.", "example_b": "There is an open position on the marketing team."},
    {"id": "para_06", "term_a": "itinerary", "term_b": "travel schedule / flight plan", "vi_meaning": "lịch trình di chuyển", "part_focus": "Part 3, 4, 7", "example_a": "Check your updated itinerary before departure.", "example_b": "Review the revised travel schedule."},
    {"id": "para_07", "term_a": "reimburse", "term_b": "pay back / refund expenses", "vi_meaning": "hoàn trả chi phí", "part_focus": "Part 3, 7", "example_a": "Finance will reimburse your hotel bill.", "example_b": "You will be paid back for accommodation costs."},
    {"id": "para_08", "term_a": "mandatory", "term_b": "required / compulsory", "vi_meaning": "bắt buộc", "part_focus": "Part 4, 7", "example_a": "Safety training is mandatory for technicians.", "example_b": "All repair staff are required to attend the session."},
    {"id": "para_09", "term_a": "notify", "term_b": "inform / let someone know", "vi_meaning": "thông báo cho ai", "part_focus": "Part 3, 6, 7", "example_a": "Please notify HR if your address changes.", "example_b": "Inform the personnel office of any updates."},
    {"id": "para_10", "term_a": "renovate", "term_b": "remodel / refurbish / upgrade", "vi_meaning": "cải tạo, nâng cấp", "part_focus": "Part 1, 4, 7", "example_a": "The lobby is closed while we renovate the floor.", "example_b": "The entrance area is undergoing remodeling."},
    {"id": "para_11", "term_a": "expedite", "term_b": "speed up / prioritize", "vi_meaning": "đẩy nhanh tiến độ", "part_focus": "Part 3, 7", "example_a": "Can we expedite the delivery to Osaka?", "example_b": "Is it possible to ship the order faster?"},
    {"id": "para_12", "term_a": "annually", "term_b": "once a year / every year", "vi_meaning": "hằng năm", "part_focus": "Part 4, 7", "example_a": "The software license renews annually.", "example_b": "Fees are billed once every twelve months."},
    {"id": "para_13", "term_a": "adjacent to", "term_b": "next to / beside", "vi_meaning": "nằm kế bên", "part_focus": "Part 1, 3, 7", "example_a": "Park in the lot adjacent to Building B.", "example_b": "Use the parking area right next to Building B."},
    {"id": "para_14", "term_a": "be in charge of", "term_b": "oversee / be responsible for", "vi_meaning": "phụ trách, chịu trách nhiệm", "part_focus": "Part 3, 4, 7", "example_a": "Mr. Sato is in charge of vendor relations.", "example_b": "Mr. Sato oversees supplier contracts."},
    {"id": "para_15", "term_a": "out of order", "term_b": "malfunctioning / not working", "vi_meaning": "bị hỏng, ngừng hoạt động", "part_focus": "Part 2, 3, 7", "example_a": "The elevator on the east wing is out of order.", "example_b": "The east-wing lift is currently not working."},
    {"id": "para_16", "term_a": "exceed expectations", "term_b": "perform better than anticipated", "vi_meaning": "vượt kỳ vọng", "part_focus": "Part 4, 7", "example_a": "Third-quarter sales exceeded expectations.", "example_b": "Revenue was higher than projected."},
    {"id": "para_17", "term_a": "eligible for", "term_b": "qualify for / entitled to", "vi_meaning": "đủ điều kiện hưởng", "part_focus": "Part 5, 7", "example_a": "Full-time staff are eligible for dental coverage.", "example_b": "Permanent workers qualify for health benefits."},
    {"id": "para_18", "term_a": "verify", "term_b": "confirm / check accuracy", "vi_meaning": "xác minh, đối chiếu", "part_focus": "Part 3, 7", "example_a": "Inspectors must verify the serial numbers.", "example_b": "Staff need to confirm the product codes."},
    {"id": "para_19", "term_a": "cut back on", "term_b": "reduce / decrease", "vi_meaning": "cắt giảm", "part_focus": "Part 3, 7", "example_a": "The plant aims to cut back on energy usage.", "example_b": "Management wants to reduce electricity costs."},
    {"id": "para_20", "term_a": "submit", "term_b": "turn in / hand in / send", "vi_meaning": "nộp, gửi", "part_focus": "Part 3, 5, 7", "example_a": "Submit expense forms by Friday afternoon.", "example_b": "Turn in reimbursement paperwork before the weekend."},
    {"id": "para_21", "term_a": "prior to", "term_b": "before", "vi_meaning": "trước khi", "part_focus": "Part 5, 6, 7", "example_a": "Register prior to August 10 for early pricing.", "example_b": "Sign up before August 10 to save money."},
    {"id": "para_22", "term_a": "demonstrate", "term_b": "show how to use / illustrate", "vi_meaning": "minh họa, hướng dẫn cách dùng", "part_focus": "Part 3, 4, 7", "example_a": "The rep will demonstrate the new scanner.", "example_b": "A specialist will show staff how the device works."},
    {"id": "para_23", "term_a": "relocate", "term_b": "move to a new site", "vi_meaning": "chuyển địa điểm", "part_focus": "Part 4, 7", "example_a": "Our flagship store will relocate downtown.", "example_b": "The main branch is moving to the city center."},
    {"id": "para_24", "term_a": "merchandise", "term_b": "goods / products / items for sale", "vi_meaning": "hàng hóa", "part_focus": "Part 1, 4, 7", "example_a": "All seasonal merchandise is 20% off.", "example_b": "Products from this season are discounted."},
]

TOEIC_GRAMMAR_GUIDES: list[dict] = [
    {
        "id": "gram_word_form",
        "title": "Từ loại & Khung câu (Word Form & Sentence Core)",
        "level": "400–600",
        "parts": "Part 5, 6",
        "summary": "Xác định Chủ ngữ (S) và Động từ chính (V) trước, sau đó nhìn trước/sau chỗ trống để chọn Danh từ, Động từ, Tính từ hay Trạng từ.",
        "formula": "Article/Possessive + (Adv) + Adj + Noun  |  Verb + Adv",
        "example_en": "The committee carefully reviewed the revised proposal.",
        "example_vi": "Ủy ban đã xem xét kỹ lưỡng bản đề xuất được chỉnh sửa.",
        "pitfall": "Cẩn thận các tính từ đuôi -ly (friendly, costly, timely) và danh từ chỉ người vs chỉ vật.",
        "tags": "word-form,noun,adjective,adverb,part-of-speech",
    },
    {
        "id": "gram_sv_agreement",
        "title": "Hòa hợp Chủ ngữ – Động từ (Subject-Verb Agreement)",
        "level": "400–650",
        "parts": "Part 5",
        "summary": "Chủ ngữ thật thường đứng trước cụm giới từ (of / in / on) hoặc mệnh đề quan hệ.",
        "formula": "Each / Every / Neither + of + plural N + singular V",
        "example_en": "Each of the applicants is required to submit a portfolio.",
        "example_vi": "Mỗi ứng viên đều được yêu cầu nộp hồ sơ năng lực.",
        "pitfall": "Đừng chia động từ theo danh từ đứng ngay trước chỗ trống sau giới từ 'of'.",
        "tags": "subject-verb,agreement",
    },
    {
        "id": "gram_tenses",
        "title": "Thì động từ & Mốc thời gian (Tenses & Time Markers)",
        "level": "500–750",
        "parts": "Part 5, 6",
        "summary": "Dựa vào từ khóa thời gian (since, by + future, last year, currently) để chốt thì chính xác.",
        "formula": "since + past -> Present Perfect  |  by + future -> Future Perfect (will have V3)",
        "example_en": "By Friday, the technicians will have installed the new server.",
        "example_vi": "Trước thứ Sáu, các kỹ thuật viên sẽ hoàn tất việc lắp đặt máy chủ mới.",
        "pitfall": "Trong mệnh đề trạng ngữ chỉ thời gian/điều kiện (when, once, before, if), dùng Hiện tại đơn thay cho tương lai.",
        "tags": "tense,future-perfect,present-perfect,past-perfect",
    },
    {
        "id": "gram_passive",
        "title": "Chủ động & Bị động (Active vs Passive Voice)",
        "level": "500–750",
        "parts": "Part 5, 6",
        "summary": "Kiểm tra danh từ sau chỗ trống: nếu có tân ngữ trực tiếp thường là chủ động; nếu thiếu tân ngữ và chủ ngữ là vật thường là bị động.",
        "formula": "S + be + V3/ed (+ by Agent / prep)",
        "example_en": "The quarterly invoice was sent to the client yesterday.",
        "example_vi": "Hóa đơn hàng quý đã được gửi cho khách hàng vào hôm qua.",
        "pitfall": "Nội động từ (occur, happen, arrive, remain) không chia bị động.",
        "tags": "passive,voice",
    },
    {
        "id": "gram_prep_conj",
        "title": "Giới từ vs Liên từ (Prepositions vs Conjunctions)",
        "level": "500–800",
        "parts": "Part 5, 6",
        "summary": "Giới từ theo sau là Cụm danh từ/V-ing; Liên từ theo sau là Mệnh đề đầy đủ (S + V).",
        "formula": "Despite / Because of / During + NP  |  Although / Because / While + S + V",
        "example_en": "Despite the shipping delay, the event began on schedule.",
        "example_vi": "Mặc dù việc giao hàng bị chậm, sự kiện vẫn bắt đầu đúng lịch.",
        "pitfall": "Phân biệt Trạng từ nối (However, Therefore, Nevertheless) đứng giữa dấu chấm/chấm phẩy và dấu phẩy.",
        "tags": "preposition,conjunction,concession,connectors",
    },
    {
        "id": "gram_participle",
        "title": "Phân từ & Rút gọn mệnh đề (Participle Clauses)",
        "level": "650–900",
        "parts": "Part 5, 6",
        "summary": "So sánh mối quan hệ chủ động (V-ing) hoặc bị động (V3/ed) với chủ ngữ chính của câu.",
        "formula": "V-ing / V3-ed ..., S + V  (cùng chủ ngữ)",
        "example_en": "Encouraged by the survey results, the team expanded the campaign.",
        "example_vi": "Được khích lệ bởi kết quả khảo sát, đội ngũ đã mở rộng chiến dịch.",
        "pitfall": "Rút gọn đầu câu phải có cùng chủ ngữ với mệnh đề chính phía sau dấu phẩy.",
        "tags": "participle,reduced-clause",
    },
    {
        "id": "gram_relative",
        "title": "Mệnh đề quan hệ & Giới từ + Which/Whom",
        "level": "650–900",
        "parts": "Part 5",
        "summary": "Dùng whose + Noun chỉ sở hữu; dùng Prep + which/whom (không dùng that sau giới từ hoặc dấu phẩy).",
        "formula": "N, many of which / some of whom + V  |  whose + Noun",
        "example_en": "The board reviewed several policies, many of which are outdated.",
        "example_vi": "Hội đồng đã rà soát nhiều chính sách, trong đó nhiều chính sách đã lỗi thời.",
        "pitfall": "Không chọn 'them' sau dấu phẩy khi không có liên từ 'and' (comma splice).",
        "tags": "relative-clause,whose,preposition",
    },
    {
        "id": "gram_inversion",
        "title": "Đảo ngữ & Nhấn mạnh (Inversion - Điểm 800–900+)",
        "level": "800–900+",
        "parts": "Part 5",
        "summary": "Khi các cụm phủ định/giới hạn (Not until, Seldom, Never, Only after, Hardly, No sooner) đứng đầu câu, trợ động từ/be đảo lên trước chủ ngữ.",
        "formula": "Not until + [time/clause] + Aux/Be + S + V  |  Had S + V3, S would have V3",
        "example_en": "Had the invoice been submitted earlier, it would have been paid on time.",
        "example_vi": "Nếu hóa đơn được nộp sớm hơn, khoản tiền đã được thanh toán đúng hạn.",
        "pitfall": "Đảo ngữ với 'Not until + mệnh đề': chỉ đảo ngữ ở mệnh đề chính phía sau, không đảo trong mệnh đề phụ sau Not until.",
        "tags": "inversion,subjunctive,conditional",
    },
    {
        "id": "gram_subjunctive",
        "title": "Thức giả định cầu khiến (Mandative Subjunctive)",
        "level": "750–900+",
        "parts": "Part 5",
        "summary": "Sau động từ/tính từ yêu cầu, đề xuất (recommend, insist, require, essential, vital) + that + S + V nguyên mẫu không chia (kể cả số ít) hoặc be + V3.",
        "formula": "suggest / require / essential + that + S + (should) + V-bare / be",
        "example_en": "Management insists that every visitor wear an ID badge.",
        "example_vi": "Ban quản lý yêu cầu mọi khách đến thăm phải đeo thẻ nhận diện.",
        "pitfall": "Dù chủ ngữ là 'every visitor' hay 'she', động từ vẫn giữ nguyên mẫu không thêm -s/-ed.",
        "tags": "subjunctive,mandative",
    },
    {
        "id": "gram_parallel",
        "title": "Cấu trúc song song & Tương quan (Parallelism & Correlatives)",
        "level": "600–850",
        "parts": "Part 5",
        "summary": "Các thành phần nối bằng and, or, both...and, not only...but also, neither...nor phải cùng từ loại hoặc cấu trúc ngữ pháp.",
        "formula": "both A and B  |  not only A but also B  |  neither A nor B",
        "example_en": "The supervisor is responsible for training staff and approving budgets.",
        "example_vi": "Giám sát viên chịu trách nhiệm đào tạo nhân viên và phê duyệt ngân sách.",
        "pitfall": "Cặp từ cố định: neither...nor, either...or, between...and, from...to.",
        "tags": "parallel,correlative",
    },
]

CATEGORY_TRANSLATIONS: dict[str, str] = {
    "圖片描述": "Mô tả hình ảnh (Part 1)",
    "應答": "Hỏi & Đáp (Part 2)",
    "對話": "Hội thoại (Part 3)",
    "獨白": "Bài nói ngắn (Part 4)",
    "單句填空": "Hoàn thành câu (Part 5)",
    "短文填空": "Hoàn thành đoạn văn (Part 6)",
    "單篇閱讀": "Đọc hiểu 1 đoạn (Part 7)",
    "雙篇閱讀": "Đọc hiểu 2 đoạn (Part 7)",
    "三篇閱讀": "Đọc hiểu 3 đoạn (Part 7)",
    "詞性": "Từ loại (Word Form)",
    "詞性判斷": "Từ loại (Word Form)",
    "名詞": "Danh từ (Noun)",
    "動詞": "Động từ (Verb)",
    "形容詞": "Tính từ (Adjective)",
    "副詞": "Trạng từ (Adverb)",
    "語意副詞": "Trạng từ ngữ nghĩa",
    "時態": "Thì động từ (Tense)",
    "動詞時態": "Thì động từ (Tense)",
    "完成式": "Thì hoàn thành (Perfect)",
    "過去完成式": "Quá khứ hoàn thành",
    "未來完成式": "Tương lai hoàn thành",
    "被動語態": "Câu bị động (Passive)",
    "主動詞一致": "Hòa hợp Chủ - Vị",
    "主詞動詞一致": "Hòa hợp Chủ - Vị",
    "be動詞": "Động từ to be",
    "介系詞": "Giới từ (Preposition)",
    "時間介系詞": "Giới từ thời gian",
    "片語介系詞": "Cụm giới từ",
    "介系詞關係代名詞": "Giới từ + Đại từ quan hệ",
    "連接詞": "Liên từ (Conjunction)",
    "連接副詞": "Trạng từ nối",
    "相關連接詞": "Liên từ tương quan",
    "讓步連接詞": "Liên từ nhượng bộ",
    "讓步": "Nhượng bộ (Concession)",
    "關係代名詞": "Đại từ quan hệ",
    "關係副詞": "Trạng từ quan hệ",
    "關係子句": "Mệnh đề quan hệ",
    "名詞子句": "Mệnh đề danh ngữ",
    "副詞子句": "Mệnh đề trạng ngữ",
    "目的子句": "Mệnh đề mục đích",
    "分詞構句": "Mệnh đề phân từ",
    "分詞": "Phân từ (Participle)",
    "假設語氣": "Câu giả định / Điều kiện",
    "條件句": "Câu điều kiện",
    "倒裝句": "Cấu trúc đảo ngữ (Inversion)",
    "倒裝": "Cấu trúc đảo ngữ (Inversion)",
    "倒裝假設": "Đảo ngữ điều kiện",
    "平行結構": "Cấu trúc song song",
    "不定詞": "Động từ nguyên mẫu (To-V)",
    "動名詞": "Danh động từ (V-ing)",
    "動詞原形": "Động từ nguyên mẫu",
    "動詞搭配": "Cụm động từ / Collocation",
    "固定搭配": "Cụm từ cố định (Collocation)",
    "固定句型": "Mẫu câu cố định",
    "代名詞": "Đại từ (Pronoun)",
    "數量詞": "Lượng từ (Quantifier)",
    "限定詞": "Hạn định từ (Determiner)",
    "比較級": "So sánh hơn",
    "最高級": "So sánh nhất",
    "商務字彙": "Từ vựng công sở (Business Vocab)",
    "原因片語": "Cụm từ chỉ nguyên nhân",
    "whose": "Đại từ quan hệ sở hữu (whose)",
    "公告": "Thông báo (Notice)",
    "備忘錄": "Bản ghi nhớ (Memo)",
    "電子郵件": "Email công việc",
    "廣告": "Quảng cáo (Advertisement)",
    "文章": "Bài báo / Bài viết",
    "會議安排": "Sắp xếp cuộc họp",
    "飯店訂房": "Đặt phòng khách sạn",
    "物流延誤": "Giao nhận & Vận chuyển",
    "求職面試": "Tuyển dụng & Phỏng vấn",
    "設備維修": "Bảo trì & Thiết bị",
    "行銷活動": "Chiến dịch Marketing",
    "交通公告": "Thông báo giao thông",
    "語音留言": "Thư thoại (Voicemail)",
    "場館公告": "Thông báo địa điểm",
    "公司安全": "An toàn doanh nghiệp",
    "公司公告": "Thông báo nội bộ",
    "顧客通知": "Thông báo khách hàng",
    "內部備忘錄": "Memo nội bộ",
    "公司新聞": "Tin tức công ty",
    "客訴信": "Phản hồi khách hàng",
    "活動通知": "Thông báo sự kiện",
    "職缺": "Thông báo tuyển dụng",
    "訂單確認": "Xác nhận đơn hàng",
    "訂單修改": "Điều chỉnh đơn hàng",
}

LITERACY_SKILL_VI: dict[str, str] = {
    "時間條件": "Điều kiện & Mốc thời gian",
    "條件例外": "Điều kiện & Ngoại lệ",
    "目的意圖": "Mục đích & Ý định",
    "跨文件推論": "Suy luận liên đoạn",
    "細節定位": "Định vị chi tiết",
    "數據判讀": "Đọc hiểu bảng biểu / số liệu",
    "順序流程": "Trình tự & Quy trình",
    "立場態度": "Quan điểm người viết",
}

PART_TACTIC_HINTS: dict[str, str] = {
    "1": "Part 1: Quan sát kỹ chủ thể (người/vật), hành động đang diễn ra (be + V-ing) hoặc trạng thái (be + V3), loại bỏ phương án nhắc tới đồ vật không có trong ảnh.",
    "2": "Part 2: Bắt trúng từ để hỏi đầu câu (Who/Where/When/Why/How) và cảnh giác bẫy lặp từ hoặc từ đồng âm.",
    "3": "Part 3: Đọc trước 3 câu hỏi trước khi nghe; chú ý thông tin paraphrase và chuyển ý ở lượt nói thứ 2–3.",
    "4": "Part 4: Xác định ngay loại bài nói (thông báo/voicemail/hướng dẫn), đối tượng nghe, thời gian và yêu cầu hành động.",
    "5": "Part 5: Nhìn 4 đáp án trước: nếu cùng gốc từ -> xét ngữ pháp/từ loại; nếu khác nghĩa -> xét ngữ cảnh & collocation.",
    "6": "Part 6: Chỗ trống từ vựng xét cấu trúc câu; câu hỏi điền cả câu cần đọc câu liền trước và liền sau để giữ mạch liên kết.",
    "7": "Part 7: Đọc câu hỏi trước để định vị từ khóa, đối chiếu paraphrase và liên kết dữ kiện giữa các đoạn văn (double/triple).",
}


def _contains_cjk(text: str) -> bool:
    return any("\u4e00" <= ch <= "\u9fff" for ch in text)


def _assign_toeic_topics(lemma: str, en_meaning: str, example_en: str, existing_tags: list[str]) -> list[str]:
    blob = f"{lemma} {en_meaning} {example_en}".lower()
    tags = list(existing_tags)
    for topic, keywords in TOEIC_TOPIC_KEYWORDS.items():
        tag = f"toeic_{topic}"
        if tag not in tags and any(kw in blob for kw in keywords):
            tags.append(tag)
    return tags


def load_existing_seed_words(db_path: Path) -> list[dict]:
    """Load 5,000 existing English-Vietnamese words from a prior seed_content.db and enrich with TOEIC topics."""
    if not db_path.exists():
        return []
    conn = sqlite3.connect(db_path)
    conn.row_factory = sqlite3.Row
    try:
        rows = conn.execute(
            """
            SELECT w.id, w.lemma, w.pos, w.cefr_level, w.frequency_rank, w.ipa_us, w.ipa_uk, w.image_path, w.topic_tags,
                   COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'vi' LIMIT 1), '') AS vi_meaning,
                   COALESCE((SELECT meaning FROM definitions d WHERE d.word_id = w.id AND d.lang = 'en' LIMIT 1), '') AS en_meaning
            FROM words w
            ORDER BY w.frequency_rank ASC
            """
        ).fetchall()
        ex_rows = conn.execute("SELECT word_id, en_text, vi_text, difficulty FROM examples").fetchall()
    finally:
        conn.close()

    ex_by_word: dict[str, list[dict]] = {}
    for ex in ex_rows:
        ex_by_word.setdefault(ex["word_id"], []).append(
            {
                "en": ex["en_text"],
                "vi": ex["vi_text"],
                "source_id": "tdict",
                "ref": f"tdict:ex:{ex['word_id']}",
            }
        )

    words: list[dict] = []
    seen_keys: set[tuple[str, str]] = set()
    for row in rows:
        lemma = (row["lemma"] or "").strip().lower()
        pos = (row["pos"] or "noun").strip().lower()
        if not lemma or (lemma, pos) in seen_keys:
            continue
        seen_keys.add((lemma, pos))
        try:
            existing_tags = json.loads(row["topic_tags"]) if row["topic_tags"] else []
        except Exception:
            existing_tags = []
        examples = ex_by_word.get(row["id"], [])
        first_ex = examples[0]["en"] if examples else ""
        tags = _assign_toeic_topics(lemma, row["en_meaning"] or "", first_ex, existing_tags)
        words.append(
            {
                "lemma": lemma,
                "pos": pos,
                "cefr_level": row["cefr_level"] or "B1",
                "frequency_rank": int(row["frequency_rank"] or 9999),
                "ipa_us": row["ipa_us"] or "",
                "ipa_uk": row["ipa_uk"] or "",
                "image_path": row["image_path"] or "",
                "topic_tags": tags,
                "source_id": "tdict",
                "vi_meaning": row["vi_meaning"] or "",
                "en_meaning": row["en_meaning"] or "",
                "examples": examples,
            }
        )

    for essential in ESSENTIAL_TOEIC_WORDS:
        key = (essential["lemma"], essential["pos"])
        if key not in seen_keys:
            seen_keys.add(key)
            words.insert(0, essential)
    return words


def _translate_category(raw_cat: str, part: str) -> str:
    cat = (raw_cat or "").strip()
    if cat in CATEGORY_TRANSLATIONS:
        return CATEGORY_TRANSLATIONS[cat]
    for zh_key, vi_val in CATEGORY_TRANSLATIONS.items():
        if zh_key in cat:
            return vi_val
    part_defaults = {
        "1": "Mô tả hình ảnh (Part 1)",
        "2": "Hỏi & Đáp (Part 2)",
        "3": "Hội thoại công sở (Part 3)",
        "4": "Bài nói ngắn (Part 4)",
        "5": "Ngữ pháp & Từ vựng (Part 5)",
        "6": "Hoàn thành đoạn văn (Part 6)",
        "7": "Đọc hiểu văn bản (Part 7)",
    }
    return part_defaults.get(part, "Kỹ năng TOEIC")


def _build_vi_explanation(
    part: str,
    skill_vi: str,
    correct_choice: str,
    evidence: str,
    evidence_loc: str,
    tags: list[str],
) -> str:
    """Construct a clean Vietnamese + English explanation without Chinese text."""
    parts_txt = [f"Đáp án đúng: \"{correct_choice}\"."]
    parts_txt.append(f"Chủ điểm: {skill_vi}.")
    if evidence:
        loc_note = f" ({evidence_loc})" if evidence_loc else ""
        parts_txt.append(f"Bằng chứng trong bài{loc_note}: \"{evidence}\".")
    if "inversion" in tags:
        parts_txt.append("Gợi ý: Cấu trúc đảo ngữ đưa trợ động từ / be lên trước chủ ngữ.")
    elif "subjunctive" in tags:
        parts_txt.append("Gợi ý: Kiểm tra thức giả định / điều kiện (would have V3 hoặc V nguyên mẫu).")
    elif "participle" in tags:
        parts_txt.append("Gợi ý: Rút gọn mệnh đề phân từ (V-ing chủ động / V3-ed bị động cùng chủ ngữ).")
    elif "relative-clause" in tags:
        parts_txt.append("Gợi ý: Xem lại đại từ quan hệ hoặc cấu trúc Giới từ + which/whom.")
    else:
        parts_txt.append(PART_TACTIC_HINTS.get(part, ""))
    return " ".join(p for p in parts_txt if p).strip()


def load_toeic_questions(json_path: Path, part1_assets_dir: Path | None = None) -> list[dict]:
    """Load, quality-audit, and Vietnamese-localize MIT-licensed TOEIC questions."""
    if not json_path.exists():
        return []

    raw_items = json.loads(json_path.read_text(encoding="utf-8"))
    localized: list[dict] = []
    seen_ids: set[str] = set()

    for item in raw_items:
        qid = str(item.get("id") or "").strip()
        if not qid or qid in seen_ids:
            continue

        part = str(item.get("part") or "").strip()
        if part not in {"1", "2", "3", "4", "5", "6", "7"}:
            continue

        choices = [str(c).strip() for c in (item.get("choices") or [])]
        correct_index = item.get("answer")
        if not isinstance(correct_index, int) or correct_index < 0 or correct_index >= len(choices):
            continue
        if len(set(c.lower() for c in choices)) != len(choices):
            continue

        prompt = str(item.get("prompt") or "").strip()
        if part == "1" and (_contains_cjk(prompt) or not prompt):
            prompt = "Look at the picture and listen to the four statements. Choose the statement that best describes the picture."
        elif _contains_cjk(prompt):
            prompt = f"Choose the best option to complete blank ({qid})."

        passage = str(item.get("passage") or "").strip()
        audio_text = str(item.get("audioText") or "").strip()
        evidence = str(item.get("evidence") or "").strip()
        if evidence and passage and evidence not in passage:
            evidence = ""

        image_raw = str(item.get("image") or "").strip()
        image_asset = Path(image_raw).name if image_raw else ""
        if part == "1" and image_asset and part1_assets_dir is not None:
            if not (part1_assets_dir / image_asset).exists():
                image_asset = ""

        raw_tags = [str(t).strip().lower() for t in (item.get("tags") or []) if t]
        skill_vi = _translate_category(str(item.get("category") or ""), part)
        lit_raw = str(item.get("literacySkill") or "").strip()
        literacy_skill = LITERACY_SKILL_VI.get(lit_raw, skill_vi if part == "7" else "")

        ev_loc_raw = str(item.get("evidenceLocation") or "").strip()
        ev_loc_vi = ""
        if ev_loc_raw and not _contains_cjk(ev_loc_raw):
            ev_loc_vi = ev_loc_raw
        elif ev_loc_raw:
            ev_loc_vi = "Trong đoạn văn bản"

        explanation_vi = _build_vi_explanation(
            part=part,
            skill_vi=skill_vi,
            correct_choice=choices[correct_index],
            evidence=evidence,
            evidence_loc=ev_loc_vi,
            tags=raw_tags,
        )

        difficulty = str(item.get("difficulty") or "600").strip()
        if difficulty not in {"400", "600", "800"}:
            difficulty = "600"

        group_id = str(item.get("groupId") or qid).strip()
        seen_ids.add(qid)
        localized.append(
            {
                "id": qid,
                "part": part,
                "difficulty": difficulty,
                "group_id": group_id,
                "skill_tag": skill_vi,
                "literacy_skill": literacy_skill,
                "prompt": prompt,
                "passage": passage,
                "audio_text": audio_text,
                "image_asset": image_asset,
                "options": choices,
                "correct_index": correct_index,
                "evidence": evidence,
                "evidence_location": ev_loc_vi,
                "explanation_vi": explanation_vi,
                "tactic_hint": PART_TACTIC_HINTS.get(part, ""),
                "tags": raw_tags,
                "source_id": "toeic-question-ocean",
            }
        )

    return localized
