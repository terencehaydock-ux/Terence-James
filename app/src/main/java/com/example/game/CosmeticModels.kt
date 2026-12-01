package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.billing.PlayBillingManager
import com.example.ui.theme.BoardOuterRim
import com.example.ui.theme.BoardSurround
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.ChalkIvory
import com.example.ui.theme.OcheObsidian
import com.example.ui.theme.OcheSlate
import com.example.ui.theme.SisalBlack
import com.example.ui.theme.SisalCream
import com.example.ui.theme.SisalGreen
import com.example.ui.theme.SisalRed
import com.example.ui.theme.SpiderWire

/**
 * Unlockable Dartboard & Oche visual themes rendered live on the Compose Canvas.
 * In Crossline Pro, board upgrades unlock progressively as the player improves their
 * completion time or dart efficiency across the 10-line sweep.
 */
enum class BoardTheme(
    val displayName: String,
    val subtitle: String,
    val requiredProductId: String?,
    val milestoneTier: Int,
    val milestoneTitle: String,
    val targetDartsMilestone: Int?,
    val targetTimeSecondsMilestone: Long?,
    val backdropTop: Color,
    val backdropBottom: Color,
    val spotlightColor: Color,
    val surroundColor: Color,
    val outerRimColor: Color,
    val singleDark: Color,
    val singleLight: Color,
    val ringPrimary: Color,
    val ringSecondary: Color,
    val outerBull: Color,
    val innerBull: Color,
    val spiderWire: Color,
    val numberColor: Color,
    val beamGlow: Color,
    val beamCore: Color
) {
    CLASSIC_PUB(
        displayName = "Classic Pub",
        subtitle = "Championship sisal & brass beam",
        requiredProductId = null,
        milestoneTier = 0,
        milestoneTitle = "Starter Oche",
        targetDartsMilestone = null,
        targetTimeSecondsMilestone = null,
        backdropTop = OcheSlate,
        backdropBottom = OcheObsidian,
        spotlightColor = BrassGold,
        surroundColor = BoardSurround,
        outerRimColor = BoardOuterRim,
        singleDark = SisalBlack,
        singleLight = SisalCream,
        ringPrimary = SisalRed,
        ringSecondary = SisalGreen,
        outerBull = SisalGreen,
        innerBull = SisalRed,
        spiderWire = SpiderWire,
        numberColor = ChalkIvory,
        beamGlow = BrassGold,
        beamCore = BrassGoldBright
    ),
    HERITAGE_BRASS(
        displayName = "Heritage Oak",
        subtitle = "Vintage walnut cabinet & antique brass",
        requiredProductId = PlayBillingManager.BOARD_PACK_PRODUCT_ID,
        milestoneTier = 1,
        milestoneTitle = "Tier 1 • Oche Finisher",
        targetDartsMilestone = 65,
        targetTimeSecondsMilestone = 210L, // 03:30
        backdropTop = Color(0xFF241913),
        backdropBottom = Color(0xFF110C09),
        spotlightColor = Color(0xFFD97706),
        surroundColor = Color(0xFF2A1B12),
        outerRimColor = Color(0xFFD4A24E),
        singleDark = Color(0xFF201815),
        singleLight = Color(0xFFE8D8BE),
        ringPrimary = Color(0xFF991B1B),
        ringSecondary = Color(0xFF3F6212),
        outerBull = Color(0xFF3F6212),
        innerBull = Color(0xFF991B1B),
        spiderWire = Color(0xFFD4A24E),
        numberColor = Color(0xFFFDE68A),
        beamGlow = Color(0xFFF59E0B),
        beamCore = Color(0xFFFDE68A)
    ),
    TV_CHAMPIONSHIP(
        displayName = "TV Championship",
        subtitle = "Midnight arena stage & stadium lights",
        requiredProductId = PlayBillingManager.BOARD_PACK_PRODUCT_ID,
        milestoneTier = 2,
        milestoneTitle = "Tier 2 • County Contender",
        targetDartsMilestone = 52,
        targetTimeSecondsMilestone = 150L, // 02:30
        backdropTop = Color(0xFF10192D),
        backdropBottom = Color(0xFF070C17),
        spotlightColor = Color(0xFF38BDF8),
        surroundColor = Color(0xFF0B1324),
        outerRimColor = Color(0xFF38BDF8),
        singleDark = Color(0xFF0D1422),
        singleLight = Color(0xFFF3F6FA),
        ringPrimary = Color(0xFFE11D48),
        ringSecondary = Color(0xFF059669),
        outerBull = Color(0xFF059669),
        innerBull = Color(0xFFE11D48),
        spiderWire = Color(0xFFCBD5E1),
        numberColor = Color(0xFFF8FAFC),
        beamGlow = Color(0xFF38BDF8),
        beamCore = Color(0xFF7DD3FC)
    ),
    NEON_OCHE(
        displayName = "Neon Oche",
        subtitle = "Synthwave magenta & laser cyan arcade",
        requiredProductId = PlayBillingManager.BOARD_PACK_PRODUCT_ID,
        milestoneTier = 3,
        milestoneTitle = "Tier 3 • Pub Champion",
        targetDartsMilestone = 42,
        targetTimeSecondsMilestone = 105L, // 01:45
        backdropTop = Color(0xFF1A0F2E),
        backdropBottom = Color(0xFF090614),
        spotlightColor = Color(0xFFE879F9),
        surroundColor = Color(0xFF120A24),
        outerRimColor = Color(0xFF22D3EE),
        singleDark = Color(0xFF140D24),
        singleLight = Color(0xFF2B2147),
        ringPrimary = Color(0xFFEC4899),
        ringSecondary = Color(0xFF06B6D4),
        outerBull = Color(0xFF06B6D4),
        innerBull = Color(0xFFEC4899),
        spiderWire = Color(0xFFA78BFA),
        numberColor = Color(0xFF67E8F9),
        beamGlow = Color(0xFF22D3EE),
        beamCore = Color(0xFFA5F3FC)
    );

    val requiresUnlock: Boolean
        get() = targetDartsMilestone != null || targetTimeSecondsMilestone != null

    /**
     * Returns true if the player has achieved either the dart-efficiency milestone OR the
     * completion-time milestone on any completed 10-line sweep.
     */
    fun isMilestoneReached(records: HighScoreRecords): Boolean {
        if (!requiresUnlock) return true
        val bestDarts = records.overallBestDarts
        val bestTime = records.overallBestTimeSeconds
        val metDarts = targetDartsMilestone != null && bestDarts != null && bestDarts <= targetDartsMilestone
        val metTime = targetTimeSecondsMilestone != null && bestTime != null && bestTime <= targetTimeSecondsMilestone
        return metDarts || metTime
    }

    /**
     * Starter board is always unlocked; upgrade boards unlock in the Pro / Full Game version
     * as soon as the player reaches the board's time or dart-efficiency milestone.
     */
    fun isUnlocked(isProUnlocked: Boolean, records: HighScoreRecords): Boolean {
        if (!requiresUnlock) return true
        return isProUnlocked && isMilestoneReached(records)
    }

    fun milestoneRequirementLabel(): String {
        val darts = targetDartsMilestone
        val secs = targetTimeSecondsMilestone
        return if (darts != null && secs != null) {
            "≤ $darts Darts or ≤ ${HighScoreRepository.formatDuration(secs)}"
        } else {
            "Starter Default"
        }
    }

    fun milestoneProgressFraction(records: HighScoreRecords): Float =
        CosmeticMilestones.computeProgressFraction(
            targetDarts = targetDartsMilestone,
            targetTimeSeconds = targetTimeSecondsMilestone,
            records = records
        )

    fun milestoneDeltaSummary(records: HighScoreRecords): String =
        CosmeticMilestones.buildDeltaSummary(
            targetDarts = targetDartsMilestone,
            targetTimeSeconds = targetTimeSecondsMilestone,
            records = records
        )
}

/**
 * Unlockable custom dart barrel, grip ring, shaft, flight, and flight-trail cosmetics.
 * In Crossline Pro, dart upgrades unlock progressively as the player improves their
 * completion time or dart efficiency across the 10-line sweep.
 */
enum class DartStyle(
    val displayName: String,
    val subtitle: String,
    val requiredProductId: String?,
    val milestoneTier: Int,
    val milestoneTitle: String,
    val targetDartsMilestone: Int?,
    val targetTimeSecondsMilestone: Long?,
    val barrelColor: Color?,
    val gripRingColor: Color,
    val shaftColor: Color,
    val flightPrimary: Color?,
    val flightSecondary: Color?,
    val trailColor: Color?
) {
    CHARACTER_SIGNATURE(
        displayName = "Thrower Signature",
        subtitle = "Matches your active character's darts",
        requiredProductId = null,
        milestoneTier = 0,
        milestoneTitle = "Starter Darts",
        targetDartsMilestone = null,
        targetTimeSecondsMilestone = null,
        barrelColor = null,
        gripRingColor = BrassGoldBright,
        shaftColor = OcheObsidian,
        flightPrimary = null,
        flightSecondary = null,
        trailColor = null
    ),
    UNION_HERITAGE(
        displayName = "British Heritage",
        subtitle = "Titanium barrels with royal & crimson wings",
        requiredProductId = PlayBillingManager.DART_PACK_PRODUCT_ID,
        milestoneTier = 1,
        milestoneTitle = "Tier 1 • Oche Finisher",
        targetDartsMilestone = 65,
        targetTimeSecondsMilestone = 210L, // 03:30
        barrelColor = Color(0xFFD4DCE8),
        gripRingColor = Color(0xFFDC2626),
        shaftColor = Color(0xFF1E3A8A),
        flightPrimary = Color(0xFF1D4ED8),
        flightSecondary = Color(0xFFEF4444),
        trailColor = Color(0xFF60A5FA)
    ),
    CRIMSON_DRAGON(
        displayName = "Crimson Dragon",
        subtitle = "Bronze-crimson barrels & ember flight trail",
        requiredProductId = PlayBillingManager.DART_PACK_PRODUCT_ID,
        milestoneTier = 2,
        milestoneTitle = "Tier 2 • First-Team Regular",
        targetDartsMilestone = 55,
        targetTimeSecondsMilestone = 165L, // 02:45
        barrelColor = Color(0xFFB45309),
        gripRingColor = Color(0xFFFDE68A),
        shaftColor = Color(0xFF2B1014),
        flightPrimary = Color(0xFFDC2626),
        flightSecondary = Color(0xFFFBBF24),
        trailColor = Color(0xFFFB923C)
    ),
    PLASMA_CYAN(
        displayName = "Plasma Stealth",
        subtitle = "Carbon stealth shafts & electric cyan trails",
        requiredProductId = PlayBillingManager.DART_PACK_PRODUCT_ID,
        milestoneTier = 3,
        milestoneTitle = "Tier 3 • County Contender",
        targetDartsMilestone = 46,
        targetTimeSecondsMilestone = 130L, // 02:10
        barrelColor = Color(0xFF334155),
        gripRingColor = Color(0xFF22D3EE),
        shaftColor = Color(0xFF0F172A),
        flightPrimary = Color(0xFF06B6D4),
        flightSecondary = Color(0xFFA7F3D0),
        trailColor = Color(0xFF22D3EE)
    ),
    GOLD_TUNGSTEN(
        displayName = "24K Gold Tungsten",
        subtitle = "Gilded barrels with obsidian-gold flights",
        requiredProductId = PlayBillingManager.DART_PACK_PRODUCT_ID,
        milestoneTier = 4,
        milestoneTitle = "Tier 4 • 24K Master",
        targetDartsMilestone = 38,
        targetTimeSecondsMilestone = 95L, // 01:35
        barrelColor = Color(0xFFF5C542),
        gripRingColor = Color(0xFF1C1917),
        shaftColor = Color(0xFF1F1C18),
        flightPrimary = Color(0xFF18181B),
        flightSecondary = Color(0xFFFDE047),
        trailColor = Color(0xFFFACC15)
    );

    val requiresUnlock: Boolean
        get() = targetDartsMilestone != null || targetTimeSecondsMilestone != null

    fun isMilestoneReached(records: HighScoreRecords): Boolean {
        if (!requiresUnlock) return true
        val bestDarts = records.overallBestDarts
        val bestTime = records.overallBestTimeSeconds
        val metDarts = targetDartsMilestone != null && bestDarts != null && bestDarts <= targetDartsMilestone
        val metTime = targetTimeSecondsMilestone != null && bestTime != null && bestTime <= targetTimeSecondsMilestone
        return metDarts || metTime
    }

    fun isUnlocked(isProUnlocked: Boolean, records: HighScoreRecords): Boolean {
        if (!requiresUnlock) return true
        return isProUnlocked && isMilestoneReached(records)
    }

    fun milestoneRequirementLabel(): String {
        val darts = targetDartsMilestone
        val secs = targetTimeSecondsMilestone
        return if (darts != null && secs != null) {
            "≤ $darts Darts or ≤ ${HighScoreRepository.formatDuration(secs)}"
        } else {
            "Starter Default"
        }
    }

    fun milestoneProgressFraction(records: HighScoreRecords): Float =
        CosmeticMilestones.computeProgressFraction(
            targetDarts = targetDartsMilestone,
            targetTimeSeconds = targetTimeSecondsMilestone,
            records = records
        )

    fun milestoneDeltaSummary(records: HighScoreRecords): String =
        CosmeticMilestones.buildDeltaSummary(
            targetDarts = targetDartsMilestone,
            targetTimeSeconds = targetTimeSecondsMilestone,
            records = records
        )

    fun resolveBarrel(character: ThrowCharacter): Color = barrelColor ?: character.dartBarrelColor
    fun resolveFlightPrimary(character: ThrowCharacter): Color = flightPrimary ?: character.dartFlightPrimary
    fun resolveFlightSecondary(character: ThrowCharacter): Color = flightSecondary ?: character.dartFlightSecondary
    fun resolveTrail(character: ThrowCharacter): Color = trailColor ?: character.dartFlightPrimary
}

/**
 * Shared milestone evaluation utilities for board and dart upgrades.
 */
object CosmeticMilestones {

    /**
     * Computes a 0f..1f progress fraction toward reaching either the dart-efficiency target
     * or the completion-time target.
     */
    fun computeProgressFraction(
        targetDarts: Int?,
        targetTimeSeconds: Long?,
        records: HighScoreRecords
    ): Float {
        if (targetDarts == null && targetTimeSeconds == null) return 1f
        val bestDarts = records.overallBestDarts
        val bestTime = records.overallBestTimeSeconds
        if (bestDarts == null && bestTime == null) return 0f

        val dartsProgress = if (targetDarts != null && bestDarts != null) {
            if (bestDarts <= targetDarts) {
                1f
            } else {
                // Baseline 95 darts -> targetDarts
                val startBaseline = maxOf(95, targetDarts + 30)
                ((startBaseline - bestDarts).toFloat() / (startBaseline - targetDarts).toFloat())
                    .coerceIn(0.08f, 0.96f)
            }
        } else {
            0f
        }

        val timeProgress = if (targetTimeSeconds != null && bestTime != null) {
            if (bestTime <= targetTimeSeconds) {
                1f
            } else {
                val startBaseline = maxOf(330L, targetTimeSeconds + 150L)
                ((startBaseline - bestTime).toFloat() / (startBaseline - targetTimeSeconds).toFloat())
                    .coerceIn(0.08f, 0.96f)
            }
        } else {
            0f
        }

        return maxOf(dartsProgress, timeProgress)
    }

    /**
     * Human-readable progress line showing how many darts or seconds away the player is
     * from unlocking this upgrade tier (or which metric unlocked it).
     */
    fun buildDeltaSummary(
        targetDarts: Int?,
        targetTimeSeconds: Long?,
        records: HighScoreRecords
    ): String {
        if (targetDarts == null || targetTimeSeconds == null) {
            return "Included with your starter oche kit"
        }
        val bestDarts = records.overallBestDarts
        val bestTime = records.overallBestTimeSeconds
        if (bestDarts == null && bestTime == null) {
            return "Complete a 10-line sweep in ≤ $targetDarts darts or ≤ ${HighScoreRepository.formatDuration(targetTimeSeconds)} to unlock"
        }

        val metDarts = bestDarts != null && bestDarts <= targetDarts
        val metTime = bestTime != null && bestTime <= targetTimeSeconds
        if (metDarts && metTime) {
            return "Milestone crushed! Best: ${bestDarts}d • ${HighScoreRepository.formatDuration(bestTime!!)}"
        }
        if (metDarts) {
            return "Efficiency milestone met with ${bestDarts} darts (target ≤ ${targetDarts}d)!"
        }
        if (metTime) {
            return "Speed milestone met in ${HighScoreRepository.formatDuration(bestTime!!)} (target ≤ ${HighScoreRepository.formatDuration(targetTimeSeconds)})!"
        }

        val dartsGap = bestDarts?.let { (it - targetDarts).coerceAtLeast(1) }
        val timeGap = bestTime?.let { (it - targetTimeSeconds).coerceAtLeast(1L) }
        return when {
            dartsGap != null && timeGap != null ->
                "Shave ${dartsGap}d off your ${bestDarts}d PB or ${timeGap}s off ${HighScoreRepository.formatDuration(bestTime)}"
            dartsGap != null ->
                "Shave ${dartsGap}d off your ${bestDarts}d personal best"
            timeGap != null ->
                "Shave ${timeGap}s off your ${HighScoreRepository.formatDuration(bestTime)} personal best"
            else ->
                "Reach ≤ $targetDarts darts or ≤ ${HighScoreRepository.formatDuration(targetTimeSeconds)}"
        }
    }

    /**
     * Returns any board themes or dart styles whose milestone was crossed for the first time
     * going from [previousRecords] to [updatedRecords].
     */
    fun newlyUnlockedUpgrades(
        previousRecords: HighScoreRecords,
        updatedRecords: HighScoreRecords
    ): List<String> {
        val unlockedNames = mutableListOf<String>()
        BoardTheme.entries.forEach { theme ->
            if (theme.requiresUnlock &&
                !theme.isMilestoneReached(previousRecords) &&
                theme.isMilestoneReached(updatedRecords)
            ) {
                unlockedNames += "${theme.displayName} Board"
            }
        }
        DartStyle.entries.forEach { style ->
            if (style.requiresUnlock &&
                !style.isMilestoneReached(previousRecords) &&
                style.isMilestoneReached(updatedRecords)
            ) {
                unlockedNames += "${style.displayName} Darts"
            }
        }
        return unlockedNames
    }
}
