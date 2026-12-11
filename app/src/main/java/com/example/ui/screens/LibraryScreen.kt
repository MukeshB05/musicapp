package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Track
import com.example.ui.LibraryTab
import com.example.ui.components.TrackListRow

@Composable
fun LibraryScreen(
  selectedTab: LibraryTab,
  recentlyPlayed: List<Track>,
  favoriteTracks: List<Track>,
  downloadedTracks: List<Track>,
  studioAndLocalTracks: List<Track>,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  downloadedIds: Set<String>,
  downloadProgress: Map<String, Float>,
  onSelectTab: (LibraryTab) -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onToggleFavorite: (Track) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onDeleteDownload: (String) -> Unit,
  onClearRecent: () -> Unit,
  onImportAudioClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeList = when (selectedTab) {
    LibraryTab.RECENT -> recentlyPlayed
    LibraryTab.FAVORITES -> favoriteTracks
    LibraryTab.DOWNLOADS -> downloadedTracks
    LibraryTab.STUDIO -> studioAndLocalTracks
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 840.dp),
      contentPadding = PaddingValues(bottom = 140.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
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
              text = stringResource(R.string.nav_library),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Recent, Favorites, Offline MP3s & Local Audio",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (selectedTab == LibraryTab.RECENT && recentlyPlayed.isNotEmpty()) {
            TextButton(
              onClick = onClearRecent,
              modifier = Modifier.testTag("clear_recent_button"),
            ) {
              Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Clear")
            }
          }
        }
      }

      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(LibraryTab.entries) { tab ->
            val count = when (tab) {
              LibraryTab.RECENT -> recentlyPlayed.size
              LibraryTab.FAVORITES -> favoriteTracks.size
              LibraryTab.DOWNLOADS -> downloadedTracks.size
              LibraryTab.STUDIO -> studioAndLocalTracks.size
            }
            FilterChip(
              selected = selectedTab == tab,
              onClick = { onSelectTab(tab) },
              label = { Text("${tab.label} ($count)") },
              modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }
      }

      if (selectedTab == LibraryTab.STUDIO) {
        item {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Play Device Audio Files",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Import MP3, WAV, FLAC, or M4A directly from storage.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(12.dp))
              Button(
                onClick = onImportAudioClick,
                modifier = Modifier.testTag("library_import_audio_button"),
              ) {
                Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import")
              }
            }
          }
        }
      }

      if (activeList.isEmpty()) {
        item {
          val (icon, message) = when (selectedTab) {
            LibraryTab.RECENT -> Icons.Filled.History to "Tracks you play will appear here automatically."
            LibraryTab.FAVORITES -> Icons.Filled.Favorite to stringResource(R.string.empty_favorites)
            LibraryTab.DOWNLOADS -> Icons.Filled.DownloadDone to "Tap the download icon on any streamed song to save it for offline playback."
            LibraryTab.STUDIO -> Icons.Filled.MusicNote to "Import local audio files to build your offline collection."
          }
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(44.dp),
            )
            Text(
              text = message,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        itemsIndexed(activeList, key = { idx, t -> "lib_${selectedTab.name}_${t.id}_$idx" }) { _, track ->
          TrackListRow(
            track = track,
            isCurrent = track.id == currentTrackId,
            isPlaying = isPlaying && track.id == currentTrackId,
            isFavorite = favoriteIds.contains(track.id),
            isDownloaded = downloadedIds.contains(track.id),
            downloadProgress = downloadProgress[track.id],
            onPlayClick = { onPlayTrack(track, activeList) },
            onFavoriteClick = { onToggleFavorite(track) },
            onDownloadClick = if (selectedTab != LibraryTab.DOWNLOADS) {
              { onDownloadTrack(track) }
            } else {
              null
            },
            onDeleteDownloadClick = if (selectedTab == LibraryTab.DOWNLOADS) {
              { onDeleteDownload(track.id) }
            } else {
              null
            },
            modifier = Modifier.padding(horizontal = 16.dp),
          )
        }
      }
    }
  }
}
