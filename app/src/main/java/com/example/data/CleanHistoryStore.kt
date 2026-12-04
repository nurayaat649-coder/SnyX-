package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cleaner.CleanReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snyxDataStore: DataStore<Preferences> by preferencesDataStore(name = "snyx_telemetry")

data class PersistedSnyXStats(
  val lifetimeBytesFreed: Long = 0L,
  val lifetimePurgeCount: Int = 0,
  val linkedFolderUris: Set<String> = emptySet(),
  val recentReports: List<CleanReport> = emptyList(),
)

class CleanHistoryStore(private val context: Context) {

  private object Keys {
    val LIFETIME_FREED = longPreferencesKey("lifetime_bytes_freed")
    val PURGE_COUNT = intPreferencesKey("lifetime_purge_count")
    val LINKED_FOLDERS = stringSetPreferencesKey("linked_folder_uris")
    val RECENT_REPORTS = stringPreferencesKey("recent_reports_encoded")
  }

  val statsFlow: Flow<PersistedSnyXStats> =
    context.snyxDataStore.data.map { prefs ->
      PersistedSnyXStats(
        lifetimeBytesFreed = prefs[Keys.LIFETIME_FREED] ?: 0L,
        lifetimePurgeCount = prefs[Keys.PURGE_COUNT] ?: 0,
        linkedFolderUris = prefs[Keys.LINKED_FOLDERS] ?: emptySet(),
        recentReports = decodeReports(prefs[Keys.RECENT_REPORTS].orEmpty()),
      )
    }

  suspend fun recordClean(report: CleanReport) {
    context.snyxDataStore.edit { prefs ->
      val currentFreed = prefs[Keys.LIFETIME_FREED] ?: 0L
      val currentCount = prefs[Keys.PURGE_COUNT] ?: 0
      val existing = decodeReports(prefs[Keys.RECENT_REPORTS].orEmpty())
      val updated = (listOf(report) + existing).take(15)

      prefs[Keys.LIFETIME_FREED] = currentFreed + report.bytesFreed
      prefs[Keys.PURGE_COUNT] = currentCount + 1
      prefs[Keys.RECENT_REPORTS] = encodeReports(updated)
    }
  }

  suspend fun addLinkedFolder(uriString: String) {
    context.snyxDataStore.edit { prefs ->
      val current = prefs[Keys.LINKED_FOLDERS] ?: emptySet()
      prefs[Keys.LINKED_FOLDERS] = current + uriString
    }
  }

  suspend fun removeLinkedFolder(uriString: String) {
    context.snyxDataStore.edit { prefs ->
      val current = prefs[Keys.LINKED_FOLDERS] ?: emptySet()
      prefs[Keys.LINKED_FOLDERS] = current - uriString
    }
  }

  suspend fun clearHistory() {
    context.snyxDataStore.edit { prefs ->
      prefs[Keys.RECENT_REPORTS] = ""
    }
  }

  private fun encodeReports(reports: List<CleanReport>): String {
    return reports.joinToString("\n") { r ->
      val safeSummary = r.summary.replace("|", "/").replace("\n", " ")
      "${r.timestampMillis}|${r.bytesFreed}|${r.filesRemoved}|${r.emptyDirsRemoved}|${r.ramReclaimedBytes}|$safeSummary"
    }
  }

  private fun decodeReports(raw: String): List<CleanReport> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
      val parts = line.split("|")
      if (parts.size < 6) return@mapNotNull null
      val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
      val freed = parts[1].toLongOrNull() ?: 0L
      val files = parts[2].toIntOrNull() ?: 0
      val dirs = parts[3].toIntOrNull() ?: 0
      val ram = parts[4].toLongOrNull() ?: 0L
      val summary = parts[5]
      CleanReport(
        timestampMillis = ts,
        bytesFreed = freed,
        filesRemoved = files,
        emptyDirsRemoved = dirs,
        ramReclaimedBytes = ram,
        summary = summary,
      )
    }.toList()
  }
}
