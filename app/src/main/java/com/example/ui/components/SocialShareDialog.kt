package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.GameUiState
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.pubteam.PubTeamPass
import com.example.ui.theme.AppPalette
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted
import java.net.URLEncoder

private val WhatsAppGreen = Color(0xFF25D366)
private val WhatsAppInk = Color(0xFF062112)
private val TwitterSky = Color(0xFF1D9BF0)
private val TwitterInk = Color(0xFF061421)

/**
 * Pure Kotlin formatter for building crisp WhatsApp & Twitter/X share copy and deep-link URLs
 * from the active Crossline dartboard state (stage, targets, live elapsed time, and optional pub).
 */
object StageShareFormatter {

    data class StageSharePayload(
        val stageHeadline: String,
        val targetsLabel: String,
        val formattedTime: String,
        val messageBody: String,
        val fullShareText: String,
        val whatsAppUrl: String,
        val twitterUrl: String
    )

    fun buildPayload(
        state: GameUiState,
        homePubName: String = ""
    ): StageSharePayload {
        val ringLabel = if (state.settings.targetRing == TargetRing.DOUBLES) "Doubles" else "Trebles"
        val stageNumber = (state.currentStageIndex + 1).coerceIn(1, state.stages.size.coerceAtLeast(1))
        val totalStages = state.stages.size.coerceAtLeast(10)
        val targets = state.activeStage.shortSummary(state.settings.targetRing)
        val formattedTime = HighScoreRepository.formatDuration(state.elapsedSeconds)
        val cleanPub = homePubName.trim().ifBlank { state.settings.pubTeamName.trim() }
        val pubClause = if (cleanPub.isNotEmpty()) " for $cleanPub" else ""
        val dartsClause = if (state.totalDartsThrown > 0) " (${state.totalDartsThrown} darts)" else ""

        val stageHeadline = if (state.isGameComplete && !state.isTimeExpired) {
            "Cleared $totalStages/$totalStages ($ringLabel)"
        } else {
            "Line $stageNumber/$totalStages ($ringLabel)"
        }

        val messageBody = if (state.isGameComplete && !state.isTimeExpired) {
            "🎯 Crossline Darts$pubClause — Cleared all $totalStages/$totalStages $ringLabel lines in $formattedTime$dartsClause! Can you beat my clock?"
        } else {
            "🎯 Crossline Darts$pubClause — Line $stageNumber/$totalStages ($targets) at $formattedTime$dartsClause! Can you beat my pace around the clock?"
        }

        val fullShareText = "$messageBody ${PubTeamPass.OFFICIAL_WEBSITE_URL}"
        val encodedFull = urlEncode(fullShareText)
        val encodedBody = urlEncode(messageBody)
        val encodedSite = urlEncode(PubTeamPass.OFFICIAL_WEBSITE_URL)

        return StageSharePayload(
            stageHeadline = stageHeadline,
            targetsLabel = targets,
            formattedTime = formattedTime,
            messageBody = messageBody,
            fullShareText = fullShareText,
            whatsAppUrl = "https://wa.me/?text=$encodedFull",
            twitterUrl = "https://twitter.com/intent/tweet?text=$encodedBody&url=$encodedSite&hashtags=CrosslineDarts,Darts"
        )
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    fun launchWhatsApp(context: Context, payload: StageSharePayload) {
        val directIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            `package` = "com.whatsapp"
            putExtra(Intent.EXTRA_TEXT, payload.fullShareText)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedDirect = runCatching {
            context.startActivity(directIntent)
            true
        }.getOrDefault(false)

        if (!launchedDirect) {
            runCatching {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(payload.whatsAppUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }
        }
    }

    fun launchTwitter(context: Context, payload: StageSharePayload) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(payload.twitterUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun launchSystemShare(context: Context, payload: StageSharePayload) {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Crossline Darts — ${payload.stageHeadline}")
                putExtra(Intent.EXTRA_TEXT, payload.fullShareText)
            }
            context.startActivity(
                Intent.createChooser(sendIntent, "Share Crossline Stage & Time").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

/**
 * Compact corner pill mounted on the active dartboard card to trigger direct WhatsApp & Twitter/X sharing.
 * Respects Material 3 48dp minimum touch targets without encroaching on the dartboard beds.
 */
@Composable
fun ShareStageCornerPill(
    palette: AppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shareDesc = stringResource(R.string.cd_board_share_button)
    Box(
        modifier = modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = shareDesc, onClick = onClick)
            .testTag("board_social_share_button"),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.surface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, palette.hitColor.copy(alpha = 0.8f)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = shareDesc,
                    tint = palette.hitColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.board_share_pill_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Social share dialog letting players post their active stage and live clock directly to WhatsApp,
 * Twitter / X, or any other installed messaging app.
 */
@Composable
fun SocialShareStageDialog(
    state: GameUiState,
    homePubName: String,
    palette: AppPalette,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val payload = remember(
        state.currentStageIndex,
        state.elapsedSeconds,
        state.totalDartsThrown,
        state.isGameComplete,
        state.isTimeExpired,
        state.settings.targetRing,
        state.settings.pubTeamName,
        homePubName
    ) {
        StageShareFormatter.buildPayload(state = state, homePubName = homePubName)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("social_share_stage_dialog"),
            shape = MaterialTheme.shapes.large,
            color = OcheSlate,
            border = BorderStroke(1.25.dp, BrassGold.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = palette.hitColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.board_share_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ChalkIvory
                            )
                            Text(
                                text = stringResource(R.string.board_share_dialog_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("social_share_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_sheet),
                            tint = PewterMuted
                        )
                    }
                }

                // Live Stage & Time Snapshot Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = OcheSurface,
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.board_share_stage_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = PewterMuted
                            )
                            Text(
                                text = payload.stageHeadline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ChalkIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = payload.targetsLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = BrassGoldBright
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = palette.hitColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.board_share_time_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PewterMuted
                                )
                            }
                            Text(
                                text = payload.formattedTime,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = palette.hitColor
                            )
                            if (state.totalDartsThrown > 0) {
                                Text(
                                    text = "${state.totalDartsThrown} ${stringResource(R.string.board_share_darts_label)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PewterMuted
                                )
                            }
                        }
                    }
                }

                // Message Preview
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = OcheObsidian.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, OcheBorder)
                ) {
                    Text(
                        text = payload.messageBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = ChalkIvory.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                // Primary Social Destination Buttons: WhatsApp & Twitter / X
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            StageShareFormatter.launchWhatsApp(context, payload)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("social_share_whatsapp_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = WhatsAppInk
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.board_share_whatsapp_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Button(
                        onClick = {
                            StageShareFormatter.launchTwitter(context, payload)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("social_share_twitter_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TwitterSky,
                            contentColor = TwitterInk
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.board_share_twitter_cta),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Secondary System Share Chooser
                OutlinedButton(
                    onClick = {
                        StageShareFormatter.launchSystemShare(context, payload)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("social_share_more_button"),
                    border = BorderStroke(1.dp, OcheBorder)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = ChalkIvory,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.board_share_more_apps_cta),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )
                }
            }
        }
    }
}
