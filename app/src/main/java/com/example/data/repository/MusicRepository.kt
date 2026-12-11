package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.text.HtmlCompat
import com.example.R
import com.example.data.local.DownloadedTrackEntity
import com.example.data.local.ImportedTrackEntity
import com.example.data.local.MusicDao
import com.example.data.local.toFavoriteEntity
import com.example.data.local.toRecentlyPlayedEntity
import com.example.data.remote.AlbumSearchItemDto
import com.example.data.remote.ArtistMiniDto
import com.example.data.remote.DreamlyApiService
import com.example.data.remote.PlaylistSearchItemDto
import com.example.data.remote.SongDto
import com.example.model.AlbumItem
import com.example.model.ArtistItem
import com.example.model.CollectionDetail
import com.example.model.CollectionType
import com.example.model.LanguageFilter
import com.example.model.LyricLine
import com.example.model.LyricsUiState
import com.example.model.PlaylistItem
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Locale

data class LanguageCatalogBundle(
  val language: LanguageFilter,
  val newReleases: List<Track>,
  val songs: List<Track>,
  val playlists: List<PlaylistItem>,
  val albums: List<AlbumItem>,
  val artists: List<ArtistItem>,
)

class MusicRepository(
  private val context: Context,
  private val api: DreamlyApiService,
  private val dao: MusicDao,
) {

  val recentlyPlayed: Flow<List<Track>> = dao.observeRecentlyPlayed().map { list ->
    list.map { it.toTrack() }
  }

  val favoriteTracks: Flow<List<Track>> = dao.observeFavorites().map { list ->
    list.map { it.toTrack() }
  }

  val favoriteIds: Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

  val importedTracks: Flow<List<Track>> = dao.observeImportedTracks().map { list ->
    list.map { it.toTrack() }
  }

  val downloadedTracks: Flow<List<Track>> = dao.observeDownloadedTracks().map { list ->
    list.map { it.toTrack() }
  }

  val downloadedIds: Flow<Set<String>> = dao.observeDownloadedIds().map { it.toSet() }

  private val downloadClient by lazy {
    okhttp3.OkHttpClient.Builder()
      .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
      .readTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
      .build()
  }

  fun getBundledStudioTracks(): List<Track> = listOf(
    Track(
      id = "studio_midnight_pulse",
      title = "Midnight Pulse",
      artist = "Resonance Analog Lab",
      album = "Studio Reference Vol. 1",
      durationSec = 16,
      streamUrl = null,
      artworkUrl = null,
      localResId = R.raw.track_midnight_pulse,
      localArtworkResId = R.drawable.img_album_midnight_synth,
      language = "Studio",
      year = "2026",
      hasLyrics = true,
      isBundled = true,
      audioQualityLabel = "WAV Lossless",
    ),
    Track(
      id = "studio_velvet_strings",
      title = "Velvet Strings",
      artist = "Resonance Acoustic Ensemble",
      album = "Studio Reference Vol. 1",
      durationSec = 16,
      streamUrl = null,
      artworkUrl = null,
      localResId = R.raw.track_velvet_strings,
      localArtworkResId = R.drawable.img_album_velvet_acoustic,
      language = "Studio",
      year = "2026",
      hasLyrics = true,
      isBundled = true,
      audioQualityLabel = "WAV Lossless",
    ),
    Track(
      id = "studio_amber_drift",
      title = "Amber Drift",
      artist = "Tape & Tube Collective",
      album = "Late Night Sessions",
      durationSec = 16,
      streamUrl = null,
      artworkUrl = null,
      localResId = R.raw.track_amber_drift,
      localArtworkResId = R.drawable.img_album_amber_lofi,
      language = "Studio",
      year = "2026",
      hasLyrics = true,
      isBundled = true,
      audioQualityLabel = "WAV Lossless",
    ),
    Track(
      id = "studio_horizon_echo",
      title = "Horizon Echo",
      artist = "Glass Ripple",
      album = "Spatial Horizon",
      durationSec = 16,
      streamUrl = null,
      artworkUrl = null,
      localResId = R.raw.track_horizon_echo,
      localArtworkResId = R.drawable.img_album_horizon_ambient,
      language = "Studio",
      year = "2026",
      hasLyrics = true,
      isBundled = true,
      audioQualityLabel = "WAV Lossless",
    ),
  )

  suspend fun fetchCatalogForLanguage(language: LanguageFilter): Result<LanguageCatalogBundle> =
    withContext(Dispatchers.IO) {
      runCatching {
        coroutineScope {
          val queries = languageQueries(language)
          val newRelDeferred = async {
            val res = api.searchSongs(queries.newReleaseQuery, limit = 20)
            res.data?.results.orEmpty()
              .mapNotNull { it.toTrackOrNull() }
              .sortedByDescending { it.year.toIntOrNull() ?: 0 }
          }
          val songsDeferred = async {
            api.searchSongs(queries.songsQuery, limit = 20).data?.results.orEmpty()
              .mapNotNull { it.toTrackOrNull() }
          }
          val playlistsDeferred = async {
            api.searchPlaylists(queries.playlistsQuery, limit = 12).data?.results.orEmpty()
              .map { it.toPlaylistItem() }
          }
          val albumsDeferred = async {
            api.searchAlbums(queries.albumsQuery, limit = 12).data?.results.orEmpty()
              .map { it.toAlbumItem() }
          }
          val artistsDeferred = async {
            api.searchArtists(queries.artistsQuery, limit = 12).data?.results.orEmpty()
              .map { it.toArtistItem() }
          }

          LanguageCatalogBundle(
            language = language,
            newReleases = newRelDeferred.await(),
            songs = songsDeferred.await(),
            playlists = playlistsDeferred.await(),
            albums = albumsDeferred.await(),
            artists = artistsDeferred.await(),
          )
        }
      }
    }

  suspend fun searchAll(query: String): Result<LanguageCatalogBundle> =
    withContext(Dispatchers.IO) {
      runCatching {
        coroutineScope {
          val clean = query.trim()
          val songsDef = async {
            api.searchSongs(clean, limit = 24).data?.results.orEmpty().mapNotNull { it.toTrackOrNull() }
          }
          val playlistsDef = async {
            api.searchPlaylists(clean, limit = 10).data?.results.orEmpty().map { it.toPlaylistItem() }
          }
          val albumsDef = async {
            api.searchAlbums(clean, limit = 10).data?.results.orEmpty().map { it.toAlbumItem() }
          }
          val artistsDef = async {
            api.searchArtists(clean, limit = 10).data?.results.orEmpty().map { it.toArtistItem() }
          }
          val songs = songsDef.await()
          LanguageCatalogBundle(
            language = LanguageFilter.ALL,
            newReleases = songs.sortedByDescending { it.year.toIntOrNull() ?: 0 },
            songs = songs,
            playlists = playlistsDef.await(),
            albums = albumsDef.await(),
            artists = artistsDef.await(),
          )
        }
      }
    }

  suspend fun fetchPlaylistDetail(id: String): Result<CollectionDetail> =
    withContext(Dispatchers.IO) {
      runCatching {
        val data = api.getPlaylistDetail(id, limit = 30).data
          ?: error("Playlist unavailable")
        val songs = data.songs.orEmpty().mapNotNull { it.toTrackOrNull() }
        CollectionDetail(
          id = data.id,
          title = decodeHtml(data.name.orEmpty().ifBlank { "Playlist" }),
          subtitle = decodeHtml(data.description.orEmpty().ifBlank { "${songs.size} tracks" }),
          artworkUrl = bestImageUrl(data.image),
          type = CollectionType.PLAYLIST,
          songs = songs,
          extraInfo = data.language.orEmpty().replaceFirstChar { it.titlecase(Locale.getDefault()) },
        )
      }
    }

  suspend fun fetchAlbumDetail(id: String): Result<CollectionDetail> =
    withContext(Dispatchers.IO) {
      runCatching {
        val data = api.getAlbumDetail(id).data
          ?: error("Album unavailable")
        val songs = data.songs.orEmpty().mapNotNull { it.toTrackOrNull() }
        val artistName = data.artists?.primary?.firstOrNull()?.name?.let(::decodeHtml).orEmpty()
        CollectionDetail(
          id = data.id,
          title = decodeHtml(data.name.orEmpty().ifBlank { "Album" }),
          subtitle = artistName.ifBlank { "${songs.size} tracks" },
          artworkUrl = bestImageUrl(data.image),
          type = CollectionType.ALBUM,
          songs = songs,
          extraInfo = listOfNotNull(
            data.year?.takeIf { it.isNotBlank() },
            data.language?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.titlecase(Locale.getDefault()) },
          ).joinToString(" • "),
        )
      }
    }

  suspend fun fetchArtistDetail(id: String): Result<CollectionDetail> =
    withContext(Dispatchers.IO) {
      runCatching {
        val data = api.getArtistDetail(id).data
          ?: error("Artist unavailable")
        val songs = data.topSongs.orEmpty().mapNotNull { it.toTrackOrNull() }
        val fans = data.followerCount?.let { count ->
          when {
            count >= 1_000_000 -> String.format(Locale.US, "%.1fM followers", count / 1_000_000f)
            count >= 1_000 -> "${count / 1_000}K followers"
            count > 0 -> "$count followers"
            else -> "Artist"
          }
        } ?: "Artist"
        CollectionDetail(
          id = data.id,
          title = decodeHtml(data.name.orEmpty().ifBlank { "Artist" }),
          subtitle = fans,
          artworkUrl = bestImageUrl(data.image),
          type = CollectionType.ARTIST,
          songs = songs,
          extraInfo = data.dominantLanguage.orEmpty().replaceFirstChar { it.titlecase(Locale.getDefault()) },
        )
      }
    }

  suspend fun fetchUpNextSuggestions(songId: String): List<Track> =
    withContext(Dispatchers.IO) {
      runCatching {
        api.getSongSuggestions(songId, limit = 12).data.mapNotNull { it.toTrackOrNull() }
      }.getOrDefault(emptyList())
    }

  suspend fun fetchSyncedLyrics(track: Track): LyricsUiState =
    withContext(Dispatchers.IO) {
      if (track.isBundled) {
        return@withContext LyricsUiState.Ready(
          lines = getBundledLyrics(track.id),
          copyright = "Resonance Studio Reference",
          isEstimatedSync = false,
        )
      }
      if (track.isLocal) {
        return@withContext LyricsUiState.Unavailable("Synced lyrics are not embedded in this local audio file.")
      }

      runCatching {
        val response = api.getSongLyrics(track.id)
        val raw = response.data?.lyrics.orEmpty().trim()
        if (raw.isBlank()) {
          LyricsUiState.Unavailable("Lyrics are not available for \"${track.title}\" yet.")
        } else {
          val parsedLrc = parseLrcLyrics(raw)
          if (parsedLrc.isNotEmpty()) {
            LyricsUiState.Ready(
              lines = parsedLrc,
              copyright = response.data?.copyright,
              isEstimatedSync = false,
            )
          } else {
            val durationMs = (track.durationSec.coerceAtLeast(30)) * 1000L
            val timed = buildTimedLyrics(raw, durationMs)
            if (timed.isEmpty()) {
              LyricsUiState.Unavailable("Lyrics are not available for \"${track.title}\".")
            } else {
              LyricsUiState.Ready(
                lines = timed,
                copyright = response.data?.copyright,
                isEstimatedSync = true,
              )
            }
          }
        }
      }.getOrElse {
        LyricsUiState.Unavailable("Lyrics are unavailable for this track.")
      }
    }

  suspend fun recordRecentlyPlayed(track: Track) = withContext(Dispatchers.IO) {
    dao.upsertRecentlyPlayed(track.toRecentlyPlayedEntity())
  }

  suspend fun clearRecentlyPlayed() = withContext(Dispatchers.IO) {
    dao.clearRecentlyPlayed()
  }

  suspend fun toggleFavorite(track: Track, isCurrentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
    if (isCurrentlyFavorite) {
      dao.deleteFavorite(track.id)
    } else {
      dao.upsertFavorite(track.toFavoriteEntity())
    }
  }

  suspend fun downloadTrack(
    track: Track,
    onProgress: (Float) -> Unit,
  ): Result<Track> = withContext(Dispatchers.IO) {
    runCatching {
      val url = track.streamUrl ?: error("No stream URL available to download")
      val downloadsDir = java.io.File(context.filesDir, "downloads").apply { mkdirs() }
      val safeId = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
      val targetFile = java.io.File(downloadsDir, "$safeId.m4a")
      val tempFile = java.io.File(downloadsDir, "$safeId.part")

      val request = okhttp3.Request.Builder().url(url).build()
      downloadClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
        val body = response.body ?: error("Empty audio response")
        val totalBytes = body.contentLength()
        body.byteStream().use { input ->
          tempFile.outputStream().use { output ->
            val buffer = ByteArray(8192)
            var downloaded = 0L
            var read = input.read(buffer)
            while (read != -1) {
              output.write(buffer, 0, read)
              downloaded += read
              if (totalBytes > 0) {
                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0.02f, 0.98f))
              }
              read = input.read(buffer)
            }
          }
        }
      }

      if (targetFile.exists()) targetFile.delete()
      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }

      exportToSystemDownloads(track, targetFile)
      onProgress(1f)

      val entity = DownloadedTrackEntity(
        id = track.id,
        title = track.title,
        artist = track.artist,
        album = track.album,
        durationSec = track.durationSec,
        localFilePath = targetFile.absolutePath,
        artworkUrl = track.artworkUrl,
        language = track.language,
        year = track.year,
        hasLyrics = track.hasLyrics,
        audioQualityLabel = track.audioQualityLabel,
        fileSizeBytes = targetFile.length(),
        downloadedAtEpochMs = System.currentTimeMillis(),
      )
      dao.upsertDownloadedTrack(entity)
      entity.toTrack()
    }
  }

  suspend fun deleteDownloadedTrack(trackId: String) = withContext(Dispatchers.IO) {
    val safeId = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val targetFile = java.io.File(java.io.File(context.filesDir, "downloads"), "$safeId.m4a")
    if (targetFile.exists()) targetFile.delete()
    dao.deleteDownloadedTrack(trackId)
  }

  private fun exportToSystemDownloads(track: Track, sourceFile: java.io.File) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    runCatching {
      val cleanTitle = "${track.title} - ${track.artist}"
        .replace(Regex("[^a-zA-Z0-9 _.-]"), "")
        .trim()
        .take(64)
        .ifBlank { track.id }
      val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, "$cleanTitle.mp3")
        put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Resonance")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
      }
      val resolver = context.contentResolver
      val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
      resolver.openOutputStream(uri)?.use { out ->
        sourceFile.inputStream().use { input -> input.copyTo(out) }
      }
      values.clear()
      values.put(MediaStore.MediaColumns.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
    }
  }

  suspend fun importAudioUris(uris: List<Uri>): List<Track> = withContext(Dispatchers.IO) {
    val imported = mutableListOf<Track>()
    for (uri in uris) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(
          uri,
          android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      }
      val track = extractTrackFromUri(uri)
      if (track != null) {
        dao.upsertImportedTrack(
          ImportedTrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationSec = track.durationSec,
            localUriString = track.localUriString.orEmpty(),
            audioQualityLabel = track.audioQualityLabel,
            addedAtEpochMs = System.currentTimeMillis(),
          )
        )
        imported += track
      }
    }
    imported
  }

  private fun extractTrackFromUri(uri: Uri): Track? {
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(context, uri)
      val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
      val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
      val metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
      val metaDurationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
      val displayName = queryDisplayName(uri)
      val title = metaTitle?.takeIf { it.isNotBlank() }
        ?: displayName.substringBeforeLast('.').ifBlank { "Local Audio Track" }
      Track(
        id = "local_${uri.toString().hashCode()}",
        title = title,
        artist = metaArtist?.takeIf { it.isNotBlank() } ?: "Local Artist",
        album = metaAlbum?.takeIf { it.isNotBlank() } ?: "Device Audio",
        durationSec = (metaDurationMs / 1000L).toInt().coerceAtLeast(1),
        streamUrl = null,
        artworkUrl = null,
        localUriString = uri.toString(),
        language = "Local",
        isLocal = true,
        audioQualityLabel = "Local File",
      )
    } catch (_: Exception) {
      null
    } finally {
      runCatching { retriever.release() }
    }
  }

  private fun queryDisplayName(uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0) return cursor.getString(idx).orEmpty()
      }
    }
    return uri.lastPathSegment.orEmpty()
  }

  private data class LanguageQueries(
    val newReleaseQuery: String,
    val songsQuery: String,
    val playlistsQuery: String,
    val albumsQuery: String,
    val artistsQuery: String,
  )

  private fun languageQueries(language: LanguageFilter): LanguageQueries = when (language) {
    LanguageFilter.ALL -> LanguageQueries(
      newReleaseQuery = "new release 2026",
      songsQuery = "top hits trending",
      playlistsQuery = "trending hits mix",
      albumsQuery = "latest soundtrack 2026",
      artistsQuery = "arijit anirudh rahman",
    )
    LanguageFilter.TAMIL -> LanguageQueries(
      newReleaseQuery = "tamil new songs 2026",
      songsQuery = "tamil hits anirudh",
      playlistsQuery = "tamil hits",
      albumsQuery = "tamil movie songs",
      artistsQuery = "anirudh rahman sid sriram",
    )
    LanguageFilter.MALAYALAM -> LanguageQueries(
      newReleaseQuery = "malayalam new songs 2026",
      songsQuery = "malayalam hits sushin",
      playlistsQuery = "malayalam",
      albumsQuery = "malayalam movie songs",
      artistsQuery = "sushin shyam vineeth ks harishankar",
    )
    LanguageFilter.TELUGU -> LanguageQueries(
      newReleaseQuery = "telugu new songs 2026",
      songsQuery = "telugu hits thaman",
      playlistsQuery = "telugu",
      albumsQuery = "telugu movie songs",
      artistsQuery = "sid sriram thaman devi sri prasad",
    )
    LanguageFilter.KANNADA -> LanguageQueries(
      newReleaseQuery = "kannada new songs 2026",
      songsQuery = "kannada hits vijay prakash",
      playlistsQuery = "kannada",
      albumsQuery = "kannada movie songs",
      artistsQuery = "vijay prakash sanjith hegde arjun janya",
    )
    LanguageFilter.HINDI -> LanguageQueries(
      newReleaseQuery = "hindi new songs 2026",
      songsQuery = "hindi romantic hits arijit",
      playlistsQuery = "hindi hits",
      albumsQuery = "hindi latest album",
      artistsQuery = "arijit singh shreya ghoshal pritam",
    )
    LanguageFilter.ENGLISH -> LanguageQueries(
      newReleaseQuery = "english new pop 2026",
      songsQuery = "english billboard hits",
      playlistsQuery = "english pop chill",
      albumsQuery = "english pop album",
      artistsQuery = "the weeknd dua lipa billie eilish",
    )
  }

  private fun SongDto.toTrackOrNull(): Track? {
    val bestStream = downloadUrl.orEmpty()
      .sortedByDescending { it.quality?.removeSuffix("kbps")?.toIntOrNull() ?: 0 }
      .firstOrNull { !it.url.isNullOrBlank() }
      ?.let { ensureHttps(it.url.orEmpty()) }
      ?: return null

    val quality = downloadUrl.orEmpty()
      .sortedByDescending { it.quality?.removeSuffix("kbps")?.toIntOrNull() ?: 0 }
      .firstOrNull { !it.url.isNullOrBlank() }
      ?.quality
      ?.let { "$it AAC" } ?: "AAC"

    val artistNames = artists?.primary.orEmpty()
      .mapNotNull { it.name?.takeIf { n -> n.isNotBlank() }?.let(::decodeHtml) }
      .distinct()
      .joinToString(", ")
      .ifBlank { "Unknown Artist" }

    return Track(
      id = id,
      title = decodeHtml(name.orEmpty().ifBlank { "Untitled Track" }),
      artist = artistNames,
      album = decodeHtml(album?.name.orEmpty().ifBlank { "Single" }),
      durationSec = duration ?: 180,
      streamUrl = bestStream,
      artworkUrl = bestImageUrl(image),
      language = language.orEmpty().replaceFirstChar { it.titlecase(Locale.getDefault()) },
      year = year.orEmpty(),
      hasLyrics = hasLyrics == true,
      audioQualityLabel = quality,
    )
  }

  private fun PlaylistSearchItemDto.toPlaylistItem(): PlaylistItem = PlaylistItem(
    id = id,
    name = decodeHtml(name.orEmpty().ifBlank { "Playlist" }),
    artworkUrl = bestImageUrl(image),
    songCount = songCount ?: 0,
    language = language.orEmpty().replaceFirstChar { it.titlecase(Locale.getDefault()) },
  )

  private fun AlbumSearchItemDto.toAlbumItem(): AlbumItem = AlbumItem(
    id = id,
    name = decodeHtml(name.orEmpty().ifBlank { "Album" }),
    artist = artists?.primary.orEmpty()
      .mapNotNull { it.name?.takeIf { n -> n.isNotBlank() }?.let(::decodeHtml) }
      .distinct()
      .joinToString(", ")
      .ifBlank { "Various Artists" },
    artworkUrl = bestImageUrl(image),
    year = year?.toString().orEmpty(),
    language = language.orEmpty().replaceFirstChar { it.titlecase(Locale.getDefault()) },
  )

  private fun ArtistMiniDto.toArtistItem(): ArtistItem = ArtistItem(
    id = id.orEmpty(),
    name = decodeHtml(name.orEmpty().ifBlank { "Artist" }),
    role = role.orEmpty().replace("_", " ").replaceFirstChar { it.titlecase(Locale.getDefault()) }.ifBlank { "Artist" },
    artworkUrl = bestImageUrl(image),
  )

  private fun bestImageUrl(images: List<com.example.data.remote.ImageDto>?): String? {
    val list = images.orEmpty().filter { !it.url.isNullOrBlank() }
    val preferred = list.firstOrNull { it.quality == "500x500" }
      ?: list.lastOrNull()
    return preferred?.url?.let(::ensureHttps)
  }

  private fun ensureHttps(url: String): String =
    if (url.startsWith("http://")) "https://${url.removePrefix("http://")}" else url

  private fun decodeHtml(text: String): String =
    HtmlCompat.fromHtml(text, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()

  private fun parseLrcLyrics(raw: String): List<LyricLine> {
    val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
    val lines = mutableListOf<LyricLine>()
    var idx = 0
    for (line in raw.lines()) {
      val match = regex.find(line.trim()) ?: continue
      val min = match.groupValues[1].toLongOrNull() ?: 0L
      val sec = match.groupValues[2].toLongOrNull() ?: 0L
      val fracRaw = match.groupValues[3]
      val msFrac = when (fracRaw.length) {
        0 -> 0L
        1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
        2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
        else -> (fracRaw.take(3).toLongOrNull() ?: 0L)
      }
      val text = match.groupValues[4].trim()
      if (text.isNotEmpty()) {
        lines += LyricLine(
          index = idx++,
          timestampMs = (min * 60_000L) + (sec * 1000L) + msFrac,
          text = text,
        )
      }
    }
    return lines.sortedBy { it.timestampMs }
  }

  private fun buildTimedLyrics(raw: String, durationMs: Long): List<LyricLine> {
    val normalized = raw
      .replace("<br>", "\n", ignoreCase = true)
      .replace("<br/>", "\n", ignoreCase = true)
      .replace("<br />", "\n", ignoreCase = true)
    val rawLines = normalized.lines()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
    if (rawLines.isEmpty()) return emptyList()

    val introMs = (durationMs * 0.06f).toLong().coerceIn(2000L, 10000L)
    val outroMs = (durationMs * 0.05f).toLong().coerceIn(1500L, 8000L)
    val activeSpan = (durationMs - introMs - outroMs).coerceAtLeast(10_000L)
    val weights = rawLines.map { it.length.coerceIn(14, 72).toFloat() }
    val totalWeight = weights.sum().coerceAtLeast(1f)

    var cursor = introMs
    return rawLines.mapIndexed { index, text ->
      val line = LyricLine(index = index, timestampMs = cursor, text = text)
      cursor += ((weights[index] / totalWeight) * activeSpan).toLong()
      line
    }
  }

  private fun getBundledLyrics(trackId: String): List<LyricLine> = when (trackId) {
    "studio_midnight_pulse" -> listOf(
      LyricLine(0, 0L, "Neon horizons awaken in analog gold"),
      LyricLine(1, 2500L, "Sub-bass frequencies pulse through the quiet night"),
      LyricLine(2, 5000L, "Every harmonic shimmer traces the midnight sky"),
      LyricLine(3, 8000L, "Adjust the 60 Hz warmth, feel the room come alive"),
      LyricLine(4, 11000L, "Echoes drift gently into the stereo horizon"),
      LyricLine(5, 13800L, "Pure studio resonance fading into dawn"),
    )
    "studio_velvet_strings" -> listOf(
      LyricLine(0, 0L, "Warm mahogany strings vibrate in amber light"),
      LyricLine(1, 2600L, "Soft acoustic overtones breathe across the stage"),
      LyricLine(2, 5400L, "Midrange clarity brings every pluck close to you"),
      LyricLine(3, 8400L, "Switch to the Acoustic EQ preset for airy shimmer"),
      LyricLine(4, 11500L, "Delicate chords linger inside the quiet hall"),
      LyricLine(5, 14000L, "Resonance settles softly on the final note"),
    )
    "studio_amber_drift" -> listOf(
      LyricLine(0, 0L, "Vacuum tubes glow softly across the late night desk"),
      LyricLine(1, 2700L, "Tape reels spin steady beneath electric piano chords"),
      LyricLine(2, 5600L, "Warm sub harmonics wrap the midnight air"),
      LyricLine(3, 8600L, "Engage Late Night EQ for smooth velvet highs"),
      LyricLine(4, 11600L, "Analog warmth carries every quiet measure"),
      LyricLine(5, 14000L, "Drifting slowly through amber soundwaves"),
    )
    else -> listOf(
      LyricLine(0, 0L, "Glass ripples shimmer over an indigo mist"),
      LyricLine(1, 2600L, "Crystalline chimes ring across wide spatial fields"),
      LyricLine(2, 5400L, "Try Vocal or Spatial Width to open the soundstage"),
      LyricLine(3, 8500L, "Golden reflections float above the horizon line"),
      LyricLine(4, 11600L, "Harmonic trails bloom in tranquil stereo space"),
      LyricLine(5, 14000L, "Weightless resonance into the night"),
    )
  }
}
