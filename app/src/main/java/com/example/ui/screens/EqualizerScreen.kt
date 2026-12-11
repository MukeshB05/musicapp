package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EqBand
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun EqualizerScreen(
  state: EqualizerState,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectPreset: (EqualizerPreset) -> Unit,
  onUpdateBand: (Int, Float) -> Unit,
  onUpdateBassBoost: (Float) -> Unit,
  onUpdateVirtualizer: (Float) -> Unit,
  onReset: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 720.dp)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Studio Equalizer Header + Master Toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.equalizer_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.GraphicEq,
              contentDescription = null,
              tint = if (state.enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (state.isHardwareAttached) "Hardware AudioFX DSP Active" else stringResource(R.string.equalizer_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Switch(
          checked = state.enabled,
          onCheckedChange = onToggleEnabled,
          colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier.testTag("eq_master_switch"),
        )
      }

      // Live Frequency Response Curve Visualizer
      FrequencyResponseCurveCard(
        bands = state.bands,
        enabled = state.enabled,
        presetLabel = state.preset.label,
      )

      // Preset Chips Row (Flat, Bass Boost, Vocal, Acoustic, Electronic, Rock, Late Night)
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Sound Presets",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          FilledTonalButton(
            onClick = onReset,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("eq_reset_button"),
          ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.equalizer_reset), style = MaterialTheme.typography.labelLarge)
          }
        }

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM || state.preset == EqualizerPreset.CUSTOM }) { preset ->
            val selected = state.preset == preset
            FilterChip(
              selected = selected,
              onClick = { onSelectPreset(preset) },
              label = { Text(preset.label) },
              modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}"),
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }
      }

      // 5-Band Vertical Sliders Console
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 18.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          state.bands.forEach { band ->
            VerticalFrequencyBandSlider(
              band = band,
              enabled = state.enabled,
              onGainChange = { newGain -> onUpdateBand(band.index, newGain) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Bass Boost & Spatial Width Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DspBoostCard(
          title = stringResource(R.string.bass_boost_label),
          value = state.bassBoostStrength,
          enabled = state.enabled,
          icon = Icons.Filled.Speaker,
          accentColor = MaterialTheme.colorScheme.primary,
          onValueChange = onUpdateBassBoost,
          modifier = Modifier
            .weight(1f)
            .testTag("bass_boost_slider"),
        )

        DspBoostCard(
          title = stringResource(R.string.virtualizer_label),
          value = state.virtualizerStrength,
          enabled = state.enabled,
          icon = Icons.Filled.SurroundSound,
          accentColor = MaterialTheme.colorScheme.secondary,
          onValueChange = onUpdateVirtualizer,
          modifier = Modifier
            .weight(1f)
            .testTag("virtualizer_slider"),
        )
      }

      Spacer(Modifier.height(140.dp))
    }
  }
}

@Composable
private fun FrequencyResponseCurveCard(
  bands: List<EqBand>,
  enabled: Boolean,
  presetLabel: String,
) {
  val primaryColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  val secondaryColor = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "FREQUENCY CURVE",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = if (enabled) presetLabel else "Bypassed",
          style = MaterialTheme.typography.labelMedium,
          color = primaryColor,
        )
      }

      Spacer(Modifier.height(10.dp))

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp)
          .testTag("eq_frequency_curve_canvas"),
      ) {
        val padX = 16.dp.toPx()
        val padY = 14.dp.toPx()
        val w = (size.width - padX * 2f).coerceAtLeast(1f)
        val h = (size.height - padY * 2f).coerceAtLeast(1f)
        val midY = padY + h / 2f

        // Horizontal dB reference lines (+12, 0, -12)
        drawLine(
          color = gridColor,
          start = Offset(padX, padY),
          end = Offset(padX + w, padY),
          strokeWidth = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
        )
        drawLine(
          color = gridColor.copy(alpha = 0.9f),
          start = Offset(padX, midY),
          end = Offset(padX + w, midY),
          strokeWidth = 1.2.dp.toPx(),
        )
        drawLine(
          color = gridColor,
          start = Offset(padX, padY + h),
          end = Offset(padX + w, padY + h),
          strokeWidth = 1.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
        )

        if (bands.isNotEmpty()) {
          val points = bands.mapIndexed { idx, band ->
            val x = if (bands.size == 1) padX + w / 2f else padX + (idx.toFloat() / (bands.size - 1)) * w
            val normalized = if (enabled) (band.gainDb / 12f).coerceIn(-1f, 1f) else 0f
            val y = midY - normalized * (h / 2f)
            Offset(x, y)
          }

          val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
              val p0 = points[i]
              val p1 = points[i + 1]
              val cx = (p0.x + p1.x) / 2f
              cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
          }

          val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, padY + h)
            lineTo(points.first().x, padY + h)
            close()
          }

          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              colors = listOf(
                primaryColor.copy(alpha = 0.34f),
                secondaryColor.copy(alpha = 0.08f),
                Color.Transparent,
              ),
              startY = padY,
              endY = padY + h,
            ),
          )

          drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
          )

          points.forEach { pt ->
            drawCircle(
              color = primaryColor.copy(alpha = 0.25f),
              radius = 9.dp.toPx(),
              center = pt,
            )
            drawCircle(
              color = primaryColor,
              radius = 4.5.dp.toPx(),
              center = pt,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("+12 dB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("0 dB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("-12 dB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun VerticalFrequencyBandSlider(
  band: EqBand,
  enabled: Boolean,
  onGainChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  val trackBg = MaterialTheme.colorScheme.surfaceVariant
  val formattedGain = if (band.gainDb >= 0f) {
    String.format(Locale.US, "+%.1f", band.gainDb)
  } else {
    String.format(Locale.US, "%.1f", band.gainDb)
  }

  Column(
    modifier = modifier.padding(horizontal = 2.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "$formattedGain dB",
      style = MaterialTheme.typography.labelSmall,
      color = if (enabled && kotlin.math.abs(band.gainDb) > 0.2f) accent else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )

    var trackHeightPx = 1f
    Box(
      modifier = Modifier
        .width(48.dp)
        .height(176.dp)
        .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
        .pointerInput(enabled, band.index) {
          if (!enabled) return@pointerInput
          detectTapGestures { offset ->
            val frac = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
            val gain = ((frac * 24f) - 12f)
            val snapped = (gain * 2f).roundToInt() / 2f
            onGainChange(snapped)
          }
        }
        .pointerInput(enabled, band.index) {
          if (!enabled) return@pointerInput
          detectDragGestures { change, _ ->
            change.consume()
            val frac = 1f - (change.position.y / trackHeightPx).coerceIn(0f, 1f)
            val gain = ((frac * 24f) - 12f)
            val snapped = (gain * 2f).roundToInt() / 2f
            onGainChange(snapped)
          }
        }
        .testTag("eq_band_slider_${band.index}"),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val pad = 10.dp.toPx()
        val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
        val norm = ((band.gainDb + 12f) / 24f).coerceIn(0f, 1f)
        val thumbY = pad + (1f - norm) * usableH
        val zeroY = pad + usableH / 2f
        val trackW = 6.dp.toPx()

        // Background track
        drawRoundRect(
          color = trackBg,
          topLeft = Offset(cx - trackW / 2f, pad),
          size = Size(trackW, usableH),
          cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
        )

        // Active fill from 0 dB center line to thumb
        val topFill = minOf(zeroY, thumbY)
        val bottomFill = maxOf(zeroY, thumbY)
        drawRoundRect(
          color = accent,
          topLeft = Offset(cx - trackW / 2f, topFill),
          size = Size(trackW, (bottomFill - topFill).coerceAtLeast(2f)),
          cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
        )

        // Thumb halo & cap
        drawCircle(
          color = accent.copy(alpha = 0.25f),
          radius = 13.dp.toPx(),
          center = Offset(cx, thumbY),
        )
        drawCircle(
          color = accent,
          radius = 8.dp.toPx(),
          center = Offset(cx, thumbY),
        )
      }
    }

    Text(
      text = band.label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
    )
  }
}

@Composable
private fun DspBoostCard(
  title: String,
  value: Float,
  enabled: Boolean,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  accentColor: Color,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
          )
        }
        Text(
          text = "${(value * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelMedium,
          color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Slider(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        colors = SliderDefaults.colors(
          thumbColor = accentColor,
          activeTrackColor = accentColor,
          inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
      )
    }
  }
}
