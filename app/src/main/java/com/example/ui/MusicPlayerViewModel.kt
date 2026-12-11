package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.MusicDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.DreamlyApiService
import com.example.data.repository.LanguageCatalogBundle
import com.example.data.repository.MusicRepository
import com.example.model.AlbumItem
import com.example.model.ArtistItem
import com.example.model.CatalogCategory
import com.example.model.CollectionDetail
import com.example.model.CollectionType
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.LanguageFilter
import com.example.model.LyricsUiState
import com.example.model.PlaylistItem
import com.example.model.RepeatMode
import com.example.model.SleepTimerOption
import com.example.model.Track
import com.example.model.defaultEqBands
import com.example.player.AudioEqualizerController
import com.example.player.PlaybackService
import com.example.player.PlaybackSessionBridge
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTab(val label: String) {
  RECENT("Recently Played"),
  FAVORITES("Favorites"),
  DOWNLOADS("Downloads"),
  STUDIO("Studio & Local"),
}

data class DiscoverUiState(
  val selectedLanguage: LanguageFilter = LanguageFilter.ALL,
  val selectedCategory: CatalogCategory = CatalogCategory.NEW_RELEASES,
  val searchQuery: String = "",
  val isSearching: Boolean = false,
  val isLoading: Boolean = true,
  val errorMessage: String? = null,
  val newReleases: List<Track> = emptyList(),
  val songs: List<Track> = emptyList(),
  val playlists: List<PlaylistItem> = emptyList(),
  val albums: List<AlbumItem> = emptyList(),
  val artists: List<ArtistItem> = emptyList(),
)

data class PlaybackUiState(
  val currentTrack: Track? = null,
  val queue: List<Track> = emptyList(),
  val currentIndex: Int = -1,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val playbackSpeed: Float = 1.0f,
  val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
  val sleepTimerRemainingSec: Int = 0,
)

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {

  private val api = DreamlyApiService.create()
  private val db = MusicDatabase.getInstance(application)
  private val repository = MusicRepository(application, api, db.musicDao())
  private val prefs = PreferencesManager(application)
  private val equalizerController = AudioEqualizerController()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var positionJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var catalogJob: Job? = null
  private var lyricsJob: Job? = null

  private val catalogCache = mutableMapOf<LanguageFilter, LanguageCatalogBundle>()

  private val _discoverState = MutableStateFlow(DiscoverUiState())
  val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

  private val _playbackState = MutableStateFlow(PlaybackUiState())
  val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

  private val _equalizerState = MutableStateFlow(EqualizerState())
  val equalizerState: StateFlow<EqualizerState> = _equalizerState.asStateFlow()

  private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
  val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

  private val _collectionDetail = MutableStateFlow<CollectionDetail?>(null)
  val collectionDetail: StateFlow<CollectionDetail?> = _collectionDetail.asStateFlow()

  private val _isCollectionLoading = MutableStateFlow(false)
  val isCollectionLoading: StateFlow<Boolean> = _isCollectionLoading.asStateFlow()

  private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
  val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  val recentlyPlayed: StateFlow<List<Track>> = repository.recentlyPlayed
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteTracks: StateFlow<List<Track>> = repository.favoriteTracks
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val favoriteIds: StateFlow<Set<String>> = repository.favoriteIds
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val downloadedTracks: StateFlow<List<Track>> = repository.downloadedTracks
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val downloadedIds: StateFlow<Set<String>> = repository.downloadedIds
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

  val studioAndLocalTracks: StateFlow<List<Track>> = repository.importedTracks
    .combine(MutableStateFlow(repository.getBundledStudioTracks())) { imported, bundled ->
      imported + bundled
    }
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000),
      repository.getBundledStudioTracks(),
    )

  private val playerListener = object : Player.Listener {
    override fun onIsPlayingChanged(isPlaying: Boolean) {
      _playbackState.update { it.copy(isPlaying = isPlaying) }
      if (isPlaying) startPositionPolling() else stopPositionPolling()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
      val buffering = playbackState == Player.STATE_BUFFERING
      val controller = mediaController
      _playbackState.update {
        it.copy(
          isBuffering = buffering,
          durationMs = controller?.duration?.takeIf { d -> d > 0 } ?: it.durationMs,
        )
      }
      if (playbackState == Player.STATE_ENDED && controller != null) {
        _playbackState.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
      }
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
      val controller = mediaController ?: return
      val idx = controller.currentMediaItemIndex
      val queue = _playbackState.value.queue
      val track = queue.getOrNull(idx)
      if (track != null) {
        onTrackActivated(track, idx, controller.duration)
      }
    }
  }

  init {
    connectMediaController()
    observeEqualizerAndSession()
    initializeDefaultState()
  }

  private fun initializeDefaultState() {
    viewModelScope.launch {
      val savedLang = prefs.languageFilterFlow.first()
      val (shuffle, repeat) = prefs.playbackModesFlow.first()
      val savedEq = prefs.equalizerStateFlow.first()
      _equalizerState.value = savedEq.copy(isHardwareAttached = equalizerController.hardwareAttached.value)
      _playbackState.update {
        it.copy(
          shuffleEnabled = shuffle,
          repeatMode = repeat,
        )
      }
      // Seed initial queue with bundled studio track so Now Playing is immediately ready
      val bundled = repository.getBundledStudioTracks()
      val recent = recentlyPlayed.first()
      val initialTrack = recent.firstOrNull() ?: bundled.first()
      val initialQueue = if (recent.isNotEmpty()) recent else bundled
      _playbackState.update {
        it.copy(
          currentTrack = initialTrack,
          queue = initialQueue,
          currentIndex = 0,
          durationMs = initialTrack.durationSec * 1000L,
        )
      }
      loadLyricsForTrack(initialTrack)
      selectLanguage(savedLang)
    }
  }

  private fun observeEqualizerAndSession() {
    viewModelScope.launch {
      combine(
        PlaybackSessionBridge.audioSessionId,
        equalizerController.hardwareAttached,
      ) { sessionId, attached ->
        sessionId to attached
      }.collect { (sessionId, attached) ->
        if (sessionId > 0) {
          equalizerController.attachToSession(sessionId, _equalizerState.value)
        }
        _equalizerState.update { it.copy(isHardwareAttached = attached || equalizerController.hardwareAttached.value) }
      }
    }
  }

  private fun connectMediaController() {
    val app = getApplication<Application>()
    val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
    val future = MediaController.Builder(app, token).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching {
          val controller = future.get()
          mediaController = controller
          controller.addListener(playerListener)
          applyModesToController(
            _playbackState.value.shuffleEnabled,
            _playbackState.value.repeatMode,
          )
        }
      },
      MoreExecutors.directExecutor(),
    )
  }

  fun selectLanguage(language: LanguageFilter) {
    _discoverState.update {
      it.copy(
        selectedLanguage = language,
        searchQuery = "",
        isSearching = false,
      )
    }
    viewModelScope.launch { prefs.saveLanguageFilter(language) }

    val cached = catalogCache[language]
    if (cached != null) {
      _discoverState.update {
        it.copy(
          isLoading = false,
          errorMessage = null,
          newReleases = cached.newReleases,
          songs = cached.songs,
          playlists = cached.playlists,
          albums = cached.albums,
          artists = cached.artists,
        )
      }
      return
    }

    catalogJob?.cancel()
    catalogJob = viewModelScope.launch {
      _discoverState.update { it.copy(isLoading = true, errorMessage = null) }
      repository.fetchCatalogForLanguage(language).fold(
        onSuccess = { bundle ->
          catalogCache[language] = bundle
          _discoverState.update {
            it.copy(
              isLoading = false,
              errorMessage = null,
              newReleases = bundle.newReleases,
              songs = bundle.songs,
              playlists = bundle.playlists,
              albums = bundle.albums,
              artists = bundle.artists,
            )
          }
        },
        onFailure = { err ->
          _discoverState.update {
            it.copy(
              isLoading = false,
              errorMessage = err.message ?: "Unable to load music catalog",
            )
          }
        },
      )
    }
  }

  fun selectCategory(category: CatalogCategory) {
    _discoverState.update { it.copy(selectedCategory = category) }
  }

  fun updateSearchQuery(query: String) {
    _discoverState.update { it.copy(searchQuery = query) }
    if (query.isBlank()) {
      selectLanguage(_discoverState.value.selectedLanguage)
    }
  }

  fun submitSearch() {
    val q = _discoverState.value.searchQuery.trim()
    if (q.isBlank()) {
      selectLanguage(_discoverState.value.selectedLanguage)
      return
    }
    catalogJob?.cancel()
    catalogJob = viewModelScope.launch {
      _discoverState.update { it.copy(isLoading = true, isSearching = true, errorMessage = null) }
      repository.searchAll(q).fold(
        onSuccess = { bundle ->
          _discoverState.update {
            it.copy(
              isLoading = false,
              errorMessage = null,
              newReleases = bundle.newReleases,
              songs = bundle.songs,
              playlists = bundle.playlists,
              albums = bundle.albums,
              artists = bundle.artists,
            )
          }
        },
        onFailure = { err ->
          _discoverState.update {
            it.copy(
              isLoading = false,
              errorMessage = err.message ?: "Search failed",
            )
          }
        },
      )
    }
  }

  fun openPlaylist(item: PlaylistItem) {
    _isCollectionLoading.value = true
    _collectionDetail.value = CollectionDetail(
      id = item.id,
      title = item.name,
      subtitle = if (item.songCount > 0) "${item.songCount} songs" else "Playlist",
      artworkUrl = item.artworkUrl,
      type = CollectionType.PLAYLIST,
      songs = emptyList(),
      extraInfo = item.language,
    )
    viewModelScope.launch {
      repository.fetchPlaylistDetail(item.id).onSuccess { detail ->
        _collectionDetail.value = detail
      }
      _isCollectionLoading.value = false
    }
  }

  fun openAlbum(item: AlbumItem) {
    _isCollectionLoading.value = true
    _collectionDetail.value = CollectionDetail(
      id = item.id,
      title = item.name,
      subtitle = item.artist,
      artworkUrl = item.artworkUrl,
      type = CollectionType.ALBUM,
      songs = emptyList(),
      extraInfo = listOfNotNull(item.year.takeIf { it.isNotBlank() }, item.language.takeIf { it.isNotBlank() }).joinToString(" • "),
    )
    viewModelScope.launch {
      repository.fetchAlbumDetail(item.id).onSuccess { detail ->
        _collectionDetail.value = detail
      }
      _isCollectionLoading.value = false
    }
  }

  fun openArtist(item: ArtistItem) {
    _isCollectionLoading.value = true
    _collectionDetail.value = CollectionDetail(
      id = item.id,
      title = item.name,
      subtitle = item.role,
      artworkUrl = item.artworkUrl,
      type = CollectionType.ARTIST,
      songs = emptyList(),
    )
    viewModelScope.launch {
      repository.fetchArtistDetail(item.id).onSuccess { detail ->
        _collectionDetail.value = detail
      }
      _isCollectionLoading.value = false
    }
  }

  fun closeCollectionDetail() {
    _collectionDetail.value = null
  }

  fun playTrack(track: Track, contextQueue: List<Track> = listOf(track)) {
    val cleanQueue = if (contextQueue.isEmpty()) listOf(track) else contextQueue
    val startIndex = cleanQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
    playQueue(cleanQueue, startIndex)
  }

  fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
    if (tracks.isEmpty()) return
    val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
    val controller = mediaController
    val downloadedMap = downloadedTracks.value.associateBy { it.id }

    val resolvedQueue = tracks.map { t ->
      downloadedMap[t.id]?.takeIf { !t.isLocal && !t.isBundled } ?: t
    }
    val activeTrack = resolvedQueue[safeIndex]

    _playbackState.update {
      it.copy(
        currentTrack = activeTrack,
        queue = resolvedQueue,
        currentIndex = safeIndex,
        durationMs = (activeTrack.durationSec.coerceAtLeast(1)) * 1000L,
        currentPositionMs = 0L,
      )
    }

    onTrackActivated(activeTrack, safeIndex, activeTrack.durationSec * 1000L)

    if (controller != null) {
      val mediaItems = resolvedQueue.mapNotNull { buildMediaItem(it) }
      if (mediaItems.isNotEmpty()) {
        controller.setMediaItems(mediaItems, safeIndex.coerceIn(0, mediaItems.lastIndex), 0L)
        controller.prepare()
        controller.play()
      }
    }

    // Fetch smart suggestions if queue has only 1 track from API
    if (resolvedQueue.size == 1 && !activeTrack.isBundled && !activeTrack.isLocal) {
      viewModelScope.launch {
        val suggestions = repository.fetchUpNextSuggestions(activeTrack.id)
          .filter { it.id != activeTrack.id }
        if (suggestions.isNotEmpty() && _playbackState.value.currentTrack?.id == activeTrack.id) {
          val updatedQueue = listOf(activeTrack) + suggestions
          _playbackState.update { it.copy(queue = updatedQueue) }
          val items = suggestions.mapNotNull { buildMediaItem(it) }
          if (items.isNotEmpty()) {
            mediaController?.addMediaItems(items)
          }
        }
      }
    }
  }

  private fun onTrackActivated(track: Track, index: Int, reportedDurationMs: Long) {
    _playbackState.update {
      it.copy(
        currentTrack = track,
        currentIndex = index,
        durationMs = reportedDurationMs.takeIf { d -> d > 0 } ?: (track.durationSec.coerceAtLeast(1) * 1000L),
      )
    }
    viewModelScope.launch {
      repository.recordRecentlyPlayed(track)
    }
    loadLyricsForTrack(track)
  }

  private fun loadLyricsForTrack(track: Track) {
    lyricsJob?.cancel()
    _lyricsState.value = LyricsUiState.Loading
    lyricsJob = viewModelScope.launch {
      _lyricsState.value = repository.fetchSyncedLyrics(track)
    }
  }

  fun togglePlayPause() {
    val controller = mediaController
    if (controller == null) return
    if (controller.mediaItemCount == 0) {
      val current = _playbackState.value.currentTrack
      val queue = _playbackState.value.queue
      if (current != null) {
        playTrack(current, queue.ifEmpty { listOf(current) })
      }
      return
    }
    if (controller.isPlaying) {
      controller.pause()
    } else {
      controller.play()
    }
  }

  fun seekTo(positionMs: Long) {
    val controller = mediaController
    if (controller != null && controller.mediaItemCount > 0) {
      controller.seekTo(positionMs.coerceAtLeast(0L))
    }
    _playbackState.update { it.copy(currentPositionMs = positionMs.coerceAtLeast(0L)) }
  }

  fun skipToNext() {
    val controller = mediaController ?: return
    if (controller.hasNextMediaItem()) {
      controller.seekToNextMediaItem()
      controller.play()
    } else if (_playbackState.value.queue.size > 1) {
      playQueue(_playbackState.value.queue, 0)
    }
  }

  fun skipToPrevious() {
    val controller = mediaController ?: return
    if (controller.currentPosition > 3500L) {
      controller.seekTo(0L)
    } else if (controller.hasPreviousMediaItem()) {
      controller.seekToPreviousMediaItem()
      controller.play()
    } else if (_playbackState.value.queue.isNotEmpty()) {
      playQueue(_playbackState.value.queue, _playbackState.value.queue.lastIndex)
    }
  }

  fun jumpToQueueIndex(index: Int) {
    val queue = _playbackState.value.queue
    if (index !in queue.indices) return
    val controller = mediaController
    if (controller != null && index < controller.mediaItemCount) {
      controller.seekToDefaultPosition(index)
      controller.play()
    } else {
      playQueue(queue, index)
    }
  }

  fun toggleShuffle() {
    val next = !_playbackState.value.shuffleEnabled
    _playbackState.update { it.copy(shuffleEnabled = next) }
    applyModesToController(next, _playbackState.value.repeatMode)
    viewModelScope.launch {
      prefs.savePlaybackModes(next, _playbackState.value.repeatMode)
    }
  }

  fun cycleRepeatMode() {
    val next = when (_playbackState.value.repeatMode) {
      RepeatMode.OFF -> RepeatMode.ALL
      RepeatMode.ALL -> RepeatMode.ONE
      RepeatMode.ONE -> RepeatMode.OFF
    }
    _playbackState.update { it.copy(repeatMode = next) }
    applyModesToController(_playbackState.value.shuffleEnabled, next)
    viewModelScope.launch {
      prefs.savePlaybackModes(_playbackState.value.shuffleEnabled, next)
    }
  }

  fun cyclePlaybackSpeed() {
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
    val current = _playbackState.value.playbackSpeed
    val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f } + 1) % speeds.size
    val nextSpeed = speeds[nextIdx]
    mediaController?.setPlaybackSpeed(nextSpeed)
    _playbackState.update { it.copy(playbackSpeed = nextSpeed) }
  }

  fun setSleepTimer(option: SleepTimerOption) {
    sleepTimerJob?.cancel()
    if (option == SleepTimerOption.OFF) {
      _playbackState.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = 0) }
      return
    }
    val totalSec = option.minutes * 60
    _playbackState.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSec) }
    sleepTimerJob = viewModelScope.launch {
      var remaining = totalSec
      while (remaining > 0) {
        delay(1000L)
        remaining -= 1
        _playbackState.update { it.copy(sleepTimerRemainingSec = remaining) }
      }
      mediaController?.pause()
      _playbackState.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = 0) }
    }
  }

  fun toggleFavorite(track: Track) {
    val isFav = favoriteIds.value.contains(track.id)
    viewModelScope.launch {
      repository.toggleFavorite(track, isFav)
    }
  }

  fun clearRecentlyPlayed() {
    viewModelScope.launch {
      repository.clearRecentlyPlayed()
    }
  }

  fun downloadTrack(track: Track) {
    if (track.isBundled || track.isLocal || track.streamUrl.isNullOrBlank()) return
    if (_downloadProgress.value.containsKey(track.id)) return
    if (downloadedIds.value.contains(track.id)) {
      viewModelScope.launch {
        repository.deleteDownloadedTrack(track.id)
        showStatus("Removed \"${track.title}\" from offline downloads")
      }
      return
    }

    viewModelScope.launch {
      _downloadProgress.update { it + (track.id to 0.05f) }
      repository.downloadTrack(track) { progress ->
        _downloadProgress.update { it + (track.id to progress) }
      }.fold(
        onSuccess = {
          _downloadProgress.update { it - track.id }
          showStatus("Downloaded \"${track.title}\" for offline playback")
        },
        onFailure = { err ->
          _downloadProgress.update { it - track.id }
          showStatus(err.message ?: "Download failed for \"${track.title}\"")
        },
      )
    }
  }

  fun downloadAll(tracks: List<Track>) {
    val targets = tracks.filter { !it.isBundled && !it.isLocal && !it.streamUrl.isNullOrBlank() && !downloadedIds.value.contains(it.id) }
    if (targets.isEmpty()) {
      showStatus("All tracks in this list are already downloaded")
      return
    }
    showStatus("Downloading ${targets.size} tracks for offline playback…")
    targets.take(15).forEach { downloadTrack(it) }
  }

  fun deleteDownload(trackId: String) {
    viewModelScope.launch {
      repository.deleteDownloadedTrack(trackId)
      showStatus("Removed offline download")
    }
  }

  fun importAudioFiles(uris: List<Uri>) {
    if (uris.isEmpty()) return
    viewModelScope.launch {
      val imported = repository.importAudioUris(uris)
      if (imported.isNotEmpty()) {
        showStatus("Imported ${imported.size} audio file(s)")
        playTrack(imported.first(), imported)
      } else {
        showStatus("Could not read selected audio file(s)")
      }
    }
  }

  // --- Equalizer Controls ---

  fun setEqualizerEnabled(enabled: Boolean) {
    updateAndApplyEq(_equalizerState.value.copy(enabled = enabled))
  }

  fun selectEqualizerPreset(preset: EqualizerPreset) {
    if (preset == EqualizerPreset.CUSTOM) return
    val newBands = defaultEqBands(preset.bandGainsDb)
    val updated = _equalizerState.value.copy(
      enabled = true,
      preset = preset,
      bands = newBands,
      bassBoostStrength = preset.defaultBassBoost,
      virtualizerStrength = preset.defaultVirtualizer,
    )
    updateAndApplyEq(updated)
  }

  fun updateEqualizerBand(bandIndex: Int, gainDb: Float) {
    val clamped = gainDb.coerceIn(-12f, 12f)
    val current = _equalizerState.value
    val updatedBands = current.bands.map { band ->
      if (band.index == bandIndex) band.copy(gainDb = clamped) else band
    }
    updateAndApplyEq(
      current.copy(
        enabled = true,
        preset = EqualizerPreset.CUSTOM,
        bands = updatedBands,
      )
    )
  }

  fun updateBassBoost(strength: Float) {
    val current = _equalizerState.value
    updateAndApplyEq(
      current.copy(
        enabled = true,
        preset = EqualizerPreset.CUSTOM,
        bassBoostStrength = strength.coerceIn(0f, 1f),
      )
    )
  }

  fun updateVirtualizer(strength: Float) {
    val current = _equalizerState.value
    updateAndApplyEq(
      current.copy(
        enabled = true,
        preset = EqualizerPreset.CUSTOM,
        virtualizerStrength = strength.coerceIn(0f, 1f),
      )
    )
  }

  fun resetEqualizer() {
    selectEqualizerPreset(EqualizerPreset.FLAT)
  }

  fun dismissStatusBanner() {
    _statusBanner.value = null
  }

  private fun showStatus(message: String) {
    _statusBanner.value = message
  }

  private fun updateAndApplyEq(newState: EqualizerState) {
    _equalizerState.value = newState
    val sessionId = PlaybackSessionBridge.audioSessionId.value
    if (sessionId > 0) {
      equalizerController.attachToSession(sessionId, newState)
    } else {
      equalizerController.applyState(newState)
    }
    _equalizerState.update { it.copy(isHardwareAttached = equalizerController.hardwareAttached.value) }
    viewModelScope.launch {
      prefs.saveEqualizerState(newState)
    }
  }

  private fun applyModesToController(shuffle: Boolean, repeatMode: RepeatMode) {
    val controller = mediaController ?: return
    controller.shuffleModeEnabled = shuffle
    controller.repeatMode = when (repeatMode) {
      RepeatMode.OFF -> Player.REPEAT_MODE_OFF
      RepeatMode.ALL -> Player.REPEAT_MODE_ALL
      RepeatMode.ONE -> Player.REPEAT_MODE_ONE
    }
  }

  private fun buildMediaItem(track: Track): MediaItem? {
    val app = getApplication<Application>()
    val uri: Uri = when {
      track.localResId != null ->
        Uri.parse("android.resource://${app.packageName}/${track.localResId}")
      !track.localUriString.isNullOrBlank() ->
        Uri.parse(track.localUriString)
      !track.streamUrl.isNullOrBlank() ->
        Uri.parse(track.streamUrl)
      else -> return null
    }
    val metadata = MediaMetadata.Builder()
      .setTitle(track.title)
      .setArtist(track.artist)
      .setAlbumTitle(track.album)
      .apply {
        if (!track.artworkUrl.isNullOrBlank()) {
          setArtworkUri(Uri.parse(track.artworkUrl))
        }
      }
      .build()

    return MediaItem.Builder()
      .setMediaId(track.id)
      .setUri(uri)
      .setMediaMetadata(metadata)
      .build()
  }

  private fun startPositionPolling() {
    positionJob?.cancel()
    positionJob = viewModelScope.launch {
      while (true) {
        val controller = mediaController
        if (controller != null) {
          val pos = controller.currentPosition.coerceAtLeast(0L)
          val dur = controller.duration.takeIf { it > 0 } ?: _playbackState.value.durationMs
          _playbackState.update {
            it.copy(
              currentPositionMs = pos,
              durationMs = dur,
              isPlaying = controller.isPlaying,
            )
          }
        }
        delay(250L)
      }
    }
  }

  private fun stopPositionPolling() {
    positionJob?.cancel()
  }

  override fun onCleared() {
    positionJob?.cancel()
    sleepTimerJob?.cancel()
    equalizerController.release()
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    super.onCleared()
  }
}
