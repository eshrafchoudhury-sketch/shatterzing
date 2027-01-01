package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.CobaltTarget
import com.example.ui.theme.EmeraldTarget
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LaserCyan

const val MAX_LIVES = 5
const val LEVEL_DURATION_SECONDS = 45
const val SHOP_EXTRA_LIFE_COST = 30
const val REVIVE_LIFE_COST = 25
const val FEVER_STREAK_THRESHOLD = 4
const val CLUTCH_SAVE_BONUS_PTS = 15
const val BOT_FALLBACK_DELAY_SEC = 5

/**
 * Single source of truth for the hosted web version URL so Android players
 * texting a challenge link to iPhone/Safari friends open a playable match immediately.
 */
const val WEB_CHALLENGE_BASE_URL = "https://ais-pre-md436lirvj4i4udo3oopdg-956084024634.us-east1.run.app"

fun buildWebChallengeLink(roomCode: String): String {
    val clean = roomCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(6)
    return if (clean.isBlank()) WEB_CHALLENGE_BASE_URL else "$WEB_CHALLENGE_BASE_URL/?room=$clean"
}

enum class WeaponTier(
    val level: Int,
    val displayName: String,
    val shortName: String,
    val description: String,
    val costCoins: Int,
    val cooldownMs: Long,
    val hitRadiusMultiplier: Float,
    val scoreMultiplier: Float,
    val canMultiHit: Boolean,
    val accentColor: Color,
) {
    PISTOL(
        level = 1,
        displayName = "Basic Pistol",
        shortName = "Pistol",
        description = "Crisp single shot with balanced reload.",
        costCoins = 0,
        cooldownMs = 200L,
        hitRadiusMultiplier = 1.08f,
        scoreMultiplier = 1.0f,
        canMultiHit = false,
        accentColor = ClayOrange,
    ),
    SHOTGUN(
        level = 2,
        displayName = "Twin-Barrel Shotgun",
        shortName = "Shotgun",
        description = "Wide blast spread hits nearby clusters at once.",
        costCoins = 40,
        cooldownMs = 260L,
        hitRadiusMultiplier = 1.62f,
        scoreMultiplier = 1.0f,
        canMultiHit = true,
        accentColor = GoldCoin,
    ),
    LASER(
        level = 3,
        displayName = "Rapid Laser Rifle",
        shortName = "Laser Rifle",
        description = "Zero cooldown, instant beam, widest spread & +25% score.",
        costCoins = 90,
        cooldownMs = 0L,
        hitRadiusMultiplier = 1.95f,
        scoreMultiplier = 1.25f,
        canMultiHit = true,
        accentColor = LaserCyan,
    ),
}

enum class DiscKind(
    val basePoints: Int,
    val coinDrop: Int,
    val primaryColor: Color,
    val rimColor: Color,
    val speedScale: Float,
    val radiusScale: Float,
    val label: String,
    val missCostsLife: Boolean = true,
    val isHazard: Boolean = false,
) {
    TERRACOTTA(
        basePoints = 10,
        coinDrop = 2,
        primaryColor = ClayOrange,
        rimColor = Color(0xFFFFEDD5),
        speedScale = 1.0f,
        radiusScale = 1.0f,
        label = "CLAY",
    ),
    COBALT(
        basePoints = 10,
        coinDrop = 2,
        primaryColor = CobaltTarget,
        rimColor = Color(0xFFDBEAFE),
        speedScale = 1.12f,
        radiusScale = 0.94f,
        label = "CLAY",
    ),
    EMERALD(
        basePoints = 20,
        coinDrop = 4,
        primaryColor = EmeraldTarget,
        rimColor = Color(0xFFD1FAE5),
        speedScale = 1.20f,
        radiusScale = 0.84f,
        label = "MINI",
    ),
    GOLD(
        basePoints = 50,
        coinDrop = 10,
        primaryColor = GoldCoin,
        rimColor = Color(0xFFFFFBEB),
        speedScale = 1.16f,
        radiusScale = 0.94f,
        label = "GOLD!",
        missCostsLife = false,
    ),
    BOMB(
        basePoints = 0,
        coinDrop = 0,
        primaryColor = Color(0xFF1E293B),
        rimColor = Color(0xFFEF4444),
        speedScale = 0.95f,
        radiusScale = 0.98f,
        label = "BOMB",
        missCostsLife = false,
        isHazard = true,
    ),
    SABOTAGE(
        basePoints = 15,
        coinDrop = 3,
        primaryColor = Color(0xFF7C3AED),
        rimColor = Color(0xFFE9D5FF),
        speedScale = 1.14f,
        radiusScale = 0.96f,
        label = "ZAP!",
        missCostsLife = false,
    ),
}

enum class SabotageType(val label: String) {
    SMOKE_CLOUD("SMOKE CLOUD!"),
    SPEED_SURGE("SPEED SURGE!"),
}

data class ActiveTaunt(
    val id: Long,
    val emoji: String,
    val senderName: String,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 2.4f,
)

enum class GameMode {
    SOLO,
    ONLINE_HOST,
    ONLINE_GUEST,
}

enum class GamePhase {
    LOBBY,
    ROOM_WAITING,
    COUNTDOWN,
    PLAYING,
    OUT_OF_LIVES,
    SHOP,
    SUMMARY,
}

enum class ConnectionState {
    IDLE,
    CONNECTING,
    WAITING_FOR_OPPONENT,
    CONNECTED,
    ERROR,
}

/**
 * Normalized coordinates (0..1 width, 0..1 height) make physics 100% responsive
 * across portrait phones, foldables, tablets, and landscape orientations.
 */
data class ClayDisc(
    val id: Long,
    val kind: DiscKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radiusNorm: Float,
    val windCurvePhase: Float,
    val windCurveAmp: Float,
    val rotationRad: Float,
    val spinSpeed: Float,
    val tiltAspect: Float,
    val ageSec: Float = 0f,
    val trail: List<Pair<Float, Float>> = emptyList(),
)

data class ShardParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val sizeNorm: Float,
    val color: Color,
    val alpha: Float,
    val life: Float,
    val maxLife: Float,
    val rotation: Float,
    val spin: Float,
    val isSmoke: Boolean = false,
    val isCoin: Boolean = false,
)

data class FloatingPopup(
    val id: Long,
    val text: String,
    val subText: String? = null,
    val x: Float,
    val y: Float,
    val color: Color,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 0.85f,
    val scale: Float = 1.0f,
)

data class LaserBeamEffect(
    val id: Long,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val color: Color,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 0.14f,
    val isShotgun: Boolean = false,
)

data class OpponentSnapshot(
    val name: String = "Opponent",
    val score: Int = 0,
    val lives: Int = MAX_LIVES,
    val discsShot: Int = 0,
    val longestStreak: Int = 0,
    val level: Int = 1,
    val readyForNext: Boolean = false,
    val wantsRematch: Boolean = false,
    val forfeited: Boolean = false,
    val finished: Boolean = false,
    val accuracyPct: Int = 0,
    val userId: String? = null,
    val friendCode: String? = null,
    val skillRating: Int = 850,
    val rankTier: String = "ROOKIE",
    val isBot: Boolean = false,
)

data class RoundStats(
    val level: Int = 1,
    val hits: Int = 0,
    val shotsFired: Int = 0,
    val coinsEarned: Int = 0,
    val goldHits: Int = 0,
    val bestCombo: Int = 0,
) {
    val accuracyPct: Int
        get() = if (shotsFired <= 0) 0 else ((hits.toFloat() / shotsFired) * 100f).toInt().coerceIn(0, 100)
}

data class GameUiState(
    val phase: GamePhase = GamePhase.LOBBY,
    val mode: GameMode = GameMode.SOLO,
    val playerName: String = "Shooter",
    val totalRoundsOnline: Int = 3,
    val roomCode: String = "",
    val joinCodeInput: String = "",
    val connectionState: ConnectionState = ConnectionState.IDLE,
    val connectionMessage: String = "",
    val opponent: OpponentSnapshot? = null,
    val level: Int = 1,
    val timeRemainingSec: Float = LEVEL_DURATION_SECONDS.toFloat(),
    val countdownNumber: Int = 3,
    val score: Int = 0,
    val coins: Int = 0,
    val lives: Int = MAX_LIVES,
    val discsShotTotal: Int = 0,
    val shotsFiredTotal: Int = 0,
    val combo: Int = 0,
    val bestComboTotal: Int = 0,
    val equippedWeapon: WeaponTier = WeaponTier.PISTOL,
    val highestOwnedWeapon: WeaponTier = WeaponTier.PISTOL,
    val windForce: Float = 0f, // negative = left, positive = right (-1..1)
    val leftLauncherRecoil: Float = 0f,
    val rightLauncherRecoil: Float = 0f,
    val crosshairX: Float = 0.5f,
    val crosshairY: Float = 0.48f,
    val crosshairRecoil: Float = 0f,
    val crosshairVisible: Boolean = false,
    val screenShake: Float = 0f,
    val missFlashAlpha: Float = 0f,
    val reloadFraction: Float = 1f,
    val roundStats: RoundStats = RoundStats(),
    val discs: List<ClayDisc> = emptyList(),
    val particles: List<ShardParticle> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val beams: List<LaserBeamEffect> = emptyList(),
    val isMuted: Boolean = false,
    val localForfeited: Boolean = false,
    val localReadyForNext: Boolean = false,
    val summaryReason: String = "",
    val toastMessage: String? = null,
    val highScore: Int = 0,
    val purchasedWalletCoins: Int = 0,
    val lifetimeMatchesPlayed: Int = 0,
    val lifetimeWins: Int = 0,
    val lifetimeDiscsShot: Int = 0,
    val lifetimeBestCombo: Int = 0,
    val isCoinStoreOpen: Boolean = false,
    val hitStopSec: Float = 0f,
    val activeSabotage: SabotageType? = null,
    val sabotageTimeLeftSec: Float = 0f,
    val activeTaunt: ActiveTaunt? = null,
    val localWantsRematch: Boolean = false,
    val inviteLinksCopiedTotal: Int = 0,
    val firstMatchCompleted: Boolean = false,
    val firstMatchInviteCopied: Boolean = false,
    val summaryChallengeRoomCode: String = "",
    val isDailyChallenge: Boolean = false,
    val dailyDateKey: String = "",
    val dailyEmojiGrid: String = "",
    val equippedSkin: WeaponSkin = WeaponSkin.CLASSIC,
    val equippedShatter: ShatterEffect = ShatterEffect.CLAY_BURST,
    val equippedReticle: ReticleStyle = ReticleStyle.STANDARD,
    val coinBoosterMatchesLeft: Int = 0,
    val isVip: Boolean = false,
    val hasCompletedOnboarding: Boolean = true,
    val shouldShowStarterOffer: Boolean = false,
    val frameTick: Long = 0L,
) {
    val isFeverActive: Boolean
        get() = combo >= FEVER_STREAK_THRESHOLD

    val totalCoins: Int
        get() = coins + purchasedWalletCoins

    val accuracyTotalPct: Int
        get() = if (shotsFiredTotal <= 0) 0 else ((discsShotTotal.toFloat() / shotsFiredTotal) * 100f).toInt().coerceIn(0, 100)

    val isOnline: Boolean
        get() = mode != GameMode.SOLO
}
