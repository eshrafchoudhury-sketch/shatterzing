package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ClayOrange
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.RangeCream
import com.example.ui.theme.SkyZenith
import com.example.ui.theme.SlateMuted

const val SUPPORT_EMAIL = "eshraf.choudhury@gmail.com"

@Composable
fun LegalInfoModal(
    showDeletionGuide: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A).copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = RangeCream,
            border = BorderStroke(2.dp, Color.White),
            shadowElevation = 20.dp,
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            tint = SkyZenith,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = if (showDeletionGuide) "Account Deletion" else "Privacy Policy",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = FredokaFontFamily,
                                color = EspressoInk,
                            ),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("legal_modal_close_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = EspressoInk)
                    }
                }

                if (showDeletionGuide) {
                    LegalSection(
                        title = "Delete Immediately In-App",
                        body = "Signed-in players can tap 'Delete Cloud Data' inside Game Account to immediately remove their saved Firestore profile and sign out.",
                    )
                    LegalSection(
                        title = "Request Full Deletion by Email",
                        body = "Send a deletion request referencing your Google account email and optional Friend Code. All cloud profile data, public player cards, friend entries, and requests are removed within 7 days.",
                    )
                    LegalSection(
                        title = "Local Device Data",
                        body = "Clearing app storage or uninstalling ShatterZing removes all local guest progress, cosmetics, missions, and streak data.",
                    )
                    Button(
                        onClick = {
                            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$SUPPORT_EMAIL")
                                putExtra(Intent.EXTRA_SUBJECT, "ShatterZing Account Deletion Request")
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Please permanently delete my ShatterZing account (com.aistudio.claydiscblitz.k7m2p) and all associated cloud data.",
                                )
                            }
                            runCatching { context.startActivity(mailIntent) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClayOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("legal_email_delete_button"),
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Email Deletion Request")
                    }
                } else {
                    LegalSection(
                        title = "Zero Ads & Zero AI APIs",
                        body = "ShatterZing contains no advertising SDKs, no paid AI/LLM APIs, and never sells personal data. Solo play, Daily Challenge, and bots run locally on your device.",
                    )
                    LegalSection(
                        title = "Data Collected (Optional Sign-In)",
                        body = "When signed in with Google (Firebase Auth), we store your email, display name (max 18 chars), UID, Friend Code, gameplay stats, friends list, and coin gift records (optional 40-char note).",
                    )
                    LegalSection(
                        title = "Online Multiplayer & Payments",
                        body = "Live rooms send temporary match state (name, room code, score, preset emojis) over encrypted TLS MQTT WebSockets. Optional purchases use Google Play Billing; ShatterZing never sees card numbers.",
                    )
                    LegalSection(
                        title = "Permissions & Deletion",
                        body = "Only INTERNET and ACCESS_NETWORK_STATE are requested (no camera, location, mic, contacts, or storage). Delete your cloud data anytime from Account or email $SUPPORT_EMAIL.",
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
private fun LegalSection(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EspressoInk.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = EspressoInk,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(color = SlateMuted),
            )
        }
    }
}
