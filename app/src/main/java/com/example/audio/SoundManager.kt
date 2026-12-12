package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency game audio engine using Android SoundPool backed by procedurally synthesized
 * 16-bit PCM WAV sound effects (no external network assets required).
 *
 * Provides real-time audio feedback for:
 * - Dart Throws (`DART_THROW` aerodynamic release whoosh & flight snap)
 * - Dart Hits & Impacts (`TARGET_HIT`, `BULL_HIT`, `DART_THWACK`, `DART_DROP`, `LINE_CLEARED`)
 * - Milestones Achieved (`MILESTONE_ACHIEVED` for time/efficiency upgrade milestones, personal records,
 *   and hit-streak milestones, plus `GAME_WON` and `COSMETIC_UNLOCK`)
 */
class SoundManager(context: Context) {

    enum class SoundEffect(val fileName: String) {
        DART_THROW("sfx_dart_throw.wav"),
        DART_THWACK("sfx_dart_thwack.wav"),
        TARGET_HIT("sfx_target_hit.wav"),
        BULL_HIT("sfx_bull_hit.wav"),
        DART_DROP("sfx_dart_drop.wav"),
        LINE_CLEARED("sfx_line_cleared.wav"),
        MILESTONE_ACHIEVED("sfx_milestone_achieved.wav"),
        GAME_WON("sfx_game_won.wav"),
        COSMETIC_UNLOCK("sfx_cosmetic_unlock.wav"),
        COSMETIC_EQUIP("sfx_cosmetic_equip.wav"),
        TIME_WARNING("sfx_time_warning.wav"),
        TIME_EXPIRED("sfx_time_expired.wav"),
        ROBIN_HOOD("sfx_robin_hood.wav")
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundIds = ConcurrentHashMap<SoundEffect, Int>()
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()
    private val isEnabled = AtomicBoolean(true)
    private val isReleased = AtomicBoolean(false)

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedIds.add(sampleId)
                }
            }
        }

    init {
        preloadSoundsAsync()
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled.set(enabled)
    }

    /** Aerodynamic flight whoosh & release snap triggered the instant a dart is thrown. */
    fun playDartThrow() {
        val rate = Random.nextFloat() * 0.08f + 0.96f
        play(SoundEffect.DART_THROW, volume = 0.78f, rate = rate)
    }

    /** Crisp bristle-board "thwack" with subtle natural pitch variation. */
    fun playDartThwack(soft: Boolean = false) {
        val rate = Random.nextFloat() * 0.10f + if (soft) 0.86f else 0.96f
        val volume = if (soft) 0.72f else 0.95f
        play(SoundEffect.DART_THWACK, volume = volume, rate = rate)
    }

    /**
     * Bristle "thwack" layered with a warm confirmation chime for locking a Double/Treble.
     * Subtly steps up pitch as the player's consecutive [hitStreak] climbs.
     */
    fun playTargetHit(hitStreak: Int = 1) {
        val streakPitchBoost = ((hitStreak.coerceIn(1, 10) - 1) * 0.015f)
        val rate = (0.97f + streakPitchBoost + Random.nextFloat() * 0.03f).coerceIn(0.95f, 1.18f)
        play(SoundEffect.TARGET_HIT, volume = 0.96f, rate = rate)
    }

    /** Deep bullseye "thwack" with a golden harmonic accent. */
    fun playBullHit() {
        play(SoundEffect.BULL_HIT, volume = 1.0f, rate = 1.0f)
    }

    /** Metallic spider-wire clink followed by a hollow floor bounce-out. */
    fun playDartDrop() {
        val rate = Random.nextFloat() * 0.08f + 0.96f
        play(SoundEffect.DART_DROP, volume = 0.90f, rate = rate)
    }

    /** Celebratory ascending stadium fanfare for clearing a crossline stage. */
    fun playLineCleared() {
        play(SoundEffect.LINE_CLEARED, volume = 0.95f, rate = 1.0f)
    }

    /**
     * Celebratory brass & bell milestone fanfare triggered when the player achieves a new
     * time/efficiency upgrade milestone, personal record, or hit-streak milestone.
     */
    fun playMilestoneAchieved() {
        play(SoundEffect.MILESTONE_ACHIEVED, volume = 0.98f, rate = 1.0f)
    }

    /** Grand championship chord fanfare for completing all 10 lines. */
    fun playGameWon() {
        play(SoundEffect.GAME_WON, volume = 1.0f, rate = 1.0f)
    }

    /** Sparkling arpeggio chime for unlocking a cosmetic upgrade or Pro feature. */
    fun playCosmeticUnlock() {
        play(SoundEffect.COSMETIC_UNLOCK, volume = 0.95f, rate = 1.0f)
    }

    /** Subtle tactile click-chime when equipping an unlocked board theme or dart set. */
    fun playCosmeticEquip() {
        play(SoundEffect.COSMETIC_EQUIP, volume = 0.72f, rate = 1.0f)
    }

    /** Urgent clock warning tick for the final seconds of Timed Mode. */
    fun playTimeWarning() {
        play(SoundEffect.TIME_WARNING, volume = 0.85f, rate = 1.0f)
    }

    /** Buzzer / timeout sound when the clock expires in Timed Mode. */
    fun playTimeExpired() {
        play(SoundEffect.TIME_EXPIRED, volume = 1.0f, rate = 1.0f)
    }

    /** Crisp shaft-split crack followed by a playful legendary Robin Hood flourish. */
    fun playRobinHood() {
        play(SoundEffect.ROBIN_HOOD, volume = 1.0f, rate = 1.0f)
    }

    fun release() {
        if (isReleased.compareAndSet(false, true)) {
            scope.cancel()
            runCatching { soundPool.release() }
            soundIds.clear()
            loadedIds.clear()
        }
    }

    private fun play(effect: SoundEffect, volume: Float, rate: Float) {
        if (!isEnabled.get() || isReleased.get()) return
        val sampleId = soundIds[effect] ?: return
        if (sampleId !in loadedIds) return
        runCatching {
            soundPool.play(sampleId, volume, volume, 1, 0, rate.coerceIn(0.5f, 2.0f))
        }
    }

    private fun preloadSoundsAsync() {
        scope.launch {
            runCatching {
                val sfxDir = File(appContext.cacheDir, "crossline_sfx_v2").apply { mkdirs() }
                SoundEffect.entries.forEach { effect ->
                    if (isReleased.get()) return@launch
                    val file = File(sfxDir, effect.fileName)
                    if (!file.exists() || file.length() <= WAV_HEADER_BYTES) {
                        val pcm = synthesizePcm(effect)
                        file.writeBytes(encodeWavPcm16(pcm, SAMPLE_RATE))
                    }
                    val id = soundPool.load(file.absolutePath, 1)
                    if (id > 0) {
                        soundIds[effect] = id
                    }
                }
            }
        }
    }

    companion object {
        const val SAMPLE_RATE = 44_100
        const val WAV_HEADER_BYTES = 44

        /**
         * Evaluates whether a new hit or clean-line streak crosses a celebratory milestone:
         * - Every 3 consecutive target hits (3, 6, 9, 12, ...)
         * - Beating the player's all-time personal best hit streak live during a run
         * - Beating the player's all-time 3-dart clean line streak
         */
        fun isLiveStreakMilestone(
            previousHitStreak: Int,
            newHitStreak: Int,
            allTimeBestHitStreak: Int,
            previousCleanLineStreak: Int = 0,
            newCleanLineStreak: Int = 0,
            allTimeBestCleanLineStreak: Int = 0
        ): Boolean {
            val hitThreeStepMilestone = newHitStreak > previousHitStreak &&
                newHitStreak >= 3 &&
                newHitStreak % 3 == 0
            val brokeAllTimeHitStreak = newHitStreak > previousHitStreak &&
                allTimeBestHitStreak > 0 &&
                previousHitStreak <= allTimeBestHitStreak &&
                newHitStreak > allTimeBestHitStreak
            val brokeAllTimeCleanLineStreak = newCleanLineStreak > previousCleanLineStreak &&
                newCleanLineStreak > allTimeBestCleanLineStreak &&
                newCleanLineStreak >= 2
            return hitThreeStepMilestone || brokeAllTimeHitStreak || brokeAllTimeCleanLineStreak
        }

        /** Deterministic synthesis router — exposed internally for unit testing. */
        fun synthesizePcm(effect: SoundEffect): ShortArray = when (effect) {
            SoundEffect.DART_THROW -> synthesizeDartThrow()
            SoundEffect.DART_THWACK -> synthesizeDartThwack(withBrightTail = false)
            SoundEffect.TARGET_HIT -> synthesizeTargetHit()
            SoundEffect.BULL_HIT -> synthesizeBullHit()
            SoundEffect.DART_DROP -> synthesizeDartDrop()
            SoundEffect.LINE_CLEARED -> synthesizeLineCleared()
            SoundEffect.MILESTONE_ACHIEVED -> synthesizeMilestoneAchieved()
            SoundEffect.GAME_WON -> synthesizeGameWon()
            SoundEffect.COSMETIC_UNLOCK -> synthesizeCosmeticUnlock()
            SoundEffect.COSMETIC_EQUIP -> synthesizeCosmeticEquip()
            SoundEffect.TIME_WARNING -> synthesizeTimeWarning()
            SoundEffect.TIME_EXPIRED -> synthesizeTimeExpired()
            SoundEffect.ROBIN_HOOD -> synthesizeRobinHood()
        }

        /**
         * Crisp aerodynamic dart release & flight whoosh:
         * - Finger-release snap transient (0..12ms)
         * - Pitch-swept aerodynamic flight whoosh through the air (520 Hz -> 190 Hz over 135ms)
         */
        private fun synthesizeDartThrow(): ShortArray {
            val durationSec = 0.145
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val out = DoubleArray(totalSamples)
            val rng = Random(17_421)
            var phaseWhoosh = 0.0
            var lpNoise = 0.0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = t / durationSec

                // Aerodynamic swept air column
                val freq = 480.0 - 280.0 * progress
                phaseWhoosh += 2.0 * PI * freq / SAMPLE_RATE
                val whooshEnv = sin(PI * progress.coerceIn(0.0, 1.0)).pow(1.3)
                val tonalWhoosh = sin(phaseWhoosh) * whooshEnv * 0.42

                // Filtered air turbulence noise
                val white = rng.nextDouble() * 2.0 - 1.0
                lpNoise = lpNoise * 0.68 + white * 0.32
                val airNoise = lpNoise * whooshEnv * 0.58

                // Subtle flight-fin snap at release
                val snapEnv = attackDecay(t, attack = 0.001, decay = 0.014)
                val snap = sin(2.0 * PI * 920.0 * t) * snapEnv * 0.25

                out[i] = tonalWhoosh + airNoise + snap
            }
            return normalizeToPcm16(out, peakGain = 0.84)
        }

        /**
         * Authentic bristle dartboard "THWACK":
         * - Fast low-mid pitch-swept sisal/wood thump (175 Hz -> 62 Hz)
         * - Tight crisp fiber-puncture transient burst (0..18 ms)
         * - Short woody backboard resonance (~240 Hz)
         */
        private fun synthesizeDartThwack(withBrightTail: Boolean): ShortArray {
            val durationSec = if (withBrightTail) 0.24 else 0.145
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val out = DoubleArray(totalSamples)
            val rng = Random(42_011)
            var phaseThump = 0.0
            var phaseWood = 0.0
            var prevNoise = 0.0

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE

                // Rapidly dropping low-mid thump (core "thud" of steel tip entering dense sisal)
                val freq = 60.0 + 135.0 * exp(-t * 48.0)
                phaseThump += 2.0 * PI * freq / SAMPLE_RATE
                val thumpEnv = attackDecay(t, attack = 0.0022, decay = 0.036)
                val thump = sin(phaseThump) * thumpEnv * 0.92

                // Woody backboard punch (~235 Hz damped resonance)
                phaseWood += 2.0 * PI * (235.0 - 45.0 * (t / durationSec)) / SAMPLE_RATE
                val woodEnv = attackDecay(t, attack = 0.0015, decay = 0.022)
                val wood = sin(phaseWood) * woodEnv * 0.38

                // Crisp initial "whack/crack" bristle fiber snap (band-shaped noise)
                val white = rng.nextDouble() * 2.0 - 1.0
                val filteredNoise = (white - prevNoise * 0.45) * 0.72
                prevNoise = white
                val crackEnv = attackDecay(t, attack = 0.0008, decay = 0.011)
                val crack = filteredNoise * crackEnv * 0.68

                out[i] = thump + wood + crack
            }
            return normalizeToPcm16(out, peakGain = 0.92)
        }

        /** Solid dartboard thwack + quick warm brass confirmation ping. */
        private fun synthesizeTargetHit(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.34).toInt()
            val out = DoubleArray(totalSamples)
            val thwack = synthesizeDartThwack(withBrightTail = false)
            for (i in thwack.indices) {
                out[i] += thwack[i] / 32767.0 * 0.90
            }
            addBellNote(out, startSec = 0.022, durationSec = 0.24, freqHz = 880.0, amp = 0.34)
            addBellNote(out, startSec = 0.068, durationSec = 0.25, freqHz = 1318.51, amp = 0.38)
            return normalizeToPcm16(out, peakGain = 0.93)
        }

        /** Heavy bullseye thwack + shimmering golden triad ping. */
        private fun synthesizeBullHit(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.44).toInt()
            val out = DoubleArray(totalSamples)
            val thwack = synthesizeDartThwack(withBrightTail = false)
            for (i in thwack.indices) {
                out[i] += thwack[i] / 32767.0 * 0.95
            }
            addBellNote(out, startSec = 0.018, durationSec = 0.36, freqHz = 587.33, amp = 0.30) // D5
            addBellNote(out, startSec = 0.055, durationSec = 0.36, freqHz = 880.00, amp = 0.34) // A5
            addBellNote(out, startSec = 0.095, durationSec = 0.34, freqHz = 1174.66, amp = 0.38) // D6
            return normalizeToPcm16(out, peakGain = 0.95)
        }

        /** Wire bounce-out metallic "tink!" followed by hollow dart clatter on the oche floor. */
        private fun synthesizeDartDrop(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.36).toInt()
            val out = DoubleArray(totalSamples)
            val rng = Random(99_311)

            // 1. Metallic spider-wire ping (0..130ms)
            val partials = listOf(2380.0 to 0.42, 3690.0 to 0.32, 5180.0 to 0.20)
            for (i in 0 until (SAMPLE_RATE * 0.16).toInt().coerceAtMost(totalSamples)) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = attackDecay(t, attack = 0.0007, decay = 0.028)
                var sum = 0.0
                for ((freq, weight) in partials) {
                    sum += sin(2.0 * PI * freq * t) * weight
                }
                val pingNoise = (rng.nextDouble() * 2.0 - 1.0) * attackDecay(t, 0.0005, 0.006) * 0.35
                out[i] += (sum * env + pingNoise)
            }

            // 2. Floor clatter double-tap (~135ms and ~210ms)
            addHollowTap(out, startSec = 0.135, freqStart = 310.0, amp = 0.48, rng = rng)
            addHollowTap(out, startSec = 0.215, freqStart = 260.0, amp = 0.28, rng = rng)
            return normalizeToPcm16(out, peakGain = 0.88)
        }

        /** Uplifting 4-note ascending brass/bell fanfare when clearing a crossline level. */
        private fun synthesizeLineCleared(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.72).toInt()
            val out = DoubleArray(totalSamples)
            // C5 -> E5 -> G5 -> C6 bright triumphant sweep
            addBellNote(out, startSec = 0.00, durationSec = 0.28, freqHz = 523.25, amp = 0.38)
            addBellNote(out, startSec = 0.085, durationSec = 0.30, freqHz = 659.25, amp = 0.40)
            addBellNote(out, startSec = 0.170, durationSec = 0.34, freqHz = 783.99, amp = 0.44)
            addBellNote(out, startSec = 0.265, durationSec = 0.44, freqHz = 1046.50, amp = 0.52)
            // Warm octave anchor beneath final C6
            addBellNote(out, startSec = 0.265, durationSec = 0.42, freqHz = 523.25, amp = 0.26)
            return normalizeToPcm16(out, peakGain = 0.94)
        }

        /**
         * Celebratory D-major brass & crystal fanfare triggered when achieving a time/efficiency
         * upgrade milestone, personal record, or hit-streak milestone.
         */
        private fun synthesizeMilestoneAchieved(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.88).toInt()
            val out = DoubleArray(totalSamples)
            // D5 -> F#5 -> A5 -> D6 -> F#6 radiant milestone crest
            addBellNote(out, startSec = 0.00, durationSec = 0.26, freqHz = 587.33, amp = 0.36)
            addBellNote(out, startSec = 0.075, durationSec = 0.28, freqHz = 739.99, amp = 0.38)
            addBellNote(out, startSec = 0.150, durationSec = 0.32, freqHz = 880.00, amp = 0.42)
            addSparkleNote(out, startSec = 0.230, durationSec = 0.48, freqHz = 1174.66, amp = 0.46)
            addSparkleNote(out, startSec = 0.305, durationSec = 0.54, freqHz = 1479.98, amp = 0.48)
            addBellNote(out, startSec = 0.305, durationSec = 0.52, freqHz = 587.33, amp = 0.28)
            return normalizeToPcm16(out, peakGain = 0.95)
        }

        /** Grand championship victory fanfare for conquering all 10 crosslines. */
        private fun synthesizeGameWon(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 1.15).toInt()
            val out = DoubleArray(totalSamples)
            addBellNote(out, startSec = 0.00, durationSec = 0.30, freqHz = 523.25, amp = 0.36) // C5
            addBellNote(out, startSec = 0.10, durationSec = 0.30, freqHz = 659.25, amp = 0.38) // E5
            addBellNote(out, startSec = 0.20, durationSec = 0.30, freqHz = 783.99, amp = 0.40) // G5
            addBellNote(out, startSec = 0.30, durationSec = 0.34, freqHz = 987.77, amp = 0.42) // B5
            // Final triumphant C-major resolved chord
            addBellNote(out, startSec = 0.42, durationSec = 0.70, freqHz = 523.25, amp = 0.34)
            addBellNote(out, startSec = 0.42, durationSec = 0.70, freqHz = 659.25, amp = 0.32)
            addBellNote(out, startSec = 0.42, durationSec = 0.70, freqHz = 783.99, amp = 0.34)
            addBellNote(out, startSec = 0.42, durationSec = 0.72, freqHz = 1046.50, amp = 0.48)
            return normalizeToPcm16(out, peakGain = 0.95)
        }

        /** Sparkling crystalline arpeggio for unlocking cosmetics or Pro. */
        private fun synthesizeCosmeticUnlock(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.85).toInt()
            val out = DoubleArray(totalSamples)
            // Shimmering G-major9 sparkle (G5 -> B5 -> D6 -> F#6 -> G6)
            addSparkleNote(out, startSec = 0.00, durationSec = 0.32, freqHz = 783.99, amp = 0.34)
            addSparkleNote(out, startSec = 0.07, durationSec = 0.34, freqHz = 987.77, amp = 0.36)
            addSparkleNote(out, startSec = 0.14, durationSec = 0.38, freqHz = 1174.66, amp = 0.40)
            addSparkleNote(out, startSec = 0.22, durationSec = 0.42, freqHz = 1479.98, amp = 0.38)
            addSparkleNote(out, startSec = 0.30, durationSec = 0.54, freqHz = 1567.98, amp = 0.48)
            addBellNote(out, startSec = 0.30, durationSec = 0.50, freqHz = 783.99, amp = 0.28)
            return normalizeToPcm16(out, peakGain = 0.92)
        }

        /** Clean tactile metallic-chime snap when equipping a board theme or dart set. */
        private fun synthesizeCosmeticEquip(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.22).toInt()
            val out = DoubleArray(totalSamples)
            addSparkleNote(out, startSec = 0.00, durationSec = 0.14, freqHz = 1046.50, amp = 0.34)
            addSparkleNote(out, startSec = 0.045, durationSec = 0.16, freqHz = 1567.98, amp = 0.40)
            return normalizeToPcm16(out, peakGain = 0.85)
        }

        private fun addBellNote(
            buffer: DoubleArray,
            startSec: Double,
            durationSec: Double,
            freqHz: Double,
            amp: Double
        ) {
            val startIdx = (startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
            val length = (durationSec * SAMPLE_RATE).toInt()
            for (j in 0 until length) {
                val idx = startIdx + j
                if (idx >= buffer.size) break
                val t = j.toDouble() / SAMPLE_RATE
                val env = attackDecay(t, attack = 0.005, decay = durationSec * 0.42)
                val tone = sin(2.0 * PI * freqHz * t) * 0.72 +
                    sin(2.0 * PI * freqHz * 2.0 * t) * 0.20 * exp(-t * 9.0) +
                    sin(2.0 * PI * freqHz * 3.0 * t) * 0.08 * exp(-t * 16.0)
                buffer[idx] += tone * env * amp
            }
        }

        private fun addSparkleNote(
            buffer: DoubleArray,
            startSec: Double,
            durationSec: Double,
            freqHz: Double,
            amp: Double
        ) {
            val startIdx = (startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
            val length = (durationSec * SAMPLE_RATE).toInt()
            for (j in 0 until length) {
                val idx = startIdx + j
                if (idx >= buffer.size) break
                val t = j.toDouble() / SAMPLE_RATE
                val env = attackDecay(t, attack = 0.003, decay = durationSec * 0.38)
                val shimmer = sin(2.0 * PI * freqHz * t) * 0.65 +
                    sin(2.0 * PI * freqHz * 2.0 * t) * 0.25 * exp(-t * 6.0) +
                    sin(2.0 * PI * freqHz * 4.0 * t) * 0.10 * exp(-t * 12.0)
                buffer[idx] += shimmer * env * amp
            }
        }

        private fun addHollowTap(
            buffer: DoubleArray,
            startSec: Double,
            freqStart: Double,
            amp: Double,
            rng: Random
        ) {
            val startIdx = (startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
            val length = (0.065 * SAMPLE_RATE).toInt()
            var phase = 0.0
            for (j in 0 until length) {
                val idx = startIdx + j
                if (idx >= buffer.size) break
                val t = j.toDouble() / SAMPLE_RATE
                val freq = freqStart * (0.65 + 0.35 * exp(-t * 50.0))
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = attackDecay(t, attack = 0.0015, decay = 0.018)
                val click = (rng.nextDouble() * 2.0 - 1.0) * attackDecay(t, 0.0006, 0.005) * 0.30
                buffer[idx] += (sin(phase) * env + click) * amp
            }
        }

        private fun attackDecay(t: Double, attack: Double, decay: Double): Double {
            if (t < 0.0) return 0.0
            val a = if (attack <= 0.0 || t >= attack) 1.0 else (t / attack).pow(0.7)
            val d = exp(-(t - attack).coerceAtLeast(0.0) / decay.coerceAtLeast(0.001))
            return a * d
        }

        private fun normalizeToPcm16(samples: DoubleArray, peakGain: Double): ShortArray {
            var maxAbs = 0.0
            for (v in samples) {
                val abs = kotlin.math.abs(v)
                if (abs > maxAbs) maxAbs = abs
            }
            val scale = if (maxAbs > 1e-6) (peakGain / maxAbs) * Short.MAX_VALUE else 0.0
            return ShortArray(samples.size) { idx ->
                (samples[idx] * scale).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        private fun synthesizeTimeWarning(): ShortArray {
            val durationSec = 0.08
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val out = DoubleArray(totalSamples)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (1.0 - t / durationSec).coerceIn(0.0, 1.0)
                val wave = kotlin.math.sin(2.0 * Math.PI * 920.0 * t) * 0.7 + kotlin.math.sin(2.0 * Math.PI * 1840.0 * t) * 0.3
                out[i] = wave * env * 0.85
            }
            return normalizeToPcm16(out, 0.85)
        }

        private fun synthesizeTimeExpired(): ShortArray {
            val durationSec = 0.45
            val totalSamples = (SAMPLE_RATE * durationSec).toInt()
            val out = DoubleArray(totalSamples)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (1.0 - t / durationSec).coerceIn(0.0, 1.0)
                // Low arena buzzer tone (150 Hz + 225 Hz harmonics with slight saturation)
                val fundamental = kotlin.math.sin(2.0 * Math.PI * 150.0 * t)
                val harmonic = kotlin.math.sin(2.0 * Math.PI * 225.0 * t) * 0.6
                val buzz = kotlin.math.sin(2.0 * Math.PI * 450.0 * t) * 0.3
                val raw = (fundamental + harmonic + buzz).coerceIn(-1.0, 1.0)
                out[i] = raw * env * 0.90
            }
            return normalizeToPcm16(out, 0.88)
        }

        /**
         * Unmistakable Robin Hood shot:
         * 1. Crisp nylon-flight snap & metallic shaft-split crack (0..85ms)
         * 2. Dramatic surprised pub-arena chime flourish (G5 -> E5 -> B5 -> D6 shimmer)
         */
        private fun synthesizeRobinHood(): ShortArray {
            val totalSamples = (SAMPLE_RATE * 0.72).toInt()
            val out = DoubleArray(totalSamples)
            val rng = Random(77_119)

            // 1. Sharp shaft-split crack + metallic ring (0..110ms)
            for (i in 0 until (SAMPLE_RATE * 0.12).toInt().coerceAtMost(totalSamples)) {
                val t = i.toDouble() / SAMPLE_RATE
                val crackEnv = attackDecay(t, attack = 0.0005, decay = 0.012)
                val white = rng.nextDouble() * 2.0 - 1.0
                val shaftPing = (
                    sin(2.0 * PI * 1480.0 * t) * 0.45 +
                    sin(2.0 * PI * 2960.0 * t) * 0.35 +
                    sin(2.0 * PI * 4280.0 * t) * 0.20
                ) * attackDecay(t, attack = 0.0008, decay = 0.032)
                out[i] += white * crackEnv * 0.72 + shaftPing * 0.62
            }

            // 2. Legendary playful horn/bell sting (surprised "whoa!" flourish)
            addBellNote(out, startSec = 0.08, durationSec = 0.22, freqHz = 783.99, amp = 0.36)   // G5
            addBellNote(out, startSec = 0.16, durationSec = 0.22, freqHz = 659.25, amp = 0.34)   // E5
            addSparkleNote(out, startSec = 0.24, durationSec = 0.36, freqHz = 987.77, amp = 0.44) // B5
            addSparkleNote(out, startSec = 0.33, durationSec = 0.38, freqHz = 1174.66, amp = 0.48) // D6
            return normalizeToPcm16(out, peakGain = 0.94)
        }

        /** Encodes mono 16-bit PCM audio samples into a standard RIFF/WAVE byte array. */
        fun encodeWavPcm16(samples: ShortArray, sampleRate: Int): ByteArray {
            val dataSize = samples.size * 2
            val byteRate = sampleRate * 2
            val out = ByteArrayOutputStream(WAV_HEADER_BYTES + dataSize)

            fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
            fun writeIntLE(v: Int) {
                out.write(v and 0xFF)
                out.write((v ushr 8) and 0xFF)
                out.write((v ushr 16) and 0xFF)
                out.write((v ushr 24) and 0xFF)
            }
            fun writeShortLE(v: Int) {
                out.write(v and 0xFF)
                out.write((v ushr 8) and 0xFF)
            }

            writeAscii("RIFF")
            writeIntLE(36 + dataSize)
            writeAscii("WAVE")
            writeAscii("fmt ")
            writeIntLE(16)          // PCM chunk size
            writeShortLE(1)         // AudioFormat = PCM
            writeShortLE(1)         // Channels = Mono
            writeIntLE(sampleRate)
            writeIntLE(byteRate)
            writeShortLE(2)         // BlockAlign
            writeShortLE(16)        // BitsPerSample
            writeAscii("data")
            writeIntLE(dataSize)

            for (sample in samples) {
                writeShortLE(sample.toInt())
            }
            return out.toByteArray()
        }
    }
}
