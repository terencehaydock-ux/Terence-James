package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.CrimsonMiss
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: GameSettings,
    billingState: BillingUiState,
    modeHighScores: ModeHighScores,
    onOpenProUnlock: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onOpenRecords: () -> Unit,
    onTargetRingChange: (TargetRing) -> Unit,
    onBullRuleChange: (BullRule) -> Unit,
    onDirectionChange: (SweepDirection) -> Unit,
    onThrowOrderRuleChange: (ThrowOrderRule) -> Unit = {},
    onDropRateChange: (Int) -> Unit,
    onSoundEffectsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ringPrefix = settings.targetRing.prefix
    val isProUnlocked = billingState.isProUnlocked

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
                    color = ChalkIvory
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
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
                color = if (isProUnlocked) EmeraldHitDeep.copy(alpha = 0.7f) else BrassGoldDim,
                border = BorderStroke(
                    1.25.dp,
                    if (isProUnlocked) EmeraldHit else BrassGold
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
                        tint = if (isProUnlocked) EmeraldHit else BrassGoldBright,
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
                            color = if (isProUnlocked) EmeraldHit else BrassGoldBright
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
                            color = ChalkIvory.copy(alpha = 0.85f)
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
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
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
                        tint = BrassGoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cosmetics_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(
                                R.string.cosmetics_settings_card_desc,
                                settings.boardTheme.displayName,
                                settings.dartStyle.displayName
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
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
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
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
                        tint = BrassGoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.records_settings_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChalkIvory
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
                            color = PewterMuted
                        )
                    }
                }
            }

            // 3-Arrow Target Order (1 Arrow Per Target vs Any Order)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_throw_order_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrassGoldBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_throw_order_one_per_target, ringPrefix),
                    selected = settings.throwOrderRule == ThrowOrderRule.ONE_ARROW_PER_TARGET,
                    testTag = "throw_order_one_per_target",
                    onClick = { onThrowOrderRuleChange(ThrowOrderRule.ONE_ARROW_PER_TARGET) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_throw_order_any),
                    selected = settings.throwOrderRule == ThrowOrderRule.ANY_ORDER,
                    testTag = "throw_order_any",
                    onClick = { onThrowOrderRuleChange(ThrowOrderRule.ANY_ORDER) }
                )
            }

            // Target Ring Selection (Doubles vs Trebles)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_target_ring_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrassGoldBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_ring_doubles),
                    selected = settings.targetRing == TargetRing.DOUBLES,
                    testTag = "settings_ring_doubles",
                    onClick = { onTargetRingChange(TargetRing.DOUBLES) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_ring_trebles),
                    selected = settings.targetRing == TargetRing.TREBLES,
                    locked = !isProUnlocked,
                    testTag = "settings_ring_trebles",
                    onClick = {
                        if (!isProUnlocked) onDismiss()
                        onTargetRingChange(TargetRing.TREBLES)
                    }
                )
            }

            // Bull Rule Selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_bull_rule_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrassGoldBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_bull_any),
                    selected = settings.bullRule == BullRule.ANY_BULL,
                    testTag = "bull_rule_any",
                    onClick = { onBullRuleChange(BullRule.ANY_BULL) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_bull_inner_only),
                    selected = settings.bullRule == BullRule.INNER_BULL_ONLY,
                    testTag = "bull_rule_inner_only",
                    onClick = { onBullRuleChange(BullRule.INNER_BULL_ONLY) }
                )
            }

            // Rotation Direction
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_direction_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrassGoldBright
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_direction_cw, ringPrefix),
                    selected = settings.sweepDirection == SweepDirection.CLOCKWISE,
                    testTag = "direction_clockwise",
                    onClick = { onDirectionChange(SweepDirection.CLOCKWISE) }
                )
                OptionRadioCard(
                    label = stringResource(R.string.settings_direction_ccw, ringPrefix),
                    selected = settings.sweepDirection == SweepDirection.COUNTER_CLOCKWISE,
                    testTag = "direction_counter_clockwise",
                    onClick = { onDirectionChange(SweepDirection.COUNTER_CLOCKWISE) }
                )
            }

            // Dropped Dart Chance (per 100 darts)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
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
                                color = BrassGoldBright
                            )
                            if (!isProUnlocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.cd_pro_locked),
                                    tint = BrassGold,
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
                            color = if (settings.dropRatePer100 == 0) PewterMuted else CrimsonMiss
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_drop_rate_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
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
                            thumbColor = BrassGoldBright,
                            activeTrackColor = BrassGold,
                            inactiveTrackColor = OcheElevated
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
                                color = if (selected) BrassGoldDim else OcheElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) BrassGold else OcheBorder
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) BrassGoldBright else ChalkIvory,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Sound Effects Toggle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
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
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.settings_sound_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                    Switch(
                        checked = settings.soundEffectsEnabled,
                        onCheckedChange = onSoundEffectsChange,
                        modifier = Modifier.testTag("sound_effects_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OcheObsidian,
                            checkedTrackColor = BrassGold
                        )
                    )
                }
            }

            // Haptics Toggle
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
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
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.settings_haptics_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                        modifier = Modifier.testTag("haptics_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OcheObsidian,
                            checkedTrackColor = BrassGold
                        )
                    )
                }
            }

            HorizontalDivider(color = OcheBorder)

            // How To Play Guide
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.settings_how_to_play_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = BrassGoldBright
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_how_to_play_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChalkIvory.copy(alpha = 0.88f)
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
        color = if (selected) BrassGoldDim.copy(alpha = 0.6f) else OcheSurface,
        border = BorderStroke(1.dp, if (selected) BrassGold else OcheBorder)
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
                    selectedColor = BrassGoldBright,
                    unselectedColor = PewterMuted
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) BrassGoldBright else ChalkIvory,
                modifier = Modifier.weight(1f)
            )
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_pro_locked),
                    tint = BrassGold,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp)
                )
            }
        }
    }
}
