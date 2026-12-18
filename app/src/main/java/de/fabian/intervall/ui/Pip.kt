package de.fabian.intervall.ui

import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.graphics.drawable.Icon
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import de.fabian.intervall.R
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.service.TimerNotifications
import de.fabian.intervall.service.TimerService

/** Ob die Activity gerade im Bild-im-Bild-Modus ist. */
@Composable
fun rememberIsInPipMode(): Boolean {
    val activity = LocalActivity.current as? ComponentActivity ?: return false
    var inPip by remember { mutableStateOf(activity.isInPictureInPictureMode) }
    DisposableEffect(activity) {
        val listener = Consumer<PictureInPictureModeChangedInfo> { inPip = it.isInPictureInPictureMode }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
    }
    return inPip
}

/**
 * Baut die PiP-Parameter. Bei [autoEnter] geht die App beim Verlassen automatisch in PiP.
 * [sourceRect] ist der Bereich, aus dem das Fenster animiert wird.
 */
fun buildPipParams(
    context: Context,
    state: TimerState,
    autoEnter: Boolean,
    sourceRect: android.graphics.Rect?,
): PictureInPictureParams {
    val running = (state as? TimerState.Active)?.isRunning == true
    val notifications = TimerNotifications.intents(context)
    val actions = if (state is TimerState.Active) {
        listOf(
            RemoteAction(
                Icon.createWithResource(context, if (running) R.drawable.ic_pause else R.drawable.ic_play),
                if (running) "Pause" else "Weiter",
                if (running) "Pause" else "Weiter",
                notifications.service(TimerService.ACTION_TOGGLE),
            ),
            RemoteAction(
                Icon.createWithResource(context, R.drawable.ic_skip_next),
                "Nächste",
                "Nächste Phase",
                notifications.service(TimerService.ACTION_NEXT),
            ),
        )
    } else {
        emptyList()
    }
    return PictureInPictureParams.Builder()
        .setAspectRatio(Rational(4, 3))
        .setActions(actions)
        .setAutoEnterEnabled(autoEnter)
        .setSeamlessResizeEnabled(true)
        .apply { sourceRect?.let(::setSourceRectHint) }
        .build()
}
