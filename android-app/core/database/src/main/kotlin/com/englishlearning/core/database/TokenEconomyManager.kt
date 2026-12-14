package com.englishlearning.core.database

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class SkillGemType(val id: String, val labelVi: String) {
    LISTENING("listening", "Nghe"),
    SPEAKING("speaking", "Nói"),
    READING("reading", "Đọc"),
    WRITING("writing", "Viết")
}

data class RankTierSpec(
    val rank: Int,
    val titleVi: String,
    val minXp: Int,
    val bonusTokens: Int,
    val bonusGem: SkillGemType? = null,
    val bonus5050: Int = 0,
    val bonusBooster: Int = 0,
    val bonusFreeze: Int = 0,
    val shopDiscountPercent: Int = 0,
    val passiveTokenPercent: Int = 0,
    val vocabFullCapPerDay: Int = 50,
    val unlockFeatureVi: String
)

object RankLadder {
    val tiers = listOf(
        RankTierSpec(1, "Tập sự", 0, bonusTokens = 20, unlockFeatureVi = "Khởi tạo Ví Token"),
        RankTierSpec(2, "Tân binh I", 50, bonusTokens = 30, bonus5050 = 1, unlockFeatureVi = "Mở khóa Cửa hàng cơ bản"),
        RankTierSpec(3, "Tân binh II", 100, bonusTokens = 40, bonusGem = SkillGemType.LISTENING, unlockFeatureVi = "Mở khóa Hợp đồng Kỷ luật"),
        RankTierSpec(4, "Học giả I", 150, bonusTokens = 50, bonusGem = SkillGemType.READING, bonusBooster = 1, unlockFeatureVi = "Mở khóa Rương Nhiệm vụ Ngày"),
        RankTierSpec(5, "Học giả II", 300, bonusTokens = 80, bonusGem = SkillGemType.SPEAKING, shopDiscountPercent = 5, unlockFeatureVi = "Giảm 5% toàn Cửa hàng"),
        RankTierSpec(6, "Chiến binh 650+", 600, bonusTokens = 120, bonusFreeze = 1, shopDiscountPercent = 10, vocabFullCapPerDay = 70, unlockFeatureVi = "Giảm 10% Shop · Trần 70 từ/ngày"),
        RankTierSpec(7, "Tinh anh 800+", 1200, bonusTokens = 200, bonusGem = SkillGemType.WRITING, shopDiscountPercent = 15, passiveTokenPercent = 5, vocabFullCapPerDay = 70, unlockFeatureVi = "Giảm 15% Shop · +5% Token thụ động"),
        RankTierSpec(8, "Cao thủ 900+", 2500, bonusTokens = 350, bonusGem = SkillGemType.READING, shopDiscountPercent = 15, passiveTokenPercent = 10, vocabFullCapPerDay = 80, unlockFeatureVi = "+10% Token thụ động mọi hoạt động"),
        RankTierSpec(9, "Huyền thoại 990", 5000, bonusTokens = 500, bonusGem = SkillGemType.LISTENING, shopDiscountPercent = 20, passiveTokenPercent = 15, vocabFullCapPerDay = 100, unlockFeatureVi = "Giảm 20% Shop · Danh hiệu 990")
    )

    fun resolveTier(totalXp: Int): RankTierSpec =
        tiers.lastOrNull { totalXp >= it.minXp } ?: tiers.first()

    fun nextTier(totalXp: Int): RankTierSpec? =
        tiers.firstOrNull { it.minXp > totalXp }
}

data class ShopItemSpec(
    val id: String,
    val titleVi: String,
    val descriptionVi: String,
    val basePriceTokens: Int,
    val isCosmetic: Boolean = false,
    val cosmeticKind: String = "" // "theme" or "confetti"
)

object ShopCatalog {
    val items = listOf(
        ShopItemSpec("streak_freeze", "Khiên Bảo vệ Streak", "Tự động giữ chuỗi Streak nếu bạn bận nghỉ 1 ngày (tối đa 3 khiên).", 150),
        ShopItemSpec("booster_2x", "Thuốc x2 Token (30 phút)", "Nhân đôi lượng Token kiếm được trong 30 phút học tập.", 100),
        ShopItemSpec("pack_5050", "Gói 3 lượt 50/50", "Loại bỏ 2 đáp án sai khi luyện Part 1–7 hoặc Mini-Quiz.", 60),
        ShopItemSpec("pack_hint", "Gói 3 lượt Gợi ý", "Mở gợi ý từ khóa/cấu trúc nhanh trong câu khó.", 40),
        ShopItemSpec("theme_sakura", "Giao diện Sakura White", "Nền trắng sứ ánh hồng anh đào thanh lịch.", 350, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("theme_mint", "Giao diện Cyber Mint", "Nền trắng ngọc lục bảo hiện đại & dịu mắt.", 450, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("theme_midnight_gold", "Giao diện Midnight Gold", "Vàng hoàng gia sang trọng (tinh chỉnh nổi bật).", 800, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("confetti_galaxy", "Pháo hoa 3D Ngân hà", "Hiệu ứng pháo hoa sắc tím/xanh vũ trụ khi thăng hạng.", 500, isCosmetic = true, cosmeticKind = "confetti"),
        ShopItemSpec("confetti_golden", "Mưa Vàng 990 3D", "Hiệu ứng mưa vàng kim tuyến 3D rực rỡ.", 700, isCosmetic = true, cosmeticKind = "confetti")
    )
}

data class TokenTransaction(
    val id: String,
    val timestampMs: Long,
    val deltaTokens: Int,
    val reasonVi: String
)

data class WalletState(
    val tokens: Int = 20,
    val totalXp: Int = 0,
    val gemsListening: Int = 0,
    val gemsSpeaking: Int = 0,
    val gemsReading: Int = 0,
    val gemsWriting: Int = 0,
    val streakFreezes: Int = 0,
    val lifeline5050: Int = 1,
    val hintCharges: Int = 1,
    val boosterExpiresAtMs: Long = 0L,
    val unlockedCosmetics: Set<String> = emptySet(),
    val activeThemeId: String = "default",
    val activeConfettiId: String = "default",
    val claimedRanks: Set<Int> = setOf(1),
    val focusContractDate: String = "",
    val focusContractStake: Int = 0,
    val focusContractResolvedDate: String = "",
    val dailyBountyClaimedDate: String = "",
    val vocabRewardedTodayCount: Int = 0,
    val grammarRewardedTodayCount: Int = 0,
    val recentTransactions: List<TokenTransaction> = emptyList(),
    val isClockLockedToday: Boolean = false
) {
    val currentRank: RankTierSpec get() = RankLadder.resolveTier(totalXp)
    val nextRank: RankTierSpec? get() = RankLadder.nextTier(totalXp)
    val totalGems: Int get() = gemsListening + gemsSpeaking + gemsReading + gemsWriting
    fun isBoosterActive(nowMs: Long = System.currentTimeMillis()): Boolean = boosterExpiresAtMs > nowMs
    fun discountedPrice(basePrice: Int): Int {
        val disc = currentRank.shopDiscountPercent
        return ((basePrice * (100 - disc)) / 100.0).roundToInt().coerceAtLeast(1)
    }
}

@Singleton
class TokenEconomyManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("toeic990_token_economy", Context.MODE_PRIVATE)

    fun loadWallet(): WalletState {
        ensureTodayReset()
        val rawTx = prefs.getString("transactions_json", "[]") ?: "[]"
        val txList = try {
            val arr = JSONArray(rawTx)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                TokenTransaction(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    timestampMs = o.optLong("ts", 0L),
                    deltaTokens = o.optInt("delta", 0),
                    reasonVi = o.optString("reason", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
        val claimedRanks = (prefs.getStringSet("claimed_ranks", setOf("1")) ?: setOf("1"))
            .mapNotNull { it.toIntOrNull() }
            .toSet()

        val now = System.currentTimeMillis()
        val lastTrusted = prefs.getLong("last_trusted_epoch_ms", 0L)
        val clockLocked = lastTrusted > 0L && now < (lastTrusted - 3_600_000L)
        if (!clockLocked && now > lastTrusted) {
            prefs.edit().putLong("last_trusted_epoch_ms", now).apply()
        }

        return WalletState(
            tokens = prefs.getInt("tokens", 20),
            totalXp = prefs.getInt("total_xp", 0),
            gemsListening = prefs.getInt("gem_listening", 0),
            gemsSpeaking = prefs.getInt("gem_speaking", 0),
            gemsReading = prefs.getInt("gem_reading", 0),
            gemsWriting = prefs.getInt("gem_writing", 0),
            streakFreezes = prefs.getInt("streak_freezes", 0),
            lifeline5050 = prefs.getInt("lifeline_5050", 1),
            hintCharges = prefs.getInt("hint_charges", 1),
            boosterExpiresAtMs = prefs.getLong("booster_expires_ms", 0L),
            unlockedCosmetics = prefs.getStringSet("unlocked_cosmetics", emptySet())?.toSet() ?: emptySet(),
            activeThemeId = prefs.getString("active_theme_id", "default") ?: "default",
            activeConfettiId = prefs.getString("active_confetti_id", "default") ?: "default",
            claimedRanks = claimedRanks,
            focusContractDate = prefs.getString("focus_contract_date", "") ?: "",
            focusContractStake = prefs.getInt("focus_contract_stake", 0),
            focusContractResolvedDate = prefs.getString("focus_contract_resolved_date", "") ?: "",
            dailyBountyClaimedDate = prefs.getString("daily_bounty_date", "") ?: "",
            vocabRewardedTodayCount = prefs.getInt("vocab_rewarded_today", 0),
            grammarRewardedTodayCount = prefs.getInt("grammar_rewarded_today", 0),
            recentTransactions = txList,
            isClockLockedToday = clockLocked
        )
    }

    private fun ensureTodayReset() {
        val today = LocalDate.now().toString()
        val lastDate = prefs.getString("tracker_date", "") ?: ""
        if (lastDate != today) {
            prefs.edit()
                .putString("tracker_date", today)
                .putInt("vocab_rewarded_today", 0)
                .putInt("grammar_rewarded_today", 0)
                .putStringSet("rewarded_word_ids_today", emptySet())
                .apply()
        }
    }

    fun migrateLegacyUserIfNeeded(existingTotalXp: Int, unlockedCount: Int) {
        if (prefs.getBoolean("legacy_migrated_v3", false)) return
        val bonusTokens = if (existingTotalXp > 0 || unlockedCount > 0) {
            (existingTotalXp / 5 + unlockedCount * 40).coerceIn(40, 400)
        } else {
            0
        }
        val editor = prefs.edit().putBoolean("legacy_migrated_v3", true)
        if (existingTotalXp > prefs.getInt("total_xp", 0)) {
            editor.putInt("total_xp", existingTotalXp)
        }
        if (bonusTokens > 0) {
            val newBal = prefs.getInt("tokens", 20) + bonusTokens
            editor.putInt("tokens", newBal)
                .putInt("gem_listening", prefs.getInt("gem_listening", 0) + 1)
                .putInt("gem_reading", prefs.getInt("gem_reading", 0) + 1)
        }
        editor.apply()
        if (bonusTokens > 0) {
            appendTransaction(bonusTokens, "Quy đổi khởi nghiệp từ tiến độ v2.x")
        }
    }

    fun addXpAndCheckRankUps(xpDelta: Int): List<RankTierSpec> {
        if (xpDelta <= 0) return emptyList()
        val oldXp = prefs.getInt("total_xp", 0)
        val newXp = oldXp + xpDelta
        prefs.edit().putInt("total_xp", newXp).apply()

        val claimed = (prefs.getStringSet("claimed_ranks", setOf("1")) ?: setOf("1"))
            .mapNotNull { it.toIntOrNull() }
            .toMutableSet()
        val unlockedNow = mutableListOf<RankTierSpec>()
        for (tier in RankLadder.tiers) {
            if (newXp >= tier.minXp && tier.rank !in claimed) {
                claimed.add(tier.rank)
                unlockedNow.add(tier)
                grantRankTierRewards(tier)
            }
        }
        if (unlockedNow.isNotEmpty()) {
            prefs.edit().putStringSet("claimed_ranks", claimed.map { it.toString() }.toSet()).apply()
        }
        return unlockedNow
    }

    private fun grantRankTierRewards(tier: RankTierSpec) {
        val bal = prefs.getInt("tokens", 20) + tier.bonusTokens
        val ed = prefs.edit().putInt("tokens", bal)
        if (tier.bonus5050 > 0) ed.putInt("lifeline_5050", prefs.getInt("lifeline_5050", 1) + tier.bonus5050)
        if (tier.bonusFreeze > 0) {
            val f = (prefs.getInt("streak_freezes", 0) + tier.bonusFreeze).coerceAtMost(3)
            ed.putInt("streak_freezes", f)
        }
        if (tier.bonusBooster > 0) {
            val base = maxOf(System.currentTimeMillis(), prefs.getLong("booster_expires_ms", 0L))
            ed.putLong("booster_expires_ms", base + 30 * 60_000L * tier.bonusBooster)
        }
        tier.bonusGem?.let { g ->
            val key = "gem_${g.id}"
            ed.putInt(key, prefs.getInt(key, 0) + 1)
        }
        ed.apply()
        appendTransaction(tier.bonusTokens, "Thăng hạng Rank ${tier.rank}: ${tier.titleVi}")
    }

    fun earnTokens(
        baseTokens: Int,
        reasonVi: String,
        streakDays: Int = 0,
        allowBooster: Boolean = true
    ): Int {
        if (baseTokens <= 0) return 0
        val wallet = loadWallet()
        if (wallet.isClockLockedToday) return 0
        val streakMult = when {
            streakDays >= 30 -> 1.35
            streakDays >= 14 -> 1.20
            streakDays >= 7 -> 1.10
            else -> 1.0
        }
        val passiveMult = 1.0 + (wallet.currentRank.passiveTokenPercent / 100.0)
        val boosterMult = if (allowBooster && wallet.isBoosterActive()) 2.0 else 1.0
        val finalTokens = (baseTokens * streakMult * passiveMult * boosterMult).roundToInt().coerceAtLeast(1)

        prefs.edit().putInt("tokens", wallet.tokens + finalTokens).apply()
        appendTransaction(finalTokens, reasonVi)
        return finalTokens
    }

    fun earnVocabWord(wordId: String, streakDays: Int): Int {
        ensureTodayReset()
        val wallet = loadWallet()
        if (wallet.isClockLockedToday) return 0
        val rewardedIds = (prefs.getStringSet("rewarded_word_ids_today", emptySet()) ?: emptySet()).toMutableSet()
        if (wordId in rewardedIds) return 0

        val countToday = prefs.getInt("vocab_rewarded_today", 0)
        val fullCap = wallet.currentRank.vocabFullCapPerDay
        val base = when {
            countToday < fullCap -> 2
            countToday < fullCap + 30 -> 1 // Soft-cap tapering
            else -> 0
        }
        rewardedIds.add(wordId)
        prefs.edit()
            .putStringSet("rewarded_word_ids_today", rewardedIds)
            .putInt("vocab_rewarded_today", countToday + 1)
            .apply()

        return if (base > 0) earnTokens(base, "Học từ mới #$wordId", streakDays) else 0
    }

    fun earnSkillGem(gemType: SkillGemType, count: Int = 1) {
        if (count <= 0) return
        val key = "gem_${gemType.id}"
        prefs.edit().putInt(key, prefs.getInt(key, 0) + count).apply()
    }

    fun spendTokens(amount: Int, reasonVi: String): Boolean {
        if (amount <= 0) return true
        val bal = prefs.getInt("tokens", 20)
        if (bal < amount) return false
        prefs.edit().putInt("tokens", bal - amount).apply()
        appendTransaction(-amount, reasonVi)
        return true
    }

    fun tryUnlockWithTokens(
        tokenCost: Int,
        requiredGem: SkillGemType?,
        gemCost: Int,
        reasonVi: String
    ): Pair<Boolean, String> {
        val wallet = loadWallet()
        val discountedTokens = wallet.discountedPrice(tokenCost)
        if (wallet.tokens < discountedTokens) {
            return false to "Cần $discountedTokens 🪙 (bạn hiện có ${wallet.tokens} 🪙)"
        }
        if (requiredGem != null && gemCost > 0) {
            val currentGem = when (requiredGem) {
                SkillGemType.LISTENING -> wallet.gemsListening
                SkillGemType.SPEAKING -> wallet.gemsSpeaking
                SkillGemType.READING -> wallet.gemsReading
                SkillGemType.WRITING -> wallet.gemsWriting
            }
            if (currentGem < gemCost) {
                return false to "Cần thêm $gemCost 💎 ${requiredGem.labelVi} (luyện/thi kỹ năng ${requiredGem.labelVi} để nhận)"
            }
            val key = "gem_${requiredGem.id}"
            prefs.edit().putInt(key, currentGem - gemCost).apply()
        }
        spendTokens(discountedTokens, reasonVi)
        return true to "Mở khóa thành công!"
    }

    fun buyShopItem(itemId: String): Pair<Boolean, String> {
        val item = ShopCatalog.items.firstOrNull { it.id == itemId } ?: return false to "Vật phẩm không tồn tại"
        val wallet = loadWallet()
        if (item.isCosmetic && item.id in wallet.unlockedCosmetics) {
            equipCosmetic(item.id)
            return true to "Đã trang bị ${item.titleVi}"
        }
        if (item.id == "streak_freeze" && wallet.streakFreezes >= 3) {
            return false to "Túi Khiên Streak đã đầy (tối đa 3 khiên)"
        }
        val price = wallet.discountedPrice(item.basePriceTokens)
        if (!spendTokens(price, "Mua ${item.titleVi}")) {
            return false to "Không đủ Token (cần $price 🪙)"
        }
        val ed = prefs.edit()
        when (item.id) {
            "streak_freeze" -> ed.putInt("streak_freezes", (wallet.streakFreezes + 1).coerceAtMost(3))
            "booster_2x" -> {
                val base = maxOf(System.currentTimeMillis(), wallet.boosterExpiresAtMs)
                ed.putLong("booster_expires_ms", base + 30 * 60_000L)
            }
            "pack_5050" -> ed.putInt("lifeline_5050", wallet.lifeline5050 + 3)
            "pack_hint" -> ed.putInt("hint_charges", wallet.hintCharges + 3)
            else -> {
                if (item.isCosmetic) {
                    val unlocked = wallet.unlockedCosmetics.toMutableSet().apply { add(item.id) }
                    ed.putStringSet("unlocked_cosmetics", unlocked)
                    if (item.cosmeticKind == "theme") ed.putString("active_theme_id", item.id)
                    if (item.cosmeticKind == "confetti") ed.putString("active_confetti_id", item.id)
                }
            }
        }
        ed.apply()
        return true to "Đã mua ${item.titleVi}!"
    }

    fun equipCosmetic(cosmeticId: String) {
        val wallet = loadWallet()
        if (cosmeticId == "default") {
            prefs.edit().putString("active_theme_id", "default").putString("active_confetti_id", "default").apply()
            return
        }
        val spec = ShopCatalog.items.firstOrNull { it.id == cosmeticId } ?: return
        if (cosmeticId !in wallet.unlockedCosmetics) return
        if (spec.cosmeticKind == "theme") prefs.edit().putString("active_theme_id", cosmeticId).apply()
        if (spec.cosmeticKind == "confetti") prefs.edit().putString("active_confetti_id", cosmeticId).apply()
    }

    fun consumeLifeline5050(): Boolean {
        val cur = prefs.getInt("lifeline_5050", 1)
        if (cur <= 0) return false
        prefs.edit().putInt("lifeline_5050", cur - 1).apply()
        return true
    }

    fun consumeHintCharge(): Boolean {
        val cur = prefs.getInt("hint_charges", 1)
        if (cur <= 0) return false
        prefs.edit().putInt("hint_charges", cur - 1).apply()
        return true
    }

    fun claimDailyBountyChest(streakDays: Int): Int? {
        val today = LocalDate.now().toString()
        val claimedDate = prefs.getString("daily_bounty_date", "") ?: ""
        if (claimedDate == today) return null
        prefs.edit().putString("daily_bounty_date", today).apply()
        val randomBase = listOf(60, 80, 100, 120, 150).random()
        return earnTokens(randomBase, "Rương Kho báu Nhiệm vụ Ngày", streakDays)
    }

    fun startFocusContract(): Pair<Boolean, String> {
        val today = LocalDate.now().toString()
        val curDate = prefs.getString("focus_contract_date", "") ?: ""
        if (curDate == today && prefs.getInt("focus_contract_stake", 0) > 0) {
            return false to "Bạn đã kích hoạt Hợp đồng Kỷ luật hôm nay rồi!"
        }
        if (!spendTokens(50, "Đặt cọc Hợp đồng Kỷ luật ($today)")) {
            return false to "Cần 50 🪙 để đặt cọc Hợp đồng Kỷ luật"
        }
        prefs.edit()
            .putString("focus_contract_date", today)
            .putInt("focus_contract_stake", 50)
            .apply()
        return true to "Đã đặt cọc 50 🪙! Đạt mục tiêu XP hôm nay để nhận lại 90 🪙."
    }

    fun evaluateFocusContractIfNeeded(todayXp: Int, dailyGoalXp: Int, yesterdayXp: Int, streakDays: Int): String? {
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()
        val contractDate = prefs.getString("focus_contract_date", "") ?: ""
        val stake = prefs.getInt("focus_contract_stake", 0)
        val resolvedDate = prefs.getString("focus_contract_resolved_date", "") ?: ""
        if (stake <= 0 || contractDate.isBlank() || resolvedDate == contractDate) return null

        if (contractDate == today && todayXp >= dailyGoalXp) {
            prefs.edit()
                .putString("focus_contract_resolved_date", today)
                .putInt("focus_contract_stake", 0)
                .apply()
            val payout = earnTokens(stake + 40, "Hoàn thành Hợp đồng Kỷ luật hôm nay", streakDays, allowBooster = false)
            return "🔥 Hoàn thành Hợp đồng Kỷ luật! Nhận lại $payout 🪙!"
        }
        if (contractDate <= yesterday) {
            prefs.edit()
                .putString("focus_contract_resolved_date", contractDate)
                .putInt("focus_contract_stake", 0)
                .apply()
            return if (contractDate == yesterday && yesterdayXp >= dailyGoalXp) {
                val payout = earnTokens(stake + 40, "Hoàn thành Hợp đồng Kỷ luật hôm qua", streakDays, allowBooster = false)
                "🔥 Hoàn thành Hợp đồng Kỷ luật hôm qua! Nhận $payout 🪙!"
            } else {
                appendTransaction(0, "Mất cọc $stake 🪙 (Chưa đạt Hợp đồng ngày $contractDate)")
                "⚠️ Bạn đã trượt Hợp đồng Kỷ luật ngày $contractDate và mất $stake 🪙 cọc."
            }
        }
        return null
    }

    fun tryConsumeStreakFreezeForYesterday(yesterdayHadActivity: Boolean, twoDaysAgoHadActivity: Boolean): Boolean {
        if (yesterdayHadActivity || !twoDaysAgoHadActivity) return false
        val today = LocalDate.now().toString()
        val lastProtected = prefs.getString("last_freeze_protected_date", "") ?: ""
        if (lastProtected == today) return false
        val freezes = prefs.getInt("streak_freezes", 0)
        if (freezes <= 0) return false
        prefs.edit()
            .putInt("streak_freezes", freezes - 1)
            .putString("last_freeze_protected_date", today)
            .apply()
        appendTransaction(0, "🛡️ Tiêu hao 1 Khiên Streak bảo vệ chuỗi ngày học")
        return true
    }

    /**
     * Penalty + Pity Timer for Gate Exams:
     * Returns pair(remainingCooldownMin, pityGranted5050).
     */
    fun recordGateFailure(gateId: String): Pair<Int, Boolean> {
        val failKey = "gate_fail_$gateId"
        val cdKey = "gate_cd_$gateId"
        val fails = prefs.getInt(failKey, 0) + 1
        val cooldownMs = System.currentTimeMillis() + 15 * 60_000L
        val pityGranted = (fails % 2 == 0)
        val ed = prefs.edit()
            .putInt(failKey, fails)
            .putLong(cdKey, cooldownMs)
        if (pityGranted) {
            ed.putInt("lifeline_5050", prefs.getInt("lifeline_5050", 1) + 1)
        }
        ed.apply()
        if (pityGranted) {
            appendTransaction(0, "🛡️ Bảo hiểm Pity: Tặng 1x 50/50 sau khi trượt $fails lần")
        }
        return 15 to pityGranted
    }

    fun clearGateFailure(gateId: String) {
        prefs.edit().remove("gate_fail_$gateId").remove("gate_cd_$gateId").apply()
    }

    fun getGateCooldownRemainingSec(gateId: String): Int {
        val until = prefs.getLong("gate_cd_$gateId", 0L)
        val remMs = until - System.currentTimeMillis()
        return if (remMs > 0L) (remMs / 1000L).toInt() else 0
    }

    fun bypassGateCooldownWithTokens(gateId: String, feeTokens: Int = 20): Boolean {
        if (!spendTokens(feeTokens, "Phí thi lại ngay không chờ ($gateId)")) return false
        prefs.edit().remove("gate_cd_$gateId").apply()
        return true
    }

    private fun appendTransaction(deltaTokens: Int, reasonVi: String) {
        val raw = prefs.getString("transactions_json", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val newArr = JSONArray().apply {
            put(
                JSONObject()
                    .put("id", UUID.randomUUID().toString())
                    .put("ts", System.currentTimeMillis())
                    .put("delta", deltaTokens)
                    .put("reason", reasonVi)
            )
            for (i in 0 until minOf(arr.length(), 199)) {
                put(arr.get(i))
            }
        }
        prefs.edit().putString("transactions_json", newArr.toString()).apply()
    }

    fun exportWalletJson(): JSONObject = JSONObject().apply {
        val w = loadWallet()
        put("tokens", w.tokens)
        put("totalXp", w.totalXp)
        put("gemsListening", w.gemsListening)
        put("gemsSpeaking", w.gemsSpeaking)
        put("gemsReading", w.gemsReading)
        put("gemsWriting", w.gemsWriting)
        put("streakFreezes", w.streakFreezes)
        put("lifeline5050", w.lifeline5050)
        put("hintCharges", w.hintCharges)
        put("unlockedCosmetics", JSONArray(w.unlockedCosmetics.toList()))
        put("activeThemeId", w.activeThemeId)
        put("activeConfettiId", w.activeConfettiId)
        put("claimedRanks", JSONArray(w.claimedRanks.map { it.toString() }))
    }

    fun importWalletJson(obj: JSONObject?) {
        if (obj == null) return
        val cosmetics = mutableSetOf<String>()
        obj.optJSONArray("unlockedCosmetics")?.let { arr ->
            for (i in 0 until arr.length()) cosmetics.add(arr.optString(i))
        }
        val ranks = mutableSetOf("1")
        obj.optJSONArray("claimedRanks")?.let { arr ->
            for (i in 0 until arr.length()) ranks.add(arr.optString(i, "1"))
        }
        prefs.edit()
            .putInt("tokens", obj.optInt("tokens", 20).coerceAtLeast(0))
            .putInt("total_xp", obj.optInt("totalXp", 0).coerceAtLeast(0))
            .putInt("gem_listening", obj.optInt("gemsListening", 0).coerceAtLeast(0))
            .putInt("gem_speaking", obj.optInt("gemsSpeaking", 0).coerceAtLeast(0))
            .putInt("gem_reading", obj.optInt("gemsReading", 0).coerceAtLeast(0))
            .putInt("gem_writing", obj.optInt("gemsWriting", 0).coerceAtLeast(0))
            .putInt("streak_freezes", obj.optInt("streakFreezes", 0).coerceIn(0, 3))
            .putInt("lifeline_5050", obj.optInt("lifeline5050", 1).coerceAtLeast(0))
            .putInt("hint_charges", obj.optInt("hintCharges", 1).coerceAtLeast(0))
            .putStringSet("unlocked_cosmetics", cosmetics)
            .putString("active_theme_id", obj.optString("activeThemeId", "default"))
            .putString("active_confetti_id", obj.optString("activeConfettiId", "default"))
            .putStringSet("claimed_ranks", ranks)
            .putBoolean("legacy_migrated_v3", true)
            .apply()
    }
}
