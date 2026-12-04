package com.example.cleaner

enum class CleanerPhase {
  IDLE,
  SCANNING,
  CLEANING,
  CLEANED,
}

enum class ArtifactCategory(val label: String) {
  APP_CACHE("App Cache"),
  CODE_CACHE("Shader & Code Cache"),
  EXTERNAL_CACHE("External Cache"),
  TEMP_FILES("Temp Artifacts"),
  LOG_FILES("System Logs"),
  EMPTY_DIRS("Empty Folders"),
  SAF_TEMP_FILES("Folder Temp Files"),
}

data class TempArtifact(
  val id: String,
  val name: String,
  val pathLabel: String,
  val sizeBytes: Long,
  val category: ArtifactCategory,
  val isSafUri: Boolean = false,
  val uriString: String? = null,
)

data class LinkedFolder(
  val uriString: String,
  val displayName: String,
  val artifactCount: Int = 0,
  val tempBytes: Long = 0L,
)

data class SystemTelemetry(
  val totalStorageBytes: Long = 0L,
  val freeStorageBytes: Long = 0L,
  val usedStorageBytes: Long = 0L,
  val totalRamBytes: Long = 0L,
  val availRamBytes: Long = 0L,
  val usedRamBytes: Long = 0L,
  val batteryTempCelsius: Float? = null,
  val batteryPercent: Int? = null,
) {
  val storageUsedFraction: Float
    get() =
      if (totalStorageBytes > 0L) {
        (usedStorageBytes.toFloat() / totalStorageBytes.toFloat()).coerceIn(0f, 1f)
      } else 0f

  val ramUsedFraction: Float
    get() =
      if (totalRamBytes > 0L) {
        (usedRamBytes.toFloat() / totalRamBytes.toFloat()).coerceIn(0f, 1f)
      } else 0f
}

data class CleanReport(
  val timestampMillis: Long,
  val bytesFreed: Long,
  val filesRemoved: Int,
  val emptyDirsRemoved: Int,
  val ramReclaimedBytes: Long,
  val summary: String,
)

data class SnyXUiState(
  val phase: CleanerPhase = CleanerPhase.IDLE,
  val scanProgress: Float = 0f,
  val activeStepLabel: String = "",
  val telemetry: SystemTelemetry = SystemTelemetry(),
  val artifacts: List<TempArtifact> = emptyList(),
  val totalJunkBytes: Long = 0L,
  val categoryBytes: Map<ArtifactCategory, Long> = emptyMap(),
  val linkedFolders: List<LinkedFolder> = emptyList(),
  val lastCleanReport: CleanReport? = null,
  val lifetimeBytesFreed: Long = 0L,
  val lifetimePurgeCount: Int = 0,
  val recentReports: List<CleanReport> = emptyList(),
  val statusToast: String? = null,
)
