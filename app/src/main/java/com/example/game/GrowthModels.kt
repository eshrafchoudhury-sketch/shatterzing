package com.example.game

import androidx.compose.ui.graphics.Color
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

enum class WeaponSkin(
    val id: String,
    val displayName: String,
    val costCoins: Int,
    val primaryColor: Color,
    val glowColor: Color,
    val passTierUnlock: Int? = null,
    val isVipOnly: Boolean = false,
) {
    CLASSIC(
        id = "classic",
        displayName = "Classic Steel",
        costCoins = 0,
        primaryColor = Color(0xFF06B6D4),
        glowColor = Color(0xFF67E8F9),
    ),
    SOLAR_GOLD(
        id = "solar_gold",
        displayName = "Solar Gold",
        costCoins = 120,
        primaryColor = Color(0xFFF59E0B),
        glowColor = Color(0xFFFEF08A),
    ),
    NEON_PULSE(
        id = "neon_pulse",
        displayName = "Neon Pulse",
        costCoins = 180,
        primaryColor = Color(0xFFEC4899),
        glowColor = Color(0xFFF9A8D4),
    ),
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian Edge",
        costCoins = 250,
        primaryColor = Color(0xFF8B5CF6),
        glowColor = Color(0xFFDDD6FE),
    ),
    FROST_CRYO(
        id = "frost_cryo",
        displayName = "Frost Cryo",
        costCoins = 300,
        primaryColor = Color(0xFF38BDF8),
        glowColor = Color(0xFFE0F2FE),
        passTierUnlock = 4,
    ),
}

enum class ShatterEffect(
    val id: String,
    val displayName: String,
    val costCoins: Int,
    val palette: List<Color>,
    val passTierUnlock: Int? = null,
) {
    CLAY_BURST(
        id = "clay_burst",
        displayName = "Clay Burst",
        costCoins = 0,
        palette = emptyList(), // Uses disc colors
    ),
    LIGHTNING(
        id = "lightning",
        displayName = "Lightning Sparks",
        costCoins = 140,
        palette = listOf(Color(0xFF38BDF8), Color(0xFFE0F2FE), Color(0xFFFDE047)),
    ),
    PLASMA_CONFETTI(
        id = "plasma_confetti",
        displayName = "Plasma Confetti",
        costCoins = 200,
        palette = listOf(Color(0xFFEC4899), Color(0xFF22D3EE), Color(0xFFFACC15), Color(0xFF4ADE80)),
        passTierUnlock = 6,
    ),
    CRIMSON_EMBER(
        id = "crimson_ember",
        displayName = "Crimson Ember",
        costCoins = 260,
        palette = listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFFEF08A)),
    ),
}

enum class ReticleStyle(
    val id: String,
    val displayName: String,
    val costCoins: Int,
    val accentColor: Color,
    val isStarterBonus: Boolean = false,
    val isVipBonus: Boolean = false,
) {
    STANDARD(
        id = "standard",
        displayName = "Standard Cross",
        costCoins = 0,
        accentColor = Color.White,
    ),
    DIAMOND(
        id = "diamond",
        displayName = "Tactical Diamond",
        costCoins = 90,
        accentColor = Color(0xFF38BDF8),
        isStarterBonus = true,
    ),
    CYBER_RING(
        id = "cyber_ring",
        displayName = "Cyber Ring",
        costCoins = 160,
        accentColor = Color(0xFFEC4899),
    ),
    SOLAR_CROWN(
        id = "solar_crown",
        displayName = "Solar Crown",
        costCoins = 240,
        accentColor = Color(0xFFF59E0B),
        isVipBonus = true,
    ),
}

enum class ArenaUnlock(
    val levelNumber: Int,
    val displayName: String,
    val costCoins: Int,
    val subtitle: String,
) {
    MEADOW(1, "Sunlit Meadow", 0, "Bright alpine range"),
    HAUNTED_MOOR(4, "Haunted Moor", 120, "Fog, bats & crescent moon"),
    STORM_RIDGE(5, "Storm Ridge", 180, "Rain & crackling lightning"),
    BLOOD_ECLIPSE(6, "Blood Eclipse", 250, "Crimson sky & rising embers"),
    ABYSSAL_NIGHTMARE(7, "Abyssal Nightmare", 350, "Lava cracks & phantom eye"),
}

enum class MissionKind {
    SHATTER_DISCS,
    HIT_GOLD,
    REACH_STREAK,
    FINISH_MATCHES,
    PLAY_DAILY,
    HIGH_ACCURACY,
}

data class DailyMission(
    val id: String,
    val title: String,
    val kind: MissionKind,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
) {
    val isComplete: Boolean get() = progress >= target
}

data class LoginDayReward(
    val day: Int,
    val coins: Int,
    val grantsBoosterMatch: Boolean = false,
    val label: String,
)

val LOGIN_STREAK_REWARDS = listOf(
    LoginDayReward(day = 1, coins = 15, label = "15c"),
    LoginDayReward(day = 2, coins = 20, label = "20c"),
    LoginDayReward(day = 3, coins = 30, label = "30c"),
    LoginDayReward(day = 4, coins = 40, label = "40c"),
    LoginDayReward(day = 5, coins = 50, label = "50c"),
    LoginDayReward(day = 6, coins = 65, label = "65c"),
    LoginDayReward(day = 7, coins = 100, grantsBoosterMatch = true, label = "100c + 2× Boost"),
)

data class ZingPassTier(
    val tier: Int,
    val requiredXp: Int,
    val freeCoins: Int,
    val premiumCoins: Int,
    val premiumLabel: String,
    val freeClaimed: Boolean = false,
    val premiumClaimed: Boolean = false,
)

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val skillRating: Int,
    val rankTier: String,
    val totalWins: Int,
    val isMe: Boolean = false,
)

enum class GrowthHubTab(val label: String) {
    DAILY("Daily"),
    SHOP("Cosmetics"),
    PASS("Pass & Ranks"),
}

data class GrowthUiState(
    val isHubOpen: Boolean = false,
    val selectedTab: GrowthHubTab = GrowthHubTab.DAILY,
    val todayKey: String = DailyChallengeHelper.todayKey(),
    val seasonKey: String = DailyChallengeHelper.currentSeasonKey(),
    // Daily Challenge
    val dailyBestScore: Int = 0,
    val dailyAttempts: Int = 0,
    val dailyCompleted: Boolean = false,
    val dailyLastEmojiGrid: String = "",
    // Login Streak Calendar
    val loginStreakDay: Int = 1, // 1..7
    val loginClaimedToday: Boolean = false,
    // Daily Missions
    val dailyMissions: List<DailyMission> = emptyList(),
    // Cosmetics
    val ownedSkinIds: Set<String> = setOf(WeaponSkin.CLASSIC.id),
    val equippedSkin: WeaponSkin = WeaponSkin.CLASSIC,
    val ownedShatterIds: Set<String> = setOf(ShatterEffect.CLAY_BURST.id),
    val equippedShatter: ShatterEffect = ShatterEffect.CLAY_BURST,
    val ownedReticleIds: Set<String> = setOf(ReticleStyle.STANDARD.id),
    val equippedReticle: ReticleStyle = ReticleStyle.STANDARD,
    val unlockedArenaLevels: Set<Int> = setOf(1),
    val selectedArenaLevel: Int = 1,
    // Boosters & Offers
    val coinBoosterMatchesLeft: Int = 0,
    val bonusDropsClaimedToday: Int = 0,
    val starterBundlePurchased: Boolean = false,
    val shouldNudgeStarterBundle: Boolean = false,
    val isVipSupporter: Boolean = false,
    // Zing Pass
    val passXp: Int = 0,
    val passPremiumUnlocked: Boolean = false,
    val passTiers: List<ZingPassTier> = emptyList(),
    // Two-Sided Referral
    val appliedReferralCode: String = "",
    val referralRewardClaimed: Boolean = false,
    val referralInput: String = "",
    // Onboarding
    val hasCompletedOnboarding: Boolean = false,
    // Reminders (local-only, zero permissions)
    val streakReminderEnabled: Boolean = true,
    // Leaderboard
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val isLeaderboardLoading: Boolean = false,
    val leaderboardStatus: String = "",
)

object DailyChallengeHelper {
    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun currentSeasonKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun seedForDate(dateKey: String = todayKey()): Long {
        val digits = dateKey.filter { it.isDigit() }.toLongOrNull() ?: 20261231L
        return digits * 2654435761L xor 0x5A17C9E1L
    }

    fun buildDailyMissions(dateKey: String): List<DailyMission> {
        val rng = Random(seedForDate(dateKey))
        val pool = listOf(
            DailyMission("shatter", "Shatter 18 discs", MissionKind.SHATTER_DISCS, 18, 0, 25, 45, false),
            DailyMission("shatter_pro", "Shatter 30 discs", MissionKind.SHATTER_DISCS, 30, 0, 40, 65, false),
            DailyMission("gold", "Hit 2 Gold discs", MissionKind.HIT_GOLD, 2, 0, 30, 50, false),
            DailyMission("streak", "Reach a 5× hit streak", MissionKind.REACH_STREAK, 5, 0, 30, 55, false),
            DailyMission("matches", "Finish 2 matches", MissionKind.FINISH_MATCHES, 2, 0, 25, 45, false),
            DailyMission("daily", "Complete today's Daily Run", MissionKind.PLAY_DAILY, 1, 0, 35, 60, false),
            DailyMission("acc", "Finish with 75%+ accuracy", MissionKind.HIGH_ACCURACY, 75, 0, 35, 60, false),
        )
        val guaranteedDaily = pool.first { it.kind == MissionKind.PLAY_DAILY }
        val others = pool.filter { it.kind != MissionKind.PLAY_DAILY }.shuffled(rng).take(2)
        return listOf(guaranteedDaily) + others
    }

    fun buildEmojiGrid(
        hitHistory: List<String>,
        score: Int,
        accuracyPct: Int,
        bestCombo: Int,
        dateKey: String,
    ): String {
        val tiles = hitHistory.take(12).joinToString("")
        val cleanTiles = tiles.ifBlank { "🎯🎯🔥" }
        return buildString {
            appendLine("ShatterZing Daily $dateKey")
            appendLine("🎯 $score pts • $accuracyPct% acc • 🔥 x$bestCombo")
            appendLine(cleanTiles)
            append("Play free: $WEB_CHALLENGE_BASE_URL/?daily=1")
        }
    }

    fun yesterdayKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun seasonLabel(seasonKey: String): String {
        val parts = seasonKey.split("-")
        val monthIdx = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val months = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
        )
        val m = months.getOrElse((monthIdx - 1).coerceIn(0, 11)) { "Season" }
        val y = parts.firstOrNull().orEmpty()
        return "$m $y Zing Pass"
    }
}

object ZingPassHelper {
    const val PREMIUM_PASS_COIN_COST = 600
    const val BOOSTER_COIN_COST = 100
    const val BOOSTER_MATCH_COUNT = 3
    const val REFERRAL_BONUS_COINS = 50
    const val BONUS_DROP_COINS = 25
    const val BONUS_DROPS_PER_DAY = 3

    fun buildTiers(freeClaimed: Set<Int>, premiumClaimed: Set<Int>): List<ZingPassTier> = listOf(
        ZingPassTier(1, 50, freeCoins = 20, premiumCoins = 40, premiumLabel = "40c", freeClaimed = 1 in freeClaimed, premiumClaimed = 1 in premiumClaimed),
        ZingPassTier(2, 120, freeCoins = 25, premiumCoins = 50, premiumLabel = "50c", freeClaimed = 2 in freeClaimed, premiumClaimed = 2 in premiumClaimed),
        ZingPassTier(3, 210, freeCoins = 30, premiumCoins = 60, premiumLabel = "60c", freeClaimed = 3 in freeClaimed, premiumClaimed = 3 in premiumClaimed),
        ZingPassTier(4, 320, freeCoins = 35, premiumCoins = 40, premiumLabel = "Frost Cryo Skin + 40c", freeClaimed = 4 in freeClaimed, premiumClaimed = 4 in premiumClaimed),
        ZingPassTier(5, 450, freeCoins = 40, premiumCoins = 80, premiumLabel = "80c", freeClaimed = 5 in freeClaimed, premiumClaimed = 5 in premiumClaimed),
        ZingPassTier(6, 600, freeCoins = 45, premiumCoins = 60, premiumLabel = "Plasma Confetti + 60c", freeClaimed = 6 in freeClaimed, premiumClaimed = 6 in premiumClaimed),
        ZingPassTier(7, 780, freeCoins = 55, premiumCoins = 100, premiumLabel = "100c", freeClaimed = 7 in freeClaimed, premiumClaimed = 7 in premiumClaimed),
        ZingPassTier(8, 1000, freeCoins = 90, premiumCoins = 160, premiumLabel = "160c + Crown Bonus", freeClaimed = 8 in freeClaimed, premiumClaimed = 8 in premiumClaimed),
    )

    fun currentTierForXp(xp: Int): Int {
        val tiers = buildTiers(emptySet(), emptySet())
        return tiers.count { xp >= it.requiredXp }
    }
}

fun parseCommaSet(raw: String?): Set<String> =
    raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

fun parseIntSet(raw: String?): Set<Int> =
    parseCommaSet(raw).mapNotNull { it.toIntOrNull() }.toSet()

fun shortRankHash(name: String): String =
    abs(name.hashCode()).toString(36).uppercase().take(4)
