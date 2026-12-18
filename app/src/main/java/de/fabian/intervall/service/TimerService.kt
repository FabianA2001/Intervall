package de.fabian.intervall.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import de.fabian.intervall.IntervallApp
import de.fabian.intervall.domain.TimerEvent
import de.fabian.intervall.domain.TimerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Foreground Service, solange ein Workout aktiv ist: tickt die Engine, spielt den Ton,
 * hält die CPU per WakeLock wach und zeigt die Benachrichtigung.
 */
class TimerService : LifecycleService() {
    private val container by lazy { (application as IntervallApp).container }
    private val controller by lazy { container.timer }
    private lateinit var notifications: TimerNotifications
    private lateinit var sound: SoundPlayer
    private lateinit var wakeLock: PowerManager.WakeLock
    private var soundEnabled = true
    private var finishJob: Job? = null
    private var inForeground = false
    private var lastWakeLockPhase: Pair<Int, Long?>? = null

    override fun onCreate() {
        super.onCreate()
        notifications = TimerNotifications(this)
        sound = SoundPlayer(this)
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Intervall:Timer")
            .apply { setReferenceCounted(false) }

        lifecycleScope.launch { container.preferences.settings.collect { soundEnabled = it.soundEnabled } }
        lifecycleScope.launch { tickLoop() }
        lifecycleScope.launch {
            controller.state
                .map { NotificationKey.of(it) }
                .distinctUntilChanged()
                .collect { onKeyChanged(controller.state.value) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val state = controller.state.value
        if (intent == null || state == TimerState.Idle) {
            // Neustart durch das System ohne aktives Workout oder Aktion nach Ende.
            goForeground(state)
            stopService()
            return START_NOT_STICKY
        }
        goForeground(state)
        when (intent.action) {
            ACTION_TOGGLE -> controller.toggle()
            ACTION_NEXT -> controller.next()
            ACTION_PREVIOUS -> controller.previous()
            ACTION_ADD -> controller.addTime()
            ACTION_STOP -> controller.stop()
        }
        return START_NOT_STICKY
    }

    private fun goForeground(state: TimerState) {
        if (inForeground) return
        ServiceCompat.startForeground(
            this,
            TimerNotifications.NOTIFICATION_ID,
            notifications.build(state),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            },
        )
        inForeground = true
    }

    /** Schläft bis zum nächsten Sekundenwechsel bzw. Phasenende und tickt dann. */
    private suspend fun tickLoop() {
        controller.state.collectLatest { state ->
            if (state !is TimerState.Active || !state.isRunning) return@collectLatest
            val wait = controller.engine.millisUntilNextTick() ?: return@collectLatest
            delay(wait)
            when (controller.engine.tick()) {
                is TimerEvent.PhaseChanged, TimerEvent.Finished -> if (soundEnabled) sound.play()
                null -> Unit
            }
        }
    }

    private fun onKeyChanged(state: TimerState) {
        finishJob?.cancel()
        when (state) {
            is TimerState.Active -> {
                if (state.isRunning) {
                    if (!wakeLock.isHeld || lastWakeLockPhase != state.index to state.phaseEndsAtMillis) {
                        wakeLock.acquire(state.totalRemainingMillis + 60_000)
                        lastWakeLockPhase = state.index to state.phaseEndsAtMillis
                    }
                } else if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                if (inForeground) notifications.show(state)
            }
            is TimerState.Finished -> {
                if (wakeLock.isHeld) wakeLock.release()
                if (inForeground) notifications.show(state)
                finishJob = lifecycleScope.launch {
                    delay(FINISHED_VISIBLE_MILLIS)
                    stopService(removeNotification = true)
                }
            }
            TimerState.Idle -> stopService()
        }
    }

    private fun stopService(removeNotification: Boolean = true) {
        if (wakeLock.isHeld) wakeLock.release()
        ServiceCompat.stopForeground(
            this,
            if (removeNotification) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH,
        )
        inForeground = false
        stopSelf()
    }

    override fun onDestroy() {
        if (wakeLock.isHeld) wakeLock.release()
        sound.release()
        super.onDestroy()
    }

    /** Zustandsmerkmale, bei deren Änderung die Benachrichtigung neu gebaut wird. */
    private data class NotificationKey(
        val kind: Int,
        val index: Int = -1,
        val running: Boolean = false,
        val phaseTotal: Long = 0,
        val endsAt: Long? = null,
        /** Ab Android 16 sekündlich, damit Fortschrittsbalken und Statusleisten-Chip mitlaufen. */
        val second: Int? = null,
    ) {
        companion object {
            fun of(s: TimerState) = when (s) {
                TimerState.Idle -> NotificationKey(0)
                is TimerState.Active -> NotificationKey(
                    1, s.index, s.isRunning, s.phaseTotalMillis, s.phaseEndsAtMillis,
                    second = if (TimerNotifications.supportsLiveUpdates && s.isRunning) s.remainingSec else null,
                )
                is TimerState.Finished -> NotificationKey(2)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "de.fabian.intervall.TOGGLE"
        const val ACTION_NEXT = "de.fabian.intervall.NEXT"
        const val ACTION_PREVIOUS = "de.fabian.intervall.PREVIOUS"
        const val ACTION_ADD = "de.fabian.intervall.ADD_10"
        const val ACTION_STOP = "de.fabian.intervall.STOP"
        private const val FINISHED_VISIBLE_MILLIS = 5_000L
    }
}
