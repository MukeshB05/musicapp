package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlbumItem
import com.example.model.ArtistItem
import com.example.model.CatalogCategory
import com.example.model.LanguageFilter
import com.example.model.PlaylistItem
import com.example.model.Track
import com.example.ui.DiscoverUiState
import com.example.ui.components.ArtworkBox
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListRow

@Composable
fun DiscoverScreen(
  state: DiscoverUiState,
  recentlyPlayed: List<Track>,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  downloadedIds: Set<String>,
  downloadProgress: Map<String, Float>,
  onSelectLanguage: (LanguageFilter) -> Unit,
  onSelectCategory: (CatalogCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSubmitSearch: () -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onOpenPlaylist: (PlaylistItem) -> Unit,
  onOpenAlbum: (AlbumItem) -> Unit,
  onOpenArtist: (ArtistItem) -> Unit,
  onImportAudioClick: () -> Unit,
  onOpenLibraryRecent: () -> Unit,
  onOpenStudioOffline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 840.dp),
      contentPadding = PaddingValues(bottom = 140.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Header
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "New Releases • Hi-Fi Stream & Offline",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          FilledTonalButton(
            onClick = onImportAudioClick,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("import_audio_button"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.LibraryAdd,
              contentDescription = stringResource(R.string.action_import_audio),
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Local", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      // Search Bar
      item {
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = {
            Text(
              text = stringResource(R.string.search_hint),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = "Search")
          },
          trailingIcon = {
            if (state.searchQuery.isNotBlank()) {
              IconButton(
                onClick = {
                  onSearchQueryChange("")
                  focusManager.clearFocus()
                },
                modifier = Modifier.testTag("clear_search_button"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(18.dp),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(
            onSearch = {
              focusManager.clearFocus()
              onSubmitSearch()
            },
          ),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("discover_search_input"),
        )
      }

      // Language Selector Chips
      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(LanguageFilter.entries) { lang ->
            val selected = state.selectedLanguage == lang && !state.isSearching
            FilterChip(
              selected = selected,
              onClick = { onSelectLanguage(lang) },
              label = { Text(lang.label) },
              modifier = Modifier.testTag("language_chip_${lang.name.lowercase()}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }
      }

      // Recently Played Strip
      if (recentlyPlayed.isNotEmpty() && !state.isSearching) {
        item {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.History,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Recently Played",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
              }
              TextButton(
                onClick = onOpenLibraryRecent,
                modifier = Modifier.testTag("see_all_recent_button"),
              ) {
                Text("See all")
              }
            }
            LazyRow(
              contentPadding = PaddingValues(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(recentlyPlayed.take(10), key = { "recent_${it.id}" }) { track ->
                Surface(
                  modifier = Modifier
                    .width(122.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPlayTrack(track, recentlyPlayed) }
                    .testTag("recent_card_${track.id}"),
                  color = MaterialTheme.colorScheme.surface,
                ) {
                  Column(modifier = Modifier.padding(8.dp)) {
                    TrackArtwork(
                      track = track,
                      size = 106.dp,
                      cornerRadius = 10.dp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                      text = track.title,
                      style = MaterialTheme.typography.titleSmall,
                      color = if (track.id == currentTrackId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = track.artist,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Category Tabs: New Releases, Songs, Playlists, Albums, Artists
      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(CatalogCategory.entries) { category ->
            val selected = state.selectedCategory == category
            FilterChip(
              selected = selected,
              onClick = { onSelectCategory(category) },
              label = { Text(category.label) },
              modifier = Modifier.testTag("category_chip_${category.name.lowercase()}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
              ),
            )
          }
        }
      }

      // Loading / Error States
      if (state.isLoading) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Text(
                text = "Loading ${state.selectedLanguage.label} music…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else if (state.errorMessage != null) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text(
                text = stringResource(R.string.error_network),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = { onSelectLanguage(state.selectedLanguage) },
                  modifier = Modifier.testTag("retry_catalog_button"),
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Retry")
                }
                FilledTonalButton(
                  onClick = onOpenStudioOffline,
                  modifier = Modifier.testTag("open_offline_studio_button"),
                ) {
                  Text("Studio & Offline")
                }
              }
            }
          }
        }
      } else {
        when (state.selectedCategory) {
          CatalogCategory.NEW_RELEASES -> {
            val list = state.newReleases
            if (list.isEmpty()) {
              item { EmptyCatalogBox() }
            } else {
              val featured = list.first()
              item {
                FeaturedReleaseHero(
                  track = featured,
                  languageLabel = state.selectedLanguage.label,
                  isDownloaded = downloadedIds.contains(featured.id),
                  downloadProgress = downloadProgress[featured.id],
                  onPlay = { onPlayTrack(featured, list) },
                  onDownload = { onDownloadTrack(featured) },
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
              itemsIndexed(list, key = { idx, t -> "nr_${t.id}_$idx" }) { _, track ->
                TrackListRow(
                  track = track,
                  isCurrent = track.id == currentTrackId,
                  isPlaying = isPlaying && track.id == currentTrackId,
                  isFavorite = favoriteIds.contains(track.id),
                  isDownloaded = downloadedIds.contains(track.id),
                  downloadProgress = downloadProgress[track.id],
                  onPlayClick = { onPlayTrack(track, list) },
                  onFavoriteClick = { onToggleFavorite(track) },
                  onDownloadClick = { onDownloadTrack(track) },
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
            }
          }

          CatalogCategory.SONGS -> {
            val list = state.songs
            if (list.isEmpty()) {
              item { EmptyCatalogBox() }
            } else {
              itemsIndexed(list, key = { idx, t -> "song_${t.id}_$idx" }) { _, track ->
                TrackListRow(
                  track = track,
                  isCurrent = track.id == currentTrackId,
                  isPlaying = isPlaying && track.id == currentTrackId,
                  isFavorite = favoriteIds.contains(track.id),
                  isDownloaded = downloadedIds.contains(track.id),
                  downloadProgress = downloadProgress[track.id],
                  onPlayClick = { onPlayTrack(track, list) },
                  onFavoriteClick = { onToggleFavorite(track) },
                  onDownloadClick = { onDownloadTrack(track) },
                  modifier = Modifier.padding(horizontal = 16.dp),
                )
              }
            }
          }

          CatalogCategory.PLAYLISTS -> {
            val rows = state.playlists.chunked(2)
            if (rows.isEmpty()) {
              item { EmptyCatalogBox() }
            } else {
              items(rows) { pair ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  pair.forEach { playlist ->
                    PlaylistCard(
                      item = playlist,
                      onClick = { onOpenPlaylist(playlist) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
              }
            }
          }

          CatalogCategory.ALBUMS -> {
            val rows = state.albums.chunked(2)
            if (rows.isEmpty()) {
              item { EmptyCatalogBox() }
            } else {
              items(rows) { pair ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  pair.forEach { album ->
                    AlbumCard(
                      item = album,
                      onClick = { onOpenAlbum(album) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
              }
            }
          }

          CatalogCategory.ARTISTS -> {
            val rows = state.artists.chunked(2)
            if (rows.isEmpty()) {
              item { EmptyCatalogBox() }
            } else {
              items(rows) { pair ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  pair.forEach { artist ->
                    ArtistCard(
                      item = artist,
                      onClick = { onOpenArtist(artist) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FeaturedReleaseHero(
  track: Track,
  languageLabel: String,
  isDownloaded: Boolean,
  downloadProgress: Float?,
  onPlay: () -> Unit,
  onDownload: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(
        Brush.linearGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          ),
        ),
      )
      .border(
        1.dp,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        RoundedCornerShape(22.dp),
      )
      .clickable(onClick = onPlay)
      .padding(14.dp)
      .testTag("featured_release_hero"),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      TrackArtwork(track = track, size = 96.dp, cornerRadius = 16.dp)
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = "NEW RELEASE • ${languageLabel.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = track.artist,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onPlay,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("hero_play_button"),
          ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Play", style = MaterialTheme.typography.labelLarge)
          }
          FilledTonalButton(
            onClick = onDownload,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("hero_download_button"),
          ) {
            when {
              downloadProgress != null -> {
                CircularProgressIndicator(
                  progress = { downloadProgress },
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                )
              }
              isDownloaded -> {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(16.dp),
                )
              }
              else -> {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
            Spacer(Modifier.width(4.dp))
            Text(
              text = if (isDownloaded) "Saved" else "MP3",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PlaylistCard(
  item: PlaylistItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("playlist_card_${item.id}"),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp),
      ) {
        ArtworkBox(
          artworkUrl = item.artworkUrl,
          contentDescription = item.name,
          modifier = Modifier.fillMaxSize(),
          cornerRadius = 12.dp,
        )
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
            .padding(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.QueueMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = item.name,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = buildString {
          if (item.songCount > 0) append("${item.songCount} tracks")
          if (item.language.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(item.language)
          }
        }.ifBlank { "Playlist" },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AlbumCard(
  item: AlbumItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("album_card_${item.id}"),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp),
      ) {
        ArtworkBox(
          artworkUrl = item.artworkUrl,
          contentDescription = item.name,
          modifier = Modifier.fillMaxSize(),
          cornerRadius = 12.dp,
        )
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
            .padding(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Album,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = item.name,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = listOfNotNull(item.artist.takeIf { it.isNotBlank() }, item.year.takeIf { it.isNotBlank() }).joinToString(" • "),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ArtistCard(
  item: ArtistItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("artist_card_${item.id}"),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(104.dp)
          .clip(CircleShape)
          .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Person,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(34.dp),
        )
        ArtworkBox(
          artworkUrl = item.artworkUrl,
          contentDescription = item.name,
          modifier = Modifier.fillMaxSize(),
          cornerRadius = 52.dp,
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = item.name,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
      Text(
        text = item.role,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun EmptyCatalogBox() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = stringResource(R.string.empty_search),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
  }
}
