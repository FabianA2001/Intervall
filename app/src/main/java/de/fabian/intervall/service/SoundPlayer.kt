package de.fabian.intervall.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import de.fabian.intervall.R

/**
 * Spielt den Signalton über die Medienlautstärke. Laufende Musik wird für die
 * Dauer des Tons leiser gestellt (Ducking), nicht pausiert.
 */
class SoundPlayer(context: Context) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val soundPool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build()
    private val soundId = soundPool.load(context, R.raw.notification, 1)
    private val durationMillis = readDuration(context)
    private val handler = Handler(Looper.getMainLooper())
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { }
        .build()
    private val abandon = Runnable { audioManager.abandonAudioFocusRequest(focusRequest) }

    fun play() {
        handler.removeCallbacks(abandon)
        audioManager.requestAudioFocus(focusRequest)
        soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
        handler.postDelayed(abandon, durationMillis + 100)
    }

    fun release() {
        handler.removeCallbacks(abandon)
        audioManager.abandonAudioFocusRequest(focusRequest)
        soundPool.release()
    }

    private fun readDuration(context: Context): Long = runCatching {
        context.resources.openRawResourceFd(R.raw.notification).use { fd ->
            MediaMetadataRetriever().run {
                setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                val value = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                release()
                value
            }
        }
    }.getOrNull() ?: 1_000L
}
