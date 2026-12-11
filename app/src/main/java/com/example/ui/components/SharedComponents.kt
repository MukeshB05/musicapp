package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.CollectionDetail
import com.example.model.Track
import java.util.Locale

fun formatDurationSeconds(seconds: Int): String {
  val safe = seconds.coerceAtLeast(0)
  val m = safe / 60
  val s = safe % 60
  return String.format(Locale.US, "%d:%02d", m, s)
}

fun formatDurationMs(ms: Long): String = formatDurationSeconds((ms / 1000L).toInt())

@Composable
fun TrackArtwork(
  track: Track?,
  modifier: Modifier = Modifier,
  size: Dp = 52.dp,
  cornerRadius: Dp = 12.dp,
) {
  ArtworkBox(
    artworkUrl = track?.artworkUrl,
    localResId = track?.localArtworkResId,
    contentDescription = track?.title ?: "Track artwork",
    modifier = modifier.size(size),
    cornerRadius = cornerRadius,
  )
}

@Composable
fun ArtworkBox(
  artworkUrl: String?,
  localResId: Int? = null,
  contentDescription: String,
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 14.dp,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .clip(shape)
      .background(
        Brush.linearGradient(
          colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          )
        )
      ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Filled.MusicNote,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
      modifier = Modifier.size(24.dp),
    )
    if (localResId != null) {
      Image(
        painter = painterResource(id = localResId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else if (!artworkUrl.isNullOrBlank()) {
      AsyncImage(
        model = artworkUrl,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
fun AnimatedEqualizerBars(
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
  barColor: Color = MaterialTheme.colorScheme.primary,
) {
  val transition = rememberInfiniteTransition(label = "eq_bars")
  val p1 by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
    label = "b1",
  )
  val p2 by transition.animateFloat(
    initialValue = 0.9f,
    targetValue = 0.3f,
    animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
    label = "b2",
  )
  val p3 by transition.animateFloat(
    initialValue = 0.4f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(480, easing = LinearEasing), RepeatMode.Reverse),
    label = "b3",
  )

  Canvas(modifier = modifier.size(18.dp)) {
    val barWidth = size.width / 4.2f
    val gap = barWidth * 0.6f
    val heights = if (isPlaying) listOf(p1, p2, p3) else listOf(0.35f, 0.65f, 0.45f)
    heights.forEachIndexed { idx, frac ->
      val h = size.height * frac
      val x = idx * (barWidth + gap)
      drawRoundRect(
        color = barColor,
        topLeft = Offset(x, size.height - h),
        size = Size(barWidth, h),
        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
      )
    }
  }
}

@Composable
fun TrackListRow(
  track: Track,
  isCurrent: Boolean,
  isPlaying: Boolean,
  isFavorite: Boolean,
  isDownloaded: Boolean,
  downloadProgress: Float?,
  onPlayClick: () -> Unit,
  onFavoriteClick: () -> Unit,
  onDownloadClick: (() -> Unit)? = null,
  onDeleteDownloadClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val containerColor = if (isCurrent) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
  } else {
    MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
  }
  val borderColor = if (isCurrent) {
    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .border(1.dp, borderColor, RoundedCornerShape(16.dp))
      .clickable(onClick = onPlayClick)
      .testTag("track_row_${track.id}"),
    color = containerColor,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        TrackArtwork(track = track, size = 54.dp, cornerRadius = 12.dp)
        if (isCurrent) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color.Black.copy(alpha = 0.52f)),
            contentAlignment = Alignment.Center,
          ) {
            AnimatedEqualizerBars(isPlaying = isPlaying)
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
          ),
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = track.artist,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formatDurationSeconds(track.durationSec),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (track.year.isNotBlank()) {
            Text(
              text = "• ${track.year}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (track.language.isNotBlank()) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
              Text(
                text = track.language,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }
      }

      if (onDeleteDownloadClick != null) {
        IconButton(
          onClick = onDeleteDownloadClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("delete_download_${track.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete download",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (onDownloadClick != null && !track.isBundled && !track.isLocal && !track.streamUrl.isNullOrBlank()) {
        IconButton(
          onClick = onDownloadClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("download_track_${track.id}"),
        ) {
          when {
            downloadProgress != null -> {
              CircularProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            isDownloaded -> {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Downloaded offline",
                tint = MaterialTheme.colorScheme.tertiary,
              )
            }
            else -> {
              Icon(
                imageVector = Icons.Filled.Download,
                contentDescription = "Download MP3",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      IconButton(
        onClick = onFavoriteClick,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("favorite_track_${track.id}"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription = "Toggle favorite",
          tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun MiniPlayerBar(
  track: Track,
  isPlaying: Boolean,
  progress: Float,
  onClick: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onOpenEqualizer: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .clip(RoundedCornerShape(18.dp))
      .border(
        1.dp,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        RoundedCornerShape(18.dp),
      )
      .clickable(onClick = onClick)
      .testTag("mini_player_bar"),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 6.dp,
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TrackArtwork(track = track, size = 44.dp, cornerRadius = 10.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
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
        }
        IconButton(
          onClick = onOpenEqualizer,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("mini_player_eq_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = "Open equalizer",
            tint = MaterialTheme.colorScheme.secondary,
          )
        }
        IconButton(
          onClick = onPlayPause,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("mini_player_play_pause"),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onNext,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("mini_player_next"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = "Next track",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier
          .fillMaxWidth()
          .height(2.5.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailSheet(
  detail: CollectionDetail,
  isLoading: Boolean,
  currentTrackId: String?,
  isPlaying: Boolean,
  favoriteIds: Set<String>,
  downloadedIds: Set<String>,
  downloadProgress: Map<String, Float>,
  onDismiss: () -> Unit,
  onPlayTrack: (Track, List<Track>) -> Unit,
  onPlayAll: (List<Track>) -> Unit,
  onDownloadAll: (List<Track>) -> Unit,
  onDownloadTrack: (Track) -> Unit,
  onToggleFavorite: (Track) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ArtworkBox(
          artworkUrl = detail.artworkUrl,
          contentDescription = detail.title,
          modifier = Modifier.size(84.dp),
          cornerRadius = 16.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = detail.type.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = detail.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = detail.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (detail.extraInfo.isNotBlank()) {
            Text(
              text = detail.extraInfo,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { onPlayAll(detail.songs) },
          enabled = detail.songs.isNotEmpty(),
          modifier = Modifier
            .weight(1f)
            .testTag("collection_play_all_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Play All")
        }

        FilledTonalButton(
          onClick = { onDownloadAll(detail.songs) },
          enabled = detail.songs.isNotEmpty(),
          modifier = Modifier
            .weight(1f)
            .testTag("collection_download_all_button"),
        ) {
          Icon(Icons.Filled.Download, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Download All")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (isLoading && detail.songs.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(200.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(360.dp),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          itemsIndexed(detail.songs, key = { idx, t -> "${t.id}_$idx" }) { _, track ->
            TrackListRow(
              track = track,
              isCurrent = track.id == currentTrackId,
              isPlaying = isPlaying && track.id == currentTrackId,
              isFavorite = favoriteIds.contains(track.id),
              isDownloaded = downloadedIds.contains(track.id),
              downloadProgress = downloadProgress[track.id],
              onPlayClick = { onPlayTrack(track, detail.songs) },
              onFavoriteClick = { onToggleFavorite(track) },
              onDownloadClick = { onDownloadTrack(track) },
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
  queue: List<Track>,
  currentIndex: Int,
  isPlaying: Boolean,
  onDismiss: () -> Unit,
  onSelectIndex: (Int) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Up Next Queue",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${queue.size} tracks",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(380.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(queue, key = { idx, item -> "${item.id}_q_$idx" }) { index, track ->
          val active = index == currentIndex
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSelectIndex(index) }
              .testTag("queue_item_$index"),
            color = if (active) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (active) {
                AnimatedEqualizerBars(isPlaying = isPlaying)
              } else {
                Text(
                  text = "${index + 1}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.width(18.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
              TrackArtwork(track = track, size = 44.dp, cornerRadius = 10.dp)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = track.title,
                  style = MaterialTheme.typography.titleSmall,
                  color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
              Text(
                text = formatDurationSeconds(track.durationSec),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
