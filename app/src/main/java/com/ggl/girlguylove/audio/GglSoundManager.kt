package com.ggl.girlguylove.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.core.content.ContextCompat
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.MissionPassedSoundVariant
import com.ggl.girlguylove.domain.RadioStation

/**
 * Manages SoundPool UI/mission effects and the 18-station Vice Radio player.
 *
 * Thread-safe and lifecycle-safe:
 * - Requests system AudioFocus before playing radio and honors transient/permanent focus loss
 *   (phone calls, navigation prompts, ducking).
 * - Pauses cleanly on ACTION_AUDIO_BECOMING_NOISY (Bluetooth/wired headphone disconnect).
 * - Synchronizes MediaPlayer transitions so multiple simultaneous players never leak or overlap.
 */
class GglSoundManager(private val context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val playerLock = Any()

    @Volatile
    var isEnabled: Boolean = true

    private val soundPool: SoundPool
    private val tapId: Int
    private val missionStartId: Int
    private val missionPassedId: Int
    private val bouquetRevealId: Int
    private val pintClinkId: Int

    private var radioPlayer: MediaPlayer? = null
    private var celebrationPlayer: MediaPlayer? = null
    private var activeStation: RadioStation = RadioStation.OFF
    private var desiredStation: RadioStation = RadioStation.VICE_SUNSET
    private var currentVolume: Float = 0.75f
    private var isForeground: Boolean = true
    private var resumeOnFocusGain: Boolean = false
    private var hasAudioFocus: Boolean = false
    private var noisyReceiverRegistered: Boolean = false

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                synchronized(playerLock) {
                    resumeOnFocusGain = false
                    runCatching {
                        if (radioPlayer?.isPlaying == true) {
                            radioPlayer?.pause()
                        }
                    }
                }
            }
        }
    }

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        synchronized(playerLock) {
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> {
                    hasAudioFocus = true
                    radioPlayer?.let { mp ->
                        runCatching {
                            mp.setVolume(currentVolume, currentVolume)
                            if (resumeOnFocusGain && isEnabled && isForeground && desiredStation != RadioStation.OFF && !mp.isPlaying) {
                                mp.start()
                            }
                        }
                    }
                    resumeOnFocusGain = false
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    val wasPlaying = radioPlayer?.isPlaying == true
                    resumeOnFocusGain = wasPlaying
                    runCatching {
                        if (wasPlaying) radioPlayer?.pause()
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    runCatching {
                        radioPlayer?.setVolume(currentVolume * 0.25f, currentVolume * 0.25f)
                    }
                }
                AudioManager.AUDIOFOCUS_LOSS -> {
                    hasAudioFocus = false
                    resumeOnFocusGain = false
                    runCatching {
                        if (radioPlayer?.isPlaying == true) radioPlayer?.pause()
                    }
                    abandonAudioFocus()
                }
            }
        }
    }

    private val focusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setWillPauseWhenDucked(false)
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        tapId = soundPool.load(appContext, R.raw.sfx_ui_tap, 1)
        missionStartId = soundPool.load(appContext, R.raw.sfx_mission_start, 1)
        missionPassedId = soundPool.load(appContext, R.raw.sfx_mission_passed, 1)
        bouquetRevealId = soundPool.load(appContext, R.raw.sfx_bouquet_reveal, 1)
        pintClinkId = soundPool.load(appContext, R.raw.sfx_pint_clink, 1)

        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                becomingNoisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    fun updateRadioState(enabled: Boolean, station: RadioStation, volume: Float) {
        synchronized(playerLock) {
            isEnabled = enabled
            desiredStation = station
            currentVolume = volume.coerceIn(0f, 1f)

            if (!enabled || station == RadioStation.OFF) {
                stopRadioPlayerLocked()
                return
            }

            if (!isForeground) return

            if (activeStation == station && radioPlayer != null) {
                if (ensureAudioFocusLocked()) {
                    runCatching {
                        radioPlayer?.setVolume(currentVolume, currentVolume)
                        if (radioPlayer?.isPlaying == false) {
                            radioPlayer?.start()
                        }
                    }
                }
                return
            }

            startStationLocked(station, currentVolume)
        }
    }

    fun setRadioVolume(volume: Float) {
        synchronized(playerLock) {
            currentVolume = volume.coerceIn(0f, 1f)
            runCatching { radioPlayer?.setVolume(currentVolume, currentVolume) }
        }
    }

    fun pauseRadio() {
        synchronized(playerLock) {
            isForeground = false
            resumeOnFocusGain = false
            stopCelebrationPlayerLocked()
            runCatching {
                if (radioPlayer?.isPlaying == true) {
                    radioPlayer?.pause()
                }
            }
            abandonAudioFocus()
        }
    }

    fun resumeRadio() {
        synchronized(playerLock) {
            isForeground = true
            if (!isEnabled || desiredStation == RadioStation.OFF) {
                stopRadioPlayerLocked()
                return
            }
            if (activeStation == desiredStation && radioPlayer != null) {
                if (ensureAudioFocusLocked()) {
                    runCatching {
                        radioPlayer?.setVolume(currentVolume, currentVolume)
                        if (radioPlayer?.isPlaying == false) {
                            radioPlayer?.start()
                        }
                    }
                }
            } else {
                startStationLocked(desiredStation, currentVolume)
            }
        }
    }

    private fun ensureAudioFocusLocked(): Boolean {
        if (hasAudioFocus) return true
        val res = runCatching { audioManager.requestAudioFocus(focusRequest) }
            .getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        runCatching { audioManager.abandonAudioFocusRequest(focusRequest) }
        hasAudioFocus = false
    }

    private fun startStationLocked(station: RadioStation, volume: Float) {
        stopRadioPlayerLocked()
        val resId = station.rawRes ?: return
        if (!ensureAudioFocusLocked()) return
        runCatching {
            val player = MediaPlayer.create(appContext, resId) ?: return
            player.isLooping = true
            player.setVolume(volume, volume)
            player.setOnErrorListener { mp, _, _ ->
                synchronized(playerLock) {
                    if (radioPlayer === mp) stopRadioPlayerLocked()
                }
                true
            }
            radioPlayer = player
            activeStation = station
            player.start()
        }.onFailure {
            stopRadioPlayerLocked()
        }
    }

    private fun stopRadioPlayerLocked() {
        runCatching {
            radioPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        radioPlayer = null
        activeStation = RadioStation.OFF
        resumeOnFocusGain = false
        abandonAudioFocus()
    }

    private fun stopCelebrationPlayerLocked() {
        runCatching {
            celebrationPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        celebrationPlayer = null
        if (isForeground && isEnabled) {
            runCatching { radioPlayer?.setVolume(currentVolume, currentVolume) }
        }
    }

    fun playTap() = playSfx(tapId, 0.5f)

    fun playMissionStart() = playSfx(missionStartId, 0.72f)

    fun playMissionPassed(variant: MissionPassedSoundVariant = MissionPassedSoundVariant.VICE_FANFARE) {
        if (!isEnabled) return
        val resId = when (variant) {
            MissionPassedSoundVariant.LYRIA_FIREWORKS -> R.raw.sfx_mission_passed_lyria
            MissionPassedSoundVariant.VICE_FANFARE -> R.raw.sfx_mission_passed_fanfare
        }
        synchronized(playerLock) {
            stopCelebrationPlayerLocked()
            runCatching {
                val player = MediaPlayer.create(appContext, resId)
                if (player == null) {
                    playSfx(missionPassedId, 0.95f)
                    return
                }
                if (radioPlayer?.isPlaying == true) {
                    radioPlayer?.setVolume(currentVolume * 0.25f, currentVolume * 0.25f)
                }
                player.setOnCompletionListener { mp ->
                    synchronized(playerLock) {
                        if (celebrationPlayer === mp) {
                            stopCelebrationPlayerLocked()
                        } else {
                            runCatching { mp.release() }
                        }
                    }
                }
                player.setOnErrorListener { mp, _, _ ->
                    synchronized(playerLock) {
                        if (celebrationPlayer === mp) {
                            stopCelebrationPlayerLocked()
                        } else {
                            runCatching { mp.release() }
                        }
                    }
                    true
                }
                celebrationPlayer = player
                player.start()
            }.onFailure {
                stopCelebrationPlayerLocked()
                playSfx(missionPassedId, 0.95f)
            }
        }
    }

    fun playBouquetReveal() = playSfx(bouquetRevealId, 0.9f)

    fun playPintClink() = playSfx(pintClinkId, 0.95f)

    private fun playSfx(soundId: Int, volume: Float) {
        if (!isEnabled || soundId == 0) return
        runCatching {
            soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun release() {
        synchronized(playerLock) {
            stopCelebrationPlayerLocked()
            stopRadioPlayerLocked()
            if (noisyReceiverRegistered) {
                runCatching { appContext.unregisterReceiver(becomingNoisyReceiver) }
                noisyReceiverRegistered = false
            }
        }
        runCatching { soundPool.release() }
    }
}
