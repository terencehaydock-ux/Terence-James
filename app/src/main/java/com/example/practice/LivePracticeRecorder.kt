package com.example.practice

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.pubteam.PubTeamPass
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AttemptSubmissionStats(
    val attemptTimeSeconds: Long,
    val bestTimeForSubmissionSeconds: Long,
    val dartsForSubmission: Int,
    val isPersonalBestTime: Boolean
)

data class RecordedCircuitAttempt(
    val videoUri: Uri?,
    val targetRing: TargetRing,
    val recordedSeconds: Long,
    val circuitElapsedSeconds: Long,
    val attemptTimeSeconds: Long,
    val bestTimeForSubmissionSeconds: Long,
    val totalDarts: Int,
    val dartsForSubmission: Int,
    val completedLines: Int,
    val isPersonalBestTime: Boolean
)

sealed interface LivePracticeRecordingState {
    data object Idle : LivePracticeRecordingState
    data class Countdown(val secondsRemaining: Int) : LivePracticeRecordingState
    data class Recording(val durationSeconds: Long = 0L) : LivePracticeRecordingState
    data class Paused(val durationSeconds: Long = 0L) : LivePracticeRecordingState
    data object Saving : LivePracticeRecordingState
    data class Saved(val attempt: RecordedCircuitAttempt) : LivePracticeRecordingState
    data class Error(val message: String) : LivePracticeRecordingState
}

object LivePracticeShareHelper {

    /**
     * Resolves the attempt's effective time, best submission time (comparing this attempt against
     * any existing personal best), minimum valid dart count for leaderboard rules, and whether
     * this recorded circuit beat or matched the player's personal best time.
     */
    fun resolveAttemptSubmissionStats(
        recordedSeconds: Long,
        circuitElapsedSeconds: Long,
        totalDarts: Int,
        completedLines: Int,
        localBestTimeSeconds: Long?,
        localBestDarts: Int?
    ): AttemptSubmissionStats {
        val effectiveAttemptTime = when {
            completedLines >= 10 && circuitElapsedSeconds > 0L -> circuitElapsedSeconds
            circuitElapsedSeconds > 0L -> maxOf(circuitElapsedSeconds, recordedSeconds)
            else -> maxOf(recordedSeconds, 1L)
        }
        val validLocalBestTime = localBestTimeSeconds?.takeIf { it > 0L }
        val bestTimeForSubmission = if (validLocalBestTime != null) {
            minOf(effectiveAttemptTime, validLocalBestTime)
        } else {
            effectiveAttemptTime
        }
        val isPersonalBestTime = completedLines >= 10 &&
            effectiveAttemptTime > 0L &&
            (validLocalBestTime == null || effectiveAttemptTime <= validLocalBestTime)

        val dartsForSubmission = when {
            totalDarts >= 30 -> totalDarts
            (localBestDarts ?: 0) >= 30 -> localBestDarts!!
            else -> 30
        }

        return AttemptSubmissionStats(
            attemptTimeSeconds = effectiveAttemptTime,
            bestTimeForSubmissionSeconds = bestTimeForSubmission,
            dartsForSubmission = dartsForSubmission,
            isPersonalBestTime = isPersonalBestTime
        )
    }

    fun buildVideoDisplayName(ring: TargetRing, timestampMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
        val ringTag = if (ring == TargetRing.DOUBLES) "Doubles" else "Trebles"
        return "Crossline_${ringTag}_$stamp.mp4"
    }

    fun buildUploadCaption(
        ring: TargetRing,
        completedLines: Int,
        totalDarts: Int,
        elapsedSeconds: Long,
        homePub: String = ""
    ): String {
        val modeLabel = if (ring == TargetRing.DOUBLES) "Doubles" else "Trebles"
        val formattedTime = HighScoreRepository.formatDuration(elapsedSeconds)
        val pubSuffix = homePub.trim().takeIf { it.isNotEmpty() }?.let { " at $it" }.orEmpty()
        val linesLabel = if (completedLines >= 10) "All 10/10 lines cleared" else "$completedLines/10 lines cleared"
        return buildString {
            append("Crossline Darts ($modeLabel) Live Circuit$pubSuffix\n")
            append("$linesLabel • $totalDarts darts • Time $formattedTime\n")
            append("#CrosslineDarts #DartsPractice ${PubTeamPass.OFFICIAL_WEBSITE_URL}")
        }
    }

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    fun hasAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /**
     * Starts a CameraX MP4 recording without requiring any storage permissions:
     * - API 29+: writes directly to MediaStore (`Movies/CrosslineDarts`) so it appears in Gallery/Photos.
     * - API 24-28: writes to app-private `getExternalFilesDir(DIRECTORY_MOVIES)`.
     */
    @SuppressLint("MissingPermission")
    fun startRecording(
        context: Context,
        videoCapture: VideoCapture<Recorder>,
        ring: TargetRing,
        enableAudio: Boolean = true,
        onDurationTick: (Long) -> Unit,
        onPaused: () -> Unit = {},
        onResumed: () -> Unit = {},
        onFinalized: (Uri?, String?) -> Unit
    ): Recording {
        val displayName = buildVideoDisplayName(ring)
        val pendingRecording = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CrosslineDarts")
            }
            val mediaStoreOutput = MediaStoreOutputOptions.Builder(
                context.contentResolver,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            ).setContentValues(contentValues).build()
            videoCapture.output.prepareRecording(context, mediaStoreOutput)
        } else {
            val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
            val outFile = File(moviesDir, displayName)
            val fileOutput = FileOutputOptions.Builder(outFile).build()
            videoCapture.output.prepareRecording(context, fileOutput)
        }

        val configuredPending = if (enableAudio && hasAudioPermission(context)) {
            pendingRecording.withAudioEnabled()
        } else {
            pendingRecording
        }

        val mainExecutor = ContextCompat.getMainExecutor(context)
        return configuredPending.start(mainExecutor) { event ->
            when (event) {
                is VideoRecordEvent.Status -> {
                    val secs = event.recordingStats.recordedDurationNanos / 1_000_000_000L
                    onDurationTick(secs)
                }
                is VideoRecordEvent.Pause -> onPaused()
                is VideoRecordEvent.Resume -> onResumed()
                is VideoRecordEvent.Finalize -> {
                    if (event.hasError()) {
                        val errMsg = event.cause?.localizedMessage
                            ?: "Video recording finished with error code ${event.error}."
                        onFinalized(null, errMsg)
                    } else {
                        val uri = event.outputResults.outputUri.takeUnless { it == Uri.EMPTY }
                        onFinalized(uri, null)
                    }
                }
            }
        }
    }

    /**
     * Opens the recorded MP4 clip in the device's video player for instant playback review.
     */
    fun launchPreviewVideo(context: Context, videoUri: Uri?): Boolean {
        if (videoUri == null) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(videoUri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchShareVideo(context: Context, videoUri: Uri?, caption: String) {
        runCatching {
            val intent = if (videoUri != null && videoUri.scheme == "content") {
                Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, videoUri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    putExtra(Intent.EXTRA_SUBJECT, "Crossline Darts Circuit Run")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/upload"))
            }
            val chooser = Intent.createChooser(intent, "Share or Upload Crossline Run").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
