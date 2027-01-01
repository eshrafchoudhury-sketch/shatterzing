package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fully procedural, zero-API-cost escalating outdoor range environments.
 * Higher levels shift progressively from bright sunlit daylight to ominous storm,
 * blood eclipse, and abyssal nightmare scenes while preserving strong target contrast.
 */
data class LevelAtmosphere(
    val levelIndex: Int,
    val title: String,
    val isDark: Boolean,
    val scariness: Float, // 0f (cheerful) .. 1f (terrifying)
    val skyStops: List<Pair<Float, Color>>,
    val celestialColor: Color,
    val celestialGlow: Color,
    val celestialType: CelestialType,
    val celestialPos: Pair<Float, Float>,
    val cloudColor: Color,
    val cloudAlpha: Float,
    val mountainFarTop: Color,
    val mountainFarBottom: Color,
    val mountainMid: Color,
    val snowCapAlpha: Float,
    val hillColor: Color,
    val treeColor: Color,
    val useDeadTrees: Boolean,
    val turfTop: Color,
    val turfBottom: Color,
    val fencePostColor: Color,
    val fenceRailColor: Color,
    val flagColor: Color,
    val flagPoleColor: Color,
    val fogColor: Color,
    val fogAlpha: Float,
    val hasStars: Boolean,
    val hasBats: Boolean,
    val hasRain: Boolean,
    val hasLightning: Boolean,
    val lightningColor: Color,
    val hasEmbers: Boolean,
    val emberColor: Color,
    val hasLavaCracks: Boolean,
    val hasAurora: Boolean,
    val hasLanterns: Boolean,
    val vignetteAlpha: Float,
    val vignetteColor: Color,
    val accentBadgeColor: Color,
    val discBackdropGlowAlpha: Float,
)

enum class CelestialType {
    SUN,
    SUNSET_SUN,
    CRESCENT_MOON,
    FULL_MOON,
    STORM_OBSCURED,
    BLOOD_ECLIPSE,
    ABYSS_EYE,
}

fun atmosphereForLevel(level: Int): LevelAtmosphere = when {
    level <= 1 -> LevelAtmosphere(
        levelIndex = 1,
        title = "Sunlit Meadow",
        isDark = false,
        scariness = 0.0f,
        skyStops = listOf(
            0.0f to Color(0xFF2196F3),
            0.48f to Color(0xFF64B5F6),
            0.82f to Color(0xFFB3E5FC),
            1.0f to Color(0xFFE3F2FD),
        ),
        celestialColor = Color(0xFFFFF9DB),
        celestialGlow = Color(0xFFFFE066),
        celestialType = CelestialType.SUN,
        celestialPos = 0.80f to 0.19f,
        cloudColor = Color.White,
        cloudAlpha = 0.78f,
        mountainFarTop = Color(0xFF5D8AA8),
        mountainFarBottom = Color(0xFF8AA8C7),
        mountainMid = Color(0xFF45728A),
        snowCapAlpha = 0.54f,
        hillColor = Color(0xFF43A047),
        treeColor = Color(0xFF1B5E20),
        useDeadTrees = false,
        turfTop = Color(0xFF66BB6A),
        turfBottom = Color(0xFF2E7D32),
        fencePostColor = Color(0xFF6D4C41),
        fenceRailColor = Color(0xFF8D6E63),
        flagColor = Color(0xFFEF4444),
        flagPoleColor = Color(0xFFF8FAFC),
        fogColor = Color.Transparent,
        fogAlpha = 0f,
        hasStars = false,
        hasBats = false,
        hasRain = false,
        hasLightning = false,
        lightningColor = Color.Transparent,
        hasEmbers = false,
        emberColor = Color.Transparent,
        hasLavaCracks = false,
        hasAurora = false,
        hasLanterns = false,
        vignetteAlpha = 0f,
        vignetteColor = Color.Transparent,
        accentBadgeColor = Color(0xFF22C55E),
        discBackdropGlowAlpha = 0f,
    )

    level == 2 -> LevelAtmosphere(
        levelIndex = 2,
        title = "Amber Dusk",
        isDark = false,
        scariness = 0.18f,
        skyStops = listOf(
            0.0f to Color(0xFF283593),
            0.35f to Color(0xFF8E44AD),
            0.68f to Color(0xFFE67E22),
            1.0f to Color(0xFFFFD180),
        ),
        celestialColor = Color(0xFFFFE082),
        celestialGlow = Color(0xFFFF7043),
        celestialType = CelestialType.SUNSET_SUN,
        celestialPos = 0.72f to 0.50f,
        cloudColor = Color(0xFFFFB74D),
        cloudAlpha = 0.52f,
        mountainFarTop = Color(0xFF5C3A58),
        mountainFarBottom = Color(0xFF915B5B),
        mountainMid = Color(0xFF3E273D),
        snowCapAlpha = 0.18f,
        hillColor = Color(0xFF3E4A2F),
        treeColor = Color(0xFF1F2B18),
        useDeadTrees = false,
        turfTop = Color(0xFF556B2F),
        turfBottom = Color(0xFF243013),
        fencePostColor = Color(0xFF4E342E),
        fenceRailColor = Color(0xFF6D4C41),
        flagColor = Color(0xFFFF7043),
        flagPoleColor = Color(0xFFFFE0B2),
        fogColor = Color(0xFFFFAB91),
        fogAlpha = 0.16f,
        hasStars = true,
        hasBats = false,
        hasRain = false,
        hasLightning = false,
        lightningColor = Color.Transparent,
        hasEmbers = false,
        emberColor = Color.Transparent,
        hasLavaCracks = false,
        hasAurora = false,
        hasLanterns = false,
        vignetteAlpha = 0.14f,
        vignetteColor = Color(0xFF1A0F24),
        accentBadgeColor = Color(0xFFF59E0B),
        discBackdropGlowAlpha = 0.08f,
    )

    level == 3 -> LevelAtmosphere(
        levelIndex = 3,
        title = "Misty Twilight",
        isDark = true,
        scariness = 0.40f,
        skyStops = listOf(
            0.0f to Color(0xFF0F172A),
            0.40f to Color(0xFF312E81),
            0.78f to Color(0xFF4C1D95),
            1.0f to Color(0xFF6D28D9),
        ),
        celestialColor = Color(0xFFE0E7FF),
        celestialGlow = Color(0xFFA5B4FC),
        celestialType = CelestialType.CRESCENT_MOON,
        celestialPos = 0.22f to 0.21f,
        cloudColor = Color(0xFF6366F1),
        cloudAlpha = 0.28f,
        mountainFarTop = Color(0xFF242442),
        mountainFarBottom = Color(0xFF3B2F63),
        mountainMid = Color(0xFF1A1B33),
        snowCapAlpha = 0.0f,
        hillColor = Color(0xFF18262E),
        treeColor = Color(0xFF0C151B),
        useDeadTrees = false,
        turfTop = Color(0xFF22363B),
        turfBottom = Color(0xFF0E1A1E),
        fencePostColor = Color(0xFF312C33),
        fenceRailColor = Color(0xFF433D47),
        flagColor = Color(0xFFC084FC),
        flagPoleColor = Color(0xFFCBD5E1),
        fogColor = Color(0xFFC4B5FD),
        fogAlpha = 0.26f,
        hasStars = true,
        hasBats = false,
        hasRain = false,
        hasLightning = false,
        lightningColor = Color.Transparent,
        hasEmbers = true,
        emberColor = Color(0xFFA5F3FC),
        hasLavaCracks = false,
        hasAurora = false,
        hasLanterns = true,
        vignetteAlpha = 0.28f,
        vignetteColor = Color(0xFF070516),
        accentBadgeColor = Color(0xFFA78BFA),
        discBackdropGlowAlpha = 0.22f,
    )

    level == 4 -> LevelAtmosphere(
        levelIndex = 4,
        title = "Haunted Moor",
        isDark = true,
        scariness = 0.60f,
        skyStops = listOf(
            0.0f to Color(0xFF050A12),
            0.42f to Color(0xFF102A36),
            0.78f to Color(0xFF1E3A47),
            1.0f to Color(0xFF2C5364),
        ),
        celestialColor = Color(0xFFF1F5F9),
        celestialGlow = Color(0xFF94A3B8),
        celestialType = CelestialType.FULL_MOON,
        celestialPos = 0.76f to 0.22f,
        cloudColor = Color(0xFF334155),
        cloudAlpha = 0.56f,
        mountainFarTop = Color(0xFF101C24),
        mountainFarBottom = Color(0xFF1E2F3B),
        mountainMid = Color(0xFF0B141A),
        snowCapAlpha = 0.0f,
        hillColor = Color(0xFF101D1B),
        treeColor = Color(0xFF070C0B),
        useDeadTrees = true,
        turfTop = Color(0xFF162724),
        turfBottom = Color(0xFF091210),
        fencePostColor = Color(0xFF27272A),
        fenceRailColor = Color(0xFF3F3F46),
        flagColor = Color(0xFF22D3EE),
        flagPoleColor = Color(0xFF94A3B8),
        fogColor = Color(0xFF94A3B8),
        fogAlpha = 0.34f,
        hasStars = true,
        hasBats = true,
        hasRain = false,
        hasLightning = false,
        lightningColor = Color.Transparent,
        hasEmbers = true,
        emberColor = Color(0xFF6EE7B7),
        hasLavaCracks = false,
        hasAurora = false,
        hasLanterns = true,
        vignetteAlpha = 0.42f,
        vignetteColor = Color(0xFF02060A),
        accentBadgeColor = Color(0xFF38BDF8),
        discBackdropGlowAlpha = 0.28f,
    )

    level == 5 -> LevelAtmosphere(
        levelIndex = 5,
        title = "Storm Ridge",
        isDark = true,
        scariness = 0.76f,
        skyStops = listOf(
            0.0f to Color(0xFF04070D),
            0.40f to Color(0xFF0F172A),
            0.78f to Color(0xFF1E293B),
            1.0f to Color(0xFF334155),
        ),
        celestialColor = Color(0xFFCBD5E1),
        celestialGlow = Color(0xFF60A5FA),
        celestialType = CelestialType.STORM_OBSCURED,
        celestialPos = 0.26f to 0.20f,
        cloudColor = Color(0xFF1E293B),
        cloudAlpha = 0.85f,
        mountainFarTop = Color(0xFF0F172A),
        mountainFarBottom = Color(0xFF1E293B),
        mountainMid = Color(0xFF090E1A),
        snowCapAlpha = 0.0f,
        hillColor = Color(0xFF0B141D),
        treeColor = Color(0xFF05080D),
        useDeadTrees = true,
        turfTop = Color(0xFF111C28),
        turfBottom = Color(0xFF060A10),
        fencePostColor = Color(0xFF1E293B),
        fenceRailColor = Color(0xFF334155),
        flagColor = Color(0xFFFACC15),
        flagPoleColor = Color(0xFF64748B),
        fogColor = Color(0xFF64748B),
        fogAlpha = 0.28f,
        hasStars = false,
        hasBats = true,
        hasRain = true,
        hasLightning = true,
        lightningColor = Color(0xFFE0F2FE),
        hasEmbers = false,
        emberColor = Color.Transparent,
        hasLavaCracks = false,
        hasAurora = false,
        hasLanterns = true,
        vignetteAlpha = 0.48f,
        vignetteColor = Color(0xFF000208),
        accentBadgeColor = Color(0xFF60A5FA),
        discBackdropGlowAlpha = 0.32f,
    )

    level == 6 -> LevelAtmosphere(
        levelIndex = 6,
        title = "Blood Eclipse",
        isDark = true,
        scariness = 0.90f,
        skyStops = listOf(
            0.0f to Color(0xFF0A0205),
            0.38f to Color(0xFF2D060E),
            0.74f to Color(0xFF680D1B),
            1.0f to Color(0xFFB91C1C),
        ),
        celestialColor = Color(0xFF140407),
        celestialGlow = Color(0xFFEF4444),
        celestialType = CelestialType.BLOOD_ECLIPSE,
        celestialPos = 0.52f to 0.25f,
        cloudColor = Color(0xFF450A0A),
        cloudAlpha = 0.65f,
        mountainFarTop = Color(0xFF1C080C),
        mountainFarBottom = Color(0xFF3B0D14),
        mountainMid = Color(0xFF120407),
        snowCapAlpha = 0.0f,
        hillColor = Color(0xFF140507),
        treeColor = Color(0xFF070203),
        useDeadTrees = true,
        turfTop = Color(0xFF1F090C),
        turfBottom = Color(0xFF090203),
        fencePostColor = Color(0xFF291114),
        fenceRailColor = Color(0xFF451A1F),
        flagColor = Color(0xFFEF4444),
        flagPoleColor = Color(0xFFFCA5A5),
        fogColor = Color(0xFFDC2626),
        fogAlpha = 0.22f,
        hasStars = true,
        hasBats = true,
        hasRain = false,
        hasLightning = true,
        lightningColor = Color(0xFFFCA5A5),
        hasEmbers = true,
        emberColor = Color(0xFFFB923C),
        hasLavaCracks = true,
        hasAurora = false,
        hasLanterns = true,
        vignetteAlpha = 0.56f,
        vignetteColor = Color(0xFF050002),
        accentBadgeColor = Color(0xFFEF4444),
        discBackdropGlowAlpha = 0.36f,
    )

    else -> {
        val altShift = (level - 7) % 2 == 1
        LevelAtmosphere(
            levelIndex = level,
            title = if (altShift) "Phantom Void" else "Abyssal Nightmare",
            isDark = true,
            scariness = 1.0f,
            skyStops = if (altShift) {
                listOf(
                    0.0f to Color(0xFF020108),
                    0.35f to Color(0xFF130529),
                    0.72f to Color(0xFF2E0845),
                    1.0f to Color(0xFF4C0519),
                )
            } else {
                listOf(
                    0.0f to Color(0xFF030106),
                    0.35f to Color(0xFF1A0326),
                    0.74f to Color(0xFF4A0422),
                    1.0f to Color(0xFF701A75),
                )
            },
            celestialColor = Color(0xFF09000E),
            celestialGlow = if (altShift) Color(0xFF2DD4BF) else Color(0xFFE879F9),
            celestialType = CelestialType.ABYSS_EYE,
            celestialPos = 0.50f to 0.24f,
            cloudColor = Color(0xFF1B072B),
            cloudAlpha = 0.72f,
            mountainFarTop = Color(0xFF0D0417),
            mountainFarBottom = Color(0xFF260A36),
            mountainMid = Color(0xFF08020F),
            snowCapAlpha = 0.0f,
            hillColor = Color(0xFF0A0312),
            treeColor = Color(0xFF030106),
            useDeadTrees = true,
            turfTop = Color(0xFF130621),
            turfBottom = Color(0xFF05010A),
            fencePostColor = Color(0xFF1E0F29),
            fenceRailColor = Color(0xFF331845),
            flagColor = Color(0xFFE879F9),
            flagPoleColor = Color(0xFFF5D0FE),
            fogColor = if (altShift) Color(0xFF14B8A6) else Color(0xFFD946EF),
            fogAlpha = 0.20f,
            hasStars = true,
            hasBats = true,
            hasRain = true,
            hasLightning = true,
            lightningColor = if (altShift) Color(0xFF99F6E4) else Color(0xFFF5D0FE),
            hasEmbers = true,
            emberColor = if (altShift) Color(0xFF5EEAD4) else Color(0xFFF43F5E),
            hasLavaCracks = true,
            hasAurora = true,
            hasLanterns = true,
            vignetteAlpha = 0.62f,
            vignetteColor = Color(0xFF000000),
            accentBadgeColor = Color(0xFFD946EF),
            discBackdropGlowAlpha = 0.42f,
        )
    }
}

fun DrawScope.drawAtmosphereSkyAndCelestial(
    atmo: LevelAtmosphere,
    w: Float,
    h: Float,
    elapsed: Float,
    wind: Float,
) {
    // Sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = atmo.skyStops.toTypedArray(),
        )
    )

    // Twinkling night stars
    if (atmo.hasStars) {
        for (i in 0..34) {
            val sx = ((i * 197 + 41) % 100) / 100f * w
            val sy = ((i * 131 + 19) % 58) / 100f * h
            val twinkle = 0.35f + 0.65f * abs(sin(elapsed * (1.2f + (i % 4) * 0.6f) + i * 1.9f))
            val sr = if (i % 5 == 0) 2.8f else 1.7f
            drawCircle(
                color = Color.White.copy(alpha = twinkle * (0.45f + atmo.scariness * 0.4f)),
                radius = sr,
                center = Offset(sx, sy),
            )
        }
    }

    // Spectral aurora waves (Abyssal Nightmare / Phantom Void)
    if (atmo.hasAurora) {
        for (band in 0..1) {
            val baseY = h * (0.16f + band * 0.11f)
            val auroraPath = Path().apply {
                moveTo(0f, baseY)
                var x = 0f
                while (x <= w) {
                    val nx = x / w
                    val yOff = sin(nx * 5.2f + elapsed * 0.9f + band * 2.1f) * h * 0.045f +
                        cos(nx * 9.5f - elapsed * 0.6f) * h * 0.02f
                    lineTo(x, baseY + yOff)
                    x += w / 18f
                }
                lineTo(w, baseY + h * 0.14f)
                lineTo(0f, baseY + h * 0.14f)
                close()
            }
            drawPath(
                path = auroraPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        atmo.celestialGlow.copy(alpha = 0.16f - band * 0.04f),
                        Color.Transparent,
                    ),
                    startY = baseY - h * 0.05f,
                    endY = baseY + h * 0.14f,
                ),
            )
        }
    }

    // Celestial body (Sun, Sunset, Crescent Moon, Full Moon, Blood Eclipse, Abyssal Eye)
    val cCenter = Offset(w * atmo.celestialPos.first, h * atmo.celestialPos.second)
    val bodyR = minOf(w, h) * 0.058f
    val haloR = w.coerceAtLeast(h) * 0.27f

    when (atmo.celestialType) {
        CelestialType.SUN, CelestialType.SUNSET_SUN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        atmo.celestialGlow.copy(alpha = 0.56f),
                        atmo.celestialGlow.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = cCenter,
                    radius = haloR,
                ),
                center = cCenter,
                radius = haloR,
            )
            drawCircle(
                color = atmo.celestialColor,
                radius = if (atmo.celestialType == CelestialType.SUNSET_SUN) bodyR * 1.45f else bodyR,
                center = cCenter,
            )
        }

        CelestialType.CRESCENT_MOON -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmo.celestialGlow.copy(alpha = 0.34f), Color.Transparent),
                    center = cCenter,
                    radius = haloR * 0.72f,
                ),
                center = cCenter,
                radius = haloR * 0.72f,
            )
            drawCircle(color = atmo.celestialColor, radius = bodyR * 0.95f, center = cCenter)
            drawCircle(
                color = atmo.skyStops[1].second,
                radius = bodyR * 0.86f,
                center = Offset(cCenter.x + bodyR * 0.38f, cCenter.y - bodyR * 0.20f),
            )
        }

        CelestialType.FULL_MOON, CelestialType.STORM_OBSCURED -> {
            val glowAlpha = if (atmo.celestialType == CelestialType.FULL_MOON) 0.40f else 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmo.celestialGlow.copy(alpha = glowAlpha), Color.Transparent),
                    center = cCenter,
                    radius = haloR * 0.85f,
                ),
                center = cCenter,
                radius = haloR * 0.85f,
            )
            drawCircle(color = atmo.celestialColor, radius = bodyR * 1.15f, center = cCenter)
            // Subtle moon craters
            drawCircle(Color(0xFF94A3B8).copy(alpha = 0.28f), bodyR * 0.22f, Offset(cCenter.x - bodyR * 0.3f, cCenter.y - bodyR * 0.2f))
            drawCircle(Color(0xFF94A3B8).copy(alpha = 0.22f), bodyR * 0.16f, Offset(cCenter.x + bodyR * 0.28f, cCenter.y + bodyR * 0.22f))
            drawCircle(Color(0xFF94A3B8).copy(alpha = 0.20f), bodyR * 0.12f, Offset(cCenter.x + bodyR * 0.1f, cCenter.y - bodyR * 0.4f))
        }

        CelestialType.BLOOD_ECLIPSE -> {
            val pulse = 1.0f + sin(elapsed * 2.2f) * 0.08f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        atmo.celestialGlow.copy(alpha = 0.62f),
                        atmo.celestialGlow.copy(alpha = 0.20f),
                        Color.Transparent,
                    ),
                    center = cCenter,
                    radius = haloR * 0.98f * pulse,
                ),
                center = cCenter,
                radius = haloR * 0.98f * pulse,
            )
            // Blazing corona rim
            drawCircle(color = Color(0xFFFCA5A5).copy(alpha = 0.88f), radius = bodyR * 1.38f, center = cCenter)
            drawCircle(color = Color(0xFFDC2626), radius = bodyR * 1.30f, center = cCenter)
            // Dark eclipse core
            drawCircle(color = atmo.celestialColor, radius = bodyR * 1.16f, center = cCenter)
        }

        CelestialType.ABYSS_EYE -> {
            val pulse = 1.0f + sin(elapsed * 3.1f) * 0.10f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        atmo.celestialGlow.copy(alpha = 0.54f),
                        Color(0xFFDC2626).copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    center = cCenter,
                    radius = haloR * 1.05f * pulse,
                ),
                center = cCenter,
                radius = haloR * 1.05f * pulse,
            )
            drawCircle(color = atmo.celestialGlow.copy(alpha = 0.9f), radius = bodyR * 1.44f, center = cCenter, style = Stroke(width = 4f))
            drawCircle(color = Color(0xFF4C0519).copy(alpha = 0.9f), radius = bodyR * 1.24f, center = cCenter)
            // Glowing vertical slit iris
            val swayX = sin(elapsed * 0.9f) * bodyR * 0.24f
            drawOval(
                color = atmo.celestialGlow.copy(alpha = 0.72f),
                topLeft = Offset(cCenter.x + swayX - bodyR * 0.16f, cCenter.y - bodyR * 0.88f),
                size = Size(bodyR * 0.32f, bodyR * 1.76f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(cCenter.x + swayX - bodyR * 0.06f, cCenter.y - bodyR * 0.62f),
                size = Size(bodyR * 0.12f, bodyR * 1.24f),
            )
        }
    }

    // Periodic dramatic lightning bolts on Storm / Blood Eclipse / Abyss levels
    if (atmo.hasLightning) {
        val cycleSec = if (atmo.scariness >= 0.95f) 4.2f else 5.8f
        val phase = elapsed % cycleSec
        if (phase < 0.26f) {
            val flashAlpha = when {
                phase < 0.07f -> 0.42f
                phase < 0.13f -> 0.08f
                else -> (1f - (phase - 0.13f) / 0.13f) * 0.32f
            }
            drawRect(atmo.lightningColor.copy(alpha = flashAlpha * 0.45f))
            val seed = (elapsed / cycleSec).toInt()
            val startX = w * (0.18f + ((seed * 37) % 64) / 100f)
            val boltPath = Path().apply {
                moveTo(startX, 0f)
                var bx = startX
                var by = 0f
                val steps = 7
                for (s in 1..steps) {
                    val dir = if ((s + seed) % 2 == 0) 1f else -1f
                    bx += dir * w * (0.025f + ((s * 17 + seed) % 4) * 0.01f)
                    by = h * (0.62f * s / steps)
                    lineTo(bx, by)
                }
            }
            drawPath(boltPath, atmo.lightningColor.copy(alpha = flashAlpha * 1.4f), style = Stroke(width = 12f, cap = StrokeCap.Round))
            drawPath(boltPath, Color.White.copy(alpha = (flashAlpha * 2.2f).coerceAtMost(0.95f)), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
        }
    }

    // Clouds (tinted & heavier in darker levels)
    val cloudSpeed = (0.008f + wind * 0.022f) * (1f + atmo.scariness * 0.8f)
    val specs = listOf(
        Triple(0.12f, 0.16f, 1.0f),
        Triple(0.46f, 0.12f, 0.90f),
        Triple(0.76f, 0.28f, 1.18f),
        Triple(0.28f, 0.31f, 0.78f),
    )
    specs.forEachIndexed { idx, (startX, yFrac, sc) ->
        val raw = (startX + elapsed * cloudSpeed * (0.7f + idx * 0.18f)) % 1.34f
        val x = ((if (raw < 0f) raw + 1.34f else raw) - 0.17f) * w
        val y = yFrac * h
        val r = minOf(w, h) * 0.052f * sc * (1f + atmo.scariness * 0.25f)
        val c = atmo.cloudColor
        drawCircle(c.copy(alpha = atmo.cloudAlpha * 0.86f), r * 0.85f, Offset(x - r * 0.9f, y + r * 0.15f))
        drawCircle(c.copy(alpha = atmo.cloudAlpha), r * 1.1f, Offset(x, y - r * 0.15f))
        drawCircle(c.copy(alpha = atmo.cloudAlpha * 0.92f), r * 0.92f, Offset(x + r * 0.95f, y + r * 0.1f))
        drawRoundRect(
            color = c.copy(alpha = atmo.cloudAlpha * 0.88f),
            topLeft = Offset(x - r * 1.5f, y + r * 0.02f),
            size = Size(r * 3.0f, r * 0.92f),
            cornerRadius = CornerRadius(r * 0.45f, r * 0.45f),
        )
    }

    // Swooping dark bat/crow silhouettes (Levels 4+)
    if (atmo.hasBats) {
        val count = if (atmo.scariness >= 0.9f) 5 else 3
        for (i in 0 until count) {
            val spd = 0.08f + (i % 3) * 0.03f
            val dir = if (i % 2 == 0) 1f else -1f
            val rawX = ((elapsed * spd * dir + i * 0.31f) % 1.3f)
            val bx = ((if (rawX < 0f) rawX + 1.3f else rawX) - 0.15f) * w
            val by = h * (0.18f + (i % 3) * 0.11f) + sin(elapsed * 2.6f + i * 2.2f) * h * 0.025f
            val wing = sin(elapsed * 11f + i * 1.7f) * 9f
            val span = 14f + (i % 2) * 5f
            val batPath = Path().apply {
                moveTo(bx - span, by - wing)
                quadraticTo(bx - span * 0.45f, by - 6f - wing * 0.3f, bx, by)
                quadraticTo(bx + span * 0.45f, by - 6f - wing * 0.3f, bx + span, by - wing)
                quadraticTo(bx + span * 0.35f, by + 4f, bx, by + 3f)
                quadraticTo(bx - span * 0.35f, by + 4f, bx - span, by - wing)
                close()
            }
            drawPath(batPath, Color(0xFF06040A).copy(alpha = 0.85f))
        }
    }
}

fun DrawScope.drawAtmosphereTerrain(
    atmo: LevelAtmosphere,
    w: Float,
    h: Float,
    elapsed: Float,
    wind: Float,
) {
    // Distant mountain ridge (more jagged in scarier levels)
    val farPath = Path().apply {
        moveTo(0f, h * 0.80f)
        if (atmo.scariness >= 0.7f) {
            // Craggy gothic/volcanic spires
            lineTo(w * 0.11f, h * 0.50f)
            lineTo(w * 0.20f, h * 0.68f)
            lineTo(w * 0.33f, h * 0.46f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.59f, h * 0.43f)
            lineTo(w * 0.72f, h * 0.66f)
            lineTo(w * 0.86f, h * 0.48f)
            lineTo(w, h * 0.66f)
        } else {
            lineTo(w * 0.14f, h * 0.54f)
            lineTo(w * 0.30f, h * 0.67f)
            lineTo(w * 0.48f, h * 0.49f)
            lineTo(w * 0.67f, h * 0.64f)
            lineTo(w * 0.84f, h * 0.52f)
            lineTo(w, h * 0.69f)
        }
        lineTo(w, h * 0.86f)
        lineTo(0f, h * 0.86f)
        close()
    }
    drawPath(
        path = farPath,
        brush = Brush.verticalGradient(
            listOf(atmo.mountainFarTop.copy(alpha = 0.92f), atmo.mountainFarBottom),
            startY = h * 0.44f,
            endY = h * 0.84f,
        ),
    )

    // Glowing magma fissures on Blood Eclipse / Abyss peaks
    if (atmo.hasLavaCracks) {
        val pulse = 0.55f + 0.45f * sin(elapsed * 3.5f)
        val crackColor = atmo.emberColor.copy(alpha = 0.55f * pulse)
        drawLine(crackColor, Offset(w * 0.33f, h * 0.54f), Offset(w * 0.37f, h * 0.72f), strokeWidth = 2.6f, cap = StrokeCap.Round)
        drawLine(crackColor, Offset(w * 0.59f, h * 0.50f), Offset(w * 0.56f, h * 0.70f), strokeWidth = 3.0f, cap = StrokeCap.Round)
        drawLine(crackColor, Offset(w * 0.86f, h * 0.55f), Offset(w * 0.82f, h * 0.71f), strokeWidth = 2.4f, cap = StrokeCap.Round)
    }

    // Snow caps on daylight/dusk peaks
    if (atmo.snowCapAlpha > 0.01f) {
        val snow1 = Path().apply {
            moveTo(w * 0.48f, h * 0.49f)
            lineTo(w * 0.42f, h * 0.55f)
            lineTo(w * 0.46f, h * 0.535f)
            lineTo(w * 0.49f, h * 0.555f)
            lineTo(w * 0.535f, h * 0.538f)
            close()
        }
        drawPath(snow1, Color.White.copy(alpha = atmo.snowCapAlpha))
        val snow2 = Path().apply {
            moveTo(w * 0.84f, h * 0.52f)
            lineTo(w * 0.79f, h * 0.57f)
            lineTo(w * 0.835f, h * 0.56f)
            lineTo(w * 0.885f, h * 0.572f)
            close()
        }
        drawPath(snow2, Color.White.copy(alpha = atmo.snowCapAlpha * 0.85f))
    }

    // Mid mountain range
    val midPath = Path().apply {
        moveTo(0f, h * 0.82f)
        lineTo(w * 0.08f, h * 0.68f)
        lineTo(w * 0.24f, h * 0.63f)
        lineTo(w * 0.41f, h * 0.72f)
        lineTo(w * 0.61f, h * 0.61f)
        lineTo(w * 0.78f, h * 0.70f)
        lineTo(w * 0.94f, h * 0.62f)
        lineTo(w, h * 0.68f)
        lineTo(w, h * 0.90f)
        lineTo(0f, h * 0.90f)
        close()
    }
    drawPath(midPath, atmo.mountainMid.copy(alpha = 0.78f))

    // Rolling hills
    val hill1 = Path().apply {
        moveTo(0f, h * 0.82f)
        quadraticTo(w * 0.28f, h * 0.71f, w * 0.58f, h * 0.81f)
        quadraticTo(w * 0.82f, h * 0.74f, w, h * 0.80f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(hill1, atmo.hillColor)

    // Trees (pines on calm levels, gnarled bare dead trees on spooky levels)
    val treePositions = listOf(0.08f, 0.13f, 0.20f, 0.34f, 0.42f, 0.66f, 0.73f, 0.80f, 0.89f)
    val treeBaseH = minOf(w, h) * 0.058f
    for ((idx, txFrac) in treePositions.withIndex()) {
        val tx = txFrac * w
        val ty = h * (0.768f + sin(txFrac * 9f) * 0.018f)
        val th = treeBaseH * (0.85f + (idx % 3) * 0.20f)
        if (atmo.useDeadTrees && idx % 2 == 0) {
            // Spooky gnarled bare tree silhouette
            drawLine(atmo.treeColor, Offset(tx, ty), Offset(tx + (if (idx % 4 == 0) 4f else -4f), ty - th * 1.15f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(atmo.treeColor, Offset(tx + 1f, ty - th * 0.58f), Offset(tx - th * 0.42f, ty - th * 0.96f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(atmo.treeColor, Offset(tx + 1f, ty - th * 0.72f), Offset(tx + th * 0.38f, ty - th * 1.08f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawLine(atmo.treeColor, Offset(tx - th * 0.25f, ty - th * 0.80f), Offset(tx - th * 0.18f, ty - th * 1.06f), strokeWidth = 2f, cap = StrokeCap.Round)
        } else {
            val tw = th * 0.46f
            val pine = Path().apply {
                moveTo(tx, ty - th)
                lineTo(tx - tw, ty)
                lineTo(tx + tw, ty)
                close()
            }
            drawPath(pine, atmo.treeColor.copy(alpha = 0.88f))
        }
    }

    // Drifting ground mist/fog banks
    if (atmo.fogAlpha > 0.01f) {
        for (i in 0..4) {
            val drift = sin(elapsed * (0.35f + i * 0.1f) + i * 1.7f) * w * 0.09f
            val fx = w * (0.12f + i * 0.20f) + drift
            val fy = h * (0.76f + (i % 2) * 0.05f)
            val fr = minOf(w, h) * 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmo.fogColor.copy(alpha = atmo.fogAlpha), Color.Transparent),
                    center = Offset(fx, fy),
                    radius = fr,
                ),
                center = Offset(fx, fy),
                radius = fr,
            )
        }
    }

    // Foreground turf meadow
    val turfPath = Path().apply {
        moveTo(0f, h * 0.855f)
        quadraticTo(w * 0.5f, h * 0.815f, w, h * 0.855f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        path = turfPath,
        brush = Brush.verticalGradient(
            listOf(atmo.turfTop, atmo.turfBottom),
            startY = h * 0.82f,
            endY = h,
        ),
    )

    // Subtle mowing stripe
    val stripePath = Path().apply {
        moveTo(0f, h * 0.905f)
        quadraticTo(w * 0.5f, h * 0.865f, w, h * 0.905f)
        lineTo(w, h * 0.935f)
        quadraticTo(w * 0.5f, h * 0.895f, 0f, h * 0.935f)
        close()
    }
    drawPath(stripePath, Color.White.copy(alpha = if (atmo.isDark) 0.04f else 0.11f))

    // Fence posts & rails
    val fenceRailY1 = h * 0.842f
    val fenceRailY2 = h * 0.858f
    drawLine(atmo.fenceRailColor.copy(alpha = 0.84f), Offset(w * 0.10f, fenceRailY1), Offset(w * 0.90f, fenceRailY1), strokeWidth = 5f)
    drawLine(atmo.fenceRailColor.copy(alpha = 0.72f), Offset(w * 0.10f, fenceRailY2), Offset(w * 0.90f, fenceRailY2), strokeWidth = 4f)
    for (i in 0..6) {
        val fx = w * (0.14f + i * 0.12f)
        drawRoundRect(
            color = atmo.fencePostColor,
            topLeft = Offset(fx - 4f, h * 0.828f),
            size = Size(8f, h * 0.048f),
            cornerRadius = CornerRadius(3f, 3f),
        )
        // Warm/eerie glowing fence lanterns on dark levels
        if (atmo.hasLanterns && (i == 1 || i == 5)) {
            val flicker = 0.82f + 0.18f * sin(elapsed * 7f + i * 2f)
            val lanternGlowColor = when {
                atmo.hasLavaCracks -> atmo.emberColor
                atmo.levelIndex == 3 -> Color(0xFFA78BFA)
                else -> Color(0xFFFBBF24)
            }
            val ly = h * 0.822f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lanternGlowColor.copy(alpha = 0.55f * flicker), Color.Transparent),
                    center = Offset(fx, ly),
                    radius = 38f,
                ),
                center = Offset(fx, ly),
                radius = 38f,
            )
            drawCircle(Color.White.copy(alpha = 0.9f), radius = 4.5f, center = Offset(fx, ly))
        }
    }

    // Center wind pennant
    val poleX = w * 0.5f
    val poleTopY = h * 0.755f
    drawLine(atmo.flagPoleColor, Offset(poleX, h * 0.84f), Offset(poleX, poleTopY), strokeWidth = 4f)
    val dir = if (wind >= 0f) 1f else -1f
    val flagLen = (minOf(w, h) * (0.042f + abs(wind) * 0.048f)) * dir
    val wave = sin(elapsed * (6f + abs(wind) * 10f)) * 7f
    val flag = Path().apply {
        moveTo(poleX, poleTopY)
        lineTo(poleX + flagLen, poleTopY + 11f + wave)
        lineTo(poleX, poleTopY + 23f)
        close()
    }
    drawPath(flag, atmo.flagColor)
    drawCircle(Color(0xFFFFD166), radius = 4.5f, center = Offset(poleX, poleTopY))
}

fun DrawScope.drawAtmosphereWeatherAndVignette(
    atmo: LevelAtmosphere,
    w: Float,
    h: Float,
    elapsed: Float,
    wind: Float,
) {
    // Rising glowing embers / eerie phantom spores
    if (atmo.hasEmbers) {
        for (i in 0..15) {
            val rawY = 1f - ((elapsed * (0.08f + (i % 4) * 0.025f) + i * 0.13f) % 1.0f)
            val ex = ((i * 73 % 96) / 100f + 0.02f) * w + sin(elapsed * 2.1f + i * 1.4f) * 18f
            val ey = rawY * h
            val alpha = (sin(rawY * PI.toFloat()) * 0.75f).coerceIn(0f, 0.75f)
            val r = 2.2f + (i % 3) * 1.1f
            drawCircle(
                color = atmo.emberColor.copy(alpha = alpha),
                radius = r,
                center = Offset(ex, ey),
            )
        }
    }

    // Slanted driving storm rain streaks
    if (atmo.hasRain) {
        val slant = 28f + wind * 32f
        val lenY = 44f
        for (i in 0..24) {
            val prog = (elapsed * (1.8f + (i % 4) * 0.25f) + i * 0.19f) % 1.15f
            val rx = (((i * 47 + 11) % 100) / 100f * w + prog * slant * 6f) % w
            val ry = (prog - 0.1f) * h
            drawLine(
                color = Color(0xFFBAE6FD).copy(alpha = 0.22f + atmo.scariness * 0.12f),
                start = Offset(rx, ry),
                end = Offset(rx + slant * 0.45f, ry + lenY),
                strokeWidth = 2f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Atmospheric dark edge vignette to escalate dread while leaving center sky crisp
    if (atmo.vignetteAlpha > 0.01f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, atmo.vignetteColor.copy(alpha = atmo.vignetteAlpha)),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = maxOf(w, h) * 0.66f,
            )
        )
    }
}
