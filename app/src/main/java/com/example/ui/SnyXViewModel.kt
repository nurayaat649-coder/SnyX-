package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cleaner.CleanReport
import com.example.cleaner.CleanerPhase
import com.example.cleaner.SnyXCleanerEngine
import com.example.cleaner.SnyXUiState
import com.example.data.CleanHistoryStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SnyXViewModel(application: Application) : AndroidViewModel(application) {

  private val historyStore = CleanHistoryStore(application.applicationContext)
  private val _uiState = MutableStateFlow(SnyXUiState())
  val uiState: StateFlow<SnyXUiState> = _uiState.asStateFlow()

  init {
    observeHistory()
    refreshScan()
  }

  private fun observeHistory() {
    viewModelScope.launch {
      historyStore.statsFlow.collect { stats ->
        _uiState.update { current ->
          current.copy(
            lifetimeBytesFreed = stats.lifetimeBytesFreed,
            lifetimePurgeCount = stats.lifetimePurgeCount,
            recentReports = stats.recentReports,
          )
        }
      }
    }
  }

  fun refreshScan() {
    val phase = _uiState.value.phase
    if (phase == CleanerPhase.SCANNING || phase == CleanerPhase.CLEANING) return

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          phase = CleanerPhase.SCANNING,
          scanProgress = 0.25f,
          activeStepLabel = "Scanning temp & cache sectors...",
        )
      }
      val ctx = getApplication<Application>().applicationContext
      val linkedUris = historyStore.statsFlow.first().linkedFolderUris
      val telemetry = SnyXCleanerEngine.readTelemetry(ctx)
      _uiState.update { it.copy(scanProgress = 0.65f, telemetry = telemetry) }

      val scanResult = SnyXCleanerEngine.scanTempArtifacts(ctx, linkedUris)
      delay(180)
      _uiState.update {
        it.copy(
          phase = CleanerPhase.IDLE,
          scanProgress = 1f,
          activeStepLabel = "",
          telemetry = telemetry,
          artifacts = scanResult.artifacts,
          totalJunkBytes = scanResult.totalBytes,
          categoryBytes = scanResult.categoryBytes,
          linkedFolders = scanResult.linkedFolders,
        )
      }
    }
  }

  fun onOneTapClean() {
    val phase = _uiState.value.phase
    if (phase == CleanerPhase.CLEANING || phase == CleanerPhase.SCANNING) return

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          phase = CleanerPhase.CLEANING,
          scanProgress = 0.08f,
          activeStepLabel = "Initializing SnyX Purge Core...",
        )
      }

      val ctx = getApplication<Application>().applicationContext
      val linkedUris = historyStore.statsFlow.first().linkedFolderUris

      val report =
        SnyXCleanerEngine.purgeAll(ctx, linkedUris) { label, progress ->
          _uiState.update { it.copy(activeStepLabel = label, scanProgress = progress) }
        }

      historyStore.recordClean(report)
      val updatedTelemetry = SnyXCleanerEngine.readTelemetry(ctx)
      val postScan = SnyXCleanerEngine.scanTempArtifacts(ctx, linkedUris)

      _uiState.update {
        it.copy(
          phase = CleanerPhase.CLEANED,
          scanProgress = 1f,
          activeStepLabel = report.summary,
          telemetry = updatedTelemetry,
          artifacts = postScan.artifacts,
          totalJunkBytes = postScan.totalBytes,
          categoryBytes = postScan.categoryBytes,
          linkedFolders = postScan.linkedFolders,
          lastCleanReport = report,
          statusToast = formatReportToast(report),
        )
      }
    }
  }

  fun onBoostRam() {
    val phase = _uiState.value.phase
    if (phase == CleanerPhase.CLEANING || phase == CleanerPhase.SCANNING) return

    viewModelScope.launch {
      val ctx = getApplication<Application>().applicationContext
      val reclaimed = SnyXCleanerEngine.boostRamOnly(ctx)
      val updatedTelemetry = SnyXCleanerEngine.readTelemetry(ctx)
      val msg =
        if (reclaimed > 0L) {
          "RAM Boosted • ${SnyXCleanerEngine.formatBytes(reclaimed)} reclaimed"
        } else {
          "RAM Refreshed • ${SnyXCleanerEngine.formatBytes(updatedTelemetry.availRamBytes)} free"
        }
      _uiState.update {
        it.copy(telemetry = updatedTelemetry, statusToast = msg)
      }
    }
  }

  fun onFolderLinked(treeUri: Uri?) {
    if (treeUri == null) return
    viewModelScope.launch {
      val ctx = getApplication<Application>().applicationContext
      val flags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      runCatching { ctx.contentResolver.takePersistableUriPermission(treeUri, flags) }
      historyStore.addLinkedFolder(treeUri.toString())
      _uiState.update { it.copy(statusToast = "Folder linked for deep temp scan") }
      refreshScan()
    }
  }

  fun onRemoveLinkedFolder(uriString: String) {
    viewModelScope.launch {
      val ctx = getApplication<Application>().applicationContext
      val flags =
        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
      runCatching {
        ctx.contentResolver.releasePersistableUriPermission(Uri.parse(uriString), flags)
      }
      historyStore.removeLinkedFolder(uriString)
      refreshScan()
    }
  }

  fun onClearHistory() {
    viewModelScope.launch {
      historyStore.clearHistory()
      _uiState.update { it.copy(statusToast = "Purge log cleared") }
    }
  }

  fun dismissToast() {
    _uiState.update { it.copy(statusToast = null) }
  }

  private fun formatReportToast(report: CleanReport): String {
    val freedStr = SnyXCleanerEngine.formatBytes(report.bytesFreed)
    return if (report.filesRemoved > 0) {
      "SNYX CLEANED $freedStr (${report.filesRemoved} files)"
    } else {
      "SNYX VERIFIED CLEAN • RAM REFRESHED"
    }
  }
}
