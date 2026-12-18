package de.fabian.intervall.ui.timer

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.domain.formatDuration
import de.fabian.intervall.ui.TabularNumbers
import de.fabian.intervall.ui.SystemSettings
import de.fabian.intervall.ui.buildPipParams
import de.fabian.intervall.ui.settings.SettingsViewModel
import de.fabian.intervall.ui.theme.PhaseColors

private val OnPhase = Color.White
private val OnPhaseMuted = Color.White.copy(alpha = 0.8f)

@Composable
fun TimerScreen(
    viewModel: TimerViewModel,
    settingsViewModel: SettingsViewModel,
    onClose: () -> Unit,
    isInPip: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var permissionDone by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state) { if (state == TimerState.Idle) onClose() }
    RequestNotificationPermissionOnce { permissionDone = true }
    if (!isInPip) BatteryHint(settingsViewModel, enabled = permissionDone && state is TimerState.Active)
    PipParamsEffect(state)

    when (val s = state) {
        is TimerState.Active -> {
            KeepScreenOn(s.isRunning)
            if (isInPip) {
                PipContent(s)
            } else {
                ActiveTimer(s, viewModel)
            }
        }
        is TimerState.Finished -> {
            if (isInPip) {
                PipFinished()
            } else {
                FinishedContent(
                    s,
                    onRestart = viewModel::restart,
                    onClose = { viewModel.dismissFinished() },
                )
            }
        }
        TimerState.Idle -> Box(Modifier.fillMaxSize().background(PhaseColors.Finished))
    }
}

@Composable
private fun ActiveTimer(s: TimerState.Active, viewModel: TimerViewModel) {
    var confirmStop by rememberSaveable { mutableStateOf(false) }
    BackHandler { confirmStop = true }
    val color by animateColorAsState(PhaseColors.of(s.phase.type), tween(300), label = "phaseColor")

    Box(
        Modifier
            .fillMaxSize()
            .background(color),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { confirmStop = true }) {
                    Icon(Icons.Default.Close, contentDescription = "Workout beenden", tint = OnPhase)
                }
                Spacer(Modifier.weight(1f))
                s.source.name?.let {
                    Text(it, color = OnPhaseMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 16.sp)
                }
            }

            Spacer(Modifier.weight(0.6f))
            Text(
                s.phase.label.uppercase(),
                color = OnPhase,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            roundText(s)?.let { Text(it, color = OnPhaseMuted, fontSize = 20.sp, fontWeight = FontWeight.Medium) }

            Spacer(Modifier.weight(0.4f))
            ProgressRing(
                progress = s.phaseProgress,
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                TimeText(s.remainingSec, if (s.isRunning) OnPhase else OnPhaseMuted)
            }
            Spacer(Modifier.height(16.dp))
            val next = s.nextPhase
            Text(
                if (next != null) "Als Nächstes: ${next.label} ${formatDuration(next.durationSec)}" else "Als Nächstes: Fertig",
                color = OnPhase,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Gesamt noch ${formatDuration(((s.totalRemainingMillis + 999) / 1000).toInt())}",
                color = OnPhaseMuted,
                fontSize = 16.sp,
                style = TextStyle(fontFeatureSettings = TabularNumbers),
            )

            Spacer(Modifier.weight(1f))
            Controls(s.isRunning, viewModel)
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("Workout beenden?") },
            text = { Text("Der Fortschritt dieses Workouts geht verloren.") },
            confirmButton = {
                TextButton(onClick = { confirmStop = false; viewModel.stop() }) { Text("Beenden") }
            },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("Weiter trainieren") } },
        )
    }
}

private fun roundText(s: TimerState.Active): String? {
    val phase = s.phase
    val parts = buildList {
        phase.round?.let { add("Runde $it/${s.config.rounds}") }
        if (s.showSets) phase.set?.let { add("Satz $it/${s.config.sets}") }
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun TimeText(seconds: Int, color: Color, large: Boolean = true) {
    val text = formatDuration(seconds)
    val size = when {
        !large -> if (text.length > 5) 40.sp else 56.sp
        text.length > 5 -> 64.sp
        else -> 96.sp
    }
    Text(
        text,
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Medium,
        style = TextStyle(fontFeatureSettings = TabularNumbers),
        maxLines = 1,
        modifier = Modifier.semantics { contentDescription = "Noch $text" },
    )
}

@Composable
private fun ProgressRing(progress: Float, modifier: Modifier, content: @Composable () -> Unit) {
    val animated = remember { Animatable(progress) }
    LaunchedEffect(progress) {
        if (progress < animated.value) animated.snapTo(progress)
        else animated.animateTo(progress, tween(durationMillis = 1000, easing = LinearEasing))
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(Color.White.copy(alpha = 0.25f), 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(
                Color.White,
                -90f,
                360f * animated.value,
                false,
                topLeft,
                arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
private fun Controls(isRunning: Boolean, viewModel: TimerViewModel) {
    val tonal = IconButtonDefaults.filledIconButtonColors(
        containerColor = Color.White.copy(alpha = 0.2f),
        contentColor = OnPhase,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledIconButton(onClick = viewModel::previous, colors = tonal, modifier = Modifier.size(64.dp)) {
            Icon(Icons.Default.SkipPrevious, contentDescription = "Vorherige Phase", Modifier.size(32.dp))
        }
        FilledIconButton(
            onClick = viewModel::toggle,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Color.Black),
            modifier = Modifier.size(96.dp),
        ) {
            Icon(
                if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isRunning) "Pause" else "Weiter",
                modifier = Modifier.size(48.dp),
            )
        }
        FilledIconButton(onClick = viewModel::next, colors = tonal, modifier = Modifier.size(64.dp)) {
            Icon(Icons.Default.SkipNext, contentDescription = "Nächste Phase", Modifier.size(32.dp))
        }
        FilledIconButton(onClick = viewModel::addTime, colors = tonal, modifier = Modifier.size(64.dp)) {
            Text(
                "+10s",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.semantics { contentDescription = "10 Sekunden hinzufügen" },
            )
        }
    }
}

@Composable
private fun FinishedContent(s: TimerState.Finished, onRestart: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    Column(
        Modifier
            .fillMaxSize()
            .background(PhaseColors.Finished)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Fertig!", color = OnPhase, fontSize = 56.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        s.source.name?.let { Text(it, color = OnPhaseMuted, fontSize = 20.sp) }
        Text(formatDuration(s.totalSec), color = OnPhaseMuted, fontSize = 20.sp)
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = onRestart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Icon(Icons.Default.Replay, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Nochmal", fontSize = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onClose,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = OnPhase),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text("Schließen", fontSize = 18.sp)
        }
    }
}

/** Kompakte Darstellung im Bild-im-Bild-Fenster. */
@Composable
private fun PipContent(s: TimerState.Active) {
    Box(
        Modifier
            .fillMaxSize()
            .background(PhaseColors.of(s.phase.type)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            TimeText(s.remainingSec, if (s.isRunning) OnPhase else OnPhaseMuted, large = false)
            Text(
                s.phase.label,
                color = OnPhase,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PipFinished() {
    Box(Modifier.fillMaxSize().background(PhaseColors.Finished), contentAlignment = Alignment.Center) {
        Text("Fertig", color = OnPhase, fontSize = 36.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Hält die PiP-Parameter aktuell: Auto-PiP nur, solange ein Workout aktiv ist und
 * dieser Bildschirm angezeigt wird.
 */
@Composable
private fun PipParamsEffect(state: TimerState) {
    val activity = LocalActivity.current ?: return
    val key = when (state) {
        is TimerState.Active -> if (state.isRunning) 1 else 2
        is TimerState.Finished -> 3
        TimerState.Idle -> 0
    }
    DisposableEffect(key) {
        val autoEnter = state is TimerState.Active
        val bounds = android.graphics.Rect().also { activity.window.decorView.getGlobalVisibleRect(it) }
        setPipParamsSafely(activity) { buildPipParams(activity, state, autoEnter, bounds) }
        onDispose {
            setPipParamsSafely(activity) { buildPipParams(activity, TimerState.Idle, false, null) }
        }
    }
}

/** PiP wird nicht von jedem Gerät unterstützt; dann bleibt der Aufruf ohne Wirkung. */
private inline fun setPipParamsSafely(activity: android.app.Activity, params: () -> android.app.PictureInPictureParams) {
    try {
        activity.setPictureInPictureParams(params())
    } catch (_: IllegalStateException) {
    } catch (_: IllegalArgumentException) {
    }
}

/** Display bleibt an, solange der Timer läuft und dieser Bildschirm sichtbar ist. */
@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun RequestNotificationPermissionOnce(onDone: () -> Unit) {
    val context = LocalContext.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || SystemSettings.notificationsAllowed(context)) {
            onDone()
        } else if (!asked) {
            asked = true
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
