package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Visual styling palettes for Crossline Darts.
 * Dynamically styles the arena backdrop, top header, scoreboard HUD, target deck,
 * controls, and feedback banners for a distinctive, standout appearance.
 */
enum class AppPalette(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primaryAccent: Color,
    val primaryBright: Color,
    val primaryDim: Color,
    val secondaryAccent: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val hitColor: Color,
    val hitDeep: Color,
    val missColor: Color,
    val missDeep: Color
) {
    CLASSIC_BRASS(
        id = "classic_brass",
        displayName = "Classic Brass",
        subtitle = "Authentic British pub oche & polished brass",
        primaryAccent = BrassGold,
        primaryBright = BrassGoldBright,
        primaryDim = BrassGoldDim,
        secondaryAccent = EmeraldHit,
        bgTop = OcheSlate,
        bgBottom = OcheObsidian,
        surface = OcheSurface,
        surfaceElevated = OcheElevated,
        border = OcheBorder,
        textPrimary = ChalkIvory,
        textMuted = PewterMuted,
        hitColor = EmeraldHit,
        hitDeep = EmeraldHitDeep,
        missColor = CrimsonMiss,
        missDeep = CrimsonMissDeep
    ),
    EMERALD_MASTERS(
        id = "emerald_masters",
        displayName = "Emerald Masters",
        subtitle = "PDC World stage, vivid tournament green & gold",
        primaryAccent = Color(0xFF10B981),
        primaryBright = Color(0xFF34D399),
        primaryDim = Color(0xFF063520),
        secondaryAccent = Color(0xFFFBBF24),
        bgTop = Color(0xFF0B2418),
        bgBottom = Color(0xFF04120C),
        surface = Color(0xFF0F2E20),
        surfaceElevated = Color(0xFF17422E),
        border = Color(0xFF1E563C),
        textPrimary = Color(0xFFF0FDF4),
        textMuted = Color(0xFF86EFAC),
        hitColor = Color(0xFF22C55E),
        hitDeep = Color(0xFF052E16),
        missColor = Color(0xFFF87171),
        missDeep = Color(0xFF450A0A)
    ),
    CYBER_NEON(
        id = "cyber_neon",
        displayName = "Cyber Synth",
        subtitle = "High-energy 80s laser arcade, cyan & magenta",
        primaryAccent = Color(0xFF06B6D4),
        primaryBright = Color(0xFF67E8F9),
        primaryDim = Color(0xFF083344),
        secondaryAccent = Color(0xFFF43F5E),
        bgTop = Color(0xFF160E2E),
        bgBottom = Color(0xFF0A0517),
        surface = Color(0xFF1F153F),
        surfaceElevated = Color(0xFF2E205A),
        border = Color(0xFF4C338A),
        textPrimary = Color(0xFFFDF4FF),
        textMuted = Color(0xFFC084FC),
        hitColor = Color(0xFF00F0FF),
        hitDeep = Color(0xFF083344),
        missColor = Color(0xFFFF007F),
        missDeep = Color(0xFF4C0519)
    ),
    CRIMSON_INFERNO(
        id = "crimson_inferno",
        displayName = "Crimson Inferno",
        subtitle = "High-intensity competition, flame gold & scarlet",
        primaryAccent = Color(0xFFF97316),
        primaryBright = Color(0xFFFDBA74),
        primaryDim = Color(0xFF431407),
        secondaryAccent = Color(0xFFEF4444),
        bgTop = Color(0xFF230E12),
        bgBottom = Color(0xFF110507),
        surface = Color(0xFF2D1418),
        surfaceElevated = Color(0xFF3F1D23),
        border = Color(0xFF5A2730),
        textPrimary = Color(0xFFFFF7ED),
        textMuted = Color(0xFFFCA5A5),
        hitColor = Color(0xFFF59E0B),
        hitDeep = Color(0xFF451A03),
        missColor = Color(0xFFEF4444),
        missDeep = Color(0xFF450A0A)
    ),
    ROYAL_AMETHYST(
        id = "royal_amethyst",
        displayName = "Royal Amethyst",
        subtitle = "Prestige VIP dart club, imperial purple & gold",
        primaryAccent = Color(0xFFA855F7),
        primaryBright = Color(0xFFD8B4FE),
        primaryDim = Color(0xFF3B0764),
        secondaryAccent = Color(0xFFFACC15),
        bgTop = Color(0xFF1B0C2D),
        bgBottom = Color(0xFF0C0417),
        surface = Color(0xFF25133E),
        surfaceElevated = Color(0xFF351D57),
        border = Color(0xFF532E87),
        textPrimary = Color(0xFFFAF5FF),
        textMuted = Color(0xFFD8B4FE),
        hitColor = Color(0xFFFACC15),
        hitDeep = Color(0xFF422006),
        missColor = Color(0xFFFB7185),
        missDeep = Color(0xFF4C0519)
    ),
    ARCTIC_ICE(
        id = "arctic_ice",
        displayName = "Arctic Ice",
        subtitle = "Chilled razor focus, electric cyan & glacial blue",
        primaryAccent = Color(0xFF38BDF8),
        primaryBright = Color(0xFFBAE6FD),
        primaryDim = Color(0xFF082F49),
        secondaryAccent = Color(0xFF2DD4BF),
        bgTop = Color(0xFF0C1B2E),
        bgBottom = Color(0xFF050E18),
        surface = Color(0xFF112640),
        surfaceElevated = Color(0xFF19375C),
        border = Color(0xFF244F83),
        textPrimary = Color(0xFFF0F9FF),
        textMuted = Color(0xFF93C5FD),
        hitColor = Color(0xFF2DD4BF),
        hitDeep = Color(0xFF042F2E),
        missColor = Color(0xFFFB923C),
        missDeep = Color(0xFF431407)
    );

    fun next(): AppPalette {
        val entries = entries
        val nextIdx = (ordinal + 1) % entries.size
        return entries[nextIdx]
    }
}
