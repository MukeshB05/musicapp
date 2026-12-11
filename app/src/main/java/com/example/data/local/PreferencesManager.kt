package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.LanguageFilter
import com.example.model.RepeatMode
import com.example.model.defaultEqBands
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.musicDataStore: DataStore<Preferences> by preferencesDataStore(name = "resonance_prefs")

class PreferencesManager(private val context: Context) {

  private object Keys {
    val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
    val EQ_PRESET = stringPreferencesKey("eq_preset")
    val EQ_BANDS = stringPreferencesKey("eq_bands")
    val BASS_BOOST = floatPreferencesKey("bass_boost")
    val VIRTUALIZER = floatPreferencesKey("virtualizer")
    val LANGUAGE_FILTER = stringPreferencesKey("language_filter")
    val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
    val REPEAT_MODE = stringPreferencesKey("repeat_mode")
  }

  val equalizerStateFlow: Flow<EqualizerState> = context.musicDataStore.data.map { prefs ->
    val enabled = prefs[Keys.EQ_ENABLED] ?: true
    val presetName = prefs[Keys.EQ_PRESET] ?: EqualizerPreset.FLAT.name
    val preset = runCatching { EqualizerPreset.valueOf(presetName) }.getOrDefault(EqualizerPreset.FLAT)
    val bandGains = prefs[Keys.EQ_BANDS]
      ?.split(",")
      ?.mapNotNull { it.toFloatOrNull() }
      ?.takeIf { it.size == 5 }
      ?: preset.bandGainsDb
    val bassBoost = prefs[Keys.BASS_BOOST] ?: preset.defaultBassBoost
    val virtualizer = prefs[Keys.VIRTUALIZER] ?: preset.defaultVirtualizer
    EqualizerState(
      enabled = enabled,
      preset = preset,
      bands = defaultEqBands(bandGains),
      bassBoostStrength = bassBoost.coerceIn(0f, 1f),
      virtualizerStrength = virtualizer.coerceIn(0f, 1f),
    )
  }

  val languageFilterFlow: Flow<LanguageFilter> = context.musicDataStore.data.map { prefs ->
    val name = prefs[Keys.LANGUAGE_FILTER] ?: LanguageFilter.ALL.name
    runCatching { LanguageFilter.valueOf(name) }.getOrDefault(LanguageFilter.ALL)
  }

  val playbackModesFlow: Flow<Pair<Boolean, RepeatMode>> = context.musicDataStore.data.map { prefs ->
    val shuffle = prefs[Keys.SHUFFLE] ?: false
    val repeatName = prefs[Keys.REPEAT_MODE] ?: RepeatMode.OFF.name
    val repeat = runCatching { RepeatMode.valueOf(repeatName) }.getOrDefault(RepeatMode.OFF)
    shuffle to repeat
  }

  suspend fun saveEqualizerState(state: EqualizerState) {
    context.musicDataStore.edit { prefs ->
      prefs[Keys.EQ_ENABLED] = state.enabled
      prefs[Keys.EQ_PRESET] = state.preset.name
      prefs[Keys.EQ_BANDS] = state.bands.joinToString(",") { it.gainDb.toString() }
      prefs[Keys.BASS_BOOST] = state.bassBoostStrength
      prefs[Keys.VIRTUALIZER] = state.virtualizerStrength
    }
  }

  suspend fun saveLanguageFilter(language: LanguageFilter) {
    context.musicDataStore.edit { prefs ->
      prefs[Keys.LANGUAGE_FILTER] = language.name
    }
  }

  suspend fun savePlaybackModes(shuffle: Boolean, repeatMode: RepeatMode) {
    context.musicDataStore.edit { prefs ->
      prefs[Keys.SHUFFLE] = shuffle
      prefs[Keys.REPEAT_MODE] = repeatMode.name
    }
  }
}
