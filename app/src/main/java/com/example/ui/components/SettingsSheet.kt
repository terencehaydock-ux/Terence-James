package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.billing.BillingUiState
import com.example.game.BullRule
import com.example.game.GameSettings
import com.example.game.HighScoreRepository
import com.example.game.ModeHighScores
import com.example.game.SweepDirection
import com.example.game.TargetRing
import com.example.game.ThrowOrderRule
import com.example.pubteam.PubTeamPass
import com.example.ui.theme.AppPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: GameSettings,
    billingState: BillingUiState,
    modeHighScores: ModeHighScores,
    playerProfileName: String? = null,
    onOpenProfile: () -> Unit = {},
    onOpenLiveCamera: () -> Unit = {},
    onOpenProUnlock: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onOpenRecords: () -> Unit,
    onTargetRingChange: (TargetRing) -> Unit = {},
    onBullRuleChange: (BullRule) -> Unit,
    onThrowOrderRuleChange: (ThrowOrderRule) -> Unit = {},
    onTimedModeChange: (Boolean) -> Unit = {},
    onTimeLimitChange: (Long) -> Unit = {},
    onPaletteChange: (AppPalette) -> Unit = {},
    onDirectionChange: (SweepDirection) -> Unit = {},
    onDropRateChange: (Int) -> Unit,
    onSoundEffectsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ringPrefix = settings.targetRing.prefix
    val isProUnlocked = com.example.game.GameUiState.UNLOCK_ALL_FEATURES_IN_EDIT_MODE ||
        billingState.isProUnlocked ||
        settings.hasActivePubTeamSeat
    val activePalette = settings.appPalette
    val uriHandler = LocalUriHandler.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = activePalette.bgTop,
        contentColor = activePalette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("settings_modal_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = activePalette.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = activePalette.textMuted
                    )
                }
            }

            // Crossline Pro Upgrade / Status Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onDismiss()
                        onOpenProUnlock()
                    }
                    .testTag("settings_pro_banner"),
                shape = MaterialTheme.shapes.medium,
                color = if (isProUnlocked) activePalette.hitDeep.copy(alpha = 0.7f) else activePalette.primaryDim,
                border = BorderStroke(
                    1.25.dp,
                    if (isProUnlocked) activePalette.hitColor else activePalette.primaryAccent
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isProUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isProUnlocked) activePalette.hitColor else activePalette.primaryBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isProUnlocked) {
                                stringResource(R.string.settings_pro_active_title)
                            } else {
                                stringResource(R.string.settings_pro_banner_title, billingState.formattedPrice)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isProUnlocked) activePalette.hitColor else activePalette.primaryBright
                        )
                        Text(
                            text = stringResource(
                                if (isProUnlocked) {
                                    R.string.settings_pro_active_desc
                                } else {
                                    R.string.settings_pro_banner_desc
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Player Profile Entry Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onDismiss()
                        onOpenProfile()
                    }
                    .testTag("settings_profile_banner"),
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.primaryAccent.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerAvatarBadge(
                        avatarIcon = settings.selectedAvatarIcon,
                        character = settings.selectedCharacter,
                        size = 36.dp,
                        borderColor = activePalette.primaryBright,
                        borderWidth = 1.5.dp,
                        contentDescription = stringResource(R.string.cd_open_profile)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = if (!playerProfileName.isNullOrBlank()) {
                                stringResource(R.string.profile_settings_card_desc_signed_in, playerProfileName)
                            } else {
                                stringResource(R.string.profile_settings_card_desc_signed_out)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                }
            }

            // Live Practice Camera & Timer Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onDismiss()
                        onOpenLiveCamera()
                    }
                    .testTag("settings_live_camera_banner"),
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = stringResource(R.string.cd_open_practice_camera),
                        tint = activePalette.missColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.practice_cam_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.practice_cam_settings_card_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                }
            }

            // Cosmetics Shop Entry Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onDismiss()
                        onOpenCosmetics()
                    }
                    .testTag("settings_cosmetics_banner"),
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = activePalette.primaryBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cosmetics_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.cosmetics_settings_card_desc,
                                settings.boardTheme.displayName,
                                settings.dartStyle.displayName
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                }
            }

            // High Scores & Streaks Entry Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onDismiss()
                        onOpenRecords()
                    }
                    .testTag("settings_records_banner"),
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = activePalette.primaryBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.records_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        val descText = if (modeHighScores.bestTimeSeconds == null && modeHighScores.bestHitStreak == 0) {
                            stringResource(R.string.records_settings_card_desc_empty)
                        } else {
                            stringResource(
                                R.string.records_settings_card_desc_filled,
                                modeHighScores.bestTimeSeconds?.let { HighScoreRepository.formatDuration(it) } ?: "—",
                                modeHighScores.bestDarts?.let { "${it}d" } ?: "—",
                                modeHighScores.bestHitStreak
                            )
                        }
                        Text(
                            text = descText,
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                }
            }

            // Visual Color Palette & Glow Atmosphere
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.palette_section_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = activePalette.primaryBright
                )
                Text(
                    text = stringResource(R.string.palette_section_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = activePalette.textMuted
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppPalette.entries.forEach { palette ->
                        val isSelected = settings.appPalette == palette
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPaletteChange(palette) }
                                .testTag("palette_option_${palette.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) palette.surfaceElevated else activePalette.surface,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) palette.primaryAccent else activePalette.border
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Palette Swatch preview dots
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(palette.primaryAccent)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(palette.secondaryAccent)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(palette.bgTop)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = palette.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) palette.primaryBright else activePalette.textPrimary
                                        )
                                        Text(
                                            text = palette.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = activePalette.textMuted
                                        )
                                    }
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onPaletteChange(palette) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = palette.primaryAccent,
                                        unselectedColor = activePalette.textMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Timed Challenge Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_timed_mode_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = activePalette.primaryBright
                )
                Text(
                    text = stringResource(R.string.settings_timed_mode_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = activePalette.textMuted
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_timed_mode_off),
                    selected = !settings.isTimedMode,
                    palette = activePalette,
                    testTag = "timed_mode_off",
                    onClick = { onTimedModeChange(false) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_timed_mode_on),
                    selected = settings.isTimedMode,
                    palette = activePalette,
                    testTag = "timed_mode_on",
                    onClick = { onTimedModeChange(true) }
                )

                if (settings.isTimedMode) {
                    Text(
                        text = stringResource(R.string.settings_time_limit_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = activePalette.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(60L to "60s", 90L to "90s", 120L to "120s", 180L to "180s").forEach { (secs, label) ->
                            val isSel = settings.timeLimitSeconds == secs
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTimeLimitChange(secs) }
                                    .testTag("time_limit_${secs}s"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) activePalette.primaryDim else activePalette.surface,
                                border = BorderStroke(1.dp, if (isSel) activePalette.primaryAccent else activePalette.border)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) activePalette.primaryBright else activePalette.textMuted,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 3-Arrow Target Order (1 Arrow Per Target vs Any Order)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_throw_order_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = activePalette.primaryBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_throw_order_one_per_target, ringPrefix),
                    selected = settings.throwOrderRule == ThrowOrderRule.ONE_ARROW_PER_TARGET,
                    palette = activePalette,
                    testTag = "throw_order_one_per_target",
                    onClick = { onThrowOrderRuleChange(ThrowOrderRule.ONE_ARROW_PER_TARGET) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_throw_order_any),
                    selected = settings.throwOrderRule == ThrowOrderRule.ANY_ORDER,
                    palette = activePalette,
                    testTag = "throw_order_any",
                    onClick = { onThrowOrderRuleChange(ThrowOrderRule.ANY_ORDER) }
                )
            }

            // Bull Rule Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_bull_rule_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = activePalette.primaryBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_bull_any),
                    selected = settings.bullRule == BullRule.ANY_BULL,
                    palette = activePalette,
                    testTag = "bull_rule_any",
                    onClick = { onBullRuleChange(BullRule.ANY_BULL) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_bull_inner_only),
                    selected = settings.bullRule == BullRule.INNER_BULL_ONLY,
                    palette = activePalette,
                    testTag = "bull_rule_inner_only",
                    onClick = { onBullRuleChange(BullRule.INNER_BULL_ONLY) }
                )
            }

            // Rotation Direction
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_direction_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = activePalette.primaryBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_direction_cw, ringPrefix),
                    selected = settings.sweepDirection == SweepDirection.CLOCKWISE,
                    palette = activePalette,
                    testTag = "direction_clockwise",
                    onClick = { onDirectionChange(SweepDirection.CLOCKWISE) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_direction_ccw, ringPrefix),
                    selected = settings.sweepDirection == SweepDirection.COUNTER_CLOCKWISE,
                    palette = activePalette,
                    testTag = "direction_counter_clockwise",
                    onClick = { onDirectionChange(SweepDirection.COUNTER_CLOCKWISE) }
                )
            }

            // Dropped Dart Chance (per 100 darts)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_drop_rate_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = activePalette.primaryBright
                            )
                            if (!isProUnlocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.cd_pro_locked),
                                    tint = activePalette.primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = if (settings.dropRatePer100 == 0) {
                                stringResource(R.string.settings_drop_rate_off)
                            } else {
                                stringResource(R.string.settings_drop_rate_value, settings.dropRatePer100)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (settings.dropRatePer100 == 0) activePalette.textMuted else activePalette.missColor
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_drop_rate_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = activePalette.textMuted
                    )

                    Slider(
                        value = settings.dropRatePer100.toFloat(),
                        onValueChange = {
                            if (!isProUnlocked) {
                                onDismiss()
                                onOpenProUnlock()
                            } else {
                                onDropRateChange(it.roundToInt())
                            }
                        },
                        valueRange = 0f..15f,
                        steps = 14,
                        modifier = Modifier.testTag("drop_rate_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = activePalette.primaryBright,
                            activeTrackColor = activePalette.primaryAccent,
                            inactiveTrackColor = activePalette.surfaceElevated
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            0 to stringResource(R.string.settings_drop_preset_off),
                            2 to stringResource(R.string.settings_drop_preset_avg),
                            5 to stringResource(R.string.settings_drop_preset_high),
                            10 to stringResource(R.string.settings_drop_preset_chaos)
                        )
                        presets.forEach { (rate, label) ->
                            val selected = settings.dropRatePer100 == rate
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        if (!isProUnlocked && rate != 2) {
                                            onDismiss()
                                            onOpenProUnlock()
                                        } else {
                                            onDropRateChange(rate)
                                        }
                                    }
                                    .testTag("drop_preset_$rate"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) activePalette.primaryDim else activePalette.surfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) activePalette.primaryAccent else activePalette.border
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) activePalette.primaryBright else activePalette.textPrimary,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Sound Effects Toggle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_sound_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_sound_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                    Switch(
                        checked = settings.soundEffectsEnabled,
                        onCheckedChange = onSoundEffectsChange,
                        modifier = Modifier.testTag("sound_effects_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = activePalette.bgBottom,
                            checkedTrackColor = activePalette.primaryAccent
                        )
                    )
                }
            }

            // Haptics Toggle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_haptics_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_haptics_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                        modifier = Modifier.testTag("haptics_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = activePalette.bgBottom,
                            checkedTrackColor = activePalette.primaryAccent
                        )
                    )
                }
            }

            HorizontalDivider(color = activePalette.border)

            // How To Play Guide
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_how_to_play_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = activePalette.primaryBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_how_to_play_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = activePalette.textPrimary.copy(alpha = 0.88f)
                    )
                }
            }

            // Official Website Link Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        runCatching { uriHandler.openUri(PubTeamPass.OFFICIAL_WEBSITE_URL) }
                    }
                    .testTag("settings_website_card"),
                shape = MaterialTheme.shapes.medium,
                color = activePalette.surface,
                border = BorderStroke(1.dp, activePalette.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = activePalette.primaryBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_website_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = activePalette.textPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_website_card_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = activePalette.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = stringResource(R.string.cd_open_website),
                        tint = activePalette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionRadioCard(
    label: String,
    selected: Boolean,
    palette: AppPalette,
    testTag: String,
    onClick: () -> Unit,
    locked: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) palette.primaryDim.copy(alpha = 0.65f) else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.primaryAccent else palette.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = palette.primaryBright,
                    unselectedColor = palette.textMuted
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) palette.primaryBright else palette.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_pro_locked),
                    tint = palette.primaryAccent,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp)
                )
            }
        }
    }
}
