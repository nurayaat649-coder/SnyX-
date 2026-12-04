package com.example.cleaner

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import android.provider.Settings
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class ScanResult(
  val artifacts: List<TempArtifact>,
  val totalBytes: Long,
  val categoryBytes: Map<ArtifactCategory, Long>,
  val linkedFolders: List<LinkedFolder>,
)

object SnyXCleanerEngine {

  private val tempExtensions =
    setOf("tmp", "temp", "log", "bak", "chk", "dmp", "part", "crdownload", "cache", "old")

  private val junkFileNames = setOf("thumbs.db", ".ds_store", "desktop.ini")

  private val protectedAppFolderNames = setOf("datastore")

  suspend fun readTelemetry(context: Context): SystemTelemetry =
    withContext(Dispatchers.IO) {
      val dataPath = Environment.getDataDirectory()
      val stat = StatFs(dataPath.absolutePath)
      val totalStorage = stat.totalBytes
      val freeStorage = stat.availableBytes
      val usedStorage = (totalStorage - freeStorage).coerceAtLeast(0L)

      val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val memInfo = ActivityManager.MemoryInfo()
      activityManager?.getMemoryInfo(memInfo)
      val totalRam = memInfo.totalMem
      val availRam = memInfo.availMem
      val usedRam = (totalRam - availRam).coerceAtLeast(0L)

      val batteryIntent =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
      val batteryTemp =
        if (rawTemp != null && rawTemp != Int.MIN_VALUE) rawTemp / 10f else null
      val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
      val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
      val batteryPct =
        if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null

      SystemTelemetry(
        totalStorageBytes = totalStorage,
        freeStorageBytes = freeStorage,
        usedStorageBytes = usedStorage,
        totalRamBytes = totalRam,
        availRamBytes = availRam,
        usedRamBytes = usedRam,
        batteryTempCelsius = batteryTemp,
        batteryPercent = batteryPct,
      )
    }

  suspend fun scanTempArtifacts(
    context: Context,
    linkedTreeUris: Set<String>,
  ): ScanResult =
    withContext(Dispatchers.IO) {
      val artifacts = mutableListOf<TempArtifact>()

      // 1. Internal app cache
      scanDirectoryAllFiles(
        dir = context.cacheDir,
        category = ArtifactCategory.APP_CACHE,
        pathPrefix = "cache",
        out = artifacts,
      )

      // 2. Code / Shader cache
      scanDirectoryAllFiles(
        dir = context.codeCacheDir,
        category = ArtifactCategory.CODE_CACHE,
        pathPrefix = "code_cache",
        out = artifacts,
      )

      // 3. External app caches
      context.externalCacheDirs.filterNotNull().forEachIndexed { index, dir ->
        val prefix = if (index == 0) "ext_cache" else "ext_cache_$index"
        scanDirectoryAllFiles(
          dir = dir,
          category = ArtifactCategory.EXTERNAL_CACHE,
          pathPrefix = prefix,
          out = artifacts,
        )
      }

      // 4. Temp & log artifacts inside app files/noBackup dirs (excluding DataStore)
      scanTempMatchingFiles(
        dir = context.filesDir,
        pathPrefix = "files",
        out = artifacts,
      )
      scanTempMatchingFiles(
        dir = context.noBackupFilesDir,
        pathPrefix = "no_backup",
        out = artifacts,
      )

      // 5. User-linked SAF folders (zero-permission DocumentTree access)
      val folderSummaries = mutableListOf<LinkedFolder>()
      linkedTreeUris.forEach { uriStr ->
        val treeUri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
        val displayName = resolveTreeDisplayName(context, treeUri)
        val beforeCount = artifacts.size
        scanSafTree(
          context = context,
          treeUri = treeUri,
          folderLabel = displayName,
          out = artifacts,
        )
        val added = artifacts.subList(beforeCount, artifacts.size)
        folderSummaries.add(
          LinkedFolder(
            uriString = uriStr,
            displayName = displayName,
            artifactCount = added.size,
            tempBytes = added.sumOf { it.sizeBytes },
          )
        )
      }

      val sorted = artifacts.sortedByDescending { it.sizeBytes }
      val total = sorted.sumOf { it.sizeBytes }
      val categories =
        sorted.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.sizeBytes } }

      ScanResult(
        artifacts = sorted,
        totalBytes = total,
        categoryBytes = categories,
        linkedFolders = folderSummaries,
      )
    }

  suspend fun purgeAll(
    context: Context,
    linkedTreeUris: Set<String>,
    onProgress: (stepLabel: String, progress: Float) -> Unit,
  ): CleanReport =
    withContext(Dispatchers.IO) {
      val ramBefore = readAvailableRam(context)
      var bytesFreed = 0L
      var filesRemoved = 0
      var emptyDirsRemoved = 0
      val cleanedTags = mutableListOf<String>()

      // Phase 1: Internal & Code Cache
      onProgress("Purging App & Shader Cache...", 0.25f)
      delay(220)
      val appCacheResult = deleteDirectoryContents(context.cacheDir)
      val codeCacheResult = deleteDirectoryContents(context.codeCacheDir)
      bytesFreed += appCacheResult.bytesFreed + codeCacheResult.bytesFreed
      filesRemoved += appCacheResult.filesDeleted + codeCacheResult.filesDeleted
      emptyDirsRemoved += appCacheResult.dirsDeleted + codeCacheResult.dirsDeleted
      if (appCacheResult.filesDeleted + codeCacheResult.filesDeleted > 0) {
        cleanedTags.add("Cache")
      }

      // Phase 2: External Cache & Temp/Log Files
      onProgress("Wiping External & Temp Logs...", 0.55f)
      delay(220)
      context.externalCacheDirs.filterNotNull().forEach { dir ->
        val extResult = deleteDirectoryContents(dir)
        bytesFreed += extResult.bytesFreed
        filesRemoved += extResult.filesDeleted
        emptyDirsRemoved += extResult.dirsDeleted
        if (extResult.filesDeleted > 0 && "Ext Cache" !in cleanedTags) {
          cleanedTags.add("Ext Cache")
        }
      }

      val filesTempResult = deleteMatchingTempFiles(context.filesDir)
      val noBackupTempResult = deleteMatchingTempFiles(context.noBackupFilesDir)
      bytesFreed += filesTempResult.bytesFreed + noBackupTempResult.bytesFreed
      filesRemoved += filesTempResult.filesDeleted + noBackupTempResult.filesDeleted
      emptyDirsRemoved += filesTempResult.dirsDeleted + noBackupTempResult.dirsDeleted
      if (filesTempResult.filesDeleted + noBackupTempResult.filesDeleted > 0) {
        cleanedTags.add("Temp")
      }

      // Phase 3: SAF Linked Folders
      onProgress("Cleaning Linked Temp Folders...", 0.80f)
      delay(200)
      var safRemoved = 0
      linkedTreeUris.forEach { uriStr ->
        val treeUri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
        val res = deleteSafTempFiles(context, treeUri)
        bytesFreed += res.bytesFreed
        filesRemoved += res.filesDeleted
        emptyDirsRemoved += res.dirsDeleted
        safRemoved += res.filesDeleted + res.dirsDeleted
      }
      if (safRemoved > 0) cleanedTags.add("Folders")

      // Phase 4: Memory & GC Trim
      onProgress("Boosting RAM & Finalizing...", 1.0f)
      Runtime.getRuntime().gc()
      delay(260)
      val ramAfter = readAvailableRam(context)
      val ramDelta = (ramAfter - ramBefore).coerceAtLeast(0L)
      cleanedTags.add("RAM")

      val summary =
        if (filesRemoved == 0 && emptyDirsRemoved == 0) {
          "System verified clean • RAM refreshed"
        } else {
          "Purged $filesRemoved temp files (${formatBytes(bytesFreed)})"
        }

      CleanReport(
        timestampMillis = System.currentTimeMillis(),
        bytesFreed = bytesFreed,
        filesRemoved = filesRemoved,
        emptyDirsRemoved = emptyDirsRemoved,
        ramReclaimedBytes = ramDelta,
        summary = summary,
      )
    }

  suspend fun boostRamOnly(context: Context): Long =
    withContext(Dispatchers.IO) {
      val before = readAvailableRam(context)
      Runtime.getRuntime().gc()
      delay(250)
      val after = readAvailableRam(context)
      (after - before).coerceAtLeast(0L)
    }

  fun createSystemCacheIntent(context: Context): Intent {
    val pm = context.packageManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val clearAppCache = Intent(StorageManager.ACTION_CLEAR_APP_CACHE)
      if (clearAppCache.resolveActivity(pm) != null) {
        return clearAppCache
      }
    }
    val manageStorage = Intent(StorageManager.ACTION_MANAGE_STORAGE)
    if (manageStorage.resolveActivity(pm) != null) {
      return manageStorage
    }
    return Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
  }

  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
      bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
      bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
      bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
      else -> "$bytes B"
    }
  }

  private fun readAvailableRam(context: Context): Long {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)
    return memInfo.availMem
  }

  private fun scanDirectoryAllFiles(
    dir: File?,
    category: ArtifactCategory,
    pathPrefix: String,
    out: MutableList<TempArtifact>,
  ) {
    if (dir == null || !dir.exists() || !dir.isDirectory) return
    val children = dir.listFiles() ?: return
    for (child in children) {
      if (child.isDirectory) {
        if (child.name in protectedAppFolderNames) continue
        val nested = child.listFiles()
        if (nested != null && nested.isEmpty()) {
          out.add(
            TempArtifact(
              id = child.absolutePath,
              name = "${child.name}/",
              pathLabel = "$pathPrefix/${child.name}",
              sizeBytes = 0L,
              category = ArtifactCategory.EMPTY_DIRS,
            )
          )
        } else {
          scanDirectoryAllFiles(child, category, "$pathPrefix/${child.name}", out)
        }
      } else {
        out.add(
          TempArtifact(
            id = child.absolutePath,
            name = child.name,
            pathLabel = "$pathPrefix/${child.name}",
            sizeBytes = child.length().coerceAtLeast(0L),
            category = category,
          )
        )
      }
    }
  }

  private fun scanTempMatchingFiles(
    dir: File?,
    pathPrefix: String,
    out: MutableList<TempArtifact>,
  ) {
    if (dir == null || !dir.exists() || !dir.isDirectory) return
    val children = dir.listFiles() ?: return
    for (child in children) {
      if (child.isDirectory) {
        if (child.name in protectedAppFolderNames) continue
        scanTempMatchingFiles(child, "$pathPrefix/${child.name}", out)
      } else if (isTempOrLogFile(child.name)) {
        val cat =
          if (child.extension.lowercase(Locale.US) == "log") {
            ArtifactCategory.LOG_FILES
          } else {
            ArtifactCategory.TEMP_FILES
          }
        out.add(
          TempArtifact(
            id = child.absolutePath,
            name = child.name,
            pathLabel = "$pathPrefix/${child.name}",
            sizeBytes = child.length().coerceAtLeast(0L),
            category = cat,
          )
        )
      }
    }
  }

  private data class DeleteStats(
    val bytesFreed: Long = 0L,
    val filesDeleted: Int = 0,
    val dirsDeleted: Int = 0,
  )

  private fun deleteDirectoryContents(dir: File?): DeleteStats {
    if (dir == null || !dir.exists() || !dir.isDirectory) return DeleteStats()
    var bytes = 0L
    var files = 0
    var dirs = 0
    val children = dir.listFiles() ?: return DeleteStats()
    for (child in children) {
      if (child.isDirectory) {
        if (child.name in protectedAppFolderNames) continue
        val nested = deleteDirectoryContents(child)
        bytes += nested.bytesFreed
        files += nested.filesDeleted
        dirs += nested.dirsDeleted
        if (child.delete()) dirs++
      } else {
        val len = child.length().coerceAtLeast(0L)
        if (child.delete()) {
          bytes += len
          files++
        }
      }
    }
    return DeleteStats(bytes, files, dirs)
  }

  private fun deleteMatchingTempFiles(dir: File?): DeleteStats {
    if (dir == null || !dir.exists() || !dir.isDirectory) return DeleteStats()
    var bytes = 0L
    var files = 0
    var dirs = 0
    val children = dir.listFiles() ?: return DeleteStats()
    for (child in children) {
      if (child.isDirectory) {
        if (child.name in protectedAppFolderNames) continue
        val nested = deleteMatchingTempFiles(child)
        bytes += nested.bytesFreed
        files += nested.filesDeleted
        dirs += nested.dirsDeleted
        if ((child.listFiles()?.isEmpty() == true) && child.delete()) {
          dirs++
        }
      } else if (isTempOrLogFile(child.name)) {
        val len = child.length().coerceAtLeast(0L)
        if (child.delete()) {
          bytes += len
          files++
        }
      }
    }
    return DeleteStats(bytes, files, dirs)
  }

  private fun resolveTreeDisplayName(context: Context, treeUri: Uri): String {
    val docId =
      runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return "Folder"
    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    runCatching {
      context.contentResolver.query(
        docUri,
        arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
        null,
        null,
        null,
      )?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
          if (idx >= 0) return cursor.getString(idx) ?: "Folder"
        }
      }
    }
    return docId.substringAfterLast(':').ifBlank { "Folder" }
  }

  private fun scanSafTree(
    context: Context,
    treeUri: Uri,
    folderLabel: String,
    out: MutableList<TempArtifact>,
    parentDocId: String? = null,
    depth: Int = 0,
  ) {
    if (depth > 4) return
    val docId = parentDocId ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
      )
    runCatching {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        while (cursor.moveToNext()) {
          val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
          val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "file" else "file"
          val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
          val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx).coerceAtLeast(0L) else 0L
          if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
            scanSafTree(context, treeUri, "$folderLabel/$name", out, childId, depth + 1)
          } else if (isTempOrLogFile(name)) {
            val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
            out.add(
              TempArtifact(
                id = itemUri.toString(),
                name = name,
                pathLabel = "$folderLabel/$name",
                sizeBytes = size,
                category = ArtifactCategory.SAF_TEMP_FILES,
                isSafUri = true,
                uriString = itemUri.toString(),
              )
            )
          }
        }
      }
    }
  }

  private fun deleteSafTempFiles(
    context: Context,
    treeUri: Uri,
    parentDocId: String? = null,
    depth: Int = 0,
  ): DeleteStats {
    if (depth > 4) return DeleteStats()
    val docId = parentDocId ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return DeleteStats()
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
      )
    var bytes = 0L
    var files = 0
    var dirs = 0
    runCatching {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
        while (cursor.moveToNext()) {
          val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
          val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "file" else "file"
          val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else ""
          val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx).coerceAtLeast(0L) else 0L
          if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
            val nested = deleteSafTempFiles(context, treeUri, childId, depth + 1)
            bytes += nested.bytesFreed
            files += nested.filesDeleted
            dirs += nested.dirsDeleted
          } else if (isTempOrLogFile(name)) {
            val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
            val deleted =
              runCatching { DocumentsContract.deleteDocument(context.contentResolver, itemUri) }
                .getOrDefault(false)
            if (deleted) {
              bytes += size
              files++
            }
          }
        }
      }
    }
    return DeleteStats(bytes, files, dirs)
  }

  private fun isTempOrLogFile(name: String): Boolean {
    val lower = name.lowercase(Locale.US)
    if (lower in junkFileNames) return true
    val ext = lower.substringAfterLast('.', "")
    return ext in tempExtensions
  }
}
