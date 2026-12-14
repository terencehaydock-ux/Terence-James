package com.example.ui.components

import android.Manifest
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.competition.GlobalLeaderboardViewModel
import com.example.game.GameUiState
import com.example.game.HighScoreRepository
import com.example.game.TargetRing
import com.example.game.TargetSlot
import com.example.practice.LivePracticeRecordingState
import com.example.practice.LivePracticeShareHelper
import com.example.practice.RecordedCircuitAttempt
import com.example.ui.theme.AppPalette
import kotlinx.coroutines.delay

private val RecRed = Color(0xFFEF4444)
private val PausedAmber = Color(0xFFF59E0B)
private val BroadcastScrimDark = Color(0xFF090D14)

/**
 * Full-screen Live Practice Camera & Timer mode powered by CameraX.
 * Records real-board Crossline runs directly to Gallery/MediaStore with live targets,
 * optional 3s oche countdown, torch toggle, pause/resume, auto-stop on 10/10 completion,
 * and an end-to-end post-recording preview & best-time leaderboard submission sheet.
 */
@Composable
fun LivePracticeCameraScreen(
    state: GameUiState,
    defaultDisplayName: String,
    homePubName: String,
    leaderboardViewModel: GlobalLeaderboardViewModel?,
    palette: AppPalette,
    onTargetTapped: (TargetSlot) -> Unit,
    onMissTapped: () -> Unit,
    onUndoTapped: () -> Unit,
    onStartFreshRun: () -> Unit,
    onAttemptSaved: (RecordedCircuitAttempt) -> Unit,
    onOpenLeaderboards: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentView = LocalView.current

    // Always read live Compose state inside CameraX async callbacks (prevents stale closure stats!)
    val latestState by rememberUpdatedState(state)
    val latestOnAttemptSaved by rememberUpdatedState(onAttemptSaved)

    var hasCameraPermission by remember {
        mutableStateOf(LivePracticeShareHelper.hasCameraPermission(context))
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var useCountdown by remember { mutableStateOf(false) }
    var cameraBindError by remember { mutableStateOf<String?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var recordedSeconds by remember { mutableLongStateOf(0L) }
    var autoStopTriggered by remember { mutableStateOf(false) }
    var recordingState by remember { mutableStateOf<LivePracticeRecordingState>(LivePracticeRecordingState.Idle) }

    val latestRecordedSeconds by rememberUpdatedState(recordedSeconds)

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            LivePracticeShareHelper.hasCameraPermission(context)
    }

    // Keep screen awake during live filming & stop recording cleanly when exiting
    DisposableEffect(currentView) {
        val prevKeepScreenOn = currentView.keepScreenOn
        currentView.keepScreenOn = true
        onDispose {
            currentView.keepScreenOn = prevKeepScreenOn
            activeRecording?.stop()
            activeRecording = null
        }
    }

    // Bind CameraX Preview + VideoCapture whenever permission or camera lens changes
    DisposableEffect(hasCameraPermission, useFrontCamera, lifecycleOwner) {
        if (!hasCameraPermission) {
            return@DisposableEffect onDispose {}
        }

        cameraBindError = null
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null

        val listener = Runnable {
            runCatching {
                val provider = cameraProviderFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val qualitySelector = QualitySelector.fromOrderedList(
                    listOf(Quality.FHD, Quality.HD, Quality.SD),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                )
                val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                val capture = VideoCapture.withOutput(recorder)
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                boundCamera = camera
                hasFlashUnit = camera.cameraInfo.hasFlashUnit() && !useFrontCamera
                torchEnabled = false
                videoCapture = capture
            }.onFailure { err ->
                Log.w("LivePracticeCamera", "Failed to bind CameraX", err)
                cameraBindError = err.localizedMessage ?: "Camera unavailable"
            }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            activeRecording?.stop()
            activeRecording = null
            boundCamera?.cameraControl?.enableTorch(false)
            boundCamera = null
            torchEnabled = false
            boundProvider?.unbindAll()
        }
    }

    val stopAndExit: () -> Unit = {
        activeRecording?.stop()
        activeRecording = null
        boundCamera?.cameraControl?.enableTorch(false)
        onClose()
    }

    BackHandler(onBack = stopAndExit)

    val beginCameraRecording: () -> Unit = {
        val capture = videoCapture
        if (capture != null && activeRecording == null) {
            val currentStateSnapshot = latestState
            if (currentStateSnapshot.totalDartsThrown > 0 || currentStateSnapshot.isGameComplete) {
                onStartFreshRun()
            }
            recordedSeconds = 0L
            autoStopTriggered = false
            recordingState = LivePracticeRecordingState.Recording(0L)
            activeRecording = LivePracticeShareHelper.startRecording(
                context = context,
                videoCapture = capture,
                ring = currentStateSnapshot.settings.targetRing,
                onDurationTick = { secs ->
                    recordedSeconds = secs
                    if (recordingState is LivePracticeRecordingState.Recording) {
                        recordingState = LivePracticeRecordingState.Recording(secs)
                    }
                },
                onPaused = {
                    recordingState = LivePracticeRecordingState.Paused(latestRecordedSeconds)
                },
                onResumed = {
                    recordingState = LivePracticeRecordingState.Recording(latestRecordedSeconds)
                },
                onFinalized = { uri, error ->
                    activeRecording = null
                    autoStopTriggered = false
                    if (error != null && uri == null) {
                        recordingState = LivePracticeRecordingState.Error(error)
                    } else {
                        val finalState = latestState
                        val ring = finalState.settings.targetRing
                        val modeScores = finalState.highScores.forRing(ring)
                        val stats = LivePracticeShareHelper.resolveAttemptSubmissionStats(
                            recordedSeconds = latestRecordedSeconds,
                            circuitElapsedSeconds = finalState.elapsedSeconds,
                            totalDarts = finalState.totalDartsThrown,
                            completedLines = finalState.completedStages.size,
                            localBestTimeSeconds = modeScores.bestTimeSeconds,
                            localBestDarts = modeScores.bestDarts
                        )
                        val attempt = RecordedCircuitAttempt(
                            videoUri = uri,
                            targetRing = ring,
                            recordedSeconds = latestRecordedSeconds,
                            circuitElapsedSeconds = finalState.elapsedSeconds,
                            attemptTimeSeconds = stats.attemptTimeSeconds,
                            bestTimeForSubmissionSeconds = stats.bestTimeForSubmissionSeconds,
                            totalDarts = finalState.totalDartsThrown,
                            dartsForSubmission = stats.dartsForSubmission,
                            completedLines = finalState.completedStages.size,
                            isPersonalBestTime = stats.isPersonalBestTime
                        )
                        latestOnAttemptSaved(attempt)
                        recordingState = LivePracticeRecordingState.Saved(attempt)
                    }
                }
            )
        }
    }

    val startRecordingOrCountdown: () -> Unit = {
        if (videoCapture != null && activeRecording == null) {
            if (useCountdown) {
                recordingState = LivePracticeRecordingState.Countdown(3)
            } else {
                beginCameraRecording()
            }
        }
    }

    val stopRecordingAction: () -> Unit = {
        val current = activeRecording
        if (current != null) {
            recordingState = LivePracticeRecordingState.Saving
            current.stop()
        }
    }

    // 3-second Oche Walk-Back Countdown ticker
    val isInCountdown = recordingState is LivePracticeRecordingState.Countdown
    LaunchedEffect(isInCountdown) {
        if (!isInCountdown) return@LaunchedEffect
        for (sec in 3 downTo 1) {
            recordingState = LivePracticeRecordingState.Countdown(sec)
            delay(1000L)
        }
        if (recordingState is LivePracticeRecordingState.Countdown) {
            beginCameraRecording()
        }
    }

    // Auto-stop recording cleanly 1.5s after clearing all 10/10 lines so the winning throw is captured
    val isCurrentlyRecording = activeRecording != null
    LaunchedEffect(state.isGameComplete, isCurrentlyRecording) {
        if (state.isGameComplete && isCurrentlyRecording && !autoStopTriggered) {
            autoStopTriggered = true
            delay(1500L)
            stopRecordingAction()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BroadcastScrimDark)
            .testTag("live_practice_camera_screen")
    ) {
        if (!hasCameraPermission) {
            PermissionPromptView(
                palette = palette,
                onRequestPermission = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                        )
                    )
                },
                onClose = stopAndExit
            )
        } else {
            // Full-bleed live CameraX preview
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Subtle top & bottom broadcast legibility gradients
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                BroadcastScrimDark.copy(alpha = 0.86f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                BroadcastScrimDark.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            // Top Broadcast HUD (REC status, Countdown/Torch/Flip/Close, Live Scoreboard)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveRecStatusBadge(
                        recordingState = recordingState,
                        palette = palette
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 3s Oche Countdown toggle (only changeable before recording starts)
                        if (activeRecording == null && recordingState !is LivePracticeRecordingState.Countdown) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { useCountdown = !useCountdown }
                                    .testTag("practice_camera_countdown_toggle"),
                                shape = RoundedCornerShape(50),
                                color = if (useCountdown) palette.primaryDim else BroadcastScrimDark.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (useCountdown) palette.primaryBright else Color.White.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = stringResource(R.string.cd_toggle_countdown),
                                        tint = if (useCountdown) palette.primaryBright else Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "3s",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (useCountdown) palette.primaryBright else Color.White
                                    )
                                }
                            }
                        }

                        // Flashlight / Torch toggle (back camera with flash unit)
                        if (hasFlashUnit) {
                            Surface(
                                shape = CircleShape,
                                color = if (torchEnabled) palette.primaryDim else BroadcastScrimDark.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (torchEnabled) palette.primaryBright else Color.White.copy(alpha = 0.25f)
                                )
                            ) {
                                IconButton(
                                    onClick = {
                                        val next = !torchEnabled
                                        torchEnabled = next
                                        boundCamera?.cameraControl?.enableTorch(next)
                                    },
                                    modifier = Modifier.testTag("practice_camera_torch_button")
                                ) {
                                    Icon(
                                        imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                        contentDescription = stringResource(R.string.cd_toggle_torch),
                                        tint = if (torchEnabled) palette.primaryBright else Color.White
                                    )
                                }
                            }
                        }

                        // Front / Back Camera Switch
                        Surface(
                            shape = CircleShape,
                            color = BroadcastScrimDark.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(
                                onClick = {
                                    if (activeRecording == null) {
                                        useFrontCamera = !useFrontCamera
                                    }
                                },
                                enabled = activeRecording == null,
                                modifier = Modifier.testTag("practice_camera_flip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cameraswitch,
                                    contentDescription = stringResource(R.string.cd_flip_camera),
                                    tint = Color.White
                                )
                            }
                        }

                        // Close Camera
                        Surface(
                            shape = CircleShape,
                            color = BroadcastScrimDark.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(
                                onClick = stopAndExit,
                                modifier = Modifier.testTag("practice_camera_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close_practice_camera),
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                // Live Broadcast Scoreboard Pill
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = BroadcastScrimDark.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BroadcastStatBlock(
                            label = stringResource(R.string.stat_line_label),
                            value = "${state.completedStages.size.coerceAtMost(10)}/10",
                            accent = palette.primaryBright
                        )
                        BroadcastStatBlock(
                            label = stringResource(R.string.stat_time_label),
                            value = HighScoreRepository.formatDuration(state.elapsedSeconds),
                            accent = Color.White
                        )
                        BroadcastStatBlock(
                            label = stringResource(R.string.stat_darts_label),
                            value = "${state.totalDartsThrown}",
                            accent = palette.hitColor
                        )
                        BroadcastStatBlock(
                            label = "MODE",
                            value = if (state.settings.targetRing == TargetRing.DOUBLES) "2x" else "3x",
                            accent = palette.secondaryAccent
                        )
                    }
                }

                if (autoStopTriggered && isCurrentlyRecording) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = palette.hitDeep.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, palette.hitColor)
                    ) {
                        Text(
                            text = stringResource(R.string.practice_cam_auto_stop_toast),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.hitColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 10.dp)
                        )
                    }
                }

                if (cameraBindError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = palette.missDeep.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, palette.missColor)
                    ) {
                        Text(
                            text = stringResource(R.string.practice_cam_camera_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Center 3-Second Countdown Overlay
            val countdownState = recordingState as? LivePracticeRecordingState.Countdown
            if (countdownState != null) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BroadcastScrimDark.copy(alpha = 0.72f),
                        border = BorderStroke(2.5.dp, palette.primaryBright),
                        modifier = Modifier.size(116.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${countdownState.secondsRemaining}",
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.primaryBright
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BroadcastScrimDark.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = stringResource(R.string.practice_cam_countdown_prompt),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom Live Target Scorer Deck + Record / Pause / Stop Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (recordingState is LivePracticeRecordingState.Idle) {
                    Text(
                        text = stringResource(R.string.practice_cam_fresh_run_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }

                if (recordingState is LivePracticeRecordingState.Error) {
                    Text(
                        text = (recordingState as LivePracticeRecordingState.Error).message,
                        style = MaterialTheme.typography.bodySmall,
                        color = RecRed,
                        textAlign = TextAlign.Center
                    )
                }

                // 3 Large Active Target Buttons (Tap as you throw on your real board!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val slots = listOf(TargetSlot.FIRST_RING, TargetSlot.BULL, TargetSlot.SECOND_RING)
                    slots.forEach { slot ->
                        val isCleared = slot in state.clearedSlotsOnCurrentStage
                        val isActiveRequired = state.activeRequiredSlot == slot
                        val label = state.labelForSlot(slot)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !state.isGameComplete) { onTargetTapped(slot) }
                                .testTag("practice_cam_target_${slot.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isCleared -> palette.hitDeep.copy(alpha = 0.85f)
                                isActiveRequired -> palette.primaryDim.copy(alpha = 0.9f)
                                else -> BroadcastScrimDark.copy(alpha = 0.72f)
                            },
                            border = BorderStroke(
                                width = if (isActiveRequired) 2.dp else 1.dp,
                                color = when {
                                    isCleared -> palette.hitColor
                                    isActiveRequired -> palette.primaryBright
                                    else -> Color.White.copy(alpha = 0.35f)
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = if (isCleared) palette.hitColor else Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = when {
                                        isCleared -> stringResource(R.string.target_status_hit)
                                        isActiveRequired -> stringResource(R.string.target_status_aim_now)
                                        else -> stringResource(R.string.target_status_needed)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCleared) palette.hitColor else Color.White.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }

                // Bottom Action Row: MISS | [Pause/Resume] + Record/Stop Shutter | Undo
                val isRec = recordingState is LivePracticeRecordingState.Recording
                val isPaused = recordingState is LivePracticeRecordingState.Paused
                val isActiveSession = isRec || isPaused
                val isSaving = recordingState is LivePracticeRecordingState.Saving

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMissTapped,
                        enabled = !state.isGameComplete,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_miss_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.missColor.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BroadcastScrimDark.copy(alpha = 0.7f),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.action_miss),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Pause / Resume circular button when actively recording
                    if (isActiveSession) {
                        Surface(
                            shape = CircleShape,
                            color = if (isPaused) PausedAmber.copy(alpha = 0.9f) else BroadcastScrimDark.copy(alpha = 0.78f),
                            border = BorderStroke(1.5.dp, if (isPaused) Color.White else Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isPaused) {
                                        activeRecording?.resume()
                                    } else {
                                        activeRecording?.pause()
                                    }
                                },
                                modifier = Modifier.testTag("practice_cam_pause_resume_button")
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = stringResource(
                                        if (isPaused) R.string.cd_resume_recording else R.string.cd_pause_recording
                                    ),
                                    tint = if (isPaused) BroadcastScrimDark else Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }

                    // Central Record / Stop / Cancel Countdown Shutter Button
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                            .background(BroadcastScrimDark.copy(alpha = 0.45f))
                            .clickable(enabled = !isSaving && cameraBindError == null) {
                                when {
                                    isActiveSession -> stopRecordingAction()
                                    isInCountdown -> recordingState = LivePracticeRecordingState.Idle
                                    else -> startRecordingOrCountdown()
                                }
                            }
                            .testTag("practice_cam_record_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else if (isActiveSession) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(RecRed)
                            )
                        } else if (isInCountdown) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_sheet),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(RecRed)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    OutlinedButton(
                        onClick = onUndoTapped,
                        enabled = state.canUndo,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("practice_cam_undo_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = BroadcastScrimDark.copy(alpha = 0.7f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo_button),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_undo),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Post-Recording Review & Submit With Best Time Overlay
            val savedState = recordingState as? LivePracticeRecordingState.Saved
            if (savedState != null) {
                val attempt = savedState.attempt
                RecordedAttemptSubmitCard(
                    attempt = attempt,
                    defaultDisplayName = defaultDisplayName,
                    homePubName = homePubName,
                    selectedCharacter = state.settings.selectedCharacter,
                    localRecords = state.highScores,
                    leaderboardViewModel = leaderboardViewModel,
                    palette = palette,
                    onWatchClip = {
                        LivePracticeShareHelper.launchPreviewVideo(context, attempt.videoUri)
                    },
                    onShareVideo = {
                        val caption = LivePracticeShareHelper.buildUploadCaption(
                            ring = attempt.targetRing,
                            completedLines = attempt.completedLines,
                            totalDarts = attempt.totalDarts.coerceAtLeast(attempt.dartsForSubmission),
                            elapsedSeconds = attempt.attemptTimeSeconds,
                            homePub = homePubName
                        )
                        LivePracticeShareHelper.launchShareVideo(context, attempt.videoUri, caption)
                    },
                    onViewLeaderboards = {
                        onClose()
                        onOpenLeaderboards()
                    },
                    onRecordAnother = {
                        recordingState = LivePracticeRecordingState.Idle
                        onStartFreshRun()
                    },
                    onDismiss = {
                        recordingState = LivePracticeRecordingState.Idle
                    }
                )
            }
        }
    }
}

@Composable
private fun LiveRecStatusBadge(
    recordingState: LivePracticeRecordingState,
    palette: AppPalette
) {
    val isRec = recordingState is LivePracticeRecordingState.Recording
    val isPaused = recordingState is LivePracticeRecordingState.Paused
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_dot_alpha"
    )

    val containerColor = when {
        isRec -> RecRed.copy(alpha = 0.9f)
        isPaused -> PausedAmber.copy(alpha = 0.9f)
        else -> BroadcastScrimDark.copy(alpha = 0.75f)
    }
    val borderColor = when {
        isRec || isPaused -> Color.White.copy(alpha = 0.75f)
        else -> palette.primaryAccent
    }
    val contentColor = if (isPaused) BroadcastScrimDark else Color.White

    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(if (isRec) dotAlpha else 1f)
                    .clip(CircleShape)
                    .background(if (isRec) Color.White else if (isPaused) BroadcastScrimDark else palette.primaryBright)
            )
            Text(
                text = when (recordingState) {
                    is LivePracticeRecordingState.Countdown ->
                        stringResource(R.string.practice_cam_countdown_badge, recordingState.secondsRemaining)
                    is LivePracticeRecordingState.Recording ->
                        "${stringResource(R.string.practice_cam_rec_badge)} ${HighScoreRepository.formatDuration(recordingState.durationSeconds)}"
                    is LivePracticeRecordingState.Paused ->
                        "${stringResource(R.string.practice_cam_paused_badge)} ${HighScoreRepository.formatDuration(recordingState.durationSeconds)}"
                    LivePracticeRecordingState.Saving ->
                        stringResource(R.string.practice_cam_saving)
                    else ->
                        stringResource(R.string.practice_cam_ready_badge)
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun BroadcastStatBlock(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = accent
        )
    }
}

@Composable
private fun PermissionPromptView(
    palette: AppPalette,
    onRequestPermission: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = palette.bgTop,
            border = BorderStroke(1.25.dp, palette.primaryAccent)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(palette.primaryDim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = palette.primaryBright,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.practice_cam_permission_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.practice_cam_permission_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("grant_camera_permission_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryAccent,
                        contentColor = palette.bgBottom
                    )
                ) {
                    Text(
                        text = stringResource(R.string.practice_cam_grant_permission_cta),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cd_close_sheet),
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}
