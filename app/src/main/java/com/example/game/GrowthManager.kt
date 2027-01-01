package com.example.game

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Fully local, zero-API-cost manager for Daily Challenge, Login Streak Calendar,
 * Daily Missions, Cosmetics Shop, 2× Coin Booster, Starter Bundle, VIP perk,
 * 30-day Zing Pass, two-sided Referral rewards, and first-launch onboarding.
 */
class GrowthManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("shatterzing_growth", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<GrowthUiState> = _state.asStateFlow()

    private fun loadInitialState(): GrowthUiState {
        val today = DailyChallengeHelper.todayKey()
        val season = DailyChallengeHelper.currentSeasonKey()

        // Roll daily challenge & daily missions when calendar day changes
        val savedDailyDate = prefs.getString("daily_date_key", "") ?: ""
        val dailyBest = if (savedDailyDate == today) prefs.getInt("daily_best_score", 0) else 0
        val dailyAttempts = if (savedDailyDate == today) prefs.getInt("daily_attempts", 0) else 0
        val dailyCompleted = if (savedDailyDate == today) prefs.getBoolean("daily_completed", false) else false
        val dailyGrid = if (savedDailyDate == today) prefs.getString("daily_emoji_grid", "") ?: "" else ""

        val missionDate = prefs.getString("mission_date_key", "") ?: ""
        val missions = if (missionDate == today) {
            DailyChallengeHelper.buildDailyMissions(today).map { m ->
                m.copy(
                    progress = prefs.getInt("mission_prog_${m.id}", 0),
                    claimed = prefs.getBoolean("mission_claimed_${m.id}", false),
                )
            }
        } else {
            prefs.edit().putString("mission_date_key", today).apply()
            DailyChallengeHelper.buildDailyMissions(today).onEach { m ->
                prefs.edit()
                    .putInt("mission_prog_${m.id}", 0)
                    .putBoolean("mission_claimed_${m.id}", false)
                    .apply()
            }
        }

        // Login streak calculation
        val lastClaimDate = prefs.getString("login_last_claim_date", "") ?: ""
        val storedStreak = prefs.getInt("login_streak_day", 1).coerceIn(1, 7)
        val claimedToday = lastClaimDate == today
        val effectiveStreak = when {
            claimedToday -> storedStreak
            lastClaimDate == DailyChallengeHelper.yesterdayKey() -> (storedStreak % 7) + 1
            else -> 1
        }

        // Season roll for Zing Pass
        val savedSeason = prefs.getString("pass_season_key", "") ?: ""
        val passXp: Int
        val passPremium: Boolean
        val freeClaimed: Set<Int>
        val premClaimed: Set<Int>
        if (savedSeason == season) {
            passXp = prefs.getInt("pass_xp", 0)
            passPremium = prefs.getBoolean("pass_premium", false)
            freeClaimed = parseIntSet(prefs.getString("pass_free_claimed", ""))
            premClaimed = parseIntSet(prefs.getString("pass_prem_claimed", ""))
        } else {
            passXp = 0
            passPremium = false
            freeClaimed = emptySet()
            premClaimed = emptySet()
            prefs.edit()
                .putString("pass_season_key", season)
                .putInt("pass_xp", 0)
                .putBoolean("pass_premium", false)
                .putString("pass_free_claimed", "")
                .putString("pass_prem_claimed", "")
                .apply()
        }

        val ownedSkins = parseCommaSet(prefs.getString("owned_skins", WeaponSkin.CLASSIC.id)) + WeaponSkin.CLASSIC.id
        val equippedSkinId = prefs.getString("equipped_skin", WeaponSkin.CLASSIC.id)
        val equippedSkin = WeaponSkin.entries.firstOrNull { it.id == equippedSkinId && it.id in ownedSkins } ?: WeaponSkin.CLASSIC

        val ownedShatters = parseCommaSet(prefs.getString("owned_shatters", ShatterEffect.CLAY_BURST.id)) + ShatterEffect.CLAY_BURST.id
        val equippedShatterId = prefs.getString("equipped_shatter", ShatterEffect.CLAY_BURST.id)
        val equippedShatter = ShatterEffect.entries.firstOrNull { it.id == equippedShatterId && it.id in ownedShatters } ?: ShatterEffect.CLAY_BURST

        val ownedReticles = parseCommaSet(prefs.getString("owned_reticles", ReticleStyle.STANDARD.id)) + ReticleStyle.STANDARD.id
        val equippedReticleId = prefs.getString("equipped_reticle", ReticleStyle.STANDARD.id)
        val equippedReticle = ReticleStyle.entries.firstOrNull { it.id == equippedReticleId && it.id in ownedReticles } ?: ReticleStyle.STANDARD

        val unlockedArenas = parseIntSet(prefs.getString("unlocked_arenas", "1")) + 1
        val selectedArena = prefs.getInt("selected_arena", 1).let { if (it in unlockedArenas) it else 1 }

        val bonusDropDate = prefs.getString("bonus_drops_date", "") ?: ""
        val bonusDropsClaimed = if (bonusDropDate == today) prefs.getInt("bonus_drops_claimed", 0) else 0

        return GrowthUiState(
            todayKey = today,
            seasonKey = season,
            dailyBestScore = dailyBest,
            dailyAttempts = dailyAttempts,
            dailyCompleted = dailyCompleted,
            dailyLastEmojiGrid = dailyGrid,
            loginStreakDay = effectiveStreak,
            loginClaimedToday = claimedToday,
            dailyMissions = missions,
            ownedSkinIds = ownedSkins,
            equippedSkin = equippedSkin,
            ownedShatterIds = ownedShatters,
            equippedShatter = equippedShatter,
            ownedReticleIds = ownedReticles,
            equippedReticle = equippedReticle,
            unlockedArenaLevels = unlockedArenas,
            selectedArenaLevel = selectedArena,
            coinBoosterMatchesLeft = prefs.getInt("coin_booster_left", 0),
            bonusDropsClaimedToday = bonusDropsClaimed,
            starterBundlePurchased = prefs.getBoolean("starter_bundle_purchased", false),
            shouldNudgeStarterBundle = prefs.getBoolean("should_nudge_starter", false),
            isVipSupporter = prefs.getBoolean("is_vip_supporter", false),
            passXp = passXp,
            passPremiumUnlocked = passPremium,
            passTiers = ZingPassHelper.buildTiers(freeClaimed, premClaimed),
            appliedReferralCode = prefs.getString("applied_referral_code", "") ?: "",
            referralRewardClaimed = prefs.getBoolean("referral_reward_claimed", false),
            hasCompletedOnboarding = prefs.getBoolean("has_completed_onboarding", false),
            streakReminderEnabled = prefs.getBoolean("streak_reminder_enabled", true),
        )
    }

    fun openHub(tab: GrowthHubTab = GrowthHubTab.DAILY) {
        _state.update { it.copy(isHubOpen = true, selectedTab = tab) }
    }

    fun closeHub() {
        _state.update { it.copy(isHubOpen = false) }
    }

    fun selectTab(tab: GrowthHubTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun markOnboardingCompleted() {
        prefs.edit().putBoolean("has_completed_onboarding", true).apply()
        _state.update { it.copy(hasCompletedOnboarding = true) }
    }

    fun setStreakReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("streak_reminder_enabled", enabled).apply()
        _state.update { it.copy(streakReminderEnabled = enabled) }
    }

    fun updateReferralInput(raw: String) {
        val clean = raw.uppercase().filter { it.isLetterOrDigit() }.take(8)
        _state.update { it.copy(referralInput = clean) }
    }

    fun applyReferralCode(rawCode: String, myOwnFriendCode: String): Result<String> {
        val clean = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (clean.length !in 4..8) {
            return Result.failure(IllegalArgumentException("Enter a valid friend referral code (4–8 chars)."))
        }
        if (myOwnFriendCode.isNotBlank() && clean == myOwnFriendCode.uppercase()) {
            return Result.failure(IllegalArgumentException("You can't refer yourself!"))
        }
        if (_state.value.appliedReferralCode.isNotBlank()) {
            return Result.failure(IllegalArgumentException("Referral code already linked."))
        }
        prefs.edit().putString("applied_referral_code", clean).apply()
        _state.update { it.copy(appliedReferralCode = clean, referralInput = "") }
        return Result.success("Referral code $clean linked! Finish 1 match to unlock +${ZingPassHelper.REFERRAL_BONUS_COINS} bonus coins.")
    }

    fun claimReferralBonusIfEligible(firstMatchCompleted: Boolean): Int {
        val cur = _state.value
        if (cur.appliedReferralCode.isBlank() || cur.referralRewardClaimed || !firstMatchCompleted) return 0
        prefs.edit().putBoolean("referral_reward_claimed", true).apply()
        _state.update { it.copy(referralRewardClaimed = true) }
        return ZingPassHelper.REFERRAL_BONUS_COINS
    }

    fun claimLoginStreakReward(): Pair<Int, Boolean>? {
        val cur = _state.value
        if (cur.loginClaimedToday) return null
        val reward = LOGIN_STREAK_REWARDS.firstOrNull { it.day == cur.loginStreakDay } ?: LOGIN_STREAK_REWARDS.first()
        val today = DailyChallengeHelper.todayKey()
        val nextBoosters = cur.coinBoosterMatchesLeft + if (reward.grantsBoosterMatch) 1 else 0
        prefs.edit()
            .putString("login_last_claim_date", today)
            .putInt("login_streak_day", cur.loginStreakDay)
            .putInt("coin_booster_left", nextBoosters)
            .apply()
        _state.update {
            it.copy(
                loginClaimedToday = true,
                coinBoosterMatchesLeft = nextBoosters,
            )
        }
        addPassXp(25)
        return reward.coins to reward.grantsBoosterMatch
    }

    fun claimFreeBonusDrop(): Int? {
        val today = DailyChallengeHelper.todayKey()
        val savedDate = prefs.getString("bonus_drops_date", "") ?: ""
        val claimed = if (savedDate == today) prefs.getInt("bonus_drops_claimed", 0) else 0
        if (claimed >= ZingPassHelper.BONUS_DROPS_PER_DAY) return null
        val nextClaimed = claimed + 1
        prefs.edit()
            .putString("bonus_drops_date", today)
            .putInt("bonus_drops_claimed", nextClaimed)
            .apply()
        _state.update { it.copy(bonusDropsClaimedToday = nextClaimed) }
        return ZingPassHelper.BONUS_DROP_COINS
    }

    fun recordMatchCompleted(
        discsHit: Int,
        goldHits: Int,
        bestCombo: Int,
        accuracyPct: Int,
        isDailyChallenge: Boolean,
        score: Int,
        dailyEmojiGrid: String,
        matchesPlayedTotal: Int,
    ) {
        val today = DailyChallengeHelper.todayKey()
        val cur = _state.value

        // Update daily challenge best & grid
        var nextDailyBest = cur.dailyBestScore
        var nextDailyAttempts = cur.dailyAttempts
        var nextDailyCompleted = cur.dailyCompleted
        var nextDailyGrid = cur.dailyLastEmojiGrid
        if (isDailyChallenge) {
            nextDailyAttempts += 1
            nextDailyCompleted = true
            if (score >= nextDailyBest) {
                nextDailyBest = score
                nextDailyGrid = dailyEmojiGrid
            }
            prefs.edit()
                .putString("daily_date_key", today)
                .putInt("daily_best_score", nextDailyBest)
                .putInt("daily_attempts", nextDailyAttempts)
                .putBoolean("daily_completed", true)
                .putString("daily_emoji_grid", nextDailyGrid)
                .apply()
        }

        // Update mission progress
        val updatedMissions = cur.dailyMissions.map { m ->
            if (m.claimed) return@map m
            val delta = when (m.kind) {
                MissionKind.SHATTER_DISCS -> discsHit
                MissionKind.HIT_GOLD -> goldHits
                MissionKind.REACH_STREAK -> 0
                MissionKind.FINISH_MATCHES -> 1
                MissionKind.PLAY_DAILY -> if (isDailyChallenge) 1 else 0
                MissionKind.HIGH_ACCURACY -> 0
            }
            val nextProg = when (m.kind) {
                MissionKind.REACH_STREAK -> maxOf(m.progress, bestCombo)
                MissionKind.HIGH_ACCURACY -> maxOf(m.progress, accuracyPct)
                else -> (m.progress + delta)
            }.coerceAtMost(m.target)
            prefs.edit().putInt("mission_prog_${m.id}", nextProg).apply()
            m.copy(progress = nextProg)
        }

        // Consume 1 booster match if active
        val nextBoosters = (cur.coinBoosterMatchesLeft - 1).coerceAtLeast(0)
        prefs.edit().putInt("coin_booster_left", nextBoosters).apply()

        // Gentle one-time starter bundle nudge after match 2 if not purchased
        val shouldNudge = !cur.starterBundlePurchased && matchesPlayedTotal >= 2
        if (shouldNudge) {
            prefs.edit().putBoolean("should_nudge_starter", true).apply()
        }

        val xpEarned = 20 + (discsHit * 2) + if (isDailyChallenge) 30 else 0
        val nextXp = cur.passXp + xpEarned
        prefs.edit().putInt("pass_xp", nextXp).apply()

        _state.update {
            it.copy(
                dailyBestScore = nextDailyBest,
                dailyAttempts = nextDailyAttempts,
                dailyCompleted = nextDailyCompleted,
                dailyLastEmojiGrid = nextDailyGrid,
                dailyMissions = updatedMissions,
                coinBoosterMatchesLeft = nextBoosters,
                shouldNudgeStarterBundle = shouldNudge,
                passXp = nextXp,
                hasCompletedOnboarding = true,
            )
        }
        prefs.edit().putBoolean("has_completed_onboarding", true).apply()
    }

    fun claimMission(missionId: String): Pair<Int, Int>? {
        val cur = _state.value
        val mission = cur.dailyMissions.firstOrNull { it.id == missionId } ?: return null
        if (!mission.isComplete || mission.claimed) return null
        prefs.edit().putBoolean("mission_claimed_$missionId", true).apply()
        val updated = cur.dailyMissions.map {
            if (it.id == missionId) it.copy(claimed = true) else it
        }
        _state.update { it.copy(dailyMissions = updated) }
        addPassXp(mission.rewardXp)
        return mission.rewardCoins to mission.rewardXp
    }

    private fun addPassXp(amount: Int) {
        val next = _state.value.passXp + amount
        prefs.edit().putInt("pass_xp", next).apply()
        _state.update { it.copy(passXp = next) }
    }

    fun equipOrUnlockSkin(skin: WeaponSkin, canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        val cur = _state.value
        if (skin.id in cur.ownedSkinIds) {
            prefs.edit().putString("equipped_skin", skin.id).apply()
            _state.update { it.copy(equippedSkin = skin) }
            return "${skin.displayName} equipped!"
        }
        if (!canSpend(skin.costCoins)) return "Need ${skin.costCoins} coins for ${skin.displayName}."
        spend(skin.costCoins)
        val nextOwned = cur.ownedSkinIds + skin.id
        prefs.edit()
            .putString("owned_skins", nextOwned.joinToString(","))
            .putString("equipped_skin", skin.id)
            .apply()
        _state.update { it.copy(ownedSkinIds = nextOwned, equippedSkin = skin) }
        return "${skin.displayName} unlocked & equipped!"
    }

    fun equipOrUnlockShatter(effect: ShatterEffect, canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        val cur = _state.value
        if (effect.id in cur.ownedShatterIds) {
            prefs.edit().putString("equipped_shatter", effect.id).apply()
            _state.update { it.copy(equippedShatter = effect) }
            return "${effect.displayName} equipped!"
        }
        if (!canSpend(effect.costCoins)) return "Need ${effect.costCoins} coins for ${effect.displayName}."
        spend(effect.costCoins)
        val nextOwned = cur.ownedShatterIds + effect.id
        prefs.edit()
            .putString("owned_shatters", nextOwned.joinToString(","))
            .putString("equipped_shatter", effect.id)
            .apply()
        _state.update { it.copy(ownedShatterIds = nextOwned, equippedShatter = effect) }
        return "${effect.displayName} unlocked & equipped!"
    }

    fun equipOrUnlockReticle(style: ReticleStyle, canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        val cur = _state.value
        if (style.id in cur.ownedReticleIds) {
            prefs.edit().putString("equipped_reticle", style.id).apply()
            _state.update { it.copy(equippedReticle = style) }
            return "${style.displayName} equipped!"
        }
        if (!canSpend(style.costCoins)) return "Need ${style.costCoins} coins for ${style.displayName}."
        spend(style.costCoins)
        val nextOwned = cur.ownedReticleIds + style.id
        prefs.edit()
            .putString("owned_reticles", nextOwned.joinToString(","))
            .putString("equipped_reticle", style.id)
            .apply()
        _state.update { it.copy(ownedReticleIds = nextOwned, equippedReticle = style) }
        return "${style.displayName} unlocked & equipped!"
    }

    fun selectOrUnlockArena(arena: ArenaUnlock, canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        val cur = _state.value
        if (arena.levelNumber in cur.unlockedArenaLevels) {
            prefs.edit().putInt("selected_arena", arena.levelNumber).apply()
            _state.update { it.copy(selectedArenaLevel = arena.levelNumber) }
            return "Solo arena set to ${arena.displayName}!"
        }
        if (!canSpend(arena.costCoins)) return "Need ${arena.costCoins} coins to unlock ${arena.displayName}."
        spend(arena.costCoins)
        val nextUnlocked = cur.unlockedArenaLevels + arena.levelNumber
        prefs.edit()
            .putString("unlocked_arenas", nextUnlocked.joinToString(","))
            .putInt("selected_arena", arena.levelNumber)
            .apply()
        _state.update { it.copy(unlockedArenaLevels = nextUnlocked, selectedArenaLevel = arena.levelNumber) }
        return "${arena.displayName} unlocked!"
    }

    fun buyCoinBooster(canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        if (!canSpend(ZingPassHelper.BOOSTER_COIN_COST)) {
            return "Need ${ZingPassHelper.BOOSTER_COIN_COST} coins for 2× Coin Booster."
        }
        spend(ZingPassHelper.BOOSTER_COIN_COST)
        val next = _state.value.coinBoosterMatchesLeft + ZingPassHelper.BOOSTER_MATCH_COUNT
        prefs.edit().putInt("coin_booster_left", next).apply()
        _state.update { it.copy(coinBoosterMatchesLeft = next) }
        return "2× Coin Booster active for $next matches!"
    }

    fun unlockPassPremiumWithCoins(canSpend: (Int) -> Boolean, spend: (Int) -> Unit): String {
        if (_state.value.passPremiumUnlocked) return "Premium Zing Pass already unlocked!"
        if (!canSpend(ZingPassHelper.PREMIUM_PASS_COIN_COST)) {
            return "Need ${ZingPassHelper.PREMIUM_PASS_COIN_COST} coins to unlock Premium Zing Pass."
        }
        spend(ZingPassHelper.PREMIUM_PASS_COIN_COST)
        grantPassPremium()
        return "Premium Zing Pass unlocked!"
    }

    fun grantPassPremium() {
        prefs.edit().putBoolean("pass_premium", true).apply()
        _state.update { it.copy(passPremiumUnlocked = true) }
    }

    fun grantStarterBundleRewards() {
        val nextReticles = _state.value.ownedReticleIds + ReticleStyle.DIAMOND.id
        prefs.edit()
            .putBoolean("starter_bundle_purchased", true)
            .putBoolean("should_nudge_starter", false)
            .putString("owned_reticles", nextReticles.joinToString(","))
            .putString("equipped_reticle", ReticleStyle.DIAMOND.id)
            .apply()
        _state.update {
            it.copy(
                starterBundlePurchased = true,
                shouldNudgeStarterBundle = false,
                ownedReticleIds = nextReticles,
                equippedReticle = ReticleStyle.DIAMOND,
            )
        }
    }

    fun grantVipSupporter() {
        val nextReticles = _state.value.ownedReticleIds + ReticleStyle.SOLAR_CROWN.id
        prefs.edit()
            .putBoolean("is_vip_supporter", true)
            .putString("owned_reticles", nextReticles.joinToString(","))
            .putString("equipped_reticle", ReticleStyle.SOLAR_CROWN.id)
            .apply()
        _state.update {
            it.copy(
                isVipSupporter = true,
                ownedReticleIds = nextReticles,
                equippedReticle = ReticleStyle.SOLAR_CROWN,
            )
        }
    }

    fun claimPassTier(tierNumber: Int, premium: Boolean): Int {
        val cur = _state.value
        val tier = cur.passTiers.firstOrNull { it.tier == tierNumber } ?: return 0
        if (cur.passXp < tier.requiredXp) return 0
        if (premium) {
            if (!cur.passPremiumUnlocked || tier.premiumClaimed) return 0
            val nextSet = cur.passTiers.filter { it.premiumClaimed }.map { it.tier }.toSet() + tierNumber
            prefs.edit().putString("pass_prem_claimed", nextSet.joinToString(",")).apply()

            // Unlock cosmetic rewards tied to tier
            var nextSkins = cur.ownedSkinIds
            var nextShatters = cur.ownedShatterIds
            if (tierNumber == 4) {
                nextSkins = nextSkins + WeaponSkin.FROST_CRYO.id
                prefs.edit().putString("owned_skins", nextSkins.joinToString(",")).apply()
            }
            if (tierNumber == 6) {
                nextShatters = nextShatters + ShatterEffect.PLASMA_CONFETTI.id
                prefs.edit().putString("owned_shatters", nextShatters.joinToString(",")).apply()
            }

            val freeSet = cur.passTiers.filter { it.freeClaimed }.map { it.tier }.toSet()
            _state.update {
                it.copy(
                    passTiers = ZingPassHelper.buildTiers(freeSet, nextSet),
                    ownedSkinIds = nextSkins,
                    ownedShatterIds = nextShatters,
                )
            }
            return tier.premiumCoins
        } else {
            if (tier.freeClaimed) return 0
            val nextSet = cur.passTiers.filter { it.freeClaimed }.map { it.tier }.toSet() + tierNumber
            prefs.edit().putString("pass_free_claimed", nextSet.joinToString(",")).apply()
            val premSet = cur.passTiers.filter { it.premiumClaimed }.map { it.tier }.toSet()
            _state.update { it.copy(passTiers = ZingPassHelper.buildTiers(nextSet, premSet)) }
            return tier.freeCoins
        }
    }

    fun setLeaderboardLoading(loading: Boolean, status: String = "") {
        _state.update { it.copy(isLeaderboardLoading = loading, leaderboardStatus = status) }
    }

    fun setLeaderboardEntries(entries: List<LeaderboardEntry>, status: String) {
        _state.update {
            it.copy(
                leaderboard = entries,
                isLeaderboardLoading = false,
                leaderboardStatus = status,
            )
        }
    }
}
