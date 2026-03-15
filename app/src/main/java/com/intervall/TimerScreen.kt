package com.intervall

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale


//A class to save and share the running state of the timer
class TimerViewModel(_secondsList: ArrayList<Int>) : ViewModel() {
    private val secondsList = _secondsList.ifEmpty { listOf(-1) }
    private val _isRunning = MutableStateFlow(true)
    val isRunning = _isRunning.asStateFlow()
    private val _indexSeconds = MutableStateFlow(0)
    val indexSeconds = _indexSeconds.asStateFlow()


    private val _seconds = MutableStateFlow(secondsList[_indexSeconds.value])
    val seconds = _seconds.asStateFlow()

    fun toggleRunning() {
        _isRunning.value = !_isRunning.value
    }

    fun nextSeconds() {
        _seconds.value = secondsList.getOrElse(++_indexSeconds.value) { -1 }
    }

    fun reduceSeconds(by: Int) {
        _seconds.value = (_seconds.value - by).coerceAtLeast(0)
    }

    fun getSecondsByIndex(index: Int): Int {
        return secondsList.getOrElse(index) { -1 }
    }
}

// Factory to pass arguments to the ViewModel
class TimerViewModelFactory(private val secondsList: ArrayList<Int>) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TimerViewModel(secondsList) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@Composable
fun TimerScreen(navController: NavController, secondsListString: String?) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val activity = context as? MainActivity
    var showExitDialog by remember { mutableStateOf(false) }
    var isInPipMode by remember { mutableStateOf(false) }

    // Parse den String zurück zu einer Liste
    val secondsList = (secondsListString?.split(",")
        ?.mapNotNull { it.toIntOrNull() }
        ?: emptyList()).toCollection(ArrayList())


    val viewModel: TimerViewModel = viewModel(
        factory = TimerViewModelFactory(secondsList)
    )

    // ViewModel in MainActivity registrieren und PiP-Callback setzen
    DisposableEffect(viewModel) {
        activity?.bindTimerViewModel(viewModel)
        activity?.setPipModeCallback { isInPip ->
            isInPipMode = isInPip
        }
        onDispose {
            activity?.bindTimerViewModel(null)
            activity?.setPipModeCallback(null)
        }
    }

    val isRunning by viewModel.isRunning.collectAsState()
    val seconds by viewModel.seconds.collectAsState()

    val mMediaPlayer = remember { MediaPlayer.create(appContext, R.raw.notification) }
    val audioManager = remember {
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val audioFocusChangeListener = remember {
        AudioManager.OnAudioFocusChangeListener { }
    }
    val audioFocusRequest = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
        } else {
            null
        }
    }

    DisposableEffect(mMediaPlayer, audioManager, audioFocusChangeListener, audioFocusRequest) {
        mMediaPlayer.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        mMediaPlayer.setOnCompletionListener {
            abandonMayDuckAudioFocus(audioManager, audioFocusRequest, audioFocusChangeListener)
        }

        onDispose {
            mMediaPlayer.release()
            abandonMayDuckAudioFocus(audioManager, audioFocusRequest, audioFocusChangeListener)
        }
    }

    // PiP-Parameter aktualisieren wenn sich der Running-State ändert
    LaunchedEffect(isRunning) {
        activity?.updatePipParams(isRunning)
    }

    // Timer countdown logic
    LaunchedEffect(isRunning, seconds) {
        while (isRunning && seconds > 0) {
            delay(1000L)
            viewModel.reduceSeconds(1)
            if (seconds <= 1) {
                viewModel.nextSeconds()
                if (requestMayDuckAudioFocus(audioManager, audioFocusRequest, audioFocusChangeListener)) {
                    mMediaPlayer.seekTo(0)
                    mMediaPlayer.start()
                }
            }
        }
    }

    // Bestätigungsdialog
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Timer beenden?") },
            text = { Text("Möchtest du den Timer wirklich beenden?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        navController.popBackStack()
                    }
                ) {
                    Text("Ja")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExitDialog = false }
                ) {
                    Text("Abbrechen")
                }
            }
        )
    }

    // Im PiP-Modus nur den Timer anzeigen
    if (isInPipMode) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Timer(viewModel)
        }
    } else {
        // Normaler Modus mit allen Buttons
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(20.dp))
            Timer(viewModel)
            Button(
                onClick = {
                    viewModel.toggleRunning()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    if (isRunning) "Pause Timer" else "Start Timer",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Button(
                onClick = {
                    activity?.enterPip()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text("Start PiP", style = MaterialTheme.typography.bodyLarge)
            }
            Button(
                onClick = {
                    showExitDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text("Exit Timer", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun Timer(
    viewModel: TimerViewModel
) {

    val seconds by viewModel.seconds.collectAsState()
    val indexSeconds by viewModel.indexSeconds.collectAsState()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val mainText = if (seconds >= 0) formatTime(seconds) else "Fertig"
        Text(
            text = mainText,
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.onBackground
        )
        val nextSeconds = viewModel.getSecondsByIndex(indexSeconds + 1)
        if (nextSeconds >= 0) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = formatTime(nextSeconds),
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

private fun formatTime(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60

    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, secs)
    }
}

private fun requestMayDuckAudioFocus(
    audioManager: AudioManager,
    audioFocusRequest: AudioFocusRequest?,
    audioFocusChangeListener: AudioManager.OnAudioFocusChangeListener
): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
        audioManager.requestAudioFocus(audioFocusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
            audioFocusChangeListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }
}

private fun abandonMayDuckAudioFocus(
    audioManager: AudioManager,
    audioFocusRequest: AudioFocusRequest?,
    audioFocusChangeListener: AudioManager.OnAudioFocusChangeListener
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
        audioManager.abandonAudioFocusRequest(audioFocusRequest)
    } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(audioFocusChangeListener)
    }
}
