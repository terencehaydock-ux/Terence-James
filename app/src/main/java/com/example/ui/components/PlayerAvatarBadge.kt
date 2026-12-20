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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ThrowCharacter
import com.example.profile.PlayerAvatarIcon
import com.example.ui.theme.AppPalette

/**
 * Renders the player's chosen profile avatar: either their equipped photorealistic thrower portrait
 * ([PlayerAvatarIcon.CHARACTER]) or a custom metallic-rimmed darts medallion icon.
 */
@Composable
fun PlayerAvatarBadge(
    avatarIcon: PlayerAvatarIcon,
    character: ThrowCharacter,
    size: Dp,
    borderColor: Color,
    borderWidth: Dp = 2.dp,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    if (avatarIcon == PlayerAvatarIcon.CHARACTER) {
        Image(
            painter = painterResource(id = character.avatarRes),
            contentDescription = contentDescription ?: character.displayName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(borderWidth, borderColor, CircleShape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(avatarIcon.backgroundTop, avatarIcon.backgroundBottom)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                avatarIcon.rimColor.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            center = Offset(this.size.width * 0.5f, this.size.height * 0.36f),
                            radius = this.size.minDimension * 0.62f
                        )
                    )
                }
                .border(
                    width = borderWidth,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            borderColor,
                            avatarIcon.rimColor.copy(alpha = 0.72f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = avatarIcon.icon,
                contentDescription = contentDescription ?: avatarIcon.label,
                tint = avatarIcon.accentTint,
                modifier = Modifier.size(size * 0.54f)
            )
        }
    }
}

/**
 * Interactive 4-column grid of custom player avatar icons displayed inside the Player Profile
 * settings screen, allowing instant customization of the player's oche badge.
 */
@Composable
fun PlayerAvatarIconPickerSection(
    selectedAvatarIcon: PlayerAvatarIcon,
    selectedCharacter: ThrowCharacter,
    palette: AppPalette,
    onSelectAvatarIcon: (PlayerAvatarIcon) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("player_avatar_picker_section"),
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_avatar_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryBright
                    )
                    Text(
                        text = stringResource(R.string.profile_avatar_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.primaryDim.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = selectedAvatarIcon.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val rows = PlayerAvatarIcon.entries.chunked(4)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rows.forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowIcons.forEach { iconOption ->
                            val isSelected = iconOption == selectedAvatarIcon
                            AvatarIconTile(
                                iconOption = iconOption,
                                character = selectedCharacter,
                                isSelected = isSelected,
                                palette = palette,
                                onClick = { onSelectAvatarIcon(iconOption) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(4 - rowIcons.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarIconTile(
    iconOption: PlayerAvatarIcon,
    character: ThrowCharacter,
    isSelected: Boolean,
    palette: AppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("avatar_icon_option_${iconOption.id.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            palette.primaryDim.copy(alpha = 0.52f)
        } else {
            palette.surfaceElevated.copy(alpha = 0.58f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) palette.primaryBright else palette.border.copy(alpha = 0.7f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                PlayerAvatarBadge(
                    avatarIcon = iconOption,
                    character = character,
                    size = 44.dp,
                    borderColor = if (isSelected) palette.primaryBright else iconOption.rimColor.copy(alpha = 0.75f),
                    borderWidth = if (isSelected) 2.2.dp else 1.4.dp,
                    contentDescription = stringResource(R.string.cd_select_avatar_icon, iconOption.label)
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.primaryBright)
                            .border(1.5.dp, palette.bgBottom, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.profile_avatar_selected_badge),
                            tint = palette.bgBottom,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                        )
                    }
                }
            }
            Text(
                text = iconOption.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) palette.primaryBright else palette.textPrimary.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
