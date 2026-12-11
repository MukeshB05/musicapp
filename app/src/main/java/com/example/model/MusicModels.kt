package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes

enum class LanguageFilter(val label: String, val apiKeyword: String) {
  ALL("All", "trending"),
  TAMIL("Tamil", "tamil"),
  MALAYALAM("Malayalam", "malayalam"),
  TELUGU("Telugu", "telugu"),
  KANNADA("Kannada", "kannada"),
  HINDI("Hindi", "hindi"),
  ENGLISH("English", "english"),
}

enum class CatalogCategory(val label: String) {
  NEW_RELEASES("New Releases"),
  SONGS("Songs"),
  PLAYLISTS("Playlists"),
  ALBUMS("Albums"),
  ARTISTS("Artists"),
}

data class Track(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationSec: Int,
  val streamUrl: String?,
  val artworkUrl: String?,
  @RawRes val localResId: Int? = null,
  val localUriString: String? = null,
  @DrawableRes val localArtworkResId: Int? = null,
  val language: String = "",
  val year: String = "",
  val hasLyrics: Boolean = false,
  val isBundled: Boolean = false,
  val isLocal: Boolean = false,
  val audioQualityLabel: String = "320 kbps AAC",
)

data class PlaylistItem(
  val id: String,
  val name: String,
  val artworkUrl: String?,
  val songCount: Int,
  val language: String,
)

data class AlbumItem(
  val id: String,
  val name: String,
  val artist: String,
  val artworkUrl: String?,
  val year: String,
  val language: String,
)

data class ArtistItem(
  val id: String,
  val name: String,
  val role: String,
  val artworkUrl: String?,
)

enum class CollectionType {
  PLAYLIST,
  ALBUM,
  ARTIST,
}

data class CollectionDetail(
  val id: String,
  val title: String,
  val subtitle: String,
  val artworkUrl: String?,
  val type: CollectionType,
  val songs: List<Track>,
  val extraInfo: String = "",
)

data class LyricLine(
  val index: Int,
  val timestampMs: Long,
  val text: String,
)

sealed interface LyricsUiState {
  data object Idle : LyricsUiState
  data object Loading : LyricsUiState
  data class Ready(
    val lines: List<LyricLine>,
    val copyright: String? = null,
    val isEstimatedSync: Boolean = true,
  ) : LyricsUiState
  data class Unavailable(val message: String) : LyricsUiState
}

enum class EqualizerPreset(
  val label: String,
  val bandGainsDb: List<Float>,
  val defaultBassBoost: Float,
  val defaultVirtualizer: Float,
) {
  FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f), 0f, 0f),
  BASS_BOOST("Bass Boost", listOf(8.5f, 5.5f, 0.5f, 1.0f, 2.0f), 0.72f, 0.15f),
  VOCAL("Vocal", listOf(-2.5f, 0.5f, 5.5f, 6.0f, 2.5f), 0.10f, 0.30f),
  ACOUSTIC("Acoustic", listOf(3.5f, 2.0f, 2.5f, 4.5f, 3.0f), 0.25f, 0.40f),
  ELECTRONIC("Electronic", listOf(6.5f, 3.5f, -1.0f, 4.0f, 6.5f), 0.55f, 0.50f),
  ROCK("Rock", listOf(5.0f, 2.5f, -1.5f, 3.5f, 5.5f), 0.40f, 0.30f),
  LATE_NIGHT("Late Night", listOf(4.0f, 1.5f, 1.0f, -1.5f, -3.5f), 0.35f, 0.20f),
  CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f), 0f, 0f),
}

data class EqBand(
  val index: Int,
  val label: String,
  val centerFreqHz: Int,
  val gainDb: Float,
)

data class EqualizerState(
  val enabled: Boolean = true,
  val preset: EqualizerPreset = EqualizerPreset.FLAT,
  val bands: List<EqBand> = defaultEqBands(),
  val bassBoostStrength: Float = 0f,
  val virtualizerStrength: Float = 0f,
  val isHardwareAttached: Boolean = false,
)

fun defaultEqBands(gains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f)): List<EqBand> = listOf(
  EqBand(0, "60 Hz", 60, gains.getOrElse(0) { 0f }),
  EqBand(1, "230 Hz", 230, gains.getOrElse(1) { 0f }),
  EqBand(2, "910 Hz", 910, gains.getOrElse(2) { 0f }),
  EqBand(3, "3.6 kHz", 3600, gains.getOrElse(3) { 0f }),
  EqBand(4, "14 kHz", 14000, gains.getOrElse(4) { 0f }),
)

enum class RepeatMode {
  OFF,
  ALL,
  ONE,
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
  OFF("Off", 0),
  MIN_15("15 min", 15),
  MIN_30("30 min", 30),
  MIN_60("60 min", 60),
}
