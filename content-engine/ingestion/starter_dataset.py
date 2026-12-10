"""Curated MVP starter dataset combining open-source lexical items, CMUdict ARPABET, and Tatoeba-style sentences.

Used for immediate offline pipeline verification and Android MVP seeding before importing full multi-GB dumps.
"""

STARTER_WORDS = [
    {
        "lemma": "greet",
        "pos": "verb",
        "cefr_level": "A1",
        "frequency_rank": 1250,
        "ipa_us": "/ɡɹiːt/",
        "ipa_uk": "/ɡriːt/",
        "arpabet": "G R IY1 T",
        "topic_tags": ["introducing_yourself", "daily_routine"],
        "source_id": "kaikki",
        "vi_meaning": "chào hỏi, đón tiếp",
        "en_meaning": "to say hello to someone or welcome them",
        "synonyms": ["welcome", "salute"],
        "examples": [
            {
                "en": "She always greets her coworkers with a smile.",
                "vi": "Cô ấy luôn chào hỏi đồng nghiệp bằng một nụ cười.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-101",
            }
        ],
    },
    {
        "lemma": "introduce",
        "pos": "verb",
        "cefr_level": "A1",
        "frequency_rank": 680,
        "ipa_us": "",
        "ipa_uk": "/ˌɪntrəˈdjuːs/",
        "arpabet": "IH2 N T R AH0 D UW1 S",
        "topic_tags": ["introducing_yourself", "at_work"],
        "source_id": "kaikki",
        "vi_meaning": "giới thiệu",
        "en_meaning": "to tell someone another person's name when they meet",
        "synonyms": ["present"],
        "examples": [
            {
                "en": "Let me introduce myself, I am Minh.",
                "vi": "Để tôi tự giới thiệu, tôi là Minh.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-102",
            }
        ],
    },
    {
        "lemma": "order",
        "pos": "verb",
        "cefr_level": "A1",
        "frequency_rank": 310,
        "ipa_us": "/ˈɔːɹdɚ/",
        "ipa_uk": "/ˈɔːdə/",
        "arpabet": "AO1 R D ER0",
        "topic_tags": ["at_the_restaurant", "shopping"],
        "source_id": "kaikki",
        "vi_meaning": "gọi món, đặt hàng",
        "en_meaning": "to ask for food, drinks, or goods to be brought or delivered",
        "synonyms": ["request", "book"],
        "examples": [
            {
                "en": "I would like to order a cup of iced coffee.",
                "vi": "Tôi muốn gọi một ly cà phê đá.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-103",
            }
        ],
    },
    {
        "lemma": "bill",
        "pos": "noun",
        "cefr_level": "A1",
        "frequency_rank": 540,
        "ipa_us": "/bɪl/",
        "ipa_uk": "/bɪl/",
        "arpabet": "B IH1 L",
        "topic_tags": ["at_the_restaurant", "shopping"],
        "source_id": "kaikki",
        "vi_meaning": "hóa đơn, tờ tiền",
        "en_meaning": "a written statement of money owed for goods or services",
        "synonyms": ["check", "invoice"],
        "examples": [
            {
                "en": "Excuse me, could we have the bill please?",
                "vi": "Xin lỗi, cho chúng tôi xin hóa đơn được không?",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-104",
            }
        ],
    },
    {
        "lemma": "direction",
        "pos": "noun",
        "cefr_level": "A2",
        "frequency_rank": 790,
        "ipa_us": "/dəˈɹɛkʃən/",
        "ipa_uk": "/dɪˈrekʃən/",
        "arpabet": "D ER0 EH1 K SH AH0 N",
        "topic_tags": ["asking_for_directions", "travel"],
        "source_id": "kaikki",
        "vi_meaning": "phương hướng, chỉ đường",
        "en_meaning": "the path or course along which someone or something moves",
        "synonyms": ["way", "route"],
        "examples": [
            {
                "en": "Could you give me directions to the nearest station?",
                "vi": "Bạn có thể chỉ đường cho tôi đến ga gần nhất không?",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-105",
            }
        ],
    },
    {
        "lemma": "schedule",
        "pos": "noun",
        "cefr_level": "A2",
        "frequency_rank": 920,
        "ipa_us": "/ˈskɛdʒuːl/",
        "ipa_uk": "/ˈʃedjuːl/",
        "arpabet": "S K EH1 JH UW0 L",
        "topic_tags": ["at_work", "making_appointments", "daily_routine"],
        "source_id": "kaikki",
        "vi_meaning": "lịch trình, thời gian biểu",
        "en_meaning": "a plan for carrying out a process or procedure with times",
        "synonyms": ["timetable", "agenda"],
        "examples": [
            {
                "en": "Let me check my schedule for tomorrow afternoon.",
                "vi": "Để tôi kiểm tra lịch trình chiều mai của mình.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-106",
            }
        ],
    },
    {
        "lemma": "appointment",
        "pos": "noun",
        "cefr_level": "B1",
        "frequency_rank": 1410,
        "ipa_us": "/əˈpɔɪntmənt/",
        "ipa_uk": "/əˈpɔɪntmənt/",
        "arpabet": "AH0 P OY1 N T M AH0 N T",
        "topic_tags": ["making_appointments", "at_work"],
        "source_id": "kaikki",
        "vi_meaning": "cuộc hẹn",
        "en_meaning": "an arrangement to meet someone at a particular time and place",
        "synonyms": ["meeting", "booking"],
        "examples": [
            {
                "en": "I have a dental appointment at three o'clock.",
                "vi": "Tôi có cuộc hẹn nha khoa lúc ba giờ.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-107",
            }
        ],
    },
    {
        "lemma": "negotiate",
        "pos": "verb",
        "cefr_level": "B1",
        "frequency_rank": 1850,
        "ipa_us": "",
        "ipa_uk": "/nɪˈɡəʊʃieɪt/",
        "arpabet": "N IH0 G OW1 SH IY0 EY2 T",
        "topic_tags": ["at_work", "solving_problems"],
        "source_id": "kaikki",
        "vi_meaning": "đàm phán, thương lượng",
        "en_meaning": "to try to reach an agreement through formal discussion",
        "synonyms": ["discuss", "bargain"],
        "examples": [
            {
                "en": "We need to negotiate a better deal with the supplier.",
                "vi": "Chúng ta cần đàm phán một thỏa thuận tốt hơn với nhà cung cấp.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-108",
            }
        ],
    },
    {
        "lemma": "confirm",
        "pos": "verb",
        "cefr_level": "B1",
        "frequency_rank": 1120,
        "ipa_us": "/kənˈfɝm/",
        "ipa_uk": "/kənˈfɜːm/",
        "arpabet": "K AH0 N F ER1 M",
        "topic_tags": ["making_appointments", "travel", "phone_conversations"],
        "source_id": "kaikki",
        "vi_meaning": "xác nhận",
        "en_meaning": "to state or show that something is definitely true or arranged",
        "synonyms": ["verify", "validate"],
        "examples": [
            {
                "en": "Please confirm your reservation before Friday.",
                "vi": "Vui lòng xác nhận đặt chỗ của bạn trước thứ Sáu.",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-109",
            }
        ],
    },
    {
        "lemma": "recommend",
        "pos": "verb",
        "cefr_level": "B1",
        "frequency_rank": 1030,
        "ipa_us": "/ˌɹɛkəˈmɛnd/",
        "ipa_uk": "/ˌrekəˈmend/",
        "arpabet": "R EH2 K AH0 M EH1 N D",
        "topic_tags": ["at_the_restaurant", "expressing_opinions", "shopping"],
        "source_id": "kaikki",
        "vi_meaning": "gợi ý, đề xuất",
        "en_meaning": "to suggest that someone or something is good or suitable",
        "synonyms": ["suggest", "advise"],
        "examples": [
            {
                "en": "What dish do you recommend here?",
                "vi": "Bạn gợi ý món nào ở đây?",
                "source_id": "tatoeba",
                "ref": "tatoeba:starter-110",
            }
        ],
    },
]

STARTER_LESSONS = [
    {
        "id": "lesson_intro_01",
        "topic_id": "introducing_yourself",
        "title": "Chào hỏi & Tự giới thiệu tự nhiên",
        "level": "A1",
        "order_index": 1,
        "estimated_minutes": 5,
        "exercises": [
            {
                "id": "ex_intro_01",
                "type": "multiple_choice",
                "prompt": {
                    "question": "Chọn câu phù hợp nhất để tự giới thiệu tên của bạn:",
                    "audio_text": "Let me introduce myself, I am Minh.",
                },
                "answer": {
                    "options": [
                        "Let me introduce myself, I am Minh.",
                        "Excuse me, could we have the bill please?",
                        "Please confirm your reservation.",
                    ],
                    "correct_index": 0,
                },
            },
            {
                "id": "ex_intro_02",
                "type": "fill_blank",
                "prompt": {
                    "sentence": "She always ___ her coworkers with a smile.",
                    "hint_vi": "chào hỏi",
                },
                "answer": {"accepted": ["greets", "greet"]},
            },
        ],
    },
    {
        "id": "lesson_restaurant_01",
        "topic_id": "at_the_restaurant",
        "title": "Gọi món & Xin hóa đơn tại nhà hàng",
        "level": "A1",
        "order_index": 2,
        "estimated_minutes": 6,
        "exercises": [
            {
                "id": "ex_rest_01",
                "type": "multiple_choice",
                "prompt": {
                    "question": "Khi muốn hỏi món đặc sản nhân viên gợi ý, bạn nói thế nào?",
                    "audio_text": "What dish do you recommend here?",
                },
                "answer": {
                    "options": [
                        "What dish do you recommend here?",
                        "I have a dental appointment at three o'clock.",
                        "Let me check my schedule.",
                    ],
                    "correct_index": 0,
                },
            }
        ],
    },
]
