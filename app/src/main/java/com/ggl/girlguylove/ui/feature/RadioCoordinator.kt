package com.ggl.girlguylove.ui.feature

import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.domain.PlayerProgress
import com.ggl.girlguylove.domain.RadioStation

/**
 * Coordinates Vice Radio station selection, playback state, volume persistence, and Radio DJ trophy tracking.
 */
class RadioCoordinator(
    private val prefsRepo: PreferencesRepository,
    private val soundManager: GglSoundManager,
    private val onEvaluateAchievements: suspend (Set<String>, PlayerProgress) -> Unit
) {
    suspend fun selectRadioStation(station: RadioStation) {
        soundManager.playTap()
        val previous = prefsRepo.getSnapshot()
        soundManager.updateRadioState(previous.soundEnabled, station, previous.radioVolume)
        val updated = prefsRepo.updateProgress { p ->
            val nextListened = if (station != RadioStation.OFF) {
                p.listenedRadioStations + station.name
            } else {
                p.listenedRadioStations
            }
            p.copy(
                radioStation = station,
                listenedRadioStations = nextListened
            )
        }
        onEvaluateAchievements(previous.unlockedAchievementIds, updated)
    }

    suspend fun setRadioVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundManager.setRadioVolume(clamped)
        prefsRepo.updateProgress { it.copy(radioVolume = clamped) }
    }
}
