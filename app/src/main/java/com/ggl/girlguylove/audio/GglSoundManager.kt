package com.ggl.girlguylove.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.ggl.girlguylove.R
import com.ggl.girlguylove.domain.RadioStation

class GglSoundManager(private val context: Context) {
    @Volatile
    var isEnabled: Boolean = true

    private val soundPool: SoundPool
    private val tapId: Int
    private val missionStartId: Int
    private val missionPassedId: Int
    private val bouquetRevealId: Int
    private val pintClinkId: Int

    private var radioPlayer: MediaPlayer? = null
    private var activeStation: RadioStation = RadioStation.OFF
    private var desiredStation: RadioStation = RadioStation.VICE_SUNSET
    private var currentVolume: Float = 0.75f
    private var isForeground: Boolean = true

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        tapId = soundPool.load(context, R.raw.sfx_ui_tap, 1)
        missionStartId = soundPool.load(context, R.raw.sfx_mission_start, 1)
        missionPassedId = soundPool.load(context, R.raw.sfx_mission_passed, 1)
        bouquetRevealId = soundPool.load(context, R.raw.sfx_bouquet_reveal, 1)
        pintClinkId = soundPool.load(context, R.raw.sfx_pint_clink, 1)
    }

    fun updateRadioState(enabled: Boolean, station: RadioStation, volume: Float) {
        isEnabled = enabled
        desiredStation = station
        currentVolume = volume.coerceIn(0f, 1f)

        if (!enabled || station == RadioStation.OFF) {
            stopRadioPlayer()
            return
        }

        if (!isForeground) return

        if (activeStation == station && radioPlayer != null) {
            runCatching {
                radioPlayer?.setVolume(currentVolume, currentVolume)
                if (radioPlayer?.isPlaying == false) {
                    radioPlayer?.start()
                }
            }
            return
        }

        startStation(station, currentVolume)
    }

    fun setRadioVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        runCatching { radioPlayer?.setVolume(currentVolume, currentVolume) }
    }

    fun pauseRadio() {
        isForeground = false
        runCatching {
            if (radioPlayer?.isPlaying == true) {
                radioPlayer?.pause()
            }
        }
    }

    fun resumeRadio() {
        isForeground = true
        if (!isEnabled || desiredStation == RadioStation.OFF) {
            stopRadioPlayer()
            return
        }
        if (activeStation == desiredStation && radioPlayer != null) {
            runCatching {
                radioPlayer?.setVolume(currentVolume, currentVolume)
                if (radioPlayer?.isPlaying == false) {
                    radioPlayer?.start()
                }
            }
        } else {
            startStation(desiredStation, currentVolume)
        }
    }

    private fun startStation(station: RadioStation, volume: Float) {
        stopRadioPlayer()
        val resId = station.rawRes ?: return
        runCatching {
            val player = MediaPlayer.create(context, resId) ?: return
            player.isLooping = true
            player.setVolume(volume, volume)
            radioPlayer = player
            activeStation = station
            player.start()
        }
    }

    private fun stopRadioPlayer() {
        runCatching {
            radioPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        radioPlayer = null
        activeStation = RadioStation.OFF
    }

    fun playTap() = playSfx(tapId, 0.5f)

    fun playMissionStart() = playSfx(missionStartId, 0.72f)

    fun playMissionPassed() = playSfx(missionPassedId, 0.95f)

    fun playBouquetReveal() = playSfx(bouquetRevealId, 0.9f)

    fun playPintClink() = playSfx(pintClinkId, 0.95f)

    private fun playSfx(soundId: Int, volume: Float) {
        if (!isEnabled || soundId == 0) return
        runCatching {
            soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
        }
    }

    fun release() {
        stopRadioPlayer()
        runCatching { soundPool.release() }
    }
}
