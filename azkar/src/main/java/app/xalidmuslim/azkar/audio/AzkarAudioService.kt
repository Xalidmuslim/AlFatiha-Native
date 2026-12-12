package app.xalidmuslim.azkar.audio

import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** Owns playback separately from the reader and its progress counters. */
class AzkarAudioService : MediaSessionService() {
    private var session: MediaSession? = null
    private val prefs by lazy { getSharedPreferences("alfatiha_native", MODE_PRIVATE) }
    private val preferenceListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "azkar_audio_enabled" && !prefs.getBoolean("azkar_audio_enabled", false)) {
            session?.let { active ->
                active.player.stop()
                active.player.clearMediaItems()
            }
            stopSelf()
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            setWakeMode(C.WAKE_MODE_LOCAL)
        }
        session = MediaSession.Builder(this, player).build()
        prefs.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        if (prefs.getBoolean("azkar_audio_enabled", false)) session else null

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(preferenceListener)
        session?.let { active ->
            active.player.release()
            active.release()
        }
        session = null
        super.onDestroy()
    }
}
