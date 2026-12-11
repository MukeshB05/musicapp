package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EqualizerPreset
import com.example.model.LyricLine
import com.example.model.LyricsUiState
import com.example.model.RepeatMode
import com.example.model.SleepTimerOption
import com.example.ui.PlaybackUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDurationMs
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun NowPlayingScreen(
  playbackState: PlaybackUiState,
  lyricsState: LyricsUiState,
  activePreset: EqualizerPreset,
  isFavorite: Boolean,
  isDownloaded: Boolean,
  downloadProgress: Float?,
  onTogglePlayPause: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onCycleSpeed: () -> Unit,
  onSelectSleepTimer: (SleepTimerOption) -> Unit,
  onToggleFavorite: () -> Unit,
  onDownloadCurrent: () -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenQueue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val track = playbackState.currentTrack
  var showLyricsView by remember { mutableStateOf(false) }
  var showSleepMenu by remember { mutableStateOf(false) }
  var isDraggingSlider by remember { mutableStateOf(false) }
  var sliderOverrideMs by remember { mutableFloatStateOf(0f) }

  val durationMs = playbackState.durationMs.coerceAtLeast(1000L)
  val currentPosMs = if (isDraggingSlider) sliderOverrideMs.toLong() else playbackState.currentPositionMs.coerceIn(0L, durationMs)

  val activeLyricIndex by remember(lyricsState, currentPosMs) {
    derivedStateOf {
      val ready = lyricsState as? LyricsUiState.Ready ?: return@derivedStateOf -1
      val idx = ready.lines.indexOfLast { it.timestampMs <= currentPosMs + 250L }
      idx.coerceAtLeast(0)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.14f),
          ),
        ),
      ),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Utility Header: Audio Quality Badge + Cover/Lyrics Toggle + Sleep Timer
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = track?.audioQualityLabel ?: "Hi-Fi Audio",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }

        // Cover / Lyrics Switcher
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(modifier = Modifier.padding(3.dp)) {
            ModePill(
              label = "Cover",
              selected = !showLyricsView,
              onClick = { showLyricsView = false },
              modifier = Modifier.testTag("mode_cover_button"),
            )
            ModePill(
              label = "Lyrics",
              selected = showLyricsView,
              onClick = { showLyricsView = true },
              modifier = Modifier.testTag("mode_lyrics_button"),
            )
          }
        }

        Box {
          IconButton(
            onClick = { showSleepMenu = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("sleep_timer_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Bedtime,
              contentDescription = "Sleep timer",
              tint = if (playbackState.sleepTimerOption != SleepTimerOption.OFF) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          DropdownMenu(
            expanded = showSleepMenu,
            onDismissRequest = { showSleepMenu = false },
          ) {
            SleepTimerOption.entries.forEach { option ->
              DropdownMenuItem(
                text = {
                  val suffix = if (option == playbackState.sleepTimerOption && playbackState.sleepTimerRemainingSec > 0) {
                    " (${playbackState.sleepTimerRemainingSec / 60}m left)"
                  } else {
                    ""
                  }
                  Text("${option.label}$suffix")
                },
                onClick = {
                  showSleepMenu = false
                  onSelectSleepTimer(option)
                },
              )
            }
          }
        }
      }

      Spacer(Modifier.height(14.dp))

      // Middle Area: Artwork Cover OR Auto-Scrolling Synced Lyrics
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        if (!showLyricsView) {
          Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            val artScale by animateFloatAsState(
              targetValue = if (playbackState.isPlaying) 1f else 0.94f,
              animationSpec = spring(),
              label = "art_scale",
            )
            Box(
              modifier = Modifier
                .scale(artScale)
                .size(250.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(
                  1.5.dp,
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                  RoundedCornerShape(28.dp),
                ),
            ) {
              TrackArtwork(
                track = track,
                size = 250.dp,
                cornerRadius = 28.dp,
              )
            }

            Spacer(Modifier.height(16.dp))

            // Compact Auto-Updating Live Lyric Peek Card
            val currentLyricText = (lyricsState as? LyricsUiState.Ready)
              ?.lines
              ?.getOrNull(activeLyricIndex)
              ?.text
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { showLyricsView = true }
                .testTag("live_lyric_peek_card"),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Lyrics,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = when {
                    lyricsState is LyricsUiState.Loading -> "Loading synced lyrics…"
                    !currentLyricText.isNullOrBlank() -> currentLyricText
                    else -> "Tap to view lyrics"
                  },
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "LYRICS",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        } else {
          SyncedLyricsPanel(
            lyricsState = lyricsState,
            activeIndex = activeLyricIndex,
            onSeekToLine = { line -> onSeekTo(line.timestampMs) },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Track Info + Download MP3 + Favorite Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = track?.title ?: "Select a Track",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = listOfNotNull(
              track?.artist?.takeIf { it.isNotBlank() },
              track?.album?.takeIf { it.isNotBlank() },
            ).joinToString(" • ").ifBlank { "Resonance Player" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (track != null && !track.isBundled && !track.isLocal && !track.streamUrl.isNullOrBlank()) {
          IconButton(
            onClick = onDownloadCurrent,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("now_playing_download_button"),
          ) {
            when {
              downloadProgress != null -> {
                CircularProgressIndicator(
                  progress = { downloadProgress },
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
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
                  tint = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("now_playing_favorite_button"),
        ) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(R.string.action_favorite),
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // Scrubber & Timestamps
      Slider(
        value = currentPosMs.toFloat(),
        onValueChange = {
          isDraggingSlider = true
          sliderOverrideMs = it
        },
        onValueChangeFinished = {
          isDraggingSlider = false
          onSeekTo(sliderOverrideMs.toLong())
        },
        valueRange = 0f..durationMs.toFloat(),
        colors = SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
          inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("now_playing_seek_slider"),
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = formatDurationMs(currentPosMs),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = formatDurationMs(durationMs),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(Modifier.height(6.dp))

      // Transport Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onToggleShuffle,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("shuffle_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Shuffle,
            contentDescription = stringResource(R.string.action_shuffle),
            tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onPrevious,
          modifier = Modifier
            .size(52.dp)
            .testTag("previous_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = stringResource(R.string.action_previous),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(34.dp),
          )
        }

        FilledIconButton(
          onClick = onTogglePlayPause,
          modifier = Modifier
            .size(68.dp)
            .testTag("play_pause_button"),
          shape = CircleShape,
          colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        ) {
          if (playbackState.isBuffering) {
            CircularProgressIndicator(
              modifier = Modifier.size(26.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.5.dp,
            )
          } else {
            Icon(
              imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (playbackState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play),
              modifier = Modifier.size(36.dp),
            )
          }
        }

        IconButton(
          onClick = onNext,
          modifier = Modifier
            .size(52.dp)
            .testTag("next_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = stringResource(R.string.action_next),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(34.dp),
          )
        }

        IconButton(
          onClick = onCycleRepeat,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("repeat_button"),
        ) {
          val repeatIcon = if (playbackState.repeatMode == RepeatMode.ONE) {
            Icons.Filled.RepeatOne
          } else {
            Icons.Filled.Repeat
          }
          Icon(
            imageVector = repeatIcon,
            contentDescription = stringResource(R.string.action_repeat),
            tint = if (playbackState.repeatMode != RepeatMode.OFF) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Quick Action Pills: Equalizer, Speed, Queue
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onOpenEqualizer,
          modifier = Modifier
            .weight(1.25f)
            .testTag("open_equalizer_pill"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
          Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = "EQ: ${activePreset.label}",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        FilledTonalButton(
          onClick = onCycleSpeed,
          modifier = Modifier
            .weight(0.85f)
            .testTag("playback_speed_pill"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        ) {
          Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = String.format(Locale.US, "%.2gx", playbackState.playbackSpeed),
            style = MaterialTheme.typography.labelMedium,
          )
        }

        FilledTonalButton(
          onClick = onOpenQueue,
          modifier = Modifier
            .weight(0.9f)
            .testTag("open_queue_pill"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        ) {
          Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text = "${playbackState.queue.size}",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun ModePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SyncedLyricsPanel(
  lyricsState: LyricsUiState,
  activeIndex: Int,
  onSeekToLine: (LyricLine) -> Unit,
) {
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  var autoScrollEnabled by remember { mutableStateOf(true) }

  // Detect manual user scroll so they can browse lyrics freely, then re-enable with 1 tap
  LaunchedEffect(listState.isScrollInProgress) {
    if (listState.isScrollInProgress) {
      autoScrollEnabled = false
    }
  }

  // Smooth Automatic Scrolling keeping the active lyric centered
  LaunchedEffect(activeIndex, autoScrollEnabled, lyricsState) {
    if (autoScrollEnabled && lyricsState is LyricsUiState.Ready && activeIndex in lyricsState.lines.indices) {
      val viewportItems = listState.layoutInfo.visibleItemsInfo.size.coerceAtLeast(3)
      val target = (activeIndex - viewportItems / 3).coerceAtLeast(0)
      listState.animateScrollToItem(target)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clip(RoundedCornerShape(24.dp))
      .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
    contentAlignment = Alignment.Center,
  ) {
    when (lyricsState) {
      LyricsUiState.Idle, LyricsUiState.Loading -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          Text(
            text = "Fetching synced lyrics…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      is LyricsUiState.Unavailable -> {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Lyrics,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
          )
          Text(
            text = lyricsState.message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }
      }

      is LyricsUiState.Ready -> {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxSize()
            .testTag("synced_lyrics_list"),
          contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          itemsIndexed(lyricsState.lines, key = { idx, l -> "lyric_${idx}_${l.timestampMs}" }) { index, line ->
            val isCurrent = index == activeIndex
            val isPast = index < activeIndex
            val textColor = when {
              isCurrent -> MaterialTheme.colorScheme.primary
              isPast -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
              else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f)
            }
            Text(
              text = line.text,
              style = if (isCurrent) {
                MaterialTheme.typography.titleLarge.copy(
                  fontSize = 21.sp,
                  lineHeight = 28.sp,
                  fontWeight = FontWeight.Bold,
                )
              } else {
                MaterialTheme.typography.titleMedium.copy(
                  fontSize = 17.sp,
                  lineHeight = 24.sp,
                )
              },
              color = textColor,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  autoScrollEnabled = true
                  onSeekToLine(line)
                }
                .padding(vertical = 4.dp)
                .testTag("lyric_line_$index"),
            )
          }

          if (!lyricsState.copyright.isNullOrBlank()) {
            item {
              Text(
                text = lyricsState.copyright,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
              )
            }
          }
        }

        // Auto-Scroll Badge / Resume Pill
        AnimatedVisibility(
          visible = !autoScrollEnabled,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 14.dp),
        ) {
          FilledTonalButton(
            onClick = {
              autoScrollEnabled = true
              scope.launch {
                val target = (activeIndex - 2).coerceAtLeast(0)
                listState.animateScrollToItem(target)
              }
            },
            modifier = Modifier.testTag("resume_auto_scroll_button"),
          ) {
            Icon(Icons.Filled.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Resume Auto-Scroll")
          }
        }
      }
    }
  }
}
