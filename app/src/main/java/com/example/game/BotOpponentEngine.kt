package com.example.game

import com.example.social.RankTier
import com.example.social.SkillRatingHelper
import kotlin.random.Random

data class BotProfile(
    val name: String,
    val skillRating: Int,
    val rankTier: RankTier,
    val baseShotIntervalSec: Float,
    val hitAccuracy: Float,
    val goldChance: Float,
    val tauntChance: Float,
    val sabotageChance: Float,
)

data class BotTickOutcome(
    val updatedOpponent: OpponentSnapshot,
    val tauntEmoji: String? = null,
    val sabotageType: SabotageType? = null,
)

/**
 * Local zero-API-cost simulated opponent engine used when no live human joins
 * Quick Match within 5 seconds so matches always feel energetic and alive.
 */
class BotOpponentEngine(private val profile: BotProfile) {
    private var shotTimerSec = 0.85f
    private var tauntTimerSec = 8.5f + Random.nextFloat() * 7.5f
    private var sabotageTimerSec = 15.0f + Random.nextFloat() * 11.0f
    private var sabotagesSentThisLevel = 0
    private var currentStreak = 0
    private var totalShots = 0

    fun resetForNewLevel() {
        shotTimerSec = 0.85f + Random.nextFloat() * 0.5f
        tauntTimerSec = 8.0f + Random.nextFloat() * 8.0f
        sabotageTimerSec = 14.0f + Random.nextFloat() * 10.0f
        sabotagesSentThisLevel = 0
        currentStreak = 0
    }

    fun resetForNewMatch() {
        totalShots = 0
        resetForNewLevel()
    }

    fun stepTick(
        dt: Float,
        level: Int,
        opponent: OpponentSnapshot,
        playerScore: Int,
    ): BotTickOutcome {
        if (opponent.lives <= 0 || opponent.forfeited) {
            return BotTickOutcome(opponent)
        }

        var nextOpp = opponent
        var tauntOut: String? = null
        var sabOut: SabotageType? = null

        shotTimerSec -= dt
        if (shotTimerSec <= 0f) {
            // Gently scale bot pace with level & mild rubber-banding so matches stay exciting
            val levelBoost = (1f + (level - 1) * 0.08f).coerceAtMost(1.38f)
            val gap = playerScore - nextOpp.score
            val paceBias = when {
                gap > 140 -> 0.86f
                gap < -180 -> 1.18f
                else -> 1.0f
            }
            shotTimerSec = (profile.baseShotIntervalSec / levelBoost) * paceBias * (0.76f + Random.nextFloat() * 0.48f)

            totalShots++
            val hitRoll = Random.nextFloat()
            val effectiveAccuracy = (profile.hitAccuracy + if (gap > 160) 0.05f else if (gap < -180) -0.06f else 0f)
                .coerceIn(0.45f, 0.90f)

            if (hitRoll <= effectiveAccuracy) {
                currentStreak++
                val isGold = Random.nextFloat() < profile.goldChance
                val basePts = if (isGold) 50 else if (Random.nextFloat() < 0.25f) 20 else 10
                val comboBonus = 1f + ((currentStreak - 1).coerceAtMost(6) * 0.08f)
                val gain = (basePts * comboBonus).toInt()
                val newHits = nextOpp.discsShot + 1
                val newLongest = maxOf(nextOpp.longestStreak, currentStreak)
                val accPct = ((newHits.toFloat() / totalShots.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                nextOpp = nextOpp.copy(
                    score = nextOpp.score + gain,
                    discsShot = newHits,
                    longestStreak = newLongest,
                    level = level,
                    accuracyPct = accPct,
                )
            } else {
                currentStreak = 0
                val loseLifeChance = if (nextOpp.lives > 2) 0.22f else 0.08f
                val nextLives = if (Random.nextFloat() < loseLifeChance) (nextOpp.lives - 1).coerceAtLeast(1) else nextOpp.lives
                val accPct = ((nextOpp.discsShot.toFloat() / totalShots.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                nextOpp = nextOpp.copy(
                    lives = nextLives,
                    level = level,
                    accuracyPct = accPct,
                )
            }
        }

        // Occasional realistic taunt emoji
        tauntTimerSec -= dt
        if (tauntTimerSec <= 0f) {
            tauntTimerSec = 10.0f + Random.nextFloat() * 11.0f
            if (Random.nextFloat() < profile.tauntChance) {
                val lead = nextOpp.score - playerScore
                tauntOut = when {
                    lead > 90 -> if (Random.nextBoolean()) "🔥" else "🎯"
                    lead < -110 -> if (Random.nextBoolean()) "😱" else "😂"
                    else -> listOf("🎯", "🔥", "😂", "😱").random()
                }
            }
        }

        // Rare fair sabotage attack (max 1 per round)
        sabotageTimerSec -= dt
        if (sabotageTimerSec <= 0f && sabotagesSentThisLevel < 1) {
            sabotageTimerSec = 16.0f + Random.nextFloat() * 10.0f
            if (Random.nextFloat() < profile.sabotageChance) {
                sabotagesSentThisLevel++
                sabOut = if (Random.nextBoolean()) SabotageType.SMOKE_CLOUD else SabotageType.SPEED_SURGE
            }
        }

        return BotTickOutcome(
            updatedOpponent = nextOpp,
            tauntEmoji = tauntOut,
            sabotageType = sabOut,
        )
    }

    companion object {
        private val BOT_NAMES = listOf(
            "MayaR", "DevonK", "TessaP", "LucasW", "KaiS",
            "NadiaB", "OmarZ", "RileyC", "JulesM", "ElenaV",
        )

        fun pickBotForSkill(playerSkillRating: Int): BotProfile {
            val offset = Random.nextInt(-130, 131)
            val botRating = (playerSkillRating + offset).coerceIn(550, 2600)
            val tier = SkillRatingHelper.rankTierFor(botRating)
            val skillNorm = ((botRating - 600f) / 1600f).coerceIn(0f, 1f)
            return BotProfile(
                name = BOT_NAMES.random(),
                skillRating = botRating,
                rankTier = tier,
                baseShotIntervalSec = 1.65f - skillNorm * 0.62f,
                hitAccuracy = 0.56f + skillNorm * 0.25f,
                goldChance = 0.08f + skillNorm * 0.07f,
                tauntChance = 0.55f,
                sabotageChance = 0.40f + skillNorm * 0.20f,
            )
        }
    }
}
