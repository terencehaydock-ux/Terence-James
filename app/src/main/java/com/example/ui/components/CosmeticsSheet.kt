package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.BoardTheme
import com.example.game.DartStyle
import com.example.game.DartboardGeometry
import com.example.game.HighScoreRecords
import com.example.game.HighScoreRepository
import com.example.game.ThrowCharacter
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.EmeraldHit
import com.example.ui.theme.EmeraldHitDeep
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheElevated
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CosmeticsSheet(
    equippedTheme: BoardTheme,
    equippedDartStyle: DartStyle,
    selectedCharacter: ThrowCharacter,
    isProUnlocked: Boolean,
    highScores: HighScoreRecords,
    onEquipBoardTheme: (BoardTheme) -> Unit,
    onEquipDartStyle: (DartStyle) -> Unit,
    onOpenProUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Boards, 1 = Darts
    var previewTheme by remember(equippedTheme) { mutableStateOf(equippedTheme) }
    var previewDartStyle by remember(equippedDartStyle) { mutableStateOf(equippedDartStyle) }

    val editModeUnlockAll = com.example.game.GameUiState.UNLOCK_ALL_FEATURES_IN_EDIT_MODE
    val unlockedBoardsCount = BoardTheme.entries.count { editModeUnlockAll || it.isUnlocked(isProUnlocked, highScores) }
    val totalBoardsCount = BoardTheme.entries.size
    val unlockedDartsCount = DartStyle.entries.count { editModeUnlockAll || it.isUnlocked(isProUnlocked, highScores) }
    val totalDartsCount = DartStyle.entries.size
    val allMilestonesUnlocked = unlockedBoardsCount == totalBoardsCount && unlockedDartsCount == totalDartsCount

    val isPreviewBoardLocked = !(editModeUnlockAll || previewTheme.isUnlocked(isProUnlocked, highScores))
    val isPreviewDartLocked = !(editModeUnlockAll || previewDartStyle.isUnlocked(isProUnlocked, highScores))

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
                .testTag("cosmetics_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.cosmetics_sheet_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChalkIvory
                        )
                        Text(
                            text = stringResource(R.string.cosmetics_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = PewterMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_cosmetics_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            // Live Interactive Preview Stage
            CosmeticLivePreviewStage(
                boardTheme = previewTheme,
                dartStyle = previewDartStyle,
                character = selectedCharacter,
                isLockedPreview = isPreviewBoardLocked || isPreviewDartLocked
            )

            // Personal Best Efficiency & Time Milestone Banner
            MilestoneEfficiencySummaryBanner(
                highScores = highScores,
                unlockedBoardsCount = unlockedBoardsCount,
                totalBoardsCount = totalBoardsCount,
                unlockedDartsCount = unlockedDartsCount,
                totalDartsCount = totalDartsCount
            )

            // 2-Tab Selector: Boards | Darts (shows milestone unlock counts instead of prices)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = OcheSurface,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CosmeticTabPill(
                        label = stringResource(
                            R.string.cosmetics_tab_boards,
                            unlockedBoardsCount,
                            totalBoardsCount
                        ),
                        badge = if (unlockedBoardsCount == totalBoardsCount) {
                            stringResource(R.string.cosmetics_owned_badge)
                        } else {
                            stringResource(R.string.cosmetics_status_pack)
                        },
                        selected = activeTab == 0,
                        owned = unlockedBoardsCount == totalBoardsCount,
                        testTag = "cosmetics_tab_boards",
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 0 }
                    )
                    CosmeticTabPill(
                        label = stringResource(
                            R.string.cosmetics_tab_darts,
                            unlockedDartsCount,
                            totalDartsCount
                        ),
                        badge = if (unlockedDartsCount == totalDartsCount) {
                            stringResource(R.string.cosmetics_owned_badge)
                        } else {
                            stringResource(R.string.cosmetics_status_pack)
                        },
                        selected = activeTab == 1,
                        owned = unlockedDartsCount == totalDartsCount,
                        testTag = "cosmetics_tab_darts",
                        modifier = Modifier.weight(1f),
                        onClick = { activeTab = 1 }
                    )
                }
            }

            // Item Cards with Time & Dart Efficiency Milestones
            if (activeTab == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BoardTheme.entries.forEach { theme ->
                        val isMilestoneMet = editModeUnlockAll || theme.isMilestoneReached(highScores)
                        val isUnlocked = editModeUnlockAll || theme.isUnlocked(isProUnlocked, highScores)
                        val isEquipped = theme == equippedTheme
                        val isPreviewing = theme == previewTheme
                        BoardThemeCard(
                            theme = theme,
                            highScores = highScores,
                            isMilestoneMet = isMilestoneMet,
                            isUnlocked = isUnlocked,
                            isEquipped = isEquipped,
                            isPreviewing = isPreviewing,
                            onClick = {
                                previewTheme = theme
                                if (isUnlocked) {
                                    onEquipBoardTheme(theme)
                                } else if (!isProUnlocked && theme.requiresUnlock) {
                                    onDismiss()
                                    onOpenProUnlock()
                                }
                            }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DartStyle.entries.forEach { style ->
                        val isMilestoneMet = editModeUnlockAll || style.isMilestoneReached(highScores)
                        val isUnlocked = editModeUnlockAll || style.isUnlocked(isProUnlocked, highScores)
                        val isEquipped = style == equippedDartStyle
                        val isPreviewing = style == previewDartStyle
                        DartStyleCard(
                            style = style,
                            character = selectedCharacter,
                            highScores = highScores,
                            isMilestoneMet = isMilestoneMet,
                            isUnlocked = isUnlocked,
                            isEquipped = isEquipped,
                            isPreviewing = isPreviewing,
                            onClick = {
                                previewDartStyle = style
                                if (isUnlocked) {
                                    onEquipDartStyle(style)
                                } else if (!isProUnlocked && style.requiresUnlock) {
                                    onDismiss()
                                    onOpenProUnlock()
                                }
                            }
                        )
                    }
                }
            }

            // Bottom Footer: All Conquered banner OR Pro Full Game reminder (no separate prices for boards/darts)
            if (allMilestonesUnlocked) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = EmeraldHitDeep.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, EmeraldHit)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldHit,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.cosmetics_all_owned_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChalkIvory
                        )
                    }
                }
            } else if (!isProUnlocked) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = OcheSurface,
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cosmetics_pro_required_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = ChalkIvory.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenProUnlock()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("cosmetics_open_pro_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = OcheObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cosmetics_open_pro_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneEfficiencySummaryBanner(
    highScores: HighScoreRecords,
    unlockedBoardsCount: Int,
    totalBoardsCount: Int,
    unlockedDartsCount: Int,
    totalDartsCount: Int
) {
    val bestDarts = highScores.overallBestDarts
    val bestTime = highScores.overallBestTimeSeconds
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cosmetics_milestone_summary_banner"),
        shape = MaterialTheme.shapes.medium,
        color = OcheSurface,
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f))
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
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = stringResource(R.string.cosmetics_milestone_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = BrassGoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (bestDarts == null && bestTime == null) {
                        stringResource(R.string.cosmetics_milestone_banner_empty)
                    } else {
                        stringResource(
                            R.string.cosmetics_milestone_banner_stats,
                            bestDarts?.let { "$it darts" } ?: "—",
                            bestTime?.let { HighScoreRepository.formatDuration(it) } ?: "—"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkIvory
                )
                Text(
                    text = "$unlockedBoardsCount/$totalBoardsCount Boards • $unlockedDartsCount/$totalDartsCount Dart Sets Unlocked",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldHit
                )
            }
        }
    }
}

@Composable
private fun CosmeticLivePreviewStage(
    boardTheme: BoardTheme,
    dartStyle: DartStyle,
    character: ThrowCharacter,
    isLockedPreview: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .testTag("cosmetics_live_preview"),
        shape = MaterialTheme.shapes.large,
        color = boardTheme.backdropBottom,
        border = BorderStroke(1.25.dp, boardTheme.outerRimColor.copy(alpha = 0.75f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(boardTheme.backdropTop, boardTheme.backdropBottom)
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val boardCenter = Offset(size.width * 0.28f, size.height * 0.52f)
                val boardRadius = min(size.width * 0.24f, size.height * 0.44f)

                drawMiniBoard(
                    center = boardCenter,
                    radius = boardRadius,
                    theme = boardTheme,
                    drawCrosslineBeam = true
                )

                // Stylized flying dart + trail preview on the right half
                val dartPos = Offset(size.width * 0.73f, size.height * 0.52f)
                val trailStart = Offset(size.width * 0.50f, size.height * 0.66f)
                val trailColor = dartStyle.resolveTrail(character)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(trailColor.copy(alpha = 0f), trailColor.copy(alpha = 0.72f)),
                        start = trailStart,
                        end = dartPos
                    ),
                    start = trailStart,
                    end = dartPos,
                    strokeWidth = boardRadius * 0.14f,
                    cap = StrokeCap.Round
                )

                drawPerspectiveDartBody(
                    position = dartPos,
                    angleDegrees = -22f,
                    scale = 2.65f,
                    boardRadius = boardRadius,
                    character = character,
                    dartStyle = dartStyle,
                    alpha = 1f
                )
            }

            // Top-right caption pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                shape = RoundedCornerShape(50),
                color = OcheObsidian.copy(alpha = 0.78f),
                border = BorderStroke(
                    1.dp,
                    if (isLockedPreview) BrassGold else EmeraldHit
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isLockedPreview) Icons.Rounded.Visibility else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isLockedPreview) BrassGoldBright else EmeraldHit,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isLockedPreview) R.string.cosmetics_preview_locked else R.string.cosmetics_preview_equipped
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLockedPreview) BrassGoldBright else EmeraldHit
                    )
                }
            }

            // Bottom labels showing active preview combo
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = boardTheme.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = ChalkIvory
                )
                Text(
                    text = dartStyle.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = PewterMuted
                )
            }
        }
    }
}

@Composable
private fun CosmeticTabPill(
    label: String,
    badge: String,
    selected: Boolean,
    owned: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) BrassGold else OcheSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OcheObsidian else ChalkIvory
        )
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = when {
                selected -> OcheObsidian.copy(alpha = 0.22f)
                owned -> EmeraldHitDeep
                else -> OcheElevated
            }
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    selected -> OcheObsidian
                    owned -> EmeraldHit
                    else -> BrassGoldBright
                },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun BoardThemeCard(
    theme: BoardTheme,
    highScores: HighScoreRecords,
    isMilestoneMet: Boolean,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isPreviewing: Boolean,
    onClick: () -> Unit
) {
    val progress = theme.milestoneProgressFraction(highScores)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("board_theme_${theme.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = when {
            isEquipped -> EmeraldHitDeep.copy(alpha = 0.45f)
            isPreviewing -> BrassGoldDim.copy(alpha = 0.55f)
            else -> OcheSurface
        },
        border = BorderStroke(
            width = if (isEquipped || isPreviewing) 1.5.dp else 1.dp,
            color = when {
                isEquipped -> EmeraldHit
                isPreviewing -> BrassGold
                else -> OcheBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mini Live Board Swatch
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(theme.backdropBottom),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawMiniBoard(
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = min(size.width, size.height) * 0.46f,
                            theme = theme,
                            drawCrosslineBeam = false
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkIvory
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }

                CosmeticStatusPill(
                    isEquipped = isEquipped,
                    isUnlocked = isUnlocked,
                    isFree = !theme.requiresUnlock,
                    isPreviewing = isPreviewing
                )
            }

            if (theme.requiresUnlock) {
                MilestoneRequirementStrip(
                    milestoneTitle = theme.milestoneTitle,
                    requirementLabel = theme.milestoneRequirementLabel(),
                    deltaSummary = theme.milestoneDeltaSummary(highScores),
                    progressFraction = progress,
                    isMilestoneMet = isMilestoneMet
                )
            }
        }
    }
}

@Composable
private fun DartStyleCard(
    style: DartStyle,
    character: ThrowCharacter,
    highScores: HighScoreRecords,
    isMilestoneMet: Boolean,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isPreviewing: Boolean,
    onClick: () -> Unit
) {
    val progress = style.milestoneProgressFraction(highScores)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("dart_style_${style.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = when {
            isEquipped -> EmeraldHitDeep.copy(alpha = 0.45f)
            isPreviewing -> BrassGoldDim.copy(alpha = 0.55f)
            else -> OcheSurface
        },
        border = BorderStroke(
            width = if (isEquipped || isPreviewing) 1.5.dp else 1.dp,
            color = when {
                isEquipped -> EmeraldHit
                isPreviewing -> BrassGold
                else -> OcheBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Mini Rendered Steel-Tip Dart Swatch
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 44.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(OcheObsidian),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width * 0.58f, size.height * 0.52f)
                        drawPerspectiveDartBody(
                            position = center,
                            angleDegrees = -18f,
                            scale = 3.2f,
                            boardRadius = size.height * 0.85f,
                            character = character,
                            dartStyle = style,
                            alpha = 1f
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = style.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalkIvory
                    )
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }

                CosmeticStatusPill(
                    isEquipped = isEquipped,
                    isUnlocked = isUnlocked,
                    isFree = !style.requiresUnlock,
                    isPreviewing = isPreviewing
                )
            }

            if (style.requiresUnlock) {
                MilestoneRequirementStrip(
                    milestoneTitle = style.milestoneTitle,
                    requirementLabel = style.milestoneRequirementLabel(),
                    deltaSummary = style.milestoneDeltaSummary(highScores),
                    progressFraction = progress,
                    isMilestoneMet = isMilestoneMet
                )
            }
        }
    }
}

@Composable
private fun MilestoneRequirementStrip(
    milestoneTitle: String,
    requirementLabel: String,
    deltaSummary: String,
    progressFraction: Float,
    isMilestoneMet: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(OcheObsidian.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = milestoneTitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isMilestoneMet) EmeraldHit else BrassGoldBright,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.cosmetics_milestone_target_badge, requirementLabel),
                style = MaterialTheme.typography.labelSmall,
                color = if (isMilestoneMet) EmeraldHit else ChalkIvory
            )
        }
        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50)),
            color = if (isMilestoneMet) EmeraldHit else BrassGold,
            trackColor = OcheElevated
        )
        Text(
            text = deltaSummary,
            style = MaterialTheme.typography.bodySmall,
            color = if (isMilestoneMet) EmeraldHit.copy(alpha = 0.92f) else PewterMuted
        )
    }
}

@Composable
private fun CosmeticStatusPill(
    isEquipped: Boolean,
    isUnlocked: Boolean,
    isFree: Boolean,
    isPreviewing: Boolean
) {
    when {
        isEquipped -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldHitDeep,
                border = BorderStroke(1.dp, EmeraldHit)
            ) {
                Text(
                    text = stringResource(R.string.cosmetics_status_equipped),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldHit,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        isUnlocked -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = OcheElevated,
                border = BorderStroke(1.dp, OcheBorder)
            ) {
                Text(
                    text = stringResource(
                        if (isFree) R.string.cosmetics_status_free else R.string.cosmetics_status_equip
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChalkIvory,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        else -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPreviewing) BrassGold else BrassGoldDim,
                border = BorderStroke(1.dp, BrassGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.cd_cosmetic_locked),
                        tint = if (isPreviewing) OcheObsidian else BrassGoldBright,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(
                            if (isPreviewing) R.string.cosmetics_status_preview else R.string.cosmetics_status_pack
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPreviewing) OcheObsidian else BrassGoldBright
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniBoard(
    center: Offset,
    radius: Float,
    theme: BoardTheme,
    drawCrosslineBeam: Boolean
) {
    val doubleOuterR = radius * DartboardGeometry.DOUBLE_OUTER_RADIUS
    val doubleInnerR = radius * DartboardGeometry.DOUBLE_INNER_RADIUS
    val trebleOuterR = radius * DartboardGeometry.TREBLE_OUTER_RADIUS
    val trebleInnerR = radius * DartboardGeometry.TREBLE_INNER_RADIUS
    val outerBullR = radius * DartboardGeometry.OUTER_BULL_RADIUS
    val innerBullR = radius * DartboardGeometry.INNER_BULL_RADIUS

    drawCircle(color = theme.surroundColor, radius = radius, center = center)
    drawCircle(
        color = theme.outerRimColor,
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.04f).coerceAtLeast(1.5f))
    )

    for (i in 0 until 20) {
        val startA = DartboardGeometry.wedgeStartDegrees(i)
        val sweep = DartboardGeometry.WEDGE_SWEEP_DEGREES
        val isEven = i % 2 == 0
        val singleColor = if (isEven) theme.singleDark else theme.singleLight
        val ringColor = if (isEven) theme.ringPrimary else theme.ringSecondary

        drawArc(
            color = singleColor,
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = true,
            topLeft = Offset(center.x - doubleInnerR, center.y - doubleInnerR),
            size = Size(doubleInnerR * 2f, doubleInnerR * 2f)
        )
        val doubleMid = (doubleInnerR + doubleOuterR) / 2f
        drawArc(
            color = ringColor,
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - doubleMid, center.y - doubleMid),
            size = Size(doubleMid * 2f, doubleMid * 2f),
            style = Stroke(width = (doubleOuterR - doubleInnerR).coerceAtLeast(1.2f))
        )
        val trebleMid = (trebleInnerR + trebleOuterR) / 2f
        drawArc(
            color = ringColor,
            startAngle = startA,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - trebleMid, center.y - trebleMid),
            size = Size(trebleMid * 2f, trebleMid * 2f),
            style = Stroke(width = (trebleOuterR - trebleInnerR).coerceAtLeast(1.2f))
        )
    }

    drawCircle(color = theme.outerBull, radius = outerBullR, center = center)
    drawCircle(color = theme.innerBull, radius = innerBullR, center = center)
    drawCircle(
        color = theme.spiderWire.copy(alpha = 0.42f),
        radius = doubleOuterR,
        center = center,
        style = Stroke(width = 0.75f)
    )

    if (drawCrosslineBeam) {
        val beamMid = (doubleInnerR + doubleOuterR) / 2f
        drawLine(
            color = theme.beamGlow.copy(alpha = 0.35f),
            start = Offset(center.x - beamMid, center.y),
            end = Offset(center.x + beamMid, center.y),
            strokeWidth = (radius * 0.08f).coerceAtLeast(3f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = theme.beamCore,
            start = Offset(center.x - beamMid, center.y),
            end = Offset(center.x + beamMid, center.y),
            strokeWidth = (radius * 0.025f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        )
    }
}
