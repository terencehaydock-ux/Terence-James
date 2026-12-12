package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.BillingStatusMessage
import com.example.billing.BillingUiState
import com.example.pubteam.PubTeamPass
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.CrimsonMissDeep
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

private enum class PubPackSubTab {
    REGISTER_PUB,
    REDEEM_TEAM_LINK
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUnlockSheet(
    billingState: BillingUiState,
    isSignedInWithGoogle: Boolean = false,
    defaultPlayerName: String = "Team Captain",
    savedPubName: String = "",
    savedPubPassCode: String = "",
    activePubTeamPass: PubTeamPass? = null,
    pendingInvitePubCode: String? = null,
    isPubTeamLoading: Boolean = false,
    pubTeamStatusMessage: String? = null,
    pubTeamErrorMessage: String? = null,
    onPurchaseClick: () -> Unit,
    onPurchasePubTeam10PackClick: () -> Unit = {},
    onRegisterPubTeamClick: (pubName: String, captainName: String) -> Unit = { _, _ -> },
    onClaimPubTeamSeatClick: (codeOrLink: String, playerName: String) -> Unit = { _, _ -> },
    onRestoreClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isProUnlocked = com.example.game.GameUiState.UNLOCK_ALL_FEATURES_IN_EDIT_MODE ||
        billingState.isProUnlocked ||
        savedPubPassCode.isNotBlank()

    var pubSubTab by remember(pendingInvitePubCode) {
        mutableStateOf(
            if (!pendingInvitePubCode.isNullOrBlank()) {
                PubPackSubTab.REDEEM_TEAM_LINK
            } else {
                PubPackSubTab.REGISTER_PUB
            }
        )
    }
    var pubNameInput by remember(savedPubName, activePubTeamPass?.pubName) {
        mutableStateOf(activePubTeamPass?.pubName?.ifBlank { savedPubName } ?: savedPubName)
    }
    var captainNameInput by remember(defaultPlayerName) {
        mutableStateOf(defaultPlayerName)
    }
    var redeemCodeOrLinkInput by remember(pendingInvitePubCode) {
        mutableStateOf(pendingInvitePubCode.orEmpty())
    }
    var redeemPlayerNameInput by remember(defaultPlayerName) {
        mutableStateOf(defaultPlayerName)
    }
    var copiedFeedback by remember { mutableStateOf(false) }

    val effectivePass: PubTeamPass? = remember(activePubTeamPass, savedPubPassCode, savedPubName, defaultPlayerName) {
        activePubTeamPass ?: savedPubPassCode.takeIf { PubTeamPass.isValidPassCode(it) }?.let { code ->
            PubTeamPass(
                id = code,
                passCode = code,
                pubName = savedPubName.ifBlank { "Registered Pub Darts Team" },
                captainName = defaultPlayerName,
                totalSeats = PubTeamPass.TOTAL_TEAM_SEATS,
                claimedSeatCount = 1L,
                claimedMemberNames = listOf(defaultPlayerName)
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OcheSlate,
        contentColor = ChalkIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("pro_unlock_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isProUnlocked) EmeraldHitDeep else BrassGoldDim,
                    border = BorderStroke(
                        1.dp,
                        if (isProUnlocked) EmeraldHit else BrassGold
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isProUnlocked) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = if (isProUnlocked) EmeraldHit else BrassGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isProUnlocked) {
                                    R.string.pro_badge_unlocked
                                } else {
                                    R.string.pro_badge_one_time
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isProUnlocked) EmeraldHit else BrassGoldBright
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_pro_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.pro_sheet_title),
                style = MaterialTheme.typography.displayMedium,
                color = ChalkIvory,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.pro_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = PewterMuted,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3 Included Pro Features
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProPerkRow(
                    icon = Icons.Rounded.MyLocation,
                    title = stringResource(R.string.pro_perk_trebles_title),
                    description = stringResource(R.string.pro_perk_trebles_desc)
                )
                ProPerkRow(
                    icon = Icons.Rounded.Groups,
                    title = stringResource(R.string.pro_perk_characters_title),
                    description = stringResource(R.string.pro_perk_characters_desc)
                )
                ProPerkRow(
                    icon = Icons.Rounded.Tune,
                    title = stringResource(R.string.pro_perk_drop_rate_title),
                    description = stringResource(R.string.pro_perk_drop_rate_desc)
                )
            }

            // Status / Feedback banner when purchase or restore runs
            val statusText = when (billingState.statusMessage) {
                BillingStatusMessage.NONE -> null
                BillingStatusMessage.CONNECTING -> stringResource(R.string.billing_status_connecting)
                BillingStatusMessage.PENDING_PAYMENT -> stringResource(R.string.billing_status_pending)
                BillingStatusMessage.PURCHASE_SUCCESS -> stringResource(R.string.billing_status_purchased)
                BillingStatusMessage.RESTORED_SUCCESS -> stringResource(R.string.billing_status_restored)
                BillingStatusMessage.NO_PURCHASE_FOUND -> stringResource(R.string.billing_status_not_found)
                BillingStatusMessage.USER_CANCELED -> stringResource(R.string.billing_status_canceled)
                BillingStatusMessage.STORE_PRODUCT_NOT_READY -> stringResource(R.string.billing_status_store_not_ready)
                BillingStatusMessage.ERROR -> stringResource(R.string.billing_status_error)
            }

            if (statusText != null) {
                Spacer(modifier = Modifier.height(14.dp))
                val isPositive = billingState.statusMessage in setOf(
                    BillingStatusMessage.PURCHASE_SUCCESS,
                    BillingStatusMessage.RESTORED_SUCCESS
                )
                val isWarning = billingState.statusMessage in setOf(
                    BillingStatusMessage.ERROR,
                    BillingStatusMessage.STORE_PRODUCT_NOT_READY
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_status_banner"),
                    shape = MaterialTheme.shapes.medium,
                    color = when {
                        isPositive -> EmeraldHitDeep
                        isWarning -> CrimsonMissDeep.copy(alpha = 0.7f)
                        else -> OcheSurface
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isPositive -> EmeraldHit
                            isWarning -> CrimsonMiss.copy(alpha = 0.7f)
                            else -> BrassGold.copy(alpha = 0.7f)
                        }
                    )
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isPositive -> EmeraldHit
                            isWarning -> ChalkIvory
                            else -> BrassGoldBright
                        },
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isProUnlocked) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("pro_continue_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldHit,
                        contentColor = OcheObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pro_unlocked_done),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Button(
                    onClick = onPurchaseClick,
                    enabled = !billingState.isPurchasePending,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("pro_purchase_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrassGold,
                        contentColor = OcheObsidian
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pro_unlock_cta, billingState.formattedPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onRestoreClick,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("pro_restore_button")
                ) {
                    Text(
                        text = stringResource(R.string.pro_restore_purchase),
                        style = MaterialTheme.typography.labelLarge,
                        color = PewterMuted
                    )
                }

                Text(
                    text = stringResource(R.string.pro_billing_footnote),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = OcheBorder)
            Spacer(modifier = Modifier.height(18.dp))

            // =========================================================================
            // Pub & Darts Team 10-Pack License (10 Downloads for the Price of 8 — £15.92)
            // =========================================================================
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pub_team_10_pack_card"),
                shape = MaterialTheme.shapes.large,
                color = OcheSurface,
                border = BorderStroke(1.5.dp, BrassGold)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = BrassGoldDim,
                        border = BorderStroke(0.5.dp, BrassGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalBar,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.pub_pack_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrassGoldBright
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.pub_pack_title,
                            billingState.formattedPubTeamPrice
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ChalkIvory
                    )

                    Text(
                        text = stringResource(R.string.pub_pack_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )

                    // Sub-tabs: Register Pub (10-Pack) | Have a Team Link / Code?
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PubSubTabChip(
                            icon = Icons.Rounded.LocalBar,
                            label = stringResource(R.string.pub_pack_tab_register),
                            selected = pubSubTab == PubPackSubTab.REGISTER_PUB,
                            testTag = "pub_tab_register",
                            modifier = Modifier.weight(1f),
                            onClick = { pubSubTab = PubPackSubTab.REGISTER_PUB }
                        )
                        PubSubTabChip(
                            icon = Icons.Rounded.QrCode2,
                            label = stringResource(R.string.pub_pack_tab_redeem),
                            selected = pubSubTab == PubPackSubTab.REDEEM_TEAM_LINK,
                            testTag = "pub_tab_redeem",
                            modifier = Modifier.weight(1f),
                            onClick = { pubSubTab = PubPackSubTab.REDEEM_TEAM_LINK }
                        )
                    }

                    // Active Registered Pub Team Pass Share Card (shown whenever a pub pass is active)
                    if (effectivePass != null && pubSubTab == PubPackSubTab.REGISTER_PUB) {
                        ActivePubTeamPassShareCard(
                            pass = effectivePass,
                            copiedFeedback = copiedFeedback,
                            onShareLinkToTeam = {
                                val message = PubTeamPass.buildTeamShareMessage(
                                    pubName = effectivePass.pubName,
                                    passCode = effectivePass.passCode,
                                    remainingSeats = effectivePass.remainingSeats,
                                    packageName = context.packageName
                                )
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "${effectivePass.pubName} — Crossline Darts Team Pass")
                                    putExtra(Intent.EXTRA_TEXT, message)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            },
                            onCopyLink = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val link = PubTeamPass.buildAppDeepLink(effectivePass.passCode)
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Pub Team Link", link))
                                copiedFeedback = true
                            }
                        )
                    }

                    if (!pubTeamStatusMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = EmeraldHitDeep.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, EmeraldHit)
                        ) {
                            Text(
                                text = pubTeamStatusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChalkIvory,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!pubTeamErrorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = CrimsonMissDeep.copy(alpha = 0.75f),
                            border = BorderStroke(1.dp, CrimsonMiss)
                        ) {
                            Text(
                                text = pubTeamErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChalkIvory,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (pubSubTab == PubPackSubTab.REGISTER_PUB) {
                        OutlinedTextField(
                            value = pubNameInput,
                            onValueChange = { pubNameInput = it.take(60) },
                            label = { Text(stringResource(R.string.pub_pack_name_label)) },
                            placeholder = { Text(stringResource(R.string.pub_pack_name_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pub_pack_name_input")
                        )

                        OutlinedTextField(
                            value = captainNameInput,
                            onValueChange = { captainNameInput = it.take(40) },
                            label = { Text(stringResource(R.string.pub_pack_captain_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pub_pack_captain_input")
                        )

                        // Google Play Billing 10-Pack Purchase Button (£15.92 — Price of 8)
                        Button(
                            onClick = onPurchasePubTeam10PackClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("buy_pub_team_10_pack_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = OcheObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalBar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.pub_pack_buy_and_register_cta,
                                    billingState.formattedPubTeamPrice
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isSignedInWithGoogle) {
                            OutlinedButton(
                                onClick = {
                                    onRegisterPubTeamClick(pubNameInput, captainNameInput)
                                },
                                enabled = !isPubTeamLoading && pubNameInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("register_pub_generate_link_button"),
                                border = BorderStroke(1.dp, EmeraldHit)
                            ) {
                                if (isPubTeamLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = EmeraldHit,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = EmeraldHit,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.pub_pack_generate_link_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ChalkIvory
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.pub_pack_sign_in_prompt),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted
                            )
                            GlobalCompetitionSignInCard()
                        }
                    } else {
                        // Redeem a Pub Team Link or 8-Character Code sent by the Pub Captain
                        Text(
                            text = stringResource(R.string.pub_pack_redeem_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.pub_pack_redeem_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )

                        OutlinedTextField(
                            value = redeemCodeOrLinkInput,
                            onValueChange = { redeemCodeOrLinkInput = it.take(160) },
                            label = { Text(stringResource(R.string.pub_pack_redeem_input_label)) },
                            placeholder = { Text(stringResource(R.string.pub_pack_redeem_input_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pub_pack_redeem_code_input")
                        )

                        OutlinedTextField(
                            value = redeemPlayerNameInput,
                            onValueChange = { redeemPlayerNameInput = it.take(40) },
                            label = { Text(stringResource(R.string.pub_pack_redeem_player_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pub_pack_redeem_name_input")
                        )

                        if (isSignedInWithGoogle) {
                            Button(
                                onClick = {
                                    onClaimPubTeamSeatClick(redeemCodeOrLinkInput, redeemPlayerNameInput)
                                },
                                enabled = !isPubTeamLoading && redeemCodeOrLinkInput.isNotBlank(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("claim_pub_team_seat_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldHit,
                                    contentColor = OcheObsidian
                                )
                            ) {
                                if (isPubTeamLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = OcheObsidian,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.pub_pack_redeem_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.pub_pack_sign_in_prompt),
                                style = MaterialTheme.typography.bodySmall,
                                color = PewterMuted
                            )
                            GlobalCompetitionSignInCard()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivePubTeamPassShareCard(
    pass: PubTeamPass,
    copiedFeedback: Boolean,
    onShareLinkToTeam: () -> Unit,
    onCopyLink: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_pub_team_pass_card"),
        shape = MaterialTheme.shapes.medium,
        color = EmeraldHitDeep.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, EmeraldHit)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = EmeraldHit
                ) {
                    Text(
                        text = stringResource(R.string.pub_pack_active_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OcheObsidian,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.pub_pack_code_label, pass.passCode),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrassGoldBright
                )
            }

            Text(
                text = pass.pubName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ChalkIvory
            )

            Text(
                text = stringResource(
                    R.string.pub_pack_seats_counter,
                    pass.claimedSeatCount.toInt(),
                    pass.totalSeats.toInt(),
                    pass.remainingSeats
                ),
                style = MaterialTheme.typography.bodySmall,
                color = EmeraldHit
            )

            Text(
                text = PubTeamPass.buildAppDeepLink(pass.passCode),
                style = MaterialTheme.typography.labelSmall,
                color = BrassGoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (pass.claimedMemberNames.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.pub_pack_roster_label,
                        pass.claimedSeatCount.toInt(),
                        pass.totalSeats.toInt()
                    ) + " " + pass.claimedMemberNames.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            }

            Button(
                onClick = onShareLinkToTeam,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .testTag("share_pub_team_link_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldHit,
                    contentColor = OcheObsidian
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.pub_pack_share_link_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onCopyLink,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .testTag("copy_pub_team_link_button"),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (copiedFeedback) R.string.pub_pack_link_copied else R.string.pub_pack_copy_link_cta
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = ChalkIvory
                )
            }
        }
    }
}

@Composable
private fun PubSubTabChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = if (selected) BrassGoldDim else OcheObsidian,
        border = BorderStroke(1.dp, if (selected) BrassGold else OcheBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BrassGoldBright else PewterMuted,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) ChalkIvory else PewterMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProPerkRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, OcheBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(BrassGoldDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BrassGoldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ChalkIvory
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            }
        }
    }
}
