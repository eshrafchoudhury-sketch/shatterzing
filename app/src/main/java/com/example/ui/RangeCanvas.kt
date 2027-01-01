package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.ClayDisc
import com.example.game.DiscKind
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.LaserBeamEffect
import com.example.game.ReticleStyle
import com.example.game.SabotageType
import com.example.game.ShardParticle
import com.example.game.WeaponSkin
import com.example.game.WeaponTier
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.HeartRed
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.LaserCyanGlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RangeCanvas(
    state: GameUiState,
    onShootTap: (normX: Float, normY: Float) -> Boolean,
    onHoverMove: (normX: Float, normY: Float) -> Unit,
    onAspectRatioChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.frameTick) {
        elapsedSec += 0.016f
    }

    val fredokaTypeface = remember {
        ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.DEFAULT_BOLD
    }
    val strokePaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            color = android.graphics.Color.argb(235, 15, 23, 42)
        }
    }
    val fillPaint = remember(fredokaTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(fredokaTypeface, Typeface.BOLD)
            style = Paint.Style.FILL
        }
    }

    val arenaDesc = "Clay disc shooting range arena"

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = arenaDesc }
            .onSizeChanged { sz ->
                if (sz.height > 0) {
                    onAspectRatioChanged(sz.width.toFloat() / sz.height.toFloat())
                }
            }
            .pointerInput(state.phase) {
                if (state.phase != GamePhase.PLAYING) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        val pos = change.position
                        val nx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        if (event.type == PointerEventType.Move || event.type == PointerEventType.Enter) {
                            onHoverMove(nx, ny)
                        }
                    }
                }
            }
            .pointerInput(state.phase) {
                if (state.phase != GamePhase.PLAYING) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val nx = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val ny = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val hit = onShootTap(nx, ny)
                    haptics.performHapticFeedback(
                        if (hit) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
                    )
                    down.consume()
                }
            }
    ) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        // Screen shake micro offset
        val shakePx = state.screenShake * 10f
        val shakeX = if (shakePx > 0.2f) sin(elapsedSec * 90f) * shakePx else 0f
        val shakeY = if (shakePx > 0.2f) cos(elapsedSec * 110f) * shakePx * 0.6f else 0f

        val atmo = atmosphereForLevel(if (state.phase == GamePhase.LOBBY) 1 else state.level)

        withTransform({
            translate(left = shakeX, top = shakeY)
        }) {
            // 1–3. Dynamic sky gradient, stars, aurora, sun/moon/eclipse, lightning, clouds & bats
            drawAtmosphereSkyAndCelestial(atmo, w, h, elapsedSec, state.windForce)

            // 4. Subtle wind streaks when wind is blowing
            if (abs(state.windForce) > 0.15f && state.phase == GamePhase.PLAYING) {
                drawWindStreaks(w, h, elapsedSec, state.windForce)
            }

            // 5–7. Escalating mountains, lava cracks, dead trees, mist, lanterns, turf & pennant
            drawAtmosphereTerrain(atmo, w, h, elapsedSec, state.windForce)

            // 8. Flying Clay Discs + motion trails (with subtle readability halo on dark levels)
            for (disc in state.discs) {
                drawClayDisc(disc, w, h, elapsedSec, atmo.discBackdropGlowAlpha)
            }

            // 9. Laser / Shotgun tracer beams styled by equipped WeaponSkin
            for (beam in state.beams) {
                drawBeam(beam, w, h, state.equippedSkin)
            }

            // 10. Shatter shards, smoke puffs & coin drops
            for (p in state.particles) {
                drawParticle(p, w, h)
            }

            // 11. Left & Right Trap-House Mechanical Launchers
            drawLauncher(
                x = w * 0.055f,
                y = h * 0.885f,
                scale = minOf(w, h) * 0.0022f,
                isLeft = true,
                recoil = state.leftLauncherRecoil,
            )
            drawLauncher(
                x = w * 0.945f,
                y = h * 0.885f,
                scale = minOf(w, h) * 0.0022f,
                isLeft = false,
                recoil = state.rightLauncherRecoil,
            )

            // 12. Floating Score Popups
            for (popup in state.popups) {
                val p = (popup.ageSec / popup.maxAgeSec).coerceIn(0f, 1f)
                val alpha = (1f - p * p).coerceIn(0f, 1f)
                val popScale = if (p < 0.18f) 0.72f + (p / 0.18f) * 0.42f else 1.14f - (p - 0.18f) * 0.22f
                val mainSize = (minOf(w, h) * 0.055f * popup.scale * popScale).coerceIn(24f, 68f)
                val px = popup.x * w
                val py = popup.y * h

                strokePaint.textSize = mainSize
                strokePaint.strokeWidth = mainSize * 0.18f
                strokePaint.alpha = (alpha * 225).toInt()
                fillPaint.textSize = mainSize
                fillPaint.color = popup.color.copy(alpha = alpha).toArgb()

                drawContext.canvas.nativeCanvas.drawText(popup.text, px, py, strokePaint)
                drawContext.canvas.nativeCanvas.drawText(popup.text, px, py, fillPaint)

                if (!popup.subText.isNullOrBlank()) {
                    val subSize = mainSize * 0.46f
                    strokePaint.textSize = subSize
                    strokePaint.strokeWidth = subSize * 0.2f
                    fillPaint.textSize = subSize
                    fillPaint.color = GoldCoin.copy(alpha = alpha).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(popup.subText, px, py + subSize * 1.18f, strokePaint)
                    drawContext.canvas.nativeCanvas.drawText(popup.subText, px, py + subSize * 1.18f, fillPaint)
                }
            }

            // 13. Custom Weapon Crosshair styled by equipped ReticleStyle
            if (state.phase == GamePhase.PLAYING && state.crosshairVisible) {
                drawCrosshair(
                    cx = state.crosshairX * w,
                    cy = state.crosshairY * h,
                    baseRadius = minOf(w, h) * 0.045f,
                    weapon = state.equippedWeapon,
                    reticleStyle = state.equippedReticle,
                    recoil = state.crosshairRecoil,
                    reloadFraction = state.reloadFraction,
                )
            }
        }

        // 13b. Atmospheric rain, rising embers, and dark vignette framing
        drawAtmosphereWeatherAndVignette(atmo, w, h, elapsedSec, state.windForce)

        // 14. Opponent Sabotage Smoke Cloud overlay
        if (state.activeSabotage == SabotageType.SMOKE_CLOUD && state.sabotageTimeLeftSec > 0f) {
            val smokeAlpha = (state.sabotageTimeLeftSec / 1.0f).coerceIn(0f, 0.85f)
            for (i in 0..8) {
                val sx = ((0.14f + i * 0.11f) + sin(elapsedSec * 1.4f + i * 1.3f) * 0.08f) * w
                val sy = (0.30f + (i % 3) * 0.17f + cos(elapsedSec * 1.1f + i) * 0.06f) * h
                val sr = minOf(w, h) * (0.14f + (i % 2) * 0.06f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF1F2937).copy(alpha = smokeAlpha * 0.78f), Color.Transparent),
                        center = Offset(sx, sy),
                        radius = sr,
                    ),
                    center = Offset(sx, sy),
                    radius = sr,
                )
            }
        }

        // 15. Fever Mode glowing screen border
        if (state.phase == GamePhase.PLAYING && state.isFeverActive) {
            val pulse = 0.55f + 0.45f * sin(elapsedSec * 9f)
            val borderW = (10f + pulse * 8f)
            drawRect(
                color = GoldCoin.copy(alpha = 0.55f + pulse * 0.35f),
                style = Stroke(width = borderW),
            )
            drawRect(
                color = Color(0xFFEA580C).copy(alpha = 0.35f * pulse),
                style = Stroke(width = borderW * 2.2f),
            )
        }

        // 16. Red vignette flash on missed disc or bomb hit
        if (state.missFlashAlpha > 0.01f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, HeartRed.copy(alpha = state.missFlashAlpha * 0.58f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.68f,
                )
            )
        }
    }
}

private fun DrawScope.drawWindStreaks(w: Float, h: Float, elapsed: Float, wind: Float) {
    val alpha = (abs(wind) * 0.42f).coerceIn(0.08f, 0.32f)
    val dir = if (wind >= 0f) 1f else -1f
    val len = minOf(w, h) * (0.09f + abs(wind) * 0.08f)
    for (i in 0..7) {
        val y = h * (0.14f + i * 0.082f)
        val rawX = ((elapsed * (0.28f + abs(wind) * 0.45f) * dir + i * 0.27f) % 1.2f)
        val x = (if (rawX < 0f) rawX + 1.2f else rawX - 0.1f) * w
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = Offset(x, y),
            end = Offset(x + len * dir, y + sin(elapsed * 2f + i) * 6f),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawClayDisc(
    disc: ClayDisc,
    w: Float,
    h: Float,
    elapsed: Float,
    backdropGlowAlpha: Float = 0f,
) {
    val cx = disc.x * w
    val cy = disc.y * h
    val r = disc.radiusNorm * h

    // Motion trail arc
    if (disc.trail.size >= 2) {
        for (i in 1 until disc.trail.size) {
            val t = i.toFloat() / disc.trail.size
            val p1 = Offset(disc.trail[i - 1].first * w, disc.trail[i - 1].second * h)
            val p2 = Offset(disc.trail[i].first * w, disc.trail[i].second * h)
            drawLine(
                color = (if (disc.kind == DiscKind.GOLD) GoldCoin else Color.White).copy(alpha = t * 0.42f),
                start = p1,
                end = p2,
                strokeWidth = r * 0.24f * t,
                cap = StrokeCap.Round,
            )
        }
    }

    // Gold / Sabotage / Bomb shimmer auras
    when (disc.kind) {
        DiscKind.GOLD -> {
            val pulse = 1.18f + sin(elapsed * 12f + disc.id) * 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(GoldCoin.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.65f * pulse,
                ),
                center = Offset(cx, cy),
                radius = r * 1.65f * pulse,
            )
        }
        DiscKind.SABOTAGE -> {
            val pulse = 1.15f + sin(elapsed * 14f + disc.id) * 0.16f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFA855F7).copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.65f * pulse,
                ),
                center = Offset(cx, cy),
                radius = r * 1.65f * pulse,
            )
        }
        DiscKind.BOMB -> {
            val pulse = 1.0f + sin(elapsed * 18f + disc.id) * 0.22f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(HeartRed.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.45f * pulse,
                ),
                center = Offset(cx, cy),
                radius = r * 1.45f * pulse,
            )
        }
        else -> {
            if (backdropGlowAlpha > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(disc.kind.rimColor.copy(alpha = backdropGlowAlpha), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r * 1.48f,
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.48f,
                )
            }
        }
    }

    // Soft drop shadow behind disc for sky contrast
    val rx = r * 1.05f
    val ry = r * disc.tiltAspect
    rotate(degrees = disc.rotationRad * (180f / PI.toFloat()), pivot = Offset(cx, cy)) {
        // Depth bevel underneath
        drawOval(
            color = Color(0xFF0F172A).copy(alpha = 0.35f),
            topLeft = Offset(cx - rx, cy - ry + r * 0.16f),
            size = Size(rx * 2f, ry * 2f),
        )
        // Outer body
        drawOval(
            color = disc.kind.primaryColor,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
        )
        // Crisp rim
        drawOval(
            color = disc.kind.rimColor,
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = (r * 0.13f).coerceAtLeast(2.2f)),
        )

        when (disc.kind) {
            DiscKind.BOMB -> {
                // Pulsing red danger fuse ring + hazard X
                val warnPulse = 0.65f + 0.35f * sin(elapsed * 22f + disc.id)
                drawCircle(
                    color = HeartRed.copy(alpha = warnPulse),
                    radius = r * 0.38f,
                    center = Offset(cx, cy),
                )
                drawLine(Color.White, Offset(cx - r * 0.36f, cy - r * 0.24f), Offset(cx + r * 0.36f, cy + r * 0.24f), 3.6f, StrokeCap.Round)
                drawLine(Color.White, Offset(cx + r * 0.36f, cy - r * 0.24f), Offset(cx - r * 0.36f, cy + r * 0.24f), 3.6f, StrokeCap.Round)
            }
            DiscKind.SABOTAGE -> {
                // Purple lightning bolt emblem
                val bolt = Path().apply {
                    moveTo(cx + r * 0.10f, cy - r * 0.45f)
                    lineTo(cx - r * 0.28f, cy + r * 0.04f)
                    lineTo(cx + r * 0.02f, cy + r * 0.04f)
                    lineTo(cx - r * 0.10f, cy + r * 0.45f)
                    lineTo(cx + r * 0.30f, cy - r * 0.05f)
                    lineTo(cx, cy - r * 0.05f)
                    close()
                }
                drawPath(bolt, Color(0xFFFEF08A))
            }
            else -> {
                // Inner bullseye ring
                drawOval(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = Offset(cx - rx * 0.56f, cy - ry * 0.56f),
                    size = Size(rx * 1.12f, ry * 1.12f),
                    style = Stroke(width = (r * 0.09f).coerceAtLeast(1.8f)),
                )
                // Center dot
                drawOval(
                    color = if (disc.kind == DiscKind.GOLD) Color.White else disc.kind.rimColor,
                    topLeft = Offset(cx - rx * 0.18f, cy - ry * 0.18f),
                    size = Size(rx * 0.36f, ry * 0.36f),
                )
                // Glossy specular shine arc
                drawOval(
                    color = Color.White.copy(alpha = 0.45f),
                    topLeft = Offset(cx - rx * 0.58f, cy - ry * 0.66f),
                    size = Size(rx * 0.72f, ry * 0.30f),
                )
            }
        }
    }

    // Flickering fuse spark right above Bomb disc (upright in world space)
    if (disc.kind == DiscKind.BOMB) {
        val sparkPulse = 1f + sin(elapsed * 30f + disc.id) * 0.4f
        drawLine(Color(0xFFD6D3D1), Offset(cx, cy - r * 0.62f), Offset(cx + r * 0.16f, cy - r * 1.0f), 3.2f, StrokeCap.Round)
        drawCircle(GoldCoin, radius = (r * 0.22f * sparkPulse).coerceAtLeast(4f), center = Offset(cx + r * 0.16f, cy - r * 1.0f))
        drawCircle(HeartRed, radius = (r * 0.11f * sparkPulse).coerceAtLeast(2.5f), center = Offset(cx + r * 0.16f, cy - r * 1.0f))
    }
}

private fun DrawScope.drawLauncher(x: Float, y: Float, scale: Float, isLeft: Boolean, recoil: Float) {
    val dir = if (isLeft) 1f else -1f
    val kick = recoil * 12f * scale
    val baseW = 46f * scale
    val baseH = 26f * scale

    // Steel launch arm angled upward toward center sky
    rotate(degrees = if (isLeft) -38f else 38f, pivot = Offset(x, y - baseH * 0.5f)) {
        val chuteLen = 52f * scale - kick * 0.6f
        val chuteLeft = if (isLeft) x else x - chuteLen
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(chuteLeft, y - baseH * 0.95f),
            size = Size(chuteLen, 14f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale),
        )
        drawRoundRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(chuteLeft + 4f * scale, y - baseH * 0.85f),
            size = Size((chuteLen - 8f * scale).coerceAtLeast(4f), 4f * scale),
            cornerRadius = CornerRadius(2f * scale, 2f * scale),
        )
    }

    // Muzzle puff ring during kick
    if (recoil > 0.2f) {
        drawCircle(
            color = Color.White.copy(alpha = recoil * 0.65f),
            radius = 20f * scale * (1.2f - recoil * 0.35f),
            center = Offset(x + dir * 24f * scale, y - 34f * scale),
        )
    }

    // Concrete/wood trap-house box
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(x - baseW * 0.5f, y - baseH * 0.35f),
        size = Size(baseW, baseH),
        cornerRadius = CornerRadius(6f * scale, 6f * scale),
    )
    // Bright orange hazard stripe
    drawRoundRect(
        color = Color(0xFFEA580C),
        topLeft = Offset(x - baseW * 0.44f, y - baseH * 0.10f),
        size = Size(baseW * 0.88f, 6f * scale),
        cornerRadius = CornerRadius(3f * scale, 3f * scale),
    )
}

private fun DrawScope.drawBeam(beam: LaserBeamEffect, w: Float, h: Float, skin: WeaponSkin) {
    val p = (beam.ageSec / beam.maxAgeSec).coerceIn(0f, 1f)
    val alpha = 1f - p
    val end = Offset(beam.endX * w, beam.endY * h)
    val start = Offset(beam.startX * w, beam.startY * h)
    val primary = if (skin == WeaponSkin.CLASSIC && beam.isShotgun) GoldCoin else skin.primaryColor
    val glow = if (skin == WeaponSkin.CLASSIC && !beam.isShotgun) LaserCyanGlow else skin.glowColor

    if (beam.isShotgun) {
        // Blast spread ring & pellet streaks
        val r = minOf(w, h) * (0.04f + p * 0.065f)
        drawCircle(
            color = primary.copy(alpha = alpha * 0.85f),
            radius = r,
            center = end,
            style = Stroke(width = 6f * alpha),
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.48f),
            radius = r * 0.45f,
            center = end,
        )
        for (i in 0..5) {
            val a = i * (PI.toFloat() / 3f) + 0.3f
            drawLine(
                color = glow.copy(alpha = alpha),
                start = Offset(end.x + cos(a) * r * 0.25f, end.y + sin(a) * r * 0.25f),
                end = Offset(end.x + cos(a) * r * 1.15f, end.y + sin(a) * r * 1.15f),
                strokeWidth = 3f,
                cap = StrokeCap.Round,
            )
        }
    } else {
        // Laser beam outer glow + crisp hot core
        drawLine(
            color = glow.copy(alpha = alpha * 0.55f),
            start = start,
            end = end,
            strokeWidth = 18f * alpha,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = primary.copy(alpha = alpha * 0.92f),
            start = start,
            end = end,
            strokeWidth = 8f * alpha,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White.copy(alpha = alpha),
            start = start,
            end = end,
            strokeWidth = 3f,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = 18f * alpha,
            center = end,
        )
    }
}

private fun DrawScope.drawParticle(p: ShardParticle, w: Float, h: Float) {
    val px = p.x * w
    val py = p.y * h
    val sz = p.sizeNorm * h

    when {
        p.isSmoke -> {
            drawCircle(
                color = p.color.copy(alpha = p.alpha * 0.7f),
                radius = sz * (1.2f + (1f - p.alpha) * 0.8f),
                center = Offset(px, py),
            )
        }
        p.isCoin -> {
            val spinW = (0.35f + 0.65f * abs(cos(p.rotation))).coerceIn(0.35f, 1f)
            drawOval(
                color = Color(0xFFD97706).copy(alpha = p.alpha),
                topLeft = Offset(px - sz * spinW, py - sz),
                size = Size(sz * 2f * spinW, sz * 2f),
            )
            drawOval(
                color = GoldCoin.copy(alpha = p.alpha),
                topLeft = Offset(px - sz * 0.78f * spinW, py - sz * 0.78f),
                size = Size(sz * 1.56f * spinW, sz * 1.56f),
            )
        }
        else -> {
            rotate(degrees = p.rotation * (180f / PI.toFloat()), pivot = Offset(px, py)) {
                val poly = Path().apply {
                    moveTo(px, py - sz * 1.15f)
                    lineTo(px + sz * 0.95f, py + sz * 0.35f)
                    lineTo(px - sz * 0.65f, py + sz * 0.95f)
                    close()
                }
                drawPath(poly, p.color.copy(alpha = p.alpha))
            }
        }
    }
}

private fun DrawScope.drawCrosshair(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    weapon: WeaponTier,
    reticleStyle: ReticleStyle,
    recoil: Float,
    reloadFraction: Float,
) {
    val r = baseRadius * when (weapon) {
        WeaponTier.PISTOL -> 1.0f + recoil * 0.25f
        WeaponTier.SHOTGUN -> 1.38f + recoil * 0.34f
        WeaponTier.LASER -> 1.15f + recoil * 0.20f
    }
    val stroke = 3.2f
    val color = if (reticleStyle == ReticleStyle.STANDARD) {
        when (weapon) {
            WeaponTier.PISTOL -> Color.White
            WeaponTier.SHOTGUN -> GoldCoin
            WeaponTier.LASER -> LaserCyan
        }
    } else {
        reticleStyle.accentColor
    }
    val shadow = Color(0xFF0F172A).copy(alpha = 0.65f)

    // Outer dark shadow ring for bright-sky visibility
    drawCircle(shadow, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke + 2.8f))

    when {
        reticleStyle == ReticleStyle.DIAMOND || (reticleStyle == ReticleStyle.STANDARD && weapon == WeaponTier.LASER) -> {
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, shadow, style = Stroke(width = stroke + 2.4f))
            drawPath(diamond, color, style = Stroke(width = stroke))
            drawCircle(Color.White, radius = 6f, center = Offset(cx, cy))
            drawCircle(color, radius = 10f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
        }
        reticleStyle == ReticleStyle.CYBER_RING -> {
            drawCircle(color, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke + 0.8f))
            drawCircle(Color.White.copy(alpha = 0.85f), radius = r * 0.62f, center = Offset(cx, cy), style = Stroke(width = 2.2f))
            for (angle in listOf(45f, 135f, 225f, 315f)) {
                val rad = angle * (PI.toFloat() / 180f)
                drawLine(
                    color,
                    Offset(cx + cos(rad) * r * 0.65f, cy + sin(rad) * r * 0.65f),
                    Offset(cx + cos(rad) * r * 1.25f, cy + sin(rad) * r * 1.25f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(color, radius = 5.5f, center = Offset(cx, cy))
        }
        reticleStyle == ReticleStyle.SOLAR_CROWN -> {
            drawCircle(color, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke + 1f))
            drawCircle(Color(0xFFFEF08A), radius = r * 0.45f, center = Offset(cx, cy), style = Stroke(width = 2.4f))
            for (i in 0 until 8) {
                val rad = (i * 45f) * (PI.toFloat() / 180f)
                drawLine(
                    color,
                    Offset(cx + cos(rad) * r * 0.92f, cy + sin(rad) * r * 0.92f),
                    Offset(cx + cos(rad) * r * 1.3f, cy + sin(rad) * r * 1.3f),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(Color.White, radius = 6f, center = Offset(cx, cy))
        }
        weapon == WeaponTier.SHOTGUN -> {
            drawCircle(color, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke + 0.8f))
            drawCircle(Color.White.copy(alpha = 0.8f), radius = r * 0.52f, center = Offset(cx, cy), style = Stroke(width = 2.4f))
            drawCircle(Color(0xFFEA580C), radius = 6f, center = Offset(cx, cy))
        }
        else -> {
            drawCircle(color, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
            val tick = r * 0.48f
            drawLine(color, Offset(cx - r - tick * 0.45f, cy), Offset(cx - r + tick * 0.5f, cy), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + r - tick * 0.5f, cy), Offset(cx + r + tick * 0.45f, cy), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx, cy - r - tick * 0.45f), Offset(cx, cy - r + tick * 0.5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx, cy + r - tick * 0.5f), Offset(cx, cy + r + tick * 0.45f), stroke, StrokeCap.Round)
            drawCircle(Color(0xFFEA580C), radius = 5f, center = Offset(cx, cy))
        }
    }

    // Subtle reload arc when cooling down
    if (reloadFraction < 0.99f) {
        drawArc(
            color = Color.White.copy(alpha = 0.8f),
            startAngle = -90f,
            sweepAngle = reloadFraction * 360f,
            useCenter = false,
            topLeft = Offset(cx - r * 1.24f, cy - r * 1.24f),
            size = Size(r * 2.48f, r * 2.48f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round),
        )
    }
}
