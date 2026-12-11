package com.englishlearning.app.ui.screens

enum class IpaCategory(val titleVi: String) {
    MONOPHTHONG("Nguyên âm đơn (12)"),
    DIPHTHONG("Nguyên âm đôi (8)"),
    CONSONANT("Phụ âm (24)")
}

data class IpaPhoneme(
    val symbol: String,
    val category: IpaCategory,
    val sampleWord: String,
    val sampleIpa: String,
    val tipVi: String,
    val toeicExamples: List<String>,
    val phraseExample: String
)

data class MinimalPairChallenge(
    val id: String,
    val pairLabel: String,
    val wordA: String,
    val ipaA: String,
    val meaningA: String,
    val wordB: String,
    val ipaB: String,
    val meaningB: String,
    val tipVi: String
)

object IpaPhonemeCatalog {

    val phonemes: List<IpaPhoneme> = listOf(
        // 12 Monophthongs
        IpaPhoneme("iː", IpaCategory.MONOPHTHONG, "meet", "/miːt/", "Âm i dài, kéo khóe miệng sang hai bên như đang cười.", listOf("meeting", "receipt", "agreement"), "schedule a meeting"),
        IpaPhoneme("ɪ", IpaCategory.MONOPHTHONG, "ship", "/ʃɪp/", "Âm i ngắn, thả lỏng môi và lưỡi, phát âm dứt khoát.", listOf("shipment", "submit", "invoice"), "confirm the shipment"),
        IpaPhoneme("ʊ", IpaCategory.MONOPHTHONG, "book", "/bʊk/", "Âm u ngắn, môi hơi tròn nhẹ, không căng.", listOf("booking", "look", "goods"), "book a hotel room"),
        IpaPhoneme("uː", IpaCategory.MONOPHTHONG, "soon", "/suːn/", "Âm u dài, chu môi tròn và đẩy hơi ra đều.", listOf("approve", "schedule", "review"), "approve the proposal"),
        IpaPhoneme("e", IpaCategory.MONOPHTHONG, "check", "/tʃek/", "Âm e ngắn, mở miệng vừa phải, lưỡi hạ thấp vừa.", listOf("check", "deadline", "benefit"), "before the deadline"),
        IpaPhoneme("ə", IpaCategory.MONOPHTHONG, "about", "/əˈbaʊt/", "Âm ơ ngắn (schwa) cực nhẹ, thả lỏng hoàn toàn, thường ở âm tiết không nhấn.", listOf("confirm", "attend", "announce"), "attend a conference"),
        IpaPhoneme("ɜː", IpaCategory.MONOPHTHONG, "work", "/wɜːrk/", "Âm ơ dài, cuộn nhẹ đầu lưỡi lên (nhất là giọng Mỹ).", listOf("workplace", "confirm", "research"), "complete the research"),
        IpaPhoneme("ɔː", IpaCategory.MONOPHTHONG, "order", "/ˈɔːrdər/", "Âm o dài, tròn môi, kéo dài hơi nhẹ.", listOf("order", "board", "report"), "place an order"),
        IpaPhoneme("æ", IpaCategory.MONOPHTHONG, "plan", "/plæn/", "Âm e-bẹt, mở rộng miệng theo chiều dọc, hạ thấp hàm.", listOf("manager", "contract", "staff"), "sign the contract"),
        IpaPhoneme("ʌ", IpaCategory.MONOPHTHONG, "fund", "/fʌnd/", "Âm ă/â ngắn, mở miệng tự nhiên, bật hơi dứt khoát từ cổ.", listOf("budget", "refund", "customer"), "request a refund"),
        IpaPhoneme("ɑː", IpaCategory.MONOPHTHONG, "start", "/stɑːrt/", "Âm a dài, mở rộng khoang miệng, hạ lưỡi thấp.", listOf("department", "charge", "market"), "head of the department"),
        IpaPhoneme("ɒ", IpaCategory.MONOPHTHONG, "cost", "/kɒst/", "Âm o ngắn (giọng Anh), mở miệng tròn nhẹ, dứt khoát.", listOf("office", "cost", "policy"), "company policy"),

        // 8 Diphthongs
        IpaPhoneme("ɪə", IpaCategory.DIPHTHONG, "clear", "/klɪər/", "Chuyển mượt từ /ɪ/ sang /ə/ (hoặc /r/ ở giọng Mỹ).", listOf("career", "engineer", "material"), "raw materials"),
        IpaPhoneme("eɪ", IpaCategory.DIPHTHONG, "pay", "/peɪ/", "Bắt đầu ở /e/ rồi lướt nhẹ lên /ɪ/.", listOf("payment", "delay", "available"), "delay the payment"),
        IpaPhoneme("ʊə", IpaCategory.DIPHTHONG, "tour", "/tʊər/", "Lướt từ /ʊ/ sang /ə/, thường gặp trong tour, ensure.", listOf("ensure", "tour", "secure"), "ensure safety"),
        IpaPhoneme("ɔɪ", IpaCategory.DIPHTHONG, "join", "/dʒɔɪn/", "Lướt từ /ɔː/ sang /ɪ/, tròn môi rồi mở nhẹ.", listOf("invoice", "appoint", "employee"), "new employees"),
        IpaPhoneme("əʊ", IpaCategory.DIPHTHONG, "note", "/nəʊt/", "Bắt đầu bằng /ə/ (hoặc /oʊ/ giọng Mỹ) rồi thu tròn môi về /ʊ/.", listOf("postpone", "notify", "notice"), "postpone the event"),
        IpaPhoneme("eə", IpaCategory.DIPHTHONG, "share", "/ʃeər/", "Lướt từ /e/ sang /ə/, môi mở tự nhiên.", listOf("repair", "warehouse", "prepare"), "warehouse inventory"),
        IpaPhoneme("aɪ", IpaCategory.DIPHTHONG, "sign", "/saɪn/", "Mở rộng miệng ở /a/ rồi lướt lên /ɪ/.", listOf("client", "provide", "apply"), "apply for a position"),
        IpaPhoneme("aʊ", IpaCategory.DIPHTHONG, "account", "/əˈkaʊnt/", "Bắt đầu bằng /a/ rồi chu môi về /ʊ/.", listOf("account", "discount", "announce"), "offer a discount"),

        // 24 Consonants
        IpaPhoneme("p", IpaCategory.CONSONANT, "pack", "/pæk/", "Âm vô thanh: mím chặt hai môi rồi bật hơi mạnh.", listOf("package", "project", "support"), "deliver a package"),
        IpaPhoneme("b", IpaCategory.CONSONANT, "bill", "/bɪl/", "Âm hữu thanh: giống /p/ nhưng rung dây thanh quản.", listOf("budget", "branch", "benefit"), "annual budget"),
        IpaPhoneme("t", IpaCategory.CONSONANT, "team", "/tiːm/", "Âm vô thanh: đầu lưỡi chạm lợi trên rồi bật hơi.", listOf("ticket", "target", "update"), "meet the target"),
        IpaPhoneme("d", IpaCategory.CONSONANT, "deal", "/diːl/", "Âm hữu thanh: vị trí lưỡi như /t/ nhưng cổ họng rung.", listOf("deadline", "deliver", "order"), "deliver on time"),
        IpaPhoneme("tʃ", IpaCategory.CONSONANT, "check", "/tʃek/", "Âm vô thanh: chu môi nhẹ, đầu lưỡi chạm vòm miệng bật hơi.", listOf("purchase", "branch", "schedule"), "purchase order"),
        IpaPhoneme("dʒ", IpaCategory.CONSONANT, "job", "/dʒɒb/", "Âm hữu thanh: khẩu hình giống /tʃ/ nhưng rung thanh quản.", listOf("manager", "project", "budget"), "project manager"),
        IpaPhoneme("k", IpaCategory.CONSONANT, "call", "/kɔːl/", "Âm vô thanh: gốc lưỡi nâng lên chạm ngạc mềm rồi bật hơi.", listOf("client", "cancel", "confirm"), "cancel the flight"),
        IpaPhoneme("g", IpaCategory.CONSONANT, "goal", "/ɡəʊl/", "Âm hữu thanh: giống /k/ nhưng rung dây thanh quản.", listOf("grant", "guide", "agree"), "reach an agreement"),
        IpaPhoneme("f", IpaCategory.CONSONANT, "file", "/faɪl/", "Âm vô thanh: răng trên chạm nhẹ môi dưới và thổi hơi.", listOf("office", "refund", "staff"), "office supplies"),
        IpaPhoneme("v", IpaCategory.CONSONANT, "view", "/vjuː/", "Âm hữu thanh: răng trên chạm môi dưới, thổi hơi kèm rung cổ.", listOf("invoice", "service", "travel"), "customer service"),
        IpaPhoneme("θ", IpaCategory.CONSONANT, "thank", "/θæŋk/", "Âm vô thanh (th): đặt đầu lưỡi giữa hai hàm răng và thổi hơi.", listOf("month", "author", "method"), "next month"),
        IpaPhoneme("ð", IpaCategory.CONSONANT, "this", "/ðɪs/", "Âm hữu thanh (th): đầu lưỡi giữa hai răng, thổi hơi kèm rung cổ.", listOf("gather", "whether", "further"), "further information"),
        IpaPhoneme("s", IpaCategory.CONSONANT, "send", "/send/", "Âm vô thanh: răng khép hờ, đẩy hơi rít qua khe răng.", listOf("receipt", "service", "assistant"), "send a receipt"),
        IpaPhoneme("z", IpaCategory.CONSONANT, "zone", "/zəʊn/", "Âm hữu thanh: giống /s/ nhưng rung dây thanh quản rõ.", listOf("reserve", "resume", "close"), "reserve a seat"),
        IpaPhoneme("ʃ", IpaCategory.CONSONANT, "ship", "/ʃɪp/", "Âm vô thanh (sh): chu môi tròn, đẩy hơi mạnh tạo âm xì.", listOf("shipment", "session", "schedule"), "training session"),
        IpaPhoneme("ʒ", IpaCategory.CONSONANT, "measure", "/ˈmeʒər/", "Âm hữu thanh: khẩu hình như /ʃ/ nhưng rung cổ họng.", listOf("decision", "measure", "division"), "sales division"),
        IpaPhoneme("m", IpaCategory.CONSONANT, "mail", "/meɪl/", "Âm mũi hữu thanh: mím môi, đẩy âm thanh qua mũi.", listOf("meeting", "member", "submit"), "submit a form"),
        IpaPhoneme("n", IpaCategory.CONSONANT, "note", "/nəʊt/", "Âm mũi hữu thanh: đầu lưỡi chạm lợi trên, đẩy âm qua mũi.", listOf("notice", "finance", "announce"), "finance department"),
        IpaPhoneme("ŋ", IpaCategory.CONSONANT, "sing", "/sɪŋ/", "Âm mũi hữu thanh (-ng): gốc lưỡi chạm ngạc mềm, đẩy âm qua mũi.", listOf("marketing", "training", "meeting"), "marketing team"),
        IpaPhoneme("h", IpaCategory.CONSONANT, "hire", "/ˈhaɪər/", "Âm vô thanh: mở họng tự nhiên và đẩy luồng hơi nhẹ ra.", listOf("hotel", "headquarters", "hire"), "company headquarters"),
        IpaPhoneme("l", IpaCategory.CONSONANT, "list", "/lɪst/", "Âm hữu thanh: đầu lưỡi chạm lợi trên, hơi thoát ra hai bên lưỡi.", listOf("local", "client", "label"), "local branch"),
        IpaPhoneme("r", IpaCategory.CONSONANT, "rate", "/reɪt/", "Âm hữu thanh: cuộn nhẹ đầu lưỡi về phía sau, không chạm vòm miệng.", listOf("report", "request", "rate"), "interest rate"),
        IpaPhoneme("w", IpaCategory.CONSONANT, "week", "/wiːk/", "Âm lướt hữu thanh: chu môi tròn như /uː/ rồi mở nhanh sang nguyên âm sau.", listOf("weekly", "warehouse", "award"), "weekly report"),
        IpaPhoneme("j", IpaCategory.CONSONANT, "year", "/jɪər/", "Âm lướt hữu thanh: nâng mặt lưỡi gần vòm miệng, lướt nhanh sang nguyên âm.", listOf("yearly", "review", "value"), "annual review")
    )

    val minimalPairs: List<MinimalPairChallenge> = listOf(
        MinimalPairChallenge("mp_1", "/iː/ vs /ɪ/", "leave", "/liːv/", "rời đi", "live", "/lɪv/", "sống / trực tiếp", "Kéo dài âm /iː/ ở 'leave', ngắt gọn /ɪ/ ở 'live'."),
        MinimalPairChallenge("mp_2", "/iː/ vs /ɪ/", "seat", "/siːt/", "chỗ ngồi", "sit", "/sɪt/", "ngồi", "'seat' có âm /iː/ dài; 'sit' ngắn và dứt khoát."),
        MinimalPairChallenge("mp_3", "/æ/ vs /e/", "bad", "/bæd/", "xấu / tệ", "bed", "/bed/", "cái giường", "Mở rộng miệng hạ hàm cho /æ/ (bad), mở vừa cho /e/ (bed)."),
        MinimalPairChallenge("mp_4", "/æ/ vs /e/", "man", "/mæn/", "đàn ông", "men", "/men/", "những người đàn ông", "'man' mở hàm rộng hơn; 'men' ngắn gọn hơn."),
        MinimalPairChallenge("mp_5", "/θ/ vs /s/", "think", "/θɪŋk/", "suy nghĩ", "sink", "/sɪŋk/", "chìm / bồn rửa", "'think' đặt lưỡi giữa hai răng; 'sink' khép răng xì hơi /s/."),
        MinimalPairChallenge("mp_6", "/θ/ vs /s/", "path", "/pæθ/", "con đường", "pass", "/pæs/", "vượt qua / thẻ", "Chú ý âm cuối: thổi hơi qua lưỡi (/θ/) vs rít qua răng (/s/)."),
        MinimalPairChallenge("mp_7", "/ʃ/ vs /tʃ/", "ship", "/ʃɪp/", "tàu / gửi hàng", "chip", "/tʃɪp/", "con chip / khoai chiên", "'ship' thổi hơi liên tục /ʃ/; 'chip' bật tắc trước khi xì /tʃ/."),
        MinimalPairChallenge("mp_8", "/ʃ/ vs /tʃ/", "wash", "/wɒʃ/", "rửa", "watch", "/wɒtʃ/", "xem / đồng hồ", "Âm cuối 'wash' là /ʃ/ êm, 'watch' có bật /tʃ/."),
        MinimalPairChallenge("mp_9", "/l/ vs /r/", "light", "/laɪt/", "ánh sáng / nhẹ", "right", "/raɪt/", "đúng / bên phải", "'light' đầu lưỡi chạm lợi trên; 'right' cuộn lưỡi không chạm."),
        MinimalPairChallenge("mp_10", "/l/ vs /r/", "collect", "/kəˈlekt/", "thu thập", "correct", "/kəˈrekt/", "chính xác / sửa", "Phân biệt âm /l/ và /r/ ở trọng âm thứ hai — bẫy kinh điển Part 1–2!"),
        MinimalPairChallenge("mp_11", "/p/ vs /b/", "pack", "/pæk/", "đóng gói", "back", "/bæk/", "quay lại / phía sau", "'pack' bật hơi mạnh (vô thanh); 'back' rung cổ (hữu thanh)."),
        MinimalPairChallenge("mp_12", "/f/ vs /v/", "safe", "/seɪf/", "an toàn / két sắt", "save", "/seɪv/", "tiết kiệm / lưu", "Âm cuối /f/ vô thanh, /v/ rung cổ và kéo dài nguyên âm trước đó chút.")
    )
}
