package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.cleaner.ArtifactCategory
import com.example.cleaner.CleanReport
import com.example.cleaner.CleanerPhase
import com.example.cleaner.SnyXCleanerEngine
import com.example.cleaner.TempArtifact
import com.example.ui.theme.CardCyberBorder
import com.example.ui.theme.DeepVioletSurface
import com.example.ui.theme.ElevatedCyberSurface
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NeonPowerCoreButton(
  phase: CleanerPhase,
  totalJunkBytes: Long,
  progress: Float,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  coreSize: Dp = 224.dp,
) {
  val haptic = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressScale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.93f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
      label = "core_press_scale",
    )

  val primaryNeon by
    animateColorAsState(
      targetValue =
        when (phase) {
          CleanerPhase.IDLE -> NeonCyan
          CleanerPhase.SCANNING -> NeonViolet
          CleanerPhase.CLEANING -> NeonMagenta
          CleanerPhase.CLEANED -> NeonLime
        },
      animationSpec = tween(320),
      label = "core_primary_neon",
    )

  val secondaryNeon by
    animateColorAsState(
      targetValue =
        when (phase) {
          CleanerPhase.IDLE -> NeonViolet
          CleanerPhase.SCANNING -> NeonCyan
          CleanerPhase.CLEANING -> NeonCyan
          CleanerPhase.CLEANED -> NeonCyan
        },
      animationSpec = tween(320),
      label = "core_secondary_neon",
    )

  val infiniteTransition = rememberInfiniteTransition(label = "core_rings")
  val outerRotation by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation =
            tween(
              durationMillis = if (phase == CleanerPhase.CLEANING) 1400 else 9000,
              easing = LinearEasing,
            ),
          repeatMode = RepeatMode.Restart,
        ),
      label = "outer_rotation",
    )
  val innerRotation by
    infiniteTransition.animateFloat(
      initialValue = 360f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation =
            tween(
              durationMillis = if (phase == CleanerPhase.CLEANING) 1100 else 6500,
              easing = LinearEasing,
            ),
          repeatMode = RepeatMode.Restart,
        ),
      label = "inner_rotation",
    )
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.35f,
      targetValue = 0.85f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulse_alpha",
    )

  val animatedSweep by
    animateFloatAsState(
      targetValue =
        when (phase) {
          CleanerPhase.IDLE -> 1f
          CleanerPhase.SCANNING, CleanerPhase.CLEANING -> progress.coerceIn(0.08f, 1f)
          CleanerPhase.CLEANED -> 1f
        },
      animationSpec = tween(250),
      label = "sweep_progress",
    )

  val cdText = stringResource(R.string.cd_clean_core_button)

  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .size(coreSize)
        .scale(pressScale)
        .semantics { contentDescription = cdText },
  ) {
    // Multi-layered Neon HUD Canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Outer radial neon aura
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                primaryNeon.copy(alpha = 0.38f * pulseAlpha),
                secondaryNeon.copy(alpha = 0.16f * pulseAlpha),
                Color.Transparent,
              ),
            center = center,
            radius = radius,
          ),
        radius = radius,
        center = center,
      )

      // Rotating segmented outer HUD ring
      rotate(degrees = outerRotation, pivot = center) {
        val ringRadius = radius * 0.89f
        drawCircle(
          color = primaryNeon.copy(alpha = 0.72f),
          radius = ringRadius,
          center = center,
          style =
            Stroke(
              width = 2.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(26f, 14f, 8f, 14f), 0f),
              cap = StrokeCap.Round,
            ),
        )
      }

      // Counter-rotating inner tactical ring
      rotate(degrees = innerRotation, pivot = center) {
        val innerRingRadius = radius * 0.79f
        drawCircle(
          color = secondaryNeon.copy(alpha = 0.55f),
          radius = innerRingRadius,
          center = center,
          style =
            Stroke(
              width = 1.5.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 18f), 0f),
            ),
        )
      }

      // Active Progress Arc
      val arcInset = radius * 0.14f
      val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
      drawArc(
        brush = Brush.sweepGradient(listOf(primaryNeon, secondaryNeon, primaryNeon)),
        startAngle = -90f,
        sweepAngle = 360f * animatedSweep,
        useCenter = false,
        topLeft = Offset(arcInset, arcInset),
        size = arcSize,
        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    // Core Tappable Neon Button
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier
          .size(coreSize * 0.68f)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              colors =
                listOf(
                  ElevatedCyberSurface.copy(alpha = 0.96f),
                  VoidObsidian.copy(alpha = 0.98f),
                )
            )
          )
          .border(
            width = 2.dp,
            brush = Brush.linearGradient(listOf(primaryNeon, secondaryNeon)),
            shape = CircleShape,
          )
          .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = primaryNeon),
            role = Role.Button,
            enabled = phase != CleanerPhase.CLEANING,
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onClick()
            },
          )
          .testTag("one_tap_clean_button"),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(12.dp),
      ) {
        Icon(
          imageVector =
            when (phase) {
              CleanerPhase.CLEANED -> Icons.Rounded.CheckCircle
              CleanerPhase.CLEANING -> Icons.Rounded.Bolt
              else -> Icons.Rounded.CleaningServices
            },
          contentDescription = null,
          tint = primaryNeon,
          modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text =
            when (phase) {
              CleanerPhase.CLEANED -> stringResource(R.string.system_optimal)
              CleanerPhase.CLEANING -> stringResource(R.string.purging_now)
              CleanerPhase.SCANNING -> stringResource(R.string.scanning_now)
              CleanerPhase.IDLE -> SnyXCleanerEngine.formatBytes(totalJunkBytes)
            },
          style =
            if (phase == CleanerPhase.IDLE) {
              MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp)
            } else {
              MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp)
            },
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier =
            Modifier
              .clip(CutCornerShape(6.dp))
              .background(primaryNeon.copy(alpha = 0.18f))
              .border(1.dp, primaryNeon.copy(alpha = 0.7f), CutCornerShape(6.dp))
              .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
          Text(
            text =
              when (phase) {
                CleanerPhase.IDLE -> stringResource(R.string.tap_to_clean)
                CleanerPhase.SCANNING -> "${(progress * 100).toInt()}%"
                CleanerPhase.CLEANING -> "${(progress * 100).toInt()}%"
                CleanerPhase.CLEANED -> stringResource(R.string.tap_to_clean)
              },
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = primaryNeon,
          )
        }
      }
    }
  }
}

@Composable
fun GamingNeonButton(
  label: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  enabled: Boolean = true,
  testTag: String = "",
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.96f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "neon_btn_scale",
    )
  val shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp)

  Box(
    modifier =
      modifier
        .scale(scale)
        .minimumInteractiveComponentSize()
        .clip(shape)
        .background(
          Brush.linearGradient(
            colors =
              listOf(
                accentColor.copy(alpha = if (enabled) 0.22f else 0.08f),
                ElevatedCyberSurface.copy(alpha = 0.88f),
              )
          )
        )
        .border(
          width = 1.5.dp,
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  accentColor.copy(alpha = if (enabled) 0.95f else 0.35f),
                  NeonViolet.copy(alpha = if (enabled) 0.65f else 0.25f),
                )
            ),
          shape = shape,
        )
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(color = accentColor),
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        )
        .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        .padding(horizontal = 14.dp, vertical = 12.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Start,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier
            .size(34.dp)
            .clip(CutCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.18f))
            .border(1.dp, accentColor.copy(alpha = 0.6f), CutCornerShape(6.dp)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(19.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun TelemetryHudCard(
  title: String,
  primaryMetric: String,
  secondaryMetric: String,
  fraction: Float,
  accentColor: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  val animatedFraction by
    animateFloatAsState(
      targetValue = fraction.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
      label = "telemetry_bar",
    )
  val shape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)

  Surface(
    shape = shape,
    color = DeepVioletSurface.copy(alpha = 0.82f),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = TextSecondary,
          )
        }
        Text(
          text = "${(animatedFraction * 100).toInt()}%",
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
          color = accentColor,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = primaryMetric,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = TextPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = secondaryMetric,
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CutCornerShape(3.dp))
            .background(CardCyberBorder.copy(alpha = 0.65f))
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth(animatedFraction)
              .height(6.dp)
              .background(
                Brush.horizontalGradient(listOf(accentColor, NeonViolet))
              )
        )
      }
    }
  }
}

@Composable
fun ArtifactRowItem(
  artifact: TempArtifact,
  modifier: Modifier = Modifier,
) {
  val badgeColor =
    when (artifact.category) {
      ArtifactCategory.APP_CACHE -> NeonCyan
      ArtifactCategory.CODE_CACHE -> NeonViolet
      ArtifactCategory.EXTERNAL_CACHE -> NeonMagenta
      ArtifactCategory.TEMP_FILES -> NeonAmber
      ArtifactCategory.LOG_FILES -> NeonAmber
      ArtifactCategory.EMPTY_DIRS -> TextSecondary
      ArtifactCategory.SAF_TEMP_FILES -> NeonLime
    }

  Surface(
    shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
    color = DeepVioletSurface.copy(alpha = 0.78f),
    border = BorderStroke(1.dp, CardCyberBorder.copy(alpha = 0.8f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier
            .size(34.dp)
            .clip(CutCornerShape(6.dp))
            .background(badgeColor.copy(alpha = 0.14f))
            .border(1.dp, badgeColor.copy(alpha = 0.45f), CutCornerShape(6.dp)),
      ) {
        Icon(
          imageVector =
            if (artifact.category == ArtifactCategory.EMPTY_DIRS) {
              Icons.Rounded.FolderDelete
            } else {
              Icons.Rounded.DeleteSweep
            },
          contentDescription = null,
          tint = badgeColor,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = artifact.name,
          style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${artifact.category.label} • ${artifact.pathLabel}",
          style = MaterialTheme.typography.labelSmall,
          color = TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = SnyXCleanerEngine.formatBytes(artifact.sizeBytes),
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
        color = badgeColor,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurgeHistorySheet(
  lifetimeFreed: Long,
  purgeCount: Int,
  reports: List<CleanReport>,
  onClearHistory: () -> Unit,
  onDismiss: () -> Unit,
) {
  val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = DeepVioletSurface,
    contentColor = TextPrimary,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.history_sheet_title),
          style = MaterialTheme.typography.titleLarge,
          color = NeonCyan,
        )
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_close_sheet),
            tint = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          shape = CutCornerShape(10.dp),
          color = ElevatedCyberSurface,
          border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = stringResource(R.string.freed_total_label),
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = SnyXCleanerEngine.formatBytes(lifetimeFreed),
              style = MaterialTheme.typography.titleLarge,
              color = NeonCyan,
            )
          }
        }
        Surface(
          shape = CutCornerShape(10.dp),
          color = ElevatedCyberSurface,
          border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
          modifier = Modifier.weight(1f),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = stringResource(R.string.cleans_count_label),
              style = MaterialTheme.typography.labelSmall,
              color = TextMuted,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = purgeCount.toString(),
              style = MaterialTheme.typography.titleLarge,
              color = NeonMagenta,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = CardCyberBorder)
      Spacer(modifier = Modifier.height(10.dp))

      if (reports.isEmpty()) {
        Text(
          text = "No purge runs logged yet. Tap CLEAN ALL to execute your first system purge.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        )
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.height(260.dp),
        ) {
          items(reports) { report ->
            Surface(
              shape = CutCornerShape(8.dp),
              color = ElevatedCyberSurface.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, CardCyberBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(12.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = report.summary,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = dateFormatter.format(Date(report.timestampMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "+${SnyXCleanerEngine.formatBytes(report.bytesFreed)}",
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = NeonLime,
                )
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
          TextButton(onClick = onClearHistory) {
            Text(text = "CLEAR LOG", color = NeonMagenta)
          }
        }
      }
    }
  }
}

@Composable
fun StorageAndRamStrip(
  ramUsedText: String,
  ramSubText: String,
  ramFraction: Float,
  storageUsedText: String,
  storageSubText: String,
  storageFraction: Float,
  modifier: Modifier = Modifier,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    TelemetryHudCard(
      title = stringResource(R.string.ram_label),
      primaryMetric = ramUsedText,
      secondaryMetric = ramSubText,
      fraction = ramFraction,
      accentColor = NeonCyan,
      icon = Icons.Rounded.Memory,
      modifier = Modifier.weight(1f),
    )
    TelemetryHudCard(
      title = stringResource(R.string.storage_label),
      primaryMetric = storageUsedText,
      secondaryMetric = storageSubText,
      fraction = storageFraction,
      accentColor = NeonMagenta,
      icon = Icons.Rounded.SdStorage,
      modifier = Modifier.weight(1f),
    )
  }
}
