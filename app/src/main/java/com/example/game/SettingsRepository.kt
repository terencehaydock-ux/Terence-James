package com.example.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.profile.PlayerAvatarIcon
import com.example.ui.theme.AppPalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "crossline_darts_prefs"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PLAY_MODE = stringPreferencesKey("play_mode_v2")
        val TARGET_RING = stringPreferencesKey("target_ring")
        val BULL_RULE = stringPreferencesKey("bull_rule")
        val SWEEP_DIRECTION = stringPreferencesKey("sweep_direction")
        val THROW_ORDER_RULE = stringPreferencesKey("throw_order_rule")
        val IS_TIMED_MODE = booleanPreferencesKey("is_timed_mode")
        val TIME_LIMIT_SECONDS = longPreferencesKey("time_limit_seconds")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DROP_RATE_PER_100 = intPreferencesKey("drop_rate_per_100")
        val SELECTED_CHARACTER = stringPreferencesKey("selected_character")
        val SELECTED_AVATAR_ICON = stringPreferencesKey("selected_avatar_icon")
        val BOARD_THEME = stringPreferencesKey("board_theme")
        val DART_STYLE = stringPreferencesKey("dart_style")
        val UI_PALETTE = stringPreferencesKey("ui_palette")
        val PUB_TEAM_PASS_CODE = stringPreferencesKey("pub_team_pass_code")
        val PUB_TEAM_NAME = stringPreferencesKey("pub_team_name")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            playMode = prefs[Keys.PLAY_MODE]?.let { runCatching { PlayMode.valueOf(it) }.getOrNull() }
                ?: PlayMode.THROW_ARCADE,
            targetRing = prefs[Keys.TARGET_RING]?.let { runCatching { TargetRing.valueOf(it) }.getOrNull() }
                ?: TargetRing.DOUBLES,
            bullRule = prefs[Keys.BULL_RULE]?.let { runCatching { BullRule.valueOf(it) }.getOrNull() }
                ?: BullRule.ANY_BULL,
            sweepDirection = prefs[Keys.SWEEP_DIRECTION]?.let {
                runCatching { SweepDirection.valueOf(it) }.getOrNull()
            } ?: SweepDirection.CLOCKWISE,
            throwOrderRule = prefs[Keys.THROW_ORDER_RULE]?.let {
                runCatching { ThrowOrderRule.valueOf(it) }.getOrNull()
            } ?: ThrowOrderRule.ONE_ARROW_PER_TARGET,
            isTimedMode = prefs[Keys.IS_TIMED_MODE] ?: false,
            timeLimitSeconds = prefs[Keys.TIME_LIMIT_SECONDS] ?: 120L,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            dropRatePer100 = (prefs[Keys.DROP_RATE_PER_100] ?: 2).coerceIn(0, 15),
            selectedCharacter = prefs[Keys.SELECTED_CHARACTER]?.let {
                runCatching { ThrowCharacter.valueOf(it) }.getOrNull()
            } ?: ThrowCharacter.MAYA,
            selectedAvatarIcon = PlayerAvatarIcon.fromId(prefs[Keys.SELECTED_AVATAR_ICON]),
            boardTheme = prefs[Keys.BOARD_THEME]?.let {
                runCatching { BoardTheme.valueOf(it) }.getOrNull()
            } ?: BoardTheme.CLASSIC_PUB,
            dartStyle = prefs[Keys.DART_STYLE]?.let {
                runCatching { DartStyle.valueOf(it) }.getOrNull()
            } ?: DartStyle.CHARACTER_SIGNATURE,
            appPalette = prefs[Keys.UI_PALETTE]?.let {
                runCatching { AppPalette.valueOf(it) }.getOrNull()
            } ?: AppPalette.CLASSIC_BRASS,
            pubTeamPassCode = prefs[Keys.PUB_TEAM_PASS_CODE] ?: "",
            pubTeamName = prefs[Keys.PUB_TEAM_NAME] ?: ""
        )
    }

    suspend fun updateAppPalette(palette: AppPalette) {
        context.settingsDataStore.edit { it[Keys.UI_PALETTE] = palette.name }
    }

    suspend fun updatePlayMode(mode: PlayMode) {
        context.settingsDataStore.edit { it[Keys.PLAY_MODE] = mode.name }
    }

    suspend fun updateTargetRing(ring: TargetRing) {
        context.settingsDataStore.edit { it[Keys.TARGET_RING] = ring.name }
    }

    suspend fun updateBullRule(rule: BullRule) {
        context.settingsDataStore.edit { it[Keys.BULL_RULE] = rule.name }
    }

    suspend fun updateSweepDirection(direction: SweepDirection) {
        context.settingsDataStore.edit { it[Keys.SWEEP_DIRECTION] = direction.name }
    }

    suspend fun updateThrowOrderRule(rule: ThrowOrderRule) {
        context.settingsDataStore.edit { it[Keys.THROW_ORDER_RULE] = rule.name }
    }

    suspend fun updateTimedMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.IS_TIMED_MODE] = enabled }
    }

    suspend fun updateTimeLimitSeconds(seconds: Long) {
        context.settingsDataStore.edit { it[Keys.TIME_LIMIT_SECONDS] = seconds.coerceAtLeast(10L) }
    }

    suspend fun updateSoundEffectsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_EFFECTS_ENABLED] = enabled }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateDropRatePer100(rate: Int) {
        context.settingsDataStore.edit { it[Keys.DROP_RATE_PER_100] = rate.coerceIn(0, 15) }
    }

    suspend fun updateSelectedCharacter(character: ThrowCharacter) {
        context.settingsDataStore.edit { it[Keys.SELECTED_CHARACTER] = character.name }
    }

    suspend fun updateSelectedAvatarIcon(icon: PlayerAvatarIcon) {
        context.settingsDataStore.edit { it[Keys.SELECTED_AVATAR_ICON] = icon.id }
    }

    suspend fun updateBoardTheme(theme: BoardTheme) {
        context.settingsDataStore.edit { it[Keys.BOARD_THEME] = theme.name }
    }

    suspend fun updateDartStyle(style: DartStyle) {
        context.settingsDataStore.edit { it[Keys.DART_STYLE] = style.name }
    }

    suspend fun savePubTeamSeat(passCode: String, pubName: String) {
        context.settingsDataStore.edit {
            it[Keys.PUB_TEAM_PASS_CODE] = passCode.trim().uppercase()
            it[Keys.PUB_TEAM_NAME] = pubName.trim()
        }
    }

    suspend fun applyDailyChallengeRules(spec: DailyChallengeSpec) {
        context.settingsDataStore.edit {
            it[Keys.TARGET_RING] = spec.targetRing.name
            it[Keys.SWEEP_DIRECTION] = spec.sweepDirection.name
            it[Keys.BULL_RULE] = spec.bullRule.name
            it[Keys.THROW_ORDER_RULE] = spec.throwOrderRule.name
            it[Keys.IS_TIMED_MODE] = spec.isTimedMode
            it[Keys.TIME_LIMIT_SECONDS] = spec.timeLimitSeconds
        }
    }
}
