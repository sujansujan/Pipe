package com.sujan.pipe.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StrictMode
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.sujan.pipe.model.LocalFileItem
import com.sujan.pipe.model.PipeBookmark
import java.io.File
import java.util.ArrayDeque

/**
 * Local storage indexing, incremental MediaStore + hot-folder delta sync, image thumbnails,
 * and loop-safe file/directory opening & sharing.
 */
object FileIndexManager {
    private const val FILE_INDEX_CACHE_NAME = "pipe_file_index_v1.tsv"
    private const val WORK_HOURLY_INDEX_NAME = "pipe_hourly_file_index_work"
    private const val ONE_HOUR_MS = 60 * 60 * 1000L
    private const val MIN_DELTA_SYNC_INTERVAL_MS = 3_000L
    private const val MEDIASTORE_DELTA_DEBOUNCE_MS = 1_500L
    private const val MEDIASTORE_OVERLAP_SEC = 5L

    private val indexWriteLock = Any()
    private val observerLock = Any()
    private val deltaExecutor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor()
    private var pendingObserverDelta: java.util.concurrent.ScheduledFuture<*>? = null

    @Volatile
    private var mediaStoreObserverRegistered: Boolean = false

    @Volatile
    private var lastDeltaSyncElapsedMs: Long = 0L

    private val hotDirLastModified = java.util.concurrent.ConcurrentHashMap<String, Long>()

    data class DeltaMergeResult(
        val items: List<LocalFileItem>,
        val addedCount: Int,
        val updatedCount: Int,
        val deletedCount: Int,
    ) {
        val hasChanges: Boolean get() = addedCount > 0 || updatedCount > 0 || deletedCount > 0
    }

    @Volatile
    private var memoryFileIndex: List<LocalFileItem>? = null


    /**
     * Returns the in-memory or on-disk cached file/folder index immediately (<10ms)
     * so `PipeOverlayActivity` and `MainActivity` have zero cold-start delay.
     */
    /**
     * Returns the in-memory file index in 0ms without touching disk (safe for synchronous UI init).
     */
    fun peekMemoryStorageFiles(): List<LocalFileItem> = memoryFileIndex ?: emptyList()

    fun getCachedStorageFiles(context: Context): List<LocalFileItem> {
        memoryFileIndex?.let { if (it.isNotEmpty()) return it }
        val cacheFile = File(context.filesDir, FILE_INDEX_CACHE_NAME)
        if (!cacheFile.exists()) return emptyList()
        val loaded = runCatching {
            cacheFile.useLines { lines ->
                lines.mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size >= 5) {
                        LocalFileItem(
                            name = parts[0],
                            absolutePath = parts[1],
                            isDirectory = parts[2] == "1",
                            parentName = parts[3],
                            sizeBytes = parts[4].toLongOrNull() ?: 0L,
                            lastModifiedMs = parts.getOrNull(5)?.toLongOrNull() ?: 0L,
                        )
                    } else null
                }.toList()
            }
        }.getOrDefault(emptyList())
        if (loaded.isNotEmpty()) {
            memoryFileIndex = loaded
        }
        return loaded
    }

    /**
     * Pure, unit-testable delta merger that applies newly discovered/modified files in [freshByPath]
     * and prunes deleted files whose direct parent directory is inside [scannedDirPaths], while
     * leaving all untouched entries outside the scanned hot folders intact.
     */
    internal fun mergeIncrementalDelta(
        base: List<LocalFileItem>,
        freshByPath: Map<String, LocalFileItem>,
        scannedDirPaths: Set<String> = emptySet(),
    ): DeltaMergeResult {
        if (freshByPath.isEmpty() && scannedDirPaths.isEmpty()) {
            return DeltaMergeResult(base, addedCount = 0, updatedCount = 0, deletedCount = 0)
        }
        val remaining = LinkedHashMap<String, LocalFileItem>(freshByPath)
        val merged = ArrayList<LocalFileItem>(base.size + remaining.size)
        var updatedCount = 0
        var deletedCount = 0

        for (existing in base) {
            val fresh = remaining.remove(existing.absolutePath)
            if (fresh != null) {
                if (fresh.sizeBytes != existing.sizeBytes ||
                    fresh.lastModifiedMs != existing.lastModifiedMs ||
                    fresh.isDirectory != existing.isDirectory ||
                    fresh.name != existing.name
                ) {
                    updatedCount++
                }
                merged.add(fresh)
            } else {
                val parentDir = existing.absolutePath.substringBeforeLast('/', "")
                if (parentDir.isNotEmpty() && parentDir in scannedDirPaths) {
                    deletedCount++
                } else {
                    merged.add(existing)
                }
            }
        }

        val addedCount = remaining.size
        if (addedCount > 0) {
            merged.addAll(remaining.values)
        }
        return DeltaMergeResult(
            items = merged,
            addedCount = addedCount,
            updatedCount = updatedCount,
            deletedCount = deletedCount,
        )
    }

    /**
     * Registers a lightweight process-lifetime `MediaStore` `ContentObserver` so newly downloaded
     * or captured files in `Download/`, `DCIM/`, `Documents/`, and `Pictures/` are picked up
     * incrementally within ~2 seconds instead of waiting for the next hourly full scan.
     */
    fun registerMediaStoreDeltaObserver(context: Context) {
        if (mediaStoreObserverRegistered) return
        synchronized(observerLock) {
            if (mediaStoreObserverRegistered) return
            val appCtx = context.applicationContext
            val observer = object : android.database.ContentObserver(
                android.os.Handler(android.os.Looper.getMainLooper())
            ) {
                override fun onChange(selfChange: Boolean) {
                    scheduleObserverDeltaSync(appCtx)
                }

                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    scheduleObserverDeltaSync(appCtx)
                }
            }
            runCatching {
                appCtx.contentResolver.registerContentObserver(
                    android.provider.MediaStore.Files.getContentUri("external"),
                    true,
                    observer,
                )
                mediaStoreObserverRegistered = true
            }
        }
    }

    private fun scheduleObserverDeltaSync(appCtx: Context) {
        synchronized(observerLock) {
            pendingObserverDelta?.cancel(false)
            pendingObserverDelta = runCatching {
                deltaExecutor.schedule(
                    {
                        if (hasAllFilesPermission(appCtx)) {
                            runCatching { syncIncrementalMediaStoreDelta(appCtx, force = false) }
                        }
                    },
                    MEDIASTORE_DELTA_DEBOUNCE_MS,
                    java.util.concurrent.TimeUnit.MILLISECONDS,
                )
            }.getOrNull()
        }
    }

    /**
     * Fast incremental `MediaStore` + hot-folder (`Download/`, `DCIM/`, `Documents/`, `Pictures/`)
     * delta check. Queries only entries with `DATE_MODIFIED >= lastDeltaSec` and checks hot folder
     * directory mtimes (pruning deletions in changed hot folders), persisting back to disk only
     * when changes are detected.
     */
    fun syncIncrementalMediaStoreDelta(
        context: Context,
        force: Boolean = false,
    ): List<LocalFileItem> {
        val appCtx = context.applicationContext
        val base = getCachedStorageFiles(appCtx)
        if (!hasAllFilesPermission(appCtx)) return base

        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        if (!force && lastDeltaSyncElapsedMs > 0L && (nowElapsed - lastDeltaSyncElapsedMs) < MIN_DELTA_SYNC_INTERVAL_MS) {
            return base
        }

        val repo = PipeRepository(appCtx)
        val rootDir = Environment.getExternalStorageDirectory()
        val rootPrefix = rootDir.absolutePath
        val excludedPatterns = repo.loadExcludedFolders()
        val excludedExtensions = repo.loadExcludedExtensions()

        fun isExcluded(name: String, absPath: String, isDir: Boolean = false): Boolean =
            isEntryExcluded(name, absPath, isDir, excludedPatterns, excludedExtensions, rootPrefix)

        fun relativeParent(file: File): String {
            val parentPath = file.parentFile?.absolutePath ?: return "storage"
            if (parentPath == rootPrefix) return "storage"
            return if (parentPath.startsWith("$rootPrefix/")) {
                parentPath.removePrefix("$rootPrefix/")
            } else {
                file.parentFile?.name ?: "storage"
            }
        }

        val nowSec = System.currentTimeMillis() / 1000L
        val storedDeltaSec = repo.loadLastDeltaSyncSec()
            .takeIf { it > 0L }
            ?: (repo.loadLastIndexedTimestampMs() / 1000L)
        val watermarkSec = (storedDeltaSec - MEDIASTORE_OVERLAP_SEC).coerceAtLeast(0L)

        val freshByPath = LinkedHashMap<String, LocalFileItem>()
        val scannedDirPaths = HashSet<String>()

        // 1. Fast hot-folder mtime check for Download/, DCIM/, Documents/, and Pictures/Screenshots
        //    (catches .apk/.zip/.xbel/non-media downloads even before MediaStore indexes them, and prunes deletions)
        val primaryHotDirs = listOf(
            File(rootDir, "Download"),
            File(rootDir, "Downloads"),
            File(rootDir, "Documents"),
            File(rootDir, "DCIM"),
            File(rootDir, "DCIM/Camera"),
            File(rootDir, "DCIM/Screenshots"),
            File(rootDir, "Pictures/Screenshots"),
        )
        val dirsToCheck = LinkedHashSet<File>()
        for (dir in primaryHotDirs) {
            if (!dir.exists() || !dir.isDirectory || !dir.canRead()) continue
            dirsToCheck.add(dir)
            // Also include immediate subfolders of Download, DCIM, and Documents (depth +1)
            val dName = dir.name
            if (dName == "Download" || dName == "DCIM" || dName == "Documents") {
                dir.listFiles()?.forEach { sub ->
                    if (sub.isDirectory && !isExcluded(sub.name, sub.absolutePath, isDir = true) && sub.canRead()) {
                        dirsToCheck.add(sub)
                    }
                }
            }
        }

        for (dir in dirsToCheck) {
            val dirPath = dir.absolutePath
            val dirMtime = dir.lastModified()
            val prevDirMtime = hotDirLastModified[dirPath]
            if (!force && prevDirMtime != null && prevDirMtime == dirMtime) {
                continue
            }
            val children = dir.listFiles() ?: continue
            scannedDirPaths.add(dirPath)
            hotDirLastModified[dirPath] = dirMtime
            for (child in children) {
                val abs = child.absolutePath
                val isDir = child.isDirectory
                if (isExcluded(child.name, abs, isDir = isDir)) continue
                freshByPath[abs] = LocalFileItem(
                    name = child.name,
                    absolutePath = abs,
                    isDirectory = isDir,
                    parentName = relativeParent(child),
                    sizeBytes = if (isDir) 0L else child.length(),
                    lastModifiedMs = child.lastModified(),
                )
            }
        }

        // 2. Indexed MediaStore SQL delta query (`DATE_MODIFIED >= watermarkSec`) prioritizing
        //    Downloads/, DCIM/, Documents/, and Pictures/ (falls back to recent 100 on first run)
        runCatching {
            val uri = android.provider.MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                android.provider.MediaStore.Files.FileColumns.DATA,
                android.provider.MediaStore.Files.FileColumns.SIZE,
                android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED,
            )
            val selection: String?
            val selectionArgs: Array<String>?
            val maxRows: Int
            if (watermarkSec > 0L) {
                selection = "${android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED} >= ?"
                selectionArgs = arrayOf(watermarkSec.toString())
                maxRows = 250
            } else {
                selection = "${android.provider.MediaStore.Files.FileColumns.DATA} LIKE ? OR " +
                    "${android.provider.MediaStore.Files.FileColumns.DATA} LIKE ? OR " +
                    "${android.provider.MediaStore.Files.FileColumns.DATA} LIKE ? OR " +
                    "${android.provider.MediaStore.Files.FileColumns.DATA} LIKE ?"
                selectionArgs = arrayOf(
                    "$rootPrefix/Download%",
                    "$rootPrefix/DCIM/%",
                    "$rootPrefix/Documents/%",
                    "$rootPrefix/Pictures/%",
                )
                maxRows = 120
            }
            val sortOrder = "${android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            appCtx.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val dataCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.DATA)
                val sizeCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.SIZE)
                val modCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED)
                var count = 0
                if (dataCol >= 0) {
                    while (cursor.moveToNext() && count < maxRows) {
                        val path = cursor.getString(dataCol) ?: continue
                        val name = path.substringAfterLast('/')
                        if (path.contains("/.") || isExcluded(name, path, isDir = false)) continue
                        val f = File(path)
                        if (!f.exists() || f.isDirectory) continue
                        val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(f.length()) else f.length()
                        val mediaModMs = if (modCol >= 0) cursor.getLong(modCol) * 1000L else 0L
                        val mtime = maxOf(f.lastModified(), mediaModMs)
                        freshByPath[path] = LocalFileItem(
                            name = f.name,
                            absolutePath = path,
                            isDirectory = false,
                            parentName = relativeParent(f),
                            sizeBytes = size,
                            lastModifiedMs = mtime,
                        )
                        count++
                    }
                }
            }
        }

        lastDeltaSyncElapsedMs = nowElapsed
        repo.saveLastDeltaSyncSec(nowSec)

        if (freshByPath.isEmpty() && scannedDirPaths.isEmpty()) return base

        synchronized(indexWriteLock) {
            val currentBase = memoryFileIndex ?: base
            val delta = mergeIncrementalDelta(currentBase, freshByPath, scannedDirPaths)
            if (delta.hasChanges) {
                memoryFileIndex = delta.items
                writeFileIndexCacheLocked(appCtx, delta.items, updateFullTimestamp = false)
            }
            return delta.items
        }
    }

    /**
     * Convenience entry point used when opening `f` / `f recent` mode; runs a forced incremental
     * `MediaStore` + hot-folder delta check so newly saved files show up immediately.
     */
    fun refreshRecentStorageFiles(context: Context): List<LocalFileItem> =
        syncIncrementalMediaStoreDelta(context, force = true)

    private fun writeFileIndexCacheLocked(
        context: Context,
        items: List<LocalFileItem>,
        updateFullTimestamp: Boolean,
    ) {
        runCatching {
            val tmpFile = File(context.filesDir, "$FILE_INDEX_CACHE_NAME.tmp")
            val finalFile = File(context.filesDir, FILE_INDEX_CACHE_NAME)
            tmpFile.bufferedWriter(Charsets.UTF_8).use { writer ->
                for (item in items) {
                    val safeName = item.name.replace('\t', ' ').replace('\n', ' ')
                    val safePath = item.absolutePath.replace('\t', ' ').replace('\n', ' ')
                    val safeParent = item.parentName.replace('\t', ' ').replace('\n', ' ')
                    val dirFlag = if (item.isDirectory) "1" else "0"
                    writer.write("$safeName\t$safePath\t$dirFlag\t$safeParent\t${item.sizeBytes}\t${item.lastModifiedMs}\n")
                }
            }
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }
            PipeRepository(context).saveLastIndexedMetadata(
                timestampMs = System.currentTimeMillis(),
                fileCount = items.count { !it.isDirectory },
                folderCount = items.count { it.isDirectory },
                updateFullTimestamp = updateFullTimestamp,
            )
        }
    }

    /**
     * Performs a full storage scan and persists the result to both RAM (`memoryFileIndex`)
     * and disk (`pipe_file_index_v1.tsv`), recording the index timestamp in `PipeRepository`.
     */
    fun rebuildAndSaveStorageIndex(
        context: Context,
        bookmarks: List<PipeBookmark>,
    ): List<LocalFileItem> {
        synchronized(indexWriteLock) {
            val fresh = scanStorageFiles(context, bookmarks, scopedFolderPath = null)
            memoryFileIndex = fresh
            hotDirLastModified.clear()
            lastDeltaSyncElapsedMs = android.os.SystemClock.elapsedRealtime()
            writeFileIndexCacheLocked(context, fresh, updateFullTimestamp = true)
            return fresh
        }
    }

    fun isIndexStale(context: Context): Boolean {
        val repo = PipeRepository(context)
        val lastMs = repo.loadLastIndexedTimestampMs()
        if (lastMs <= 0L) return true
        val cacheFile = File(context.filesDir, FILE_INDEX_CACHE_NAME)
        if (!cacheFile.exists()) return true
        return (System.currentTimeMillis() - lastMs) >= ONE_HOUR_MS
    }

    /**
     * Schedules or cancels the automatic 1-hour periodic background storage indexer via WorkManager.
     */
    fun syncHourlyIndexSchedule(context: Context, enabled: Boolean) {
        val wm = runCatching { androidx.work.WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        if (enabled) {
            val request = androidx.work.PeriodicWorkRequestBuilder<HourlyFileIndexWorker>(
                1, java.util.concurrent.TimeUnit.HOURS,
            ).build()
            wm.enqueueUniquePeriodicWork(
                WORK_HOURLY_INDEX_NAME,
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        } else {
            wm.cancelUniqueWork(WORK_HOURLY_INDEX_NAME)
        }
    }

    private val DIRECT_FILE_URI_MANAGERS = listOf(
        "com.mixplorer.silver",
        "com.mixplorer",
        "com.mixplorer.beta",
        "pl.solidexplorer2",
        "com.lonelycatgames.Xplore",
        "me.zhanghai.android.files",
        "bin.mt.plus",
    )

    private val DOCUMENTS_UI_PACKAGES = listOf(
        "com.google.android.documentsui",
        "com.android.documentsui",
    )

    fun hasAllFilesPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun scanStorageFiles(
        context: Context,
        bookmarks: List<PipeBookmark>,
        scopedFolderPath: String? = null,
    ): List<LocalFileItem> {
        if (!hasAllFilesPermission(context)) return emptyList()
        val results = mutableListOf<LocalFileItem>()
        val seenPaths = HashSet<String>()
        val rootDir = Environment.getExternalStorageDirectory()
        val rootPrefix = rootDir.absolutePath
        val repo = PipeRepository(context)
        val excludedPatterns = repo.loadExcludedFolders()
        val excludedExtensions = repo.loadExcludedExtensions()

        fun isExcludedPath(name: String, absPath: String, isDir: Boolean): Boolean =
            isEntryExcluded(name, absPath, isDir, excludedPatterns, excludedExtensions, rootPrefix)

        fun computeRelativeParent(file: File): String {
            val parentPath = file.parentFile?.absolutePath ?: return "storage"
            if (parentPath == rootPrefix) return "storage"
            return if (parentPath.startsWith("$rootPrefix/")) {
                parentPath.removePrefix("$rootPrefix/")
            } else {
                file.parentFile?.name ?: "storage"
            }
        }

        if (scopedFolderPath != null) {
            val baseDir = File(scopedFolderPath)
            if (baseDir.exists() && baseDir.isDirectory) {
                crawlStorageBreadthFirst(
                    roots = listOf(baseDir),
                    maxDepth = 8,
                    maxItems = 5000,
                    seenPaths = seenPaths,
                    out = results,
                    relativeParentFn = ::computeRelativeParent,
                    excludedCheck = ::isExcludedPath,
                )
            }
            return results
        }

        // 1. Breadth-first full filesystem walk across `/storage/emulated/0` + bookmarked paths
        val roots = linkedSetOf<File>()
        if (rootDir.exists() && rootDir.isDirectory) roots.add(rootDir)
        bookmarks.forEach { bm ->
            val f = File(bm.target)
            if (f.exists() && f.isDirectory) roots.add(f)
        }

        crawlStorageBreadthFirst(
            roots = roots.toList(),
            maxDepth = 14,
            maxItems = 25_000,
            seenPaths = seenPaths,
            out = results,
            relativeParentFn = ::computeRelativeParent,
            excludedCheck = ::isExcludedPath,
        )

        // 2. Supplement with MediaStore.Files in case any external volume or media entry was outside standard roots
        runCatching {
            val uri = android.provider.MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                android.provider.MediaStore.Files.FileColumns.DATA,
                android.provider.MediaStore.Files.FileColumns.SIZE,
                android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED,
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val dataCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.DATA)
                val sizeCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.SIZE)
                val modCol = cursor.getColumnIndex(android.provider.MediaStore.Files.FileColumns.DATE_MODIFIED)
                if (dataCol >= 0) {
                    while (cursor.moveToNext() && results.size < 30_000) {
                        val path = cursor.getString(dataCol) ?: continue
                        if (path.contains("/.") || isExcludedPath(path.substringAfterLast('/'), path, false)) continue
                        if (seenPaths.add(path)) {
                            val f = File(path)
                            if (f.exists()) {
                                val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else f.length()
                                val mediaModMs = if (modCol >= 0) cursor.getLong(modCol) * 1000L else 0L
                                results.add(
                                    LocalFileItem(
                                        name = f.name,
                                        absolutePath = path,
                                        isDirectory = f.isDirectory,
                                        parentName = computeRelativeParent(f),
                                        sizeBytes = size,
                                        lastModifiedMs = maxOf(f.lastModified(), mediaModMs),
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        return results
    }

    /**
     * Lists direct child files and subfolders of [folderPath] for inline folder peek (`[+]`) in the overlay.
     */
    fun listDirectChildren(folderPath: String): List<LocalFileItem> {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return emptyList()
        val children = dir.listFiles() ?: return emptyList()
        return children
            .filter { !it.name.startsWith(".") }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .take(50)
            .map { child ->
                LocalFileItem(
                    name = child.name,
                    absolutePath = child.absolutePath,
                    isDirectory = child.isDirectory,
                    parentName = dir.name.ifEmpty { "storage" },
                    sizeBytes = if (child.isDirectory) 0L else child.length(),
                    lastModifiedMs = child.lastModified(),
                )
            }
    }

    private fun crawlStorageBreadthFirst(
        roots: List<File>,
        maxDepth: Int,
        maxItems: Int,
        seenPaths: HashSet<String>,
        out: MutableList<LocalFileItem>,
        relativeParentFn: (File) -> String,
        excludedCheck: (String, String, Boolean) -> Boolean = { _, abs, _ -> abs.contains("/Android/data") || abs.contains("/Android/obb") },
    ) {
        val queue = ArrayDeque<Pair<File, Int>>()
        for (r in roots) {
            if (r.exists() && r.isDirectory) {
                queue.add(r to 0)
            }
        }

        while (queue.isNotEmpty() && out.size < maxItems) {
            val (dir, depth) = queue.removeFirst()
            if (depth > maxDepth || !dir.canRead()) continue
            val children = dir.listFiles() ?: continue

            // Sort directories and files so user folders are visited cleanly
            for (child in children) {
                if (out.size >= maxItems) break
                val name = child.name
                if (name.startsWith(".")) continue
                val abs = child.absolutePath
                val isDir = child.isDirectory
                if (excludedCheck(name, abs, isDir)) continue
                if (seenPaths.add(abs)) {
                    out.add(
                        LocalFileItem(
                            name = name,
                            absolutePath = abs,
                            isDirectory = isDir,
                            parentName = relativeParentFn(child),
                            sizeBytes = if (isDir) 0L else child.length(),
                            lastModifiedMs = child.lastModified(),
                        )
                    )
                }
                if (isDir && depth + 1 <= maxDepth) {
                    queue.add(child to (depth + 1))
                }
            }
        }
    }

    /**
     * Pure, unit-testable exclusion matcher supporting:
     * 1. Exact folder paths (entries containing `/`, e.g. `/storage/emulated/0/Audiobooks/Temp`
     *    or relative `Audiobooks/Temp`) — matches ONLY that specific folder & its subtree,
     *    never colliding with other folders sharing the same leaf name.
     * 2. Legacy folder-name patterns (entries without `/`, e.g. `.Statuses`, `.thumbnails`).
     * 3. File extension exclusions (e.g. `dat`, `tmp`, `sabp.dat`, `.log`) for non-directories.
     */
    internal fun isEntryExcluded(
        name: String,
        absPath: String,
        isDirectory: Boolean,
        excludedFolders: List<String>,
        excludedExtensions: List<String>,
        rootPrefix: String = "/storage/emulated/0",
    ): Boolean {
        if (name.startsWith(".") || absPath.contains("/Android/data") || absPath.contains("/Android/obb")) {
            return true
        }
        val lowerName = name.lowercase()
        val lowerPath = absPath.replace('\\', '/').trimEnd('/').lowercase()
        val lowerRoot = rootPrefix.replace('\\', '/').trimEnd('/').lowercase()

        for (rawPat in excludedFolders) {
            val pat = rawPat.trim().replace('\\', '/').trimEnd('/').lowercase()
            if (pat.isEmpty()) continue
            if (pat.contains('/')) {
                val targetPath = if (pat.startsWith("/")) pat else "$lowerRoot/${pat.trimStart('/')}"
                if (lowerPath == targetPath || lowerPath.startsWith("$targetPath/")) {
                    return true
                }
            } else {
                if (lowerName == pat || lowerPath.contains("/$pat/") || lowerPath.endsWith("/$pat")) {
                    return true
                }
            }
        }

        if (!isDirectory && excludedExtensions.isNotEmpty()) {
            for (rawExt in excludedExtensions) {
                val ext = rawExt.trim().lowercase().removePrefix(".")
                if (ext.isNotEmpty() && lowerName.endsWith(".$ext") && lowerName.length > ext.length + 1) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Instantly prunes any cached files/folders matching the user's current `excludedFolders` or
     * `excludedExtensions` from both RAM and `pipe_file_index_v1.tsv` (<5ms, zero disk walk).
     */
    fun pruneExcludedFromIndex(context: Context): List<LocalFileItem> {
        val appCtx = context.applicationContext
        val repo = PipeRepository(appCtx)
        val excludedFolders = repo.loadExcludedFolders()
        val excludedExtensions = repo.loadExcludedExtensions()
        val rootPrefix = Environment.getExternalStorageDirectory().absolutePath
        synchronized(indexWriteLock) {
            val current = memoryFileIndex ?: getCachedStorageFiles(appCtx)
            val filtered = current.filterNot { item ->
                isEntryExcluded(
                    name = item.name,
                    absPath = item.absolutePath,
                    isDirectory = item.isDirectory,
                    excludedFolders = excludedFolders,
                    excludedExtensions = excludedExtensions,
                    rootPrefix = rootPrefix,
                )
            }
            if (filtered.size != current.size) {
                memoryFileIndex = filtered
                writeFileIndexCacheLocked(appCtx, filtered, updateFullTimestamp = false)
            }
            return filtered
        }
    }

    /**
     * Converts an Android SAF `OpenDocumentTree` URI (`content://com.android.externalstorage.documents/tree/primary%3A...`)
     * into an exact filesystem path like `/storage/emulated/0/Audiobooks/!Smart`.
     */
    fun resolveSafTreeUriToPath(uri: Uri): String? {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: return null
        val colon = docId.indexOf(':')
        if (colon <= 0) return null
        val volume = docId.substring(0, colon)
        val relPath = docId.substring(colon + 1).trimStart('/').trimEnd('/')
        val root = if (volume.equals("primary", ignoreCase = true)) {
            Environment.getExternalStorageDirectory().absolutePath
        } else {
            "/storage/$volume"
        }
        return if (relPath.isEmpty()) root else "$root/$relPath"
    }

    private val thumbnailCache = object : android.util.LruCache<String, android.graphics.Bitmap>(48) {}


    fun loadImageThumbnail(path: String, targetPx: Int = 96): android.graphics.Bitmap? {
        val cacheKey = "$path#$targetPx"
        thumbnailCache.get(cacheKey)?.let { return it }
        return runCatching {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > targetPx * 2 && bounds.outHeight / sample > targetPx * 2) {
                sample *= 2
            }
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = android.graphics.BitmapFactory.decodeFile(path, opts)
            if (bmp != null) {
                thumbnailCache.put(cacheKey, bmp)
            }
            bmp
        }.getOrNull()
    }

    /**
     * Shares a local file via `Intent.ACTION_SEND` using `FileProvider`.
     */
    fun shareLocalFile(context: Context, path: String): Boolean {
        val file = File(path)
        if (!file.exists() || file.isDirectory) return false
        val authority = "${context.packageName}.fileprovider"
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, authority, file)
        }.getOrElse { Uri.fromFile(file) }
        val ext = file.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openLocalFileOrFolder(context: Context, path: String): Boolean {
        val file = File(path)
        if (!file.exists()) return false

        if (file.isDirectory) {
            return openDirectory(context, file)
        }

        val authority = "${context.packageName}.fileprovider"
        val contentUri = runCatching {
            FileProvider.getUriForFile(context, authority, file)
        }.getOrElse { Uri.fromFile(file) }

        val ext = file.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(contentUri, mime)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
            true
        }.getOrDefault(false)
    }

    private fun openDirectory(context: Context, dir: File): Boolean {
        // Temporarily relax StrictMode VmPolicy so passing `file:///storage/emulated/0/...` to MiXplorer works directly
        val previousVmPolicy = runCatching { StrictMode.getVmPolicy() }.getOrNull()
        runCatching {
            StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().build())
        }
        try {
            val directFileUri = Uri.fromFile(dir)
            val folderMimes = listOf(
                "resource/folder",
                "vnd.android.cursor.dir/file",
                "vnd.android.document/directory",
            )

            // 1. Try known file managers (MiXplorer Silver, MiXplorer, Solid Explorer, X-plore, Material Files) with real `file://` URI
            for (pkg in DIRECT_FILE_URI_MANAGERS) {
                for (mime in folderMimes) {
                    val launched = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(directFileUri, mime)
                            setPackage(pkg)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        true
                    }.getOrDefault(false)
                    if (launched) return true
                }
            }

            // 2. Try any installed app that resolves `file://` + `"resource/folder"`
            for (mime in folderMimes) {
                val launched = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(directFileUri, mime)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (launched) return true
            }

            // 3. Build official Android ExternalStorageProvider DocumentsContract URI (`primary:Download`, etc.)
            val externalRoot = Environment.getExternalStorageDirectory().absolutePath
            val relPath = if (dir.absolutePath.startsWith(externalRoot)) {
                dir.absolutePath.removePrefix(externalRoot).trimStart('/')
            } else {
                ""
            }
            val docId = if (relPath.isEmpty()) "primary:" else "primary:$relPath"
            val docUri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", docId)

            for (pkg in DOCUMENTS_UI_PACKAGES) {
                val launched = runCatching {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (launched) return true
            }

            return runCatching {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        } finally {
            if (previousVmPolicy != null) {
                runCatching { StrictMode.setVmPolicy(previousVmPolicy) }
            }
        }
    }
}

/**
 * Background `CoroutineWorker` invoked automatically every 1 hour by Android `WorkManager`
 * to refresh the persistent local file & folder index (`pipe_file_index_v1.tsv`).
 */
class HourlyFileIndexWorker(
    appContext: Context,
    params: androidx.work.WorkerParameters,
) : androidx.work.CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!DeviceIntegrationManager.hasAllFilesPermission(applicationContext)) {
            return@withContext Result.success()
        }
        val repo = PipeRepository(applicationContext)
        if (!repo.loadHourlyAutoIndexEnabled()) {
            return@withContext Result.success()
        }
        val bookmarks = repo.loadBookmarks()
        DeviceIntegrationManager.rebuildAndSaveStorageIndex(applicationContext, bookmarks)
        Result.success()
    }
}
