package de.fabian.intervall.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import de.fabian.intervall.MainActivity
import de.fabian.intervall.R
import de.fabian.intervall.domain.TimerState
import de.fabian.intervall.domain.formatDuration
import de.fabian.intervall.ui.theme.PhaseColors
import androidx.compose.ui.graphics.toArgb

/** Baut die Benachrichtigung des laufenden Timers. */
class TimerNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        val channel = NotificationChannel(CHANNEL_ID, "Laufender Timer", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Zeigt das laufende Workout mit Steuerung an"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun build(state: TimerState): Notification = when (state) {
        is TimerState.Active -> active(state)
        is TimerState.Finished -> finished(state)
        TimerState.Idle -> base().setContentTitle("Intervall").build()
    }

    fun show(state: TimerState) = manager.notify(NOTIFICATION_ID, build(state))

    private fun base() = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentIntent(openAppIntent())
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

    private fun active(s: TimerState.Active): Notification {
        val phase = s.phase
        val title = buildString {
            append(phase.label)
            phase.round?.let { append(" · Runde $it/${s.config.rounds}") }
            if (s.showSets) phase.set?.let { append(" · Satz $it/${s.config.sets}") }
        }
        val next = s.nextPhase
        val text = when {
            !s.isRunning -> "Pausiert · noch ${formatDuration(s.remainingSec)}"
            next != null -> "Als Nächstes: ${next.label} ${formatDuration(next.durationSec)}"
            else -> "Letzte Phase"
        }
        val builder = base()
            .setContentTitle(title)
            .setContentText(text)
            .setSubText(s.source.name)
            .setOngoing(true)
            .setColor(PhaseColors.argb(phase.type))
            .setColorized(true)
            .addAction(
                if (s.isRunning) R.drawable.ic_pause else R.drawable.ic_play,
                if (s.isRunning) "Pause" else "Weiter",
                serviceIntent(TimerService.ACTION_TOGGLE),
            )
            .addAction(R.drawable.ic_skip_next, "Nächste", serviceIntent(TimerService.ACTION_NEXT))
            .addAction(R.drawable.ic_stop, "Stopp", serviceIntent(TimerService.ACTION_STOP))
        if (supportsLiveUpdates) applyLiveUpdate(builder, s)
        if (s.isRunning) {
            builder.setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(System.currentTimeMillis() + s.remainingMillis)
                .setShowWhen(true)
        } else {
            builder.setShowWhen(false)
        }
        return builder.build()
    }

    /**
     * Android 16+: segmentierter Fortschritt (ein Segment pro Phase in Phasenfarbe) und
     * Anfrage als „Live Update“. Promoted-Benachrichtigungen dürfen nicht colorized sein.
     */
    private fun applyLiveUpdate(builder: NotificationCompat.Builder, s: TimerState.Active) {
        val segments = s.phases.map { phase ->
            NotificationCompat.ProgressStyle.Segment(phase.durationSec.coerceAtLeast(1))
                .setColor(PhaseColors.argb(phase.type))
        }
        val total = s.phases.sumOf { it.durationSec.coerceAtLeast(1) }
        val elapsedPlanned = s.phases.take(s.index).sumOf { it.durationSec.coerceAtLeast(1) }
        val inPhase = s.phase.durationSec - s.remainingSec.coerceAtMost(s.phase.durationSec)
        val style = NotificationCompat.ProgressStyle()
            .setProgressSegments(segments)
            .setStyledByProgress(true)
            .setProgress((elapsedPlanned + inPhase).coerceIn(0, total))
        builder.setStyle(style)
            .setColorized(false)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(if (s.isRunning) formatDuration(s.remainingSec) else "Pause")
    }

    private fun finished(s: TimerState.Finished): Notification = base()
        .setContentTitle("Fertig!")
        .setContentText(listOfNotNull(s.source.name, formatDuration(s.totalSec)).joinToString(" · "))
        .setColor(PhaseColors.Finished.toArgb())
        .setOngoing(false)
        .setAutoCancel(true)
        .build()

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun serviceIntent(action: String): PendingIntent = intents(context).service(action)

    /** PendingIntents für Aktionen am Service (Benachrichtigung und PiP). */
    class Intents(private val context: Context) {
        fun service(action: String): PendingIntent = PendingIntent.getService(
            context,
            action.hashCode(),
            Intent(context, TimerService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        /** Live Updates und ProgressStyle gibt es ab Android 16 (API 36). */
        val supportsLiveUpdates: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

        fun intents(context: Context) = Intents(context.applicationContext)

        const val CHANNEL_ID = "timer"
        const val NOTIFICATION_ID = 1
    }
}
