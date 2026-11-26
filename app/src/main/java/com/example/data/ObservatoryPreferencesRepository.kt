package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map

private val Context.observatoryDataStore: DataStore<Preferences> by preferencesDataStore(name = "observatory_prefs")

data class ObservatorySettings(
    val nightVisionMode: Boolean = false,
    val showConstellationLines: Boolean = true,
    val showConstellationLabels: Boolean = true,
    val showDeepSky: Boolean = true,
    val showGrid: Boolean = true,
    val showEcliptic: Boolean = true,
    val autoDetectLocation: Boolean = true,
    val presetLocationId: String = "sf",
    val savedStandingLatDeg: Double? = null,
    val savedStandingLonDeg: Double? = null
)

class ObservatoryPreferencesRepository(private val context: Context) {

    private object Keys {
        val NIGHT_VISION = booleanPreferencesKey("night_vision_mode")
        val CONSTELLATION_LINES = booleanPreferencesKey("show_constellation_lines")
        val CONSTELLATION_LABELS = booleanPreferencesKey("show_constellation_labels")
        val DEEP_SKY = booleanPreferencesKey("show_deep_sky")
        val GRID = booleanPreferencesKey("show_grid")
        val ECLIPTIC = booleanPreferencesKey("show_ecliptic")
        val AUTO_DETECT_LOCATION = booleanPreferencesKey("auto_detect_location")
        val PRESET_LOCATION_ID = stringPreferencesKey("preset_location_id")
        val SAVED_STANDING_LAT = doublePreferencesKey("saved_standing_lat")
        val SAVED_STANDING_LON = doublePreferencesKey("saved_standing_lon")
    }

    private val fallbackSettings = MutableStateFlow(ObservatorySettings())

    private val dataStore: DataStore<Preferences>? by lazy {
        runCatching { context.observatoryDataStore }
            .onFailure { Log.e("ObservatoryPrefs", "Failed to initialize DataStore", it) }
            .getOrNull()
    }

    val settingsFlow: Flow<ObservatorySettings> = flow {
        val ds = dataStore
        if (ds == null) {
            emitAll(fallbackSettings)
        } else {
            emitAll(
                ds.data
                    .catch { emit(emptyPreferences()) }
                    .map { prefs ->
                        ObservatorySettings(
                            nightVisionMode = prefs[Keys.NIGHT_VISION] ?: false,
                            showConstellationLines = prefs[Keys.CONSTELLATION_LINES] ?: true,
                            showConstellationLabels = prefs[Keys.CONSTELLATION_LABELS] ?: true,
                            showDeepSky = prefs[Keys.DEEP_SKY] ?: true,
                            showGrid = prefs[Keys.GRID] ?: true,
                            showEcliptic = prefs[Keys.ECLIPTIC] ?: true,
                            autoDetectLocation = prefs[Keys.AUTO_DETECT_LOCATION] ?: true,
                            presetLocationId = prefs[Keys.PRESET_LOCATION_ID] ?: "sf",
                            savedStandingLatDeg = prefs[Keys.SAVED_STANDING_LAT],
                            savedStandingLonDeg = prefs[Keys.SAVED_STANDING_LON]
                        )
                    }
            )
        }
    }

    private suspend fun updateStore(
        fallbackTransform: (ObservatorySettings) -> ObservatorySettings,
        storeTransform: (MutablePreferences) -> Unit
    ) {
        val ds = dataStore
        if (ds == null) {
            fallbackSettings.value = fallbackTransform(fallbackSettings.value)
            return
        }
        runCatching {
            ds.edit { storeTransform(it) }
        }.onFailure {
            Log.e("ObservatoryPrefs", "Failed to persist preference update", it)
            fallbackSettings.value = fallbackTransform(fallbackSettings.value)
        }
    }

    suspend fun setNightVision(enabled: Boolean) {
        updateStore({ it.copy(nightVisionMode = enabled) }) { it[Keys.NIGHT_VISION] = enabled }
    }

    suspend fun setShowConstellationLines(enabled: Boolean) {
        updateStore({ it.copy(showConstellationLines = enabled) }) { it[Keys.CONSTELLATION_LINES] = enabled }
    }

    suspend fun setShowConstellationLabels(enabled: Boolean) {
        updateStore({ it.copy(showConstellationLabels = enabled) }) { it[Keys.CONSTELLATION_LABELS] = enabled }
    }

    suspend fun setShowDeepSky(enabled: Boolean) {
        updateStore({ it.copy(showDeepSky = enabled) }) { it[Keys.DEEP_SKY] = enabled }
    }

    suspend fun setShowGrid(enabled: Boolean) {
        updateStore({ it.copy(showGrid = enabled) }) { it[Keys.GRID] = enabled }
    }

    suspend fun setShowEcliptic(enabled: Boolean) {
        updateStore({ it.copy(showEcliptic = enabled) }) { it[Keys.ECLIPTIC] = enabled }
    }

    suspend fun setAutoDetectLocation(enabled: Boolean) {
        updateStore({ it.copy(autoDetectLocation = enabled) }) { it[Keys.AUTO_DETECT_LOCATION] = enabled }
    }

    suspend fun setPresetLocationId(id: String) {
        updateStore({ it.copy(autoDetectLocation = false, presetLocationId = id) }) {
            it[Keys.AUTO_DETECT_LOCATION] = false
            it[Keys.PRESET_LOCATION_ID] = id
        }
    }

    suspend fun saveStandingCoordinates(latDeg: Double, lonDeg: Double) {
        updateStore({ it.copy(savedStandingLatDeg = latDeg, savedStandingLonDeg = lonDeg) }) {
            it[Keys.SAVED_STANDING_LAT] = latDeg
            it[Keys.SAVED_STANDING_LON] = lonDeg
        }
    }
}
