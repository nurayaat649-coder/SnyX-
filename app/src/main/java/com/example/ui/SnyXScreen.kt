package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.cleaner.CleanerPhase
import com.example.cleaner.SnyXCleanerEngine
import com.example.cleaner.SnyXUiState
import com.example.ui.components.ArtifactRowItem
import com.example.ui.components.GamingNeonButton
import com.example.ui.components.NeonPowerCoreButton
import com.example.ui.components.PurgeHistorySheet
import com.example.ui.components.StorageAndRamStrip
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
import java.util.Locale

@Composable
fun SnyXScreen(viewModel: SnyXViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showHistorySheet by rememberSaveable { mutableStateOf(false) }

  val folderPickerLauncher =
    rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocumentTree()) { uri ->
      viewModel.onFolderLinked(uri)
    }

  LaunchedEffect(uiState.statusToast) {
    val msg = uiState.statusToast
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.dismissToast()
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
    // Full-bleed user-supplied dark violet gaming artwork background
    Image(
      painter = painterResource(id = R.drawable.snyx_gaming_bg),
      contentDescription = stringResource(R.string.cd_gaming_bg),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Cyber vignette scrim for crisp neon HUD legibility
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  VoidObsidian.copy(alpha = 0.72f),
                  DeepVioletSurface.copy(alpha = 0.62f),
                  VoidObsidian.copy(alpha = 0.88f),
                  VoidObsidian.copy(alpha = 0.96f),
                )
            )
          )
    )

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp),
        ) { data ->
          Snackbar(
            containerColor = ElevatedCyberSurface,
            contentColor = NeonCyan,
            shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
            modifier =
              Modifier.border(
                1.dp,
                Brush.linearGradient(listOf(NeonCyan, NeonMagenta)),
                CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
              ),
          ) {
            Text(
              text = data.visuals.message,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            )
          }
        }
      },
    ) { innerPadding ->
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .statusBarsPadding()
      ) {
        SnyXTopHudBar(
          uiState = uiState,
          onOpenHistory = { showHistorySheet = true },
          onRescan = { viewModel.refreshScan() },
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val isWideLayout = maxWidth >= 660.dp

          if (isWideLayout) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(18.dp),
              modifier =
                Modifier
                  .fillMaxSize()
                  .navigationBarsPadding()
                  .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.weight(0.95f).fillMaxHeight(),
              ) {
                HeroPurgeSection(
                  uiState = uiState,
                  onOneTapClean = { viewModel.onOneTapClean() },
                  coreSize = 216.dp,
                )
                NeonActionGrid(
                  isBusy =
                    uiState.phase == CleanerPhase.CLEANING ||
                      uiState.phase == CleanerPhase.SCANNING,
                  onBoostRam = { viewModel.onBoostRam() },
                  onOpenOsCache = {
                    val intent = SnyXCleanerEngine.createSystemCacheIntent(context)
                    runCatching { context.startActivity(intent) }
                  },
                  onLinkFolder = { folderPickerLauncher.launch(null) },
                  onRescan = { viewModel.refreshScan() },
                )
              }

              LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1.05f).fillMaxHeight(),
              ) {
                item { TelemetrySection(uiState = uiState) }
                if (uiState.linkedFolders.isNotEmpty()) {
                  item {
                    LinkedFoldersStrip(
                      uiState = uiState,
                      onRemoveFolder = { viewModel.onRemoveLinkedFolder(it) },
                    )
                  }
                }
                item { SectionHeader(uiState = uiState) }
                if (uiState.artifacts.isEmpty()) {
                  item { EmptyArtifactsCard() }
                } else {
                  items(uiState.artifacts.take(40), key = { it.id }) { artifact ->
                    ArtifactRowItem(artifact = artifact)
                  }
                }
              }
            }
          } else {
            LazyColumn(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
              modifier =
                Modifier
                  .fillMaxSize()
                  .navigationBarsPadding(),
            ) {
              item {
                HeroPurgeSection(
                  uiState = uiState,
                  onOneTapClean = { viewModel.onOneTapClean() },
                  coreSize = 228.dp,
                  modifier = Modifier.widthIn(max = 560.dp),
                )
              }

              item {
                NeonActionGrid(
                  isBusy =
                    uiState.phase == CleanerPhase.CLEANING ||
                      uiState.phase == CleanerPhase.SCANNING,
                  onBoostRam = { viewModel.onBoostRam() },
                  onOpenOsCache = {
                    val intent = SnyXCleanerEngine.createSystemCacheIntent(context)
                    runCatching { context.startActivity(intent) }
                  },
                  onLinkFolder = { folderPickerLauncher.launch(null) },
                  onRescan = { viewModel.refreshScan() },
                  modifier = Modifier.widthIn(max = 560.dp),
                )
              }

              item {
                TelemetrySection(
                  uiState = uiState,
                  modifier = Modifier.widthIn(max = 560.dp),
                )
              }

              if (uiState.linkedFolders.isNotEmpty()) {
                item {
                  LinkedFoldersStrip(
                    uiState = uiState,
                    onRemoveFolder = { viewModel.onRemoveLinkedFolder(it) },
                    modifier = Modifier.widthIn(max = 560.dp),
                  )
                }
              }

              item {
                SectionHeader(
                  uiState = uiState,
                  modifier = Modifier.widthIn(max = 560.dp),
                )
              }

              if (uiState.artifacts.isEmpty()) {
                item {
                  EmptyArtifactsCard(modifier = Modifier.widthIn(max = 560.dp))
                }
              } else {
                items(uiState.artifacts.take(40), key = { it.id }) { artifact ->
                  ArtifactRowItem(
                    artifact = artifact,
                    modifier = Modifier.widthIn(max = 560.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    if (showHistorySheet) {
      PurgeHistorySheet(
        lifetimeFreed = uiState.lifetimeBytesFreed,
        purgeCount = uiState.lifetimePurgeCount,
        reports = uiState.recentReports,
        onClearHistory = { viewModel.onClearHistory() },
        onDismiss = { showHistorySheet = false },
      )
    }
  }
}

@Composable
private fun SnyXTopHudBar(
  uiState: SnyXUiState,
  onOpenHistory: () -> Unit,
  onRescan: () -> Unit,
) {
  val statusColor =
    when (uiState.phase) {
      CleanerPhase.IDLE -> NeonCyan
      CleanerPhase.SCANNING -> NeonViolet
      CleanerPhase.CLEANING -> NeonMagenta
      CleanerPhase.CLEANED -> NeonLime
    }
  val statusText =
    when (uiState.phase) {
      CleanerPhase.IDLE -> stringResource(R.string.status_ready)
      CleanerPhase.SCANNING -> stringResource(R.string.status_scanning)
      CleanerPhase.CLEANING -> stringResource(R.string.status_cleaning)
      CleanerPhase.CLEANED -> stringResource(R.string.status_cleaned)
    }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier
            .size(38.dp)
            .clip(CutCornerShape(8.dp))
            .background(
              Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.25f), NeonViolet.copy(alpha = 0.35f)))
            )
            .border(1.5.dp, NeonCyan, CutCornerShape(8.dp)),
      ) {
        Icon(
          imageVector = Icons.Rounded.Bolt,
          contentDescription = null,
          tint = NeonCyan,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(
          text = stringResource(R.string.brand_name),
          style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp),
          color = TextPrimary,
        )
        Text(
          text = stringResource(R.string.brand_subtitle),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.6.sp),
          color = NeonCyan,
        )
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier
            .clip(CutCornerShape(6.dp))
            .background(statusColor.copy(alpha = 0.16f))
            .border(1.dp, statusColor.copy(alpha = 0.75f), CutCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
      ) {
        Text(
          text = statusText,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.sp),
          color = statusColor,
        )
      }
      Spacer(modifier = Modifier.width(6.dp))
      IconButton(
        onClick = onRescan,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("top_rescan_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.cd_rescan_button),
          tint = NeonCyan,
        )
      }
      IconButton(
        onClick = onOpenHistory,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("history_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = stringResource(R.string.cd_history_button),
          tint = NeonMagenta,
        )
      }
    }
  }
}

@Composable
private fun HeroPurgeSection(
  uiState: SnyXUiState,
  onOneTapClean: () -> Unit,
  coreSize: androidx.compose.ui.unit.Dp,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
  ) {
    NeonPowerCoreButton(
      phase = uiState.phase,
      totalJunkBytes = uiState.totalJunkBytes,
      progress = uiState.scanProgress,
      onClick = onOneTapClean,
      coreSize = coreSize,
    )
    Spacer(modifier = Modifier.height(10.dp))

    AnimatedVisibility(
      visible = uiState.activeStepLabel.isNotBlank() || uiState.lastCleanReport != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      val bannerColor =
        when (uiState.phase) {
          CleanerPhase.CLEANED -> NeonLime
          CleanerPhase.CLEANING -> NeonMagenta
          else -> NeonCyan
        }
      Surface(
        shape = CutCornerShape(8.dp),
        color = DeepVioletSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.55f)),
      ) {
        Text(
          text =
            uiState.activeStepLabel.ifBlank {
              uiState.lastCleanReport?.summary.orEmpty()
            },
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = bannerColor,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
      }
    }
  }
}

@Composable
private fun NeonActionGrid(
  isBusy: Boolean,
  onBoostRam: () -> Unit,
  onOpenOsCache: () -> Unit,
  onLinkFolder: () -> Unit,
  onRescan: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      GamingNeonButton(
        label = stringResource(R.string.action_ram_boost),
        subtitle = "FREE MEMORY",
        icon = Icons.Rounded.RocketLaunch,
        accentColor = NeonCyan,
        enabled = !isBusy,
        onClick = onBoostRam,
        testTag = "ram_boost_button",
        modifier = Modifier.weight(1f),
      )
      GamingNeonButton(
        label = stringResource(R.string.action_system_cache),
        subtitle = "DEVICE CACHE",
        icon = Icons.Rounded.Storage,
        accentColor = NeonMagenta,
        enabled = !isBusy,
        onClick = onOpenOsCache,
        testTag = "os_cache_button",
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      GamingNeonButton(
        label = stringResource(R.string.action_link_folder),
        subtitle = "SCAN DOWNLOADS",
        icon = Icons.Rounded.CreateNewFolder,
        accentColor = NeonViolet,
        enabled = !isBusy,
        onClick = onLinkFolder,
        testTag = "link_folder_button",
        modifier = Modifier.weight(1f),
      )
      GamingNeonButton(
        label = stringResource(R.string.action_deep_scan),
        subtitle = "RE-ANALYZE",
        icon = Icons.Rounded.Refresh,
        accentColor = NeonLime,
        enabled = !isBusy,
        onClick = onRescan,
        testTag = "deep_scan_button",
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun TelemetrySection(
  uiState: SnyXUiState,
  modifier: Modifier = Modifier,
) {
  val telemetry = uiState.telemetry
  Column(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    StorageAndRamStrip(
      ramUsedText = SnyXCleanerEngine.formatBytes(telemetry.usedRamBytes),
      ramSubText = "${SnyXCleanerEngine.formatBytes(telemetry.availRamBytes)} free",
      ramFraction = telemetry.ramUsedFraction,
      storageUsedText = SnyXCleanerEngine.formatBytes(telemetry.usedStorageBytes),
      storageSubText = "${SnyXCleanerEngine.formatBytes(telemetry.freeStorageBytes)} free",
      storageFraction = telemetry.storageUsedFraction,
    )

    // Lifetime & Thermal HUD Strip
    Surface(
      shape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
      color = DeepVioletSurface.copy(alpha = 0.80f),
      border = BorderStroke(1.dp, CardCyberBorder),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = NeonLime,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              "TOTAL FREED: ${SnyXCleanerEngine.formatBytes(uiState.lifetimeBytesFreed)}",
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = NeonLime,
          )
        }
        val tempText =
          telemetry.batteryTempCelsius?.let {
            String.format(Locale.US, "%.1f°C", it)
          } ?: "--°C"
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Thermostat,
            contentDescription = null,
            tint = NeonAmber,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = tempText,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = NeonAmber,
          )
        }
      }
    }
  }
}

@Composable
private fun LinkedFoldersStrip(
  uiState: SnyXUiState,
  onRemoveFolder: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Text(
      text = stringResource(R.string.linked_folders_title),
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
      color = NeonViolet,
    )
    uiState.linkedFolders.forEach { folder ->
      Surface(
        shape = CutCornerShape(8.dp),
        color = ElevatedCyberSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = folder.displayName,
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "${folder.artifactCount} temp items • ${SnyXCleanerEngine.formatBytes(folder.tempBytes)}",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
            )
          }
          IconButton(
            onClick = { onRemoveFolder(folder.uriString) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.cd_remove_folder),
              tint = TextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeader(
  uiState: SnyXUiState,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier.fillMaxWidth().padding(top = 4.dp),
  ) {
    Text(
      text = stringResource(R.string.section_temp_targets),
      style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
      color = NeonCyan,
    )
    Text(
      text = "${uiState.artifacts.size} ITEMS",
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
  }
}

@Composable
private fun EmptyArtifactsCard(modifier: Modifier = Modifier) {
  Surface(
    shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
    color = DeepVioletSurface.copy(alpha = 0.80f),
    border = BorderStroke(1.dp, NeonLime.copy(alpha = 0.45f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(18.dp),
    ) {
      Text(
        text = stringResource(R.string.empty_artifacts_title),
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
        color = NeonLime,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.empty_artifacts_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
    }
  }
}
