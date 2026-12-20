package com.example.profile

import androidx.annotation.Keep
import com.example.competition.GlobalLeaderboardEntry
import com.example.game.ThrowCharacter
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Public darts player profile stored at `/player_profiles/{userId}`.
 * Contains no private PII; every field matches `firestore.rules` bounds 1:1.
 */
@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val characterId: String = ThrowCharacter.MAYA.name,
    val avatarIconId: String = PlayerAvatarIcon.CHARACTER.id,
    val homePub: String = "",
    val location: String = "",
    val dartSetup: String = "",
    val bio: String = "",
    val visibility: String = VISIBILITY_PUBLIC,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun characterOrDefault(): ThrowCharacter =
        ThrowCharacter.entries.firstOrNull { it.name == characterId } ?: ThrowCharacter.MAYA

    fun avatarIconOrDefault(): PlayerAvatarIcon =
        PlayerAvatarIcon.fromId(avatarIconId)

    fun hasCustomDetails(): Boolean =
        homePub.isNotBlank() || location.isNotBlank() || dartSetup.isNotBlank() || bio.isNotBlank()

    companion object {
        const val VISIBILITY_PUBLIC = "PUBLIC"
        const val MAX_DISPLAY_NAME_LENGTH = 40
        const val MAX_HOME_PUB_LENGTH = 60
        const val MAX_LOCATION_LENGTH = 50
        const val MAX_DART_SETUP_LENGTH = 60
        const val MAX_BIO_LENGTH = 180
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun isValidUserId(uid: String): Boolean = VALID_ID_REGEX.matches(uid)
    }
}

/**
 * Sanitized profile draft guaranteed to satisfy `isValidPlayerProfile` in `firestore.rules`.
 */
data class SanitizedPlayerProfileDraft(
    val displayName: String,
    val character: ThrowCharacter,
    val avatarIcon: PlayerAvatarIcon,
    val homePub: String,
    val location: String,
    val dartSetup: String,
    val bio: String
)

object PlayerProfileValidator {
    fun sanitize(
        displayName: String,
        character: ThrowCharacter,
        avatarIcon: PlayerAvatarIcon = PlayerAvatarIcon.CHARACTER,
        homePub: String,
        location: String,
        dartSetup: String,
        bio: String
    ): Result<SanitizedPlayerProfileDraft> {
        val cleanName = displayName.trim().take(PlayerProfile.MAX_DISPLAY_NAME_LENGTH)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a darts nickname (1–40 characters)."))
        }
        return Result.success(
            SanitizedPlayerProfileDraft(
                displayName = cleanName,
                character = character,
                avatarIcon = avatarIcon,
                homePub = homePub.trim().take(PlayerProfile.MAX_HOME_PUB_LENGTH),
                location = location.trim().take(PlayerProfile.MAX_LOCATION_LENGTH),
                dartSetup = dartSetup.trim().take(PlayerProfile.MAX_DART_SETUP_LENGTH),
                bio = bio.trim().take(PlayerProfile.MAX_BIO_LENGTH)
            )
        )
    }
}

sealed interface PlayerProfileUiState {
    data object Loading : PlayerProfileUiState
    data class Ready(val profile: PlayerProfile?) : PlayerProfileUiState
    data class Error(val message: String) : PlayerProfileUiState
}

sealed interface ProfileSaveStatus {
    data object Idle : ProfileSaveStatus
    data object Saving : ProfileSaveStatus
    data object Saved : ProfileSaveStatus
    data class Error(val message: String) : ProfileSaveStatus
}

/**
 * Combined public profile + Doubles/Trebles competition showcase shown when tapping any player
 * on the global leaderboard or Top 8 bracket.
 */
data class InspectedPlayerShowcase(
    val userId: String,
    val fallbackDisplayName: String,
    val fallbackCharacter: ThrowCharacter,
    val profile: PlayerProfile?,
    val doublesEntry: GlobalLeaderboardEntry?,
    val treblesEntry: GlobalLeaderboardEntry?,
    val isLoadingProfile: Boolean = false,
    val errorMessage: String? = null
) {
    val effectiveDisplayName: String
        get() = profile?.displayName?.takeIf { it.isNotBlank() }
            ?: doublesEntry?.displayName?.takeIf { it.isNotBlank() }
            ?: treblesEntry?.displayName?.takeIf { it.isNotBlank() }
            ?: fallbackDisplayName

    val effectiveCharacter: ThrowCharacter
        get() = profile?.characterOrDefault() ?: fallbackCharacter

    val effectiveAvatarIcon: PlayerAvatarIcon
        get() = profile?.avatarIconOrDefault() ?: PlayerAvatarIcon.CHARACTER

    val effectiveHomePub: String
        get() = profile?.homePub?.takeIf { it.isNotBlank() }
            ?: doublesEntry?.venueName?.takeIf { it.isNotBlank() }
            ?: treblesEntry?.venueName?.takeIf { it.isNotBlank() }
            ?: ""
}
