package com.example.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Curated darts & pub-arena custom player avatar medallions selectable from Player Profile settings.
 * [CHARACTER] renders the player's equipped photorealistic thrower portrait; all other options
 * render a metallic-rimmed custom emblem medallion synced locally and to `/player_profiles/{uid}`.
 */
enum class PlayerAvatarIcon(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val accentTint: Color,
    val rimColor: Color
) {
    CHARACTER(
        id = "CHARACTER",
        label = "Thrower",
        icon = Icons.Rounded.Person,
        backgroundTop = Color(0xFF28313B),
        backgroundBottom = Color(0xFF14191F),
        accentTint = Color(0xFFF5D07B),
        rimColor = Color(0xFFE5B24C)
    ),
    BULLSEYE(
        id = "BULLSEYE",
        label = "Bullseye",
        icon = Icons.Rounded.GpsFixed,
        backgroundTop = Color(0xFF8B1E1E),
        backgroundBottom = Color(0xFF340B0B),
        accentTint = Color(0xFFFFE4A3),
        rimColor = Color(0xFFEF4444)
    ),
    CROWN(
        id = "CROWN",
        label = "Oche Crown",
        icon = Icons.Rounded.WorkspacePremium,
        backgroundTop = Color(0xFF8A5D12),
        backgroundBottom = Color(0xFF2B1C06),
        accentTint = Color(0xFFFFF3C4),
        rimColor = Color(0xFFF5C451)
    ),
    LIGHTNING(
        id = "LIGHTNING",
        label = "9-Darter",
        icon = Icons.Rounded.Bolt,
        backgroundTop = Color(0xFF9A5B06),
        backgroundBottom = Color(0xFF1F160A),
        accentTint = Color(0xFFFDE047),
        rimColor = Color(0xFFFACC15)
    ),
    FLAME(
        id = "FLAME",
        label = "Hot Streak",
        icon = Icons.Rounded.LocalFireDepartment,
        backgroundTop = Color(0xFF9A2D0F),
        backgroundBottom = Color(0xFF2A0C06),
        accentTint = Color(0xFFFFB26B),
        rimColor = Color(0xFFF97316)
    ),
    TROPHY(
        id = "TROPHY",
        label = "Champion",
        icon = Icons.Rounded.EmojiEvents,
        backgroundTop = Color(0xFF6E531A),
        backgroundBottom = Color(0xFF1F1707),
        accentTint = Color(0xFFFFE79E),
        rimColor = Color(0xFFEAB308)
    ),
    SHIELD(
        id = "SHIELD",
        label = "Pub Captain",
        icon = Icons.Rounded.Shield,
        backgroundTop = Color(0xFF14532D),
        backgroundBottom = Color(0xFF072312),
        accentTint = Color(0xFF86EFAC),
        rimColor = Color(0xFF22C55E)
    ),
    STAR(
        id = "STAR",
        label = "All-Star",
        icon = Icons.Rounded.Stars,
        backgroundTop = Color(0xFF1D4ED8),
        backgroundBottom = Color(0xFF0B1C4E),
        accentTint = Color(0xFFBFDBFE),
        rimColor = Color(0xFF60A5FA)
    ),
    DIAMOND(
        id = "DIAMOND",
        label = "Double Top",
        icon = Icons.Rounded.Diamond,
        backgroundTop = Color(0xFF0E7490),
        backgroundBottom = Color(0xFF082732),
        accentTint = Color(0xFFCFFAFE),
        rimColor = Color(0xFF38BDF8)
    ),
    PUB_MUG(
        id = "PUB_MUG",
        label = "Pub Regular",
        icon = Icons.Rounded.LocalBar,
        backgroundTop = Color(0xFF6B3618),
        backgroundBottom = Color(0xFF261207),
        accentTint = Color(0xFFFDE68A),
        rimColor = Color(0xFFD97706)
    ),
    PRECISION(
        id = "PRECISION",
        label = "Sniper",
        icon = Icons.Rounded.MyLocation,
        backgroundTop = Color(0xFF065F46),
        backgroundBottom = Color(0xFF04221B),
        accentTint = Color(0xFF6EE7B7),
        rimColor = Color(0xFF10B981)
    ),
    ROCKET(
        id = "ROCKET",
        label = "Speed Run",
        icon = Icons.Rounded.RocketLaunch,
        backgroundTop = Color(0xFF6D28D9),
        backgroundBottom = Color(0xFF210B47),
        accentTint = Color(0xFFE9D5FF),
        rimColor = Color(0xFFA855F7)
    );

    companion object {
        fun fromId(rawId: String?): PlayerAvatarIcon =
            entries.firstOrNull { it.id == rawId } ?: CHARACTER
    }
}
