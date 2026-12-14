package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ThrowCharacter
import com.example.ui.theme.AppPalette

/**
 * Container-driven adaptive form-factor modes so Crossline Darts maximizes the
 * playable dartboard dimensions on phones, foldables, and tablets in both orientations.
 */
enum class ArenaLayoutMode {
    /** Compact phone portrait (< 600dp wide, taller than wide). */
    MOBILE_PORTRAIT,

    /** Phone landscape (wider than tall, height < 520dp or width < 760dp). */
    MOBILE_LANDSCAPE,

    /** Tablet or unfolded foldable portrait (>= 600dp wide, taller than wide). */
    TABLET_PORTRAIT,

    /** Tablet / ChromeOS / large foldable landscape (>= 760dp wide and >= 520dp tall). */
    TABLET_LANDSCAPE
}

object ArenaLayoutPolicy {
    /**
     * Pure container-dimension classifier (based on available BoxWithConstraints dp,
     * never hardcoded display metrics) for reliable multi-window & foldable adaptation.
     */
    fun classify(widthDp: Float, heightDp: Float): ArenaLayoutMode {
        val isLandscape = widthDp > heightDp
        return when {
            isLandscape && widthDp >= 760f && heightDp >= 520f -> ArenaLayoutMode.TABLET_LANDSCAPE
            isLandscape && widthDp >= 520f -> ArenaLayoutMode.MOBILE_LANDSCAPE
            widthDp >= 600f -> ArenaLayoutMode.TABLET_PORTRAIT
            else -> ArenaLayoutMode.MOBILE_PORTRAIT
        }
    }

    /**
     * Computes the ideal right-hand command console width in landscape so the hero dartboard
     * receives maximum square diameter while keeping controls comfortable and readable.
     */
    fun landscapeConsoleWidthDp(totalWidthDp: Float, totalHeightDp: Float, railWidthDp: Float): Float {
        val isTablet = classify(totalWidthDp, totalHeightDp) == ArenaLayoutMode.TABLET_LANDSCAPE
        val minConsole = if (isTablet) 308f else 236f
        val maxConsole = if (isTablet) 390f else 296f
        val spacingAllowance = if (isTablet) 36f else 22f
        // Reserve full vertical height for the square dartboard first; give remaining width to console
        val maxPossibleBoard = (totalHeightDp - 12f).coerceAtLeast(240f)
        val leftoverForConsole = totalWidthDp - railWidthDp - spacingAllowance - maxPossibleBoard
        return leftoverForConsole.coerceIn(minConsole, maxConsole)
    }
}

/**
 * Ergonomic vertical Navigation Rail used in Tablet Landscape and Mobile Landscape modes.
 * Eliminates the top header bar so the dartboard can stretch from top edge to bottom edge
 * of the safe area for maximum playable diameter.
 */
@Composable
fun ArenaNavigationRail(
    selectedCharacter: ThrowCharacter,
    isMultiplayerActive: Boolean,
    palette: AppPalette,
    compact: Boolean,
    onCyclePalette: () -> Unit,
    onOpenCharacterPicker: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenCosmetics: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val railWidth: Dp = if (compact) 58.dp else 72.dp
    Surface(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .testTag("arena_navigation_rail"),
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        color = palette.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.9f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = if (compact) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
        ) {
            // Compact Crossline Brand Crest
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.primaryDim.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.primaryBright.copy(alpha = 0.85f))
                ) {
                    Text(
                        text = "CL",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (compact) 12.sp else 14.sp,
                            letterSpacing = 1.sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = palette.primaryBright,
                        modifier = Modifier.padding(
                            horizontal = if (compact) 7.dp else 10.dp,
                            vertical = if (compact) 3.dp else 4.dp
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .width(if (compact) 28.dp else 36.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, palette.primaryBright, Color.Transparent)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 1.dp else 2.dp))

            // 1. Thrower Character Picker
            RailActionButton(
                label = selectedCharacter.shortName,
                labelColor = palette.textPrimary,
                containerColor = palette.surfaceElevated.copy(alpha = 0.72f),
                borderColor = selectedCharacter.dartFlightPrimary.copy(alpha = 0.6f),
                testTag = "character_picker_button",
                compact = compact,
                onClick = onOpenCharacterPicker
            ) {
                Image(
                    painter = painterResource(id = selectedCharacter.avatarRes),
                    contentDescription = stringResource(R.string.cd_character_button),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (compact) 20.dp else 24.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, selectedCharacter.dartFlightPrimary.copy(alpha = 0.95f), CircleShape)
                )
            }

            // 2. Theme Palette Switcher
            RailActionButton(
                label = stringResource(R.string.dock_label_theme),
                labelColor = palette.primaryBright,
                containerColor = palette.primaryDim.copy(alpha = 0.55f),
                borderColor = palette.primaryAccent.copy(alpha = 0.7f),
                testTag = "palette_cycle_button",
                compact = compact,
                onClick = onCyclePalette
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-4).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 11.dp else 13.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBright)
                            .border(1.dp, palette.bgBottom, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(if (compact) 11.dp else 13.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryAccent)
                            .border(1.dp, palette.bgBottom, CircleShape)
                    )
                }
            }

            // 3. Multiplayer / VS AI & Online
            RailActionButton(
                label = stringResource(if (isMultiplayerActive) R.string.dock_label_vs_live else R.string.dock_label_vs),
                labelColor = if (isMultiplayerActive) palette.hitColor else palette.primaryBright,
                containerColor = if (isMultiplayerActive) palette.hitDeep.copy(alpha = 0.88f) else palette.surfaceElevated.copy(alpha = 0.45f),
                borderColor = if (isMultiplayerActive) palette.hitColor.copy(alpha = 0.85f) else palette.border.copy(alpha = 0.5f),
                testTag = "multiplayer_button",
                compact = compact,
                onClick = onOpenMultiplayer
            ) {
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = stringResource(R.string.cd_multiplayer_button),
                    tint = if (isMultiplayerActive) palette.hitColor else palette.primaryBright,
                    modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                )
            }

            // 4. Boards & Darts Upgrades
            RailActionButton(
                label = stringResource(R.string.dock_label_gear),
                labelColor = palette.textPrimary,
                containerColor = palette.surfaceElevated.copy(alpha = 0.45f),
                borderColor = palette.border.copy(alpha = 0.5f),
                testTag = "cosmetics_button",
                compact = compact,
                onClick = onOpenCosmetics
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_cosmetics_button),
                    tint = palette.primaryBright,
                    modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            // 5. New Game
            RailActionButton(
                label = stringResource(R.string.dock_label_new),
                labelColor = palette.textMuted,
                containerColor = palette.surfaceElevated.copy(alpha = 0.35f),
                borderColor = palette.border.copy(alpha = 0.4f),
                testTag = "restart_button",
                compact = compact,
                onClick = onRestart
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_restart_button),
                    tint = palette.textPrimary,
                    modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                )
            }

            // 6. Rules & Settings
            RailActionButton(
                label = stringResource(R.string.dock_label_rules),
                labelColor = palette.textMuted,
                containerColor = palette.surfaceElevated.copy(alpha = 0.35f),
                borderColor = palette.border.copy(alpha = 0.4f),
                testTag = "settings_button",
                compact = compact,
                onClick = onOpenSettings
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    tint = palette.textPrimary,
                    modifier = Modifier.size(if (compact) 18.dp else 21.dp)
                )
            }
        }
    }
}

@Composable
private fun RailActionButton(
    label: String,
    labelColor: Color,
    containerColor: Color,
    borderColor: Color,
    testTag: String,
    compact: Boolean,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 48.dp else 56.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(11.dp),
        color = containerColor,
        border = BorderStroke(0.85.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = if (compact) 3.dp else 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier.height(if (compact) 20.dp else 24.dp),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 10.5.sp
                ),
                fontWeight = FontWeight.Bold,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
