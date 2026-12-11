package com.ggl.girlguylove.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ggl.girlguylove.domain.GameRules
import com.ggl.girlguylove.domain.PlayerProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.gglDataStore: DataStore<Preferences> by preferencesDataStore(name = "ggl_prefs")

class PreferencesRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val progressKey = stringPreferencesKey("player_progress_json")
    private val minClockDayKey = stringPreferencesKey("min_clock_day_key")

    val progressFlow: Flow<PlayerProgress> = context.gglDataStore.data.map { prefs ->
        val raw = prefs[progressKey]
        val parsed = if (raw.isNullOrBlank()) {
            PlayerProgress()
        } else {
            runCatching { json.decodeFromString<PlayerProgress>(raw) }.getOrDefault(PlayerProgress())
        }
        val minDay = prefs[minClockDayKey] ?: parsed.lastActiveDayKey
        GameRules.normalizeDailyCounters(
            progress = parsed,
            todayKey = GameRules.todayKey(),
            minAllowedDayKey = minDay
        )
    }

    suspend fun getSnapshot(): PlayerProgress = progressFlow.first()

    suspend fun updateProgress(transform: (PlayerProgress) -> PlayerProgress): PlayerProgress {
        var updated = PlayerProgress()
        val today = GameRules.todayKey()
        context.gglDataStore.edit { prefs ->
            val current = prefs[progressKey]?.let {
                runCatching { json.decodeFromString<PlayerProgress>(it) }.getOrNull()
            } ?: PlayerProgress()
            val minDay = prefs[minClockDayKey] ?: current.lastActiveDayKey
            val normalized = GameRules.normalizeDailyCounters(current, today, minDay)
            updated = transform(normalized)
            val newFloor = maxOf(minDay, today, updated.lastActiveDayKey)
            prefs[minClockDayKey] = newFloor
            prefs[progressKey] = json.encodeToString(updated)
        }
        return updated
    }

    fun serializeProgress(progress: PlayerProgress): ByteArray =
        json.encodeToString(progress).toByteArray(Charsets.UTF_8)

    fun deserializeProgress(bytes: ByteArray): PlayerProgress? = runCatching {
        json.decodeFromString<PlayerProgress>(String(bytes, Charsets.UTF_8))
    }.getOrNull()
}
