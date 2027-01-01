package com.example.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.game.GameUiState
import com.example.game.buildWebChallengeLink
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a stylized 1080×1350 PNG scorecard right on-device (0 API cost, zero
 * broad storage permissions) using FileProvider so players can post Victory Cards
 * directly to WhatsApp, Instagram Stories, TikTok, or SMS.
 */
object VictoryCardGenerator {

    fun shareScoreCard(context: Context, state: GameUiState) {
        val bitmap = renderCardBitmap(state)
        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "shatterzing_score.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val roomCode = state.summaryChallengeRoomCode.ifBlank { state.roomCode }
        val link = buildWebChallengeLink(roomCode)
        val shareText = if (state.isDailyChallenge) {
            state.dailyEmojiGrid.ifBlank { "I scored ${state.score} on ShatterZing Daily! Beat me: $link" }
        } else {
            "I scored ${state.score} in ShatterZing! Can you beat me? Play on iPhone, Android, or web: $link"
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(Intent.EXTRA_SUBJECT, "My ShatterZing Score!")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Victory Card"))
    }

    private fun renderCardBitmap(state: GameUiState): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val atmo = atmosphereForLevel(state.level)

        val topColor = atmo.skyStops.firstOrNull()?.second?.toArgb() ?: Color.parseColor("#1E3A8A")
        val midColor = atmo.skyStops.getOrNull(1)?.second?.toArgb() ?: Color.parseColor("#0F172A")
        val botColor = atmo.turfBottom.toArgb()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(topColor, midColor, botColor),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle celestial orb matching level theme
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = atmo.celestialGlow.copy(alpha = 0.28f).toArgb()
        }
        canvas.drawCircle(w * 0.80f, h * 0.22f, 210f, orbPaint)
        orbPaint.color = atmo.celestialColor.copy(alpha = 0.85f).toArgb()
        canvas.drawCircle(w * 0.80f, h * 0.22f, 105f, orbPaint)

        // Glass card container
        val cardRect = RectF(72f, 120f, w - 72f, h - 120f)
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(228, 15, 23, 42)
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardBg)
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.argb(190, 245, 158, 11)
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardBorder)

        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Branding header
        centerPaint.textSize = 46f
        centerPaint.color = Color.parseColor("#F59E0B")
        canvas.drawText("SHATTERZING", w / 2f, 240f, centerPaint)

        val modeLabel = when {
            state.isDailyChallenge -> "DAILY SEEDED CHALLENGE • ${state.dailyDateKey}"
            state.isOnline -> "ONLINE SHOWDOWN • ${atmo.title.uppercase()}"
            else -> "SOLO RANGE • ${atmo.title.uppercase()}"
        }
        centerPaint.textSize = 28f
        centerPaint.color = Color.parseColor("#CBD5E1")
        canvas.drawText(modeLabel, w / 2f, 302f, centerPaint)

        // Outcome pill
        val opp = state.opponent
        val outcome = when {
            state.isDailyChallenge -> "DAILY SCORE"
            state.isOnline && opp != null && !state.localForfeited && state.score > opp.score -> "VICTORY!"
            state.isOnline && opp != null && (state.localForfeited || state.score < opp.score) -> "FINAL MATCH"
            state.score >= state.highScore && state.score > 0 -> "NEW BEST!"
            else -> "ROUND CLEAR"
        }
        val pillRect = RectF(w / 2f - 210f, 352f, w / 2f + 210f, 434f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (outcome == "VICTORY!" || outcome == "NEW BEST!") {
                Color.parseColor("#059669")
            } else {
                Color.parseColor("#EA580C")
            }
        }
        canvas.drawRoundRect(pillRect, 41f, 41f, pillPaint)
        centerPaint.textSize = 40f
        centerPaint.color = Color.WHITE
        canvas.drawText(outcome, w / 2f, 408f, centerPaint)

        // Big score readout
        centerPaint.textSize = 188f
        centerPaint.color = Color.WHITE
        canvas.drawText("${state.score}", w / 2f, 648f, centerPaint)

        centerPaint.textSize = 32f
        centerPaint.color = Color.parseColor("#94A3B8")
        val nameLine = if (state.isVip) "★ ${state.playerName} (VIP)" else state.playerName
        canvas.drawText(nameLine.ifBlank { "Shooter" }, w / 2f, 718f, centerPaint)

        // Stat grid
        val gridItems = listOf(
            "LEVEL" to "${state.level}",
            "DISCS" to "${state.discsShotTotal}",
            "ACCURACY" to "${state.accuracyTotalPct}%",
            "STREAK" to "x${state.bestComboTotal}",
        )
        val boxTop = 795f
        val boxH = 165f
        val gap = 22f
        val totalW = w - 220f
        val colW = (totalW - gap) / 2f
        gridItems.forEachIndexed { idx, (label, value) ->
            val col = idx % 2
            val row = idx / 2
            val left = 110f + col * (colW + gap)
            val top = boxTop + row * (boxH + gap)
            val rect = RectF(left, top, left + colW, top + boxH)
            val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 30, 41, 59)
            }
            canvas.drawRoundRect(rect, 28f, 28f, boxPaint)
            centerPaint.textSize = 26f
            centerPaint.color = Color.parseColor("#94A3B8")
            canvas.drawText(label, rect.centerX(), rect.top + 56f, centerPaint)
            centerPaint.textSize = 58f
            centerPaint.color = Color.parseColor("#FDE68A")
            canvas.drawText(value, rect.centerX(), rect.top + 128f, centerPaint)
        }

        // Bottom call-to-action footer
        val code = state.summaryChallengeRoomCode.ifBlank { state.roomCode }
        centerPaint.textSize = 34f
        centerPaint.color = Color.WHITE
        canvas.drawText("Can you beat this score?", w / 2f, 1185f, centerPaint)

        centerPaint.textSize = 28f
        centerPaint.color = Color.parseColor("#38BDF8")
        val sub = if (code.isNotBlank()) "Room Code: $code  •  iPhone, Android & Web" else "Play free on iPhone, Android & Web"
        canvas.drawText(sub, w / 2f, 1236f, centerPaint)

        return bmp
    }
}
