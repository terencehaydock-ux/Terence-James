package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ThrowCharacter
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.BrassGoldDim
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.OcheBorder
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.OcheSurface
import com.example.ui.theme.PewterMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterPickerSheet(
    selectedCharacter: ThrowCharacter,
    isProUnlocked: Boolean,
    onSelectCharacter: (ThrowCharacter) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OcheSlate,
        contentColor = ChalkIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .testTag("character_picker_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.character_sheet_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkIvory
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.character_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_character_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = PewterMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 26.dp)
            ) {
                items(ThrowCharacter.entries, key = { it.name }) { character ->
                    val isLocked = character.requiresPro && !isProUnlocked
                    CharacterOptionCard(
                        character = character,
                        isSelected = character == selectedCharacter,
                        isLocked = isLocked,
                        onClick = {
                            onSelectCharacter(character)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterOptionCard(
    character: ThrowCharacter,
    isSelected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("character_option_${character.name.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) BrassGoldDim.copy(alpha = 0.72f) else OcheSurface,
        border = BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color = if (isSelected) BrassGold else OcheBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Generated character portrait avatar
            Image(
                painter = painterResource(id = character.avatarRes),
                contentDescription = character.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) BrassGoldBright else character.dartFlightPrimary.copy(alpha = 0.7f),
                        shape = CircleShape
                    )
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = character.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelected) BrassGoldBright else ChalkIvory
                    )
                    if (isLocked) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = BrassGoldDim,
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.cd_pro_locked),
                                    tint = BrassGoldBright,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = stringResource(R.string.pro_tag),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGoldBright
                                )
                            }
                        }
                    }
                }
                Text(
                    text = character.nickname,
                    style = MaterialTheme.typography.labelSmall,
                    color = character.dartFlightPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = character.styleSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = PewterMuted
                )
            }

            // Mini signature dart preview + selected check
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                } else if (isLocked) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = stringResource(R.string.cd_pro_locked),
                        tint = BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(character.sleevePrimary)
                            .border(1.5.dp, character.sleeveAccent, CircleShape)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .width(46.dp)
                        .height(22.dp)
                ) {
                    drawPerspectiveDartBody(
                        position = Offset(size.width * 0.56f, size.height * 0.50f),
                        angleDegrees = -14f,
                        scale = 0.76f,
                        boardRadius = size.width * 2.7f,
                        character = character,
                        alpha = 1f
                    )
                }
            }
        }
    }
}
