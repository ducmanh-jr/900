package com.englishlearning.core.database

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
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
        RankTierSpec(1, "Tập sự", 0, bonusTokens = 20, unlockFeatureVi = "Khởi tạo Ví Bitcoin TOEIC"),
        RankTierSpec(2, "Tân binh I", 50, bonusTokens = 30, bonus5050 = 1, unlockFeatureVi = "Mở khóa Sàn Công cụ cơ bản"),
        RankTierSpec(3, "Tân binh II", 100, bonusTokens = 40, unlockFeatureVi = "Mở khóa Hợp đồng Staking"),
        RankTierSpec(4, "Học giả I", 150, bonusTokens = 50, bonusBooster = 1, unlockFeatureVi = "Thưởng Mục tiêu Ngày +5%"),
        RankTierSpec(5, "Học giả II", 300, bonusTokens = 80, shopDiscountPercent = 5, unlockFeatureVi = "Giảm 5% phí mở khóa & Sàn"),
        RankTierSpec(6, "Chiến binh 650+", 600, bonusTokens = 120, bonusFreeze = 1, shopDiscountPercent = 10, vocabFullCapPerDay = 70, unlockFeatureVi = "Giảm 10% phí · Trần 70 từ/ngày"),
        RankTierSpec(7, "Tinh anh 800+", 1200, bonusTokens = 200, shopDiscountPercent = 15, passiveTokenPercent = 5, vocabFullCapPerDay = 70, unlockFeatureVi = "Giảm 15% phí · +5% hiệu suất Xu"),
        RankTierSpec(8, "Cao thủ 900+", 2500, bonusTokens = 350, shopDiscountPercent = 15, passiveTokenPercent = 10, vocabFullCapPerDay = 80, unlockFeatureVi = "+10% hiệu suất Xu mọi hoạt động"),
        RankTierSpec(9, "Huyền thoại 990", 5000, bonusTokens = 500, shopDiscountPercent = 20, passiveTokenPercent = 15, vocabFullCapPerDay = 100, unlockFeatureVi = "Giảm 20% phí · Danh hiệu 990")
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
    val cosmeticKind: String = ""
)

object ShopCatalog {
    val items = listOf(
        ShopItemSpec("streak_freeze", "Bảo hiểm Chuỗi Ngày Học", "Tự động bảo vệ chuỗi ngày học liên tiếp khi bạn bận nghỉ 1 ngày (tối đa 3 lần).", 150),
        ShopItemSpec("booster_2x", "Hệ số Hiệu suất x2 (30 phút)", "Nhân đôi lượng Xu Bitcoin kiếm được trong 30 phút học tập trung.", 100),
        ShopItemSpec("pack_5050", "Bộ 3 Lượt Loại trừ 50/50", "Loại bỏ 2 phương án nhiễu khi làm câu khó Part 1–7.", 60),
        ShopItemSpec("pack_hint", "Bộ 3 Lượt Phân tích Cấu trúc", "Mở khóa gợi ý từ khóa trọng tâm trong bài luyện.", 40),
        ShopItemSpec("theme_sakura", "Giao diện Sakura White", "Nền trắng sứ ánh hồng thanh lịch.", 350, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("theme_mint", "Giao diện Cyber Mint", "Nền trắng xanh ngọc hiện đại dịu mắt.", 450, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("theme_midnight_gold", "Giao diện Midnight Gold", "Vàng hoàng gia tương phản cao sang trọng.", 800, isCosmetic = true, cosmeticKind = "theme"),
        ShopItemSpec("confetti_galaxy", "Pháo hoa Ngân hà", "Hiệu ứng hạt ánh sáng tím/xanh khi hoàn thành mục tiêu.", 500, isCosmetic = true, cosmeticKind = "confetti"),
        ShopItemSpec("confetti_golden", "Mưa Vàng 990", "Hiệu ứng hạt vàng kim rực rỡ khi thăng hạng.", 700, isCosmetic = true, cosmeticKind = "confetti")
    )
}

/**
 * Pure deterministic mathematical equations powering the Bitcoin-style Economy,
 * Anti-Inflation Halving, Bonding-Curve Pricing, Weighted Mastery, and Hash-Chained Ledger.
 */
object EconomyMath {
    fun diminishingReturnFactor(completedToday: Int, softCapThreshold: Int): Double {
        if (completedToday <= softCapThreshold) return 1.0
        val excess = (completedToday - softCapThreshold).toDouble()
        return max(0.15, exp(-0.06 * excess))
    }

    fun halvingFactor(rank: Int): Double =
        (1.0 - (rank - 1).coerceAtLeast(0) * 0.03).coerceAtLeast(0.76)

    fun precisionComboMultiplier(comboStreak: Int, elapsedMs: Long, targetSec: Int): Double {
        val paceMult = when {
            elapsedMs <= targetSec * 1000L -> 1.15
            elapsedMs <= targetSec * 1600L -> 1.00
            else -> 0.85
        }
        val comboMult = 1.0 + (0.45 * (comboStreak / (comboStreak + 4.0)))
        return paceMult * comboMult
    }

    fun computeDynamicUnlockPrice(
        basePrice: Int,
        stepIndex: Int,
        coverageRatio: Double,
        rankDiscountPercent: Int
    ): Int {
        val clampedCov = coverageRatio.coerceIn(0.0, 1.0)
        val curveScale = 1.0 + stepIndex.coerceAtLeast(0) * 0.15
        val studyMultiplier = when {
            clampedCov >= 0.85 -> 0.55 // 45% discount when nearly all words/lessons studied
            clampedCov >= 0.50 -> 0.85 // 15% discount when halfway studied
            else -> 1.50               // 50% surcharge when trying to skip without studying
        }
        val rankMult = (100 - rankDiscountPercent.coerceIn(0, 25)) / 100.0
        return (basePrice * curveScale * studyMultiplier * rankMult).roundToInt().coerceAtLeast(15)
    }

    fun computeWeightedMasteryScore(
        quizAccuracy: Double,
        unitCoverage: Double,
        speedCompliance: Double = 1.0
    ): Double = (
        0.75 * quizAccuracy.coerceIn(0.0, 1.0) +
            0.15 * unitCoverage.coerceIn(0.0, 1.0) +
            0.10 * speedCompliance.coerceIn(0.0, 1.0)
        ).coerceIn(0.0, 1.0)

    fun computeBackoffCooldownMinutes(failures: Int): Int = when {
        failures <= 1 -> 2
        failures == 2 -> 5
        failures == 3 -> 10
        else -> 15
    }

    fun computeCooldownBypassFee(remainingSec: Int): Int {
        val mins = ceil(remainingSec / 60.0).toInt().coerceAtLeast(1)
        return (mins * 2).coerceIn(2, 20)
    }

    fun sha256Short(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}

data class TokenTransaction(
    val id: String,
    val timestampMs: Long,
    val deltaTokens: Int,
    val reasonVi: String,
    val prevHash: String = "000000000000",
    val entryHash: String = ""
)

data class WalletState(
    val tokens: Int = 20,
    val totalXp: Int = 0,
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
    val dailyQuickWinClaimedDate: String = "",
    val vocabRewardedTodayCount: Int = 0,
    val vocabFullCapRemaining: Int = 50,
    val grammarRewardedTodayCount: Int = 0,
    val recentTransactions: List<TokenTransaction> = emptyList(),
    val isClockLockedToday: Boolean = false,
    val ledgerIntegrityVerified: Boolean = true,
    val currentMultiplierDisplay: Double = 1.0
) {
    val currentRank: RankTierSpec get() = RankLadder.resolveTier(totalXp)
    val nextRank: RankTierSpec? get() = RankLadder.nextTier(totalXp)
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
                    reasonVi = o.optString("reason", ""),
                    prevHash = o.optString("prevHash", "000000000000"),
                    entryHash = o.optString("hash", "")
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

        val xp = prefs.getInt("total_xp", 0)
        val rank = RankLadder.resolveTier(xp)
        val vocabToday = prefs.getInt("vocab_rewarded_today", 0)
        val boost = if (prefs.getLong("booster_expires_ms", 0L) > now) 2.0 else 1.0
        // Global multiplier displayed matches actual earnTokens() scaling on Quizzes/Tasks
        val mult = EconomyMath.halvingFactor(rank.rank) *
            (1.0 + rank.passiveTokenPercent / 100.0) *
            boost
        val tokensBal = prefs.getInt("tokens", 20)
        ensureBalanceChecksumInitialized(tokensBal, txList.firstOrNull()?.entryHash ?: "GENESIS")

        return WalletState(
            tokens = tokensBal,
            totalXp = xp,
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
            dailyQuickWinClaimedDate = prefs.getString("daily_quick_win_date", "") ?: "",
            vocabRewardedTodayCount = vocabToday,
            vocabFullCapRemaining = (rank.vocabFullCapPerDay - vocabToday).coerceAtLeast(0),
            grammarRewardedTodayCount = prefs.getInt("grammar_rewarded_today", 0),
            recentTransactions = txList,
            isClockLockedToday = clockLocked,
            ledgerIntegrityVerified = verifyChain(txList, tokensBal),
            currentMultiplierDisplay = (mult * 100).roundToInt() / 100.0
        )
    }

    private fun ensureBalanceChecksumInitialized(tokensBal: Int, headHash: String) {
        if (!prefs.contains("balance_checksum")) {
            val sig = EconomyMath.sha256Short("BAL|$tokensBal|$headHash")
            prefs.edit().putString("balance_checksum", sig).apply()
        }
    }

    private fun updateBalanceChecksum(tokensBal: Int, headHash: String) {
        val sig = EconomyMath.sha256Short("BAL|$tokensBal|$headHash")
        prefs.edit().putString("balance_checksum", sig).apply()
    }

    private fun verifyChain(txs: List<TokenTransaction>, currentTokens: Int): Boolean {
        for (i in txs.indices) {
            val tx = txs[i]
            if (tx.entryHash.isBlank()) continue
            val expected = EconomyMath.sha256Short("${tx.prevHash}|${tx.timestampMs}|${tx.deltaTokens}|${tx.reasonVi}")
            if (tx.entryHash != expected) return false
            val next = txs.getOrNull(i + 1)
            if (next != null && next.entryHash.isNotBlank() && tx.prevHash != next.entryHash) {
                return false
            }
        }
        val storedChecksum = prefs.getString("balance_checksum", "") ?: ""
        if (storedChecksum.isNotBlank()) {
            val headHash = txs.firstOrNull()?.entryHash?.ifBlank { "GENESIS" } ?: "GENESIS"
            val expectedBalSig = EconomyMath.sha256Short("BAL|$currentTokens|$headHash")
            if (storedChecksum != expectedBalSig) return false
        }
        return true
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
            editor.putInt("tokens", prefs.getInt("tokens", 20) + bonusTokens)
        }
        editor.apply()
        if (bonusTokens > 0) {
            val headHash = appendTransaction(bonusTokens, "Quy đổi khởi nghiệp từ tiến độ trước đó")
            updateBalanceChecksum(prefs.getInt("tokens", 20), headHash)
        } else {
            updateBalanceChecksum(prefs.getInt("tokens", 20), "GENESIS")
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
        ed.apply()
        val headHash = appendTransaction(tier.bonusTokens, "Thăng hạng Rank ${tier.rank}: ${tier.titleVi}")
        updateBalanceChecksum(bal, headHash)
    }

    fun earnTokens(
        baseTokens: Int,
        reasonVi: String,
        streakDays: Int = 0,
        allowBooster: Boolean = true,
        precisionMultiplier: Double = 1.0
    ): Int {
        if (baseTokens <= 0) return 0
        val wallet = loadWallet()
        if (wallet.isClockLockedToday) return 0
        val streakMult = 1.0 + (streakDays.coerceAtMost(30) * 0.012)
        val rankMult = EconomyMath.halvingFactor(wallet.currentRank.rank) * (1.0 + wallet.currentRank.passiveTokenPercent / 100.0)
        val boosterMult = if (allowBooster && wallet.isBoosterActive()) 2.0 else 1.0
        val finalTokens = (baseTokens * streakMult * rankMult * boosterMult * precisionMultiplier)
            .roundToInt()
            .coerceAtLeast(1)

        val newBal = wallet.tokens + finalTokens
        prefs.edit().putInt("tokens", newBal).apply()
        val headHash = appendTransaction(finalTokens, reasonVi)
        updateBalanceChecksum(newBal, headHash)
        return finalTokens
    }

    fun earnVocabWord(wordId: String, streakDays: Int): Int {
        ensureTodayReset()
        val wallet = loadWallet()
        if (wallet.isClockLockedToday) return 0
        val rewardedIds = (prefs.getStringSet("rewarded_word_ids_today", emptySet()) ?: emptySet()).toMutableSet()
        if (wordId in rewardedIds) return 0

        val countToday = prefs.getInt("vocab_rewarded_today", 0)
        val dimFactor = EconomyMath.diminishingReturnFactor(countToday, wallet.currentRank.vocabFullCapPerDay)
        rewardedIds.add(wordId)
        prefs.edit()
            .putStringSet("rewarded_word_ids_today", rewardedIds)
            .putInt("vocab_rewarded_today", countToday + 1)
            .apply()

        return earnTokens(
            baseTokens = 3,
            reasonVi = "Hoàn thành từ vựng #$wordId",
            streakDays = streakDays,
            precisionMultiplier = dimFactor
        )
    }

    fun tryClaimQuickWinWarmup(streakDays: Int): Int? {
        val today = LocalDate.now().toString()
        if (prefs.getString("daily_quick_win_date", "") == today) return null
        prefs.edit().putString("daily_quick_win_date", today).apply()
        return earnTokens(10, "Khởi động nhanh đầu ngày ($today)", streakDays, allowBooster = false)
    }

    fun spendTokens(amount: Int, reasonVi: String): Boolean {
        if (amount <= 0) return true
        val bal = prefs.getInt("tokens", 20)
        if (bal < amount) return false
        val newBal = bal - amount
        prefs.edit().putInt("tokens", newBal).apply()
        val headHash = appendTransaction(-amount, reasonVi)
        updateBalanceChecksum(newBal, headHash)
        return true
    }

    fun getDynamicUnlockPrice(basePrice: Int, stepIndex: Int, coverageRatio: Double): Int {
        val wallet = loadWallet()
        return EconomyMath.computeDynamicUnlockPrice(
            basePrice = basePrice,
            stepIndex = stepIndex,
            coverageRatio = coverageRatio,
            rankDiscountPercent = wallet.currentRank.shopDiscountPercent
        )
    }

    fun tryUnlockWithTokens(
        tokenCost: Int,
        reasonVi: String,
        applyRankDiscount: Boolean = true
    ): Pair<Boolean, String> {
        val wallet = loadWallet()
        val finalCost = if (applyRankDiscount) wallet.discountedPrice(tokenCost) else tokenCost.coerceAtLeast(1)
        if (wallet.tokens < finalCost) {
            return false to "Cần $finalCost Xu Bitcoin (hiện có ${wallet.tokens} Xu)"
        }
        spendTokens(finalCost, reasonVi)
        return true to "Mở khóa thành công (-$finalCost Xu)!"
    }

    fun buyShopItem(itemId: String): Pair<Boolean, String> {
        val item = ShopCatalog.items.firstOrNull { it.id == itemId } ?: return false to "Công cụ không tồn tại"
        val wallet = loadWallet()
        if (item.isCosmetic && item.id in wallet.unlockedCosmetics) {
            equipCosmetic(item.id)
            return true to "Đã áp dụng ${item.titleVi}"
        }
        if (item.id == "streak_freeze" && wallet.streakFreezes >= 3) {
            return false to "Đã đạt tối đa 3 lần Bảo hiểm Chuỗi Ngày"
        }
        val price = wallet.discountedPrice(item.basePriceTokens)
        if (!spendTokens(price, "Mua ${item.titleVi}")) {
            return false to "Không đủ Xu Bitcoin (cần $price Xu)"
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
        if (prefs.getString("daily_bounty_date", "") == today) return null
        prefs.edit().putString("daily_bounty_date", today).apply()
        val base = 50 + (streakDays.coerceAtMost(20) * 3)
        return earnTokens(base, "Thưởng hoàn thành Mục tiêu Ngày ($today)", streakDays, allowBooster = false)
    }

    fun startFocusContract(stakeAmount: Int = 50): Pair<Boolean, String> {
        val safeStake = stakeAmount.coerceIn(50, 200)
        val today = LocalDate.now().toString()
        val curDate = prefs.getString("focus_contract_date", "") ?: ""
        if (curDate == today && prefs.getInt("focus_contract_stake", 0) > 0) {
            return false to "Bạn đã kích hoạt Hợp đồng Kỷ luật hôm nay rồi!"
        }
        if (!spendTokens(safeStake, "Staking Hợp đồng Kỷ luật ($today)")) {
            return false to "Cần $safeStake Xu Bitcoin để đặt cọc Hợp đồng Kỷ luật"
        }
        val expectedReturn = (safeStake * 1.45).roundToInt()
        prefs.edit()
            .putString("focus_contract_date", today)
            .putInt("focus_contract_stake", safeStake)
            .apply()
        return true to "Đã stake $safeStake Xu! Đạt mục tiêu XP hôm nay để nhận $expectedReturn Xu (+45%)."
    }

    fun evaluateFocusContractIfNeeded(todayXp: Int, dailyGoalXp: Int, yesterdayXp: Int, streakDays: Int): String? {
        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()
        val contractDate = prefs.getString("focus_contract_date", "") ?: ""
        val stake = prefs.getInt("focus_contract_stake", 0)
        val resolvedDate = prefs.getString("focus_contract_resolved_date", "") ?: ""
        if (stake <= 0 || contractDate.isBlank() || resolvedDate == contractDate) return null

        val payoutAmount = (stake * 1.45).roundToInt()
        if (contractDate == today && todayXp >= dailyGoalXp) {
            prefs.edit()
                .putString("focus_contract_resolved_date", today)
                .putInt("focus_contract_stake", 0)
                .apply()
            val payout = earnTokens(payoutAmount, "Hoàn thành Hợp đồng Staking hôm nay (+45%)", streakDays, allowBooster = false)
            return "Hoàn thành Hợp đồng Staking! Nhận lại $payout Xu Bitcoin."
        }
        if (contractDate <= yesterday) {
            prefs.edit()
                .putString("focus_contract_resolved_date", contractDate)
                .putInt("focus_contract_stake", 0)
                .apply()
            return if (contractDate == yesterday && yesterdayXp >= dailyGoalXp) {
                val payout = earnTokens(payoutAmount, "Hoàn thành Hợp đồng Staking hôm qua (+45%)", streakDays, allowBooster = false)
                "Hoàn thành Hợp đồng Staking hôm qua! Nhận $payout Xu Bitcoin."
            } else if (contractDate == yesterday && yesterdayXp > 0) {
                val ratio = (yesterdayXp.toDouble() / dailyGoalXp.coerceAtLeast(1)).coerceIn(0.0, 0.99)
                val rescueRefund = if (ratio >= 0.50) {
                    (stake * ratio * 0.80).roundToInt().coerceAtLeast(5)
                } else {
                    (stake * 0.20).roundToInt().coerceAtLeast(2)
                }
                val granted = earnTokens(rescueRefund, "Hoàn cọc tỷ lệ (${(ratio * 100).toInt()}% KPI $contractDate)", streakDays, allowBooster = false)
                "Hôm qua đạt ${(ratio * 100).toInt()}% KPI: giữ phần phạt nhẹ, hoàn lại $granted/$stake Xu cọc để giữ nhịp."
            } else {
                appendTransaction(0, "Mất cọc Staking $stake Xu (Chưa có XP ngày $contractDate)")
                "Chưa có điểm học ngày $contractDate: tịch thu $stake Xu đã đặt cọc."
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
        appendTransaction(0, "Tiêu hao 1 Bảo hiểm giữ chuỗi ngày học")
        return true
    }

    fun recordGateFailure(gateId: String): Pair<Int, Boolean> {
        val failKey = "gate_fail_$gateId"
        val cdKey = "gate_cd_$gateId"
        val fails = prefs.getInt(failKey, 0) + 1
        val cooldownMin = EconomyMath.computeBackoffCooldownMinutes(fails)
        val cooldownMs = System.currentTimeMillis() + cooldownMin * 60_000L
        val pityGranted = (fails % 2 == 0)
        val ed = prefs.edit()
            .putInt(failKey, fails)
            .putLong(cdKey, cooldownMs)
        if (pityGranted) {
            ed.putInt("lifeline_5050", prefs.getInt("lifeline_5050", 1) + 1)
        }
        ed.apply()
        if (pityGranted) {
            appendTransaction(0, "Hỗ trợ Pity: Tặng 1 lượt 50/50 sau $fails lần kiểm tra chưa đạt")
        }
        return cooldownMin to pityGranted
    }

    fun clearGateFailure(gateId: String) {
        prefs.edit().remove("gate_fail_$gateId").remove("gate_cd_$gateId").apply()
    }

    fun getGateCooldownRemainingSec(gateId: String): Int {
        val until = prefs.getLong("gate_cd_$gateId", 0L)
        val remMs = until - System.currentTimeMillis()
        return if (remMs > 0L) (remMs / 1000L).toInt() else 0
    }

    fun clearCooldownsAfterReview() {
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith("gate_cd_") }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun bypassGateCooldownWithTokens(gateId: String, feeTokens: Int? = null): Boolean {
        val remSec = getGateCooldownRemainingSec(gateId)
        val computedFee = feeTokens ?: EconomyMath.computeCooldownBypassFee(remSec)
        if (!spendTokens(computedFee, "Bỏ qua thời gian chờ ($gateId)")) return false
        prefs.edit().remove("gate_cd_$gateId").apply()
        return true
    }

    private fun appendTransaction(deltaTokens: Int, reasonVi: String): String {
        val raw = prefs.getString("transactions_json", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val prevHash = if (arr.length() > 0) {
            arr.optJSONObject(0)?.optString("hash", "000000000000")?.ifBlank { "000000000000" } ?: "000000000000"
        } else {
            "000000000000"
        }
        val ts = System.currentTimeMillis()
        val entryHash = EconomyMath.sha256Short("$prevHash|$ts|$deltaTokens|$reasonVi")

        val newArr = JSONArray().apply {
            put(
                JSONObject()
                    .put("id", UUID.randomUUID().toString())
                    .put("ts", ts)
                    .put("delta", deltaTokens)
                    .put("reason", reasonVi)
                    .put("prevHash", prevHash)
                    .put("hash", entryHash)
            )
            for (i in 0 until minOf(arr.length(), 199)) {
                put(arr.get(i))
            }
        }
        prefs.edit().putString("transactions_json", newArr.toString()).apply()
        return entryHash
    }

    fun exportWalletJson(): JSONObject = JSONObject().apply {
        val w = loadWallet()
        put("tokens", w.tokens)
        put("totalXp", w.totalXp)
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
        val restoredBal = obj.optInt("tokens", 20).coerceAtLeast(0)
        prefs.edit()
            .putInt("tokens", restoredBal)
            .putInt("total_xp", obj.optInt("totalXp", 0).coerceAtLeast(0))
            .putInt("streak_freezes", obj.optInt("streakFreezes", 0).coerceIn(0, 3))
            .putInt("lifeline_5050", obj.optInt("lifeline5050", 1).coerceAtLeast(0))
            .putInt("hint_charges", obj.optInt("hintCharges", 1).coerceAtLeast(0))
            .putStringSet("unlocked_cosmetics", cosmetics)
            .putString("active_theme_id", obj.optString("activeThemeId", "default"))
            .putString("active_confetti_id", obj.optString("activeConfettiId", "default"))
            .putStringSet("claimed_ranks", ranks)
            .putBoolean("legacy_migrated_v3", true)
            .apply()
        val raw = prefs.getString("transactions_json", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val headHash = if (arr.length() > 0) arr.optJSONObject(0)?.optString("hash", "GENESIS")?.ifBlank { "GENESIS" } ?: "GENESIS" else "GENESIS"
        updateBalanceChecksum(restoredBal, headHash)
    }
}
