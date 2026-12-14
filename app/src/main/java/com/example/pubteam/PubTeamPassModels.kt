package com.example.pubteam

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Registered 10-Player Pub Darts Team Pass stored in `/pub_team_passes/{passCode}`.
 * Allows a pub to purchase 10 full-game downloads for the price of 8 (£15.92 vs £19.90)
 * and send a shareable invite link/code to each member of the pub's darts team.
 */
@Keep
@IgnoreExtraProperties
data class PubTeamPass(
    @DocumentId val id: String = "",
    val passCode: String = "",
    val pubName: String = "",
    val captainId: String = "",
    val captainName: String = "",
    val totalSeats: Long = TOTAL_TEAM_SEATS,
    val claimedSeatCount: Long = 1L,
    val claimedMemberIds: List<String> = emptyList(),
    val claimedMemberNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingSeats: Int
        get() = (totalSeats - claimedSeatCount).coerceAtLeast(0L).toInt()

    val isFull: Boolean
        get() = claimedSeatCount >= totalSeats

    companion object {
        const val TOTAL_TEAM_SEATS = 10L
        const val PAID_EQUIVALENT_SEATS = 8
        const val SINGLE_PRO_PRICE_GBP = 1.99
        const val PUB_10_PACK_PRICE_GBP = 15.92 // 8 * £1.99 = £15.92 (10 downloads for the price of 8)
        const val PUB_10_PACK_SAVINGS_GBP = 3.98 // 2 free downloads (£3.98 saved / 20% off)
        const val DEFAULT_APP_PACKAGE = "com.aistudio.crosslinedarts.kxpqzm"
        const val OFFICIAL_WEBSITE_URL = "https://crosslinedarts.co.uk"

        private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val PASS_CODE_REGEX = Regex("^[A-Z0-9]{8}$")
        private val LINK_CODE_EXTRACT_REGEX = Regex("(?:code=|pub_pass(?:%3D|=))([A-Za-z0-9]{8})")

        /**
         * Generates an 8-character uppercase alphanumeric Pub Team invite code prefixed with "PUB"
         * (e.g. `PUB7K9M2`) that strictly satisfies `isValidPubPassCode` in `firestore.rules`.
         */
        fun generatePassCode(randomNextInt: (Int) -> Int): String {
            val suffix = buildString(5) {
                repeat(5) {
                    val idx = randomNextInt(CODE_ALPHABET.length).coerceIn(0, CODE_ALPHABET.lastIndex)
                    append(CODE_ALPHABET[idx])
                }
            }
            return "PUB$suffix"
        }

        fun isValidPassCode(code: String): Boolean =
            PASS_CODE_REGEX.matches(code.trim().uppercase())

        /**
         * Extracts a normalized 8-character uppercase pass code from either a raw code,
         * a deep link (`https://crosslinedarts.co.uk/pub-team?code=PUB7K9M2`),
         * a custom scheme (`crosslinedarts://pub-team?code=PUB7K9M2`),
         * or a Google Play Store referrer link.
         */
        fun extractPassCode(rawInput: String): String? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null
            val direct = trimmed.uppercase()
            if (PASS_CODE_REGEX.matches(direct)) {
                return direct
            }
            val match = LINK_CODE_EXTRACT_REGEX.find(trimmed)
            val candidate = match?.groupValues?.getOrNull(1)?.uppercase()
            return candidate?.takeIf { PASS_CODE_REGEX.matches(it) }
        }

        fun buildAppDeepLink(passCode: String): String {
            val clean = passCode.trim().uppercase()
            return "$OFFICIAL_WEBSITE_URL/pub-team?code=$clean"
        }

        fun buildPlayStoreDownloadLink(
            passCode: String,
            packageName: String = DEFAULT_APP_PACKAGE
        ): String {
            val clean = passCode.trim().uppercase()
            return "https://play.google.com/store/apps/details?id=$packageName&referrer=pub_pass%3D$clean"
        }

        /**
         * Builds the ready-to-send message that a pub landlord or darts captain can share
         * via WhatsApp, SMS, email, or team chat so each darts team member can download
         * and unlock the full game under the pub's 10-player license.
         */
        fun buildTeamShareMessage(
            pubName: String,
            passCode: String,
            remainingSeats: Int,
            packageName: String = DEFAULT_APP_PACKAGE
        ): String {
            val cleanCode = passCode.trim().uppercase()
            val cleanPub = pubName.trim().ifBlank { "Our Pub Darts Team" }
            val playLink = buildPlayStoreDownloadLink(cleanCode, packageName)
            val deepLink = buildAppDeepLink(cleanCode)
            return buildString {
                appendLine("🎯 $cleanPub — Crossline Darts Full Game Team Pass!")
                appendLine("We've unlocked a 10-Player Pub Team License ($remainingSeats of 10 team downloads remaining).")
                appendLine()
                appendLine("1. Download Crossline Darts: $playLink")
                appendLine("2. Tap our team unlock link: $deepLink")
                append("   (Or enter Pub Team Code: $cleanCode in the Unlock Full Game menu)")
            }
        }
    }
}
