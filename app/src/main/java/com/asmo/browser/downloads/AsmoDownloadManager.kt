package com.asmo.browser.downloads

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import android.webkit.WebSettings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class DownloadStatus(val wireKey: String, val label: String) {
    PENDING("pending", "Queued"),
    RUNNING("running", "Downloading"),
    PAUSED("paused", "Paused"),
    COMPLETED("completed", "Completed"),
    FAILED("failed", "Failed"),
    ;

    companion object {
        fun fromWireKey(key: String?): DownloadStatus {
            return when (key?.trim()?.lowercase()) {
                "pending", "queued" -> PENDING
                "running", "downloading" -> RUNNING
                "paused" -> PAUSED
                "completed" -> COMPLETED
                "failed" -> FAILED
                else -> COMPLETED
            }
        }
    }
}

data class DownloadItem(
    val id: String,
    val downloadManagerId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val status: DownloadStatus,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val referer: String? = null,
    val createdAtMs: Long,
) {
    val isActive: Boolean
        get() = status == DownloadStatus.PENDING ||
            status == DownloadStatus.RUNNING ||
            status == DownloadStatus.PAUSED

    val statusLabel: String
        get() = status.label

    val progressFraction: Float?
        get() = AsmoDownloadManager.computeProgressFraction(bytesDownloaded, totalBytes)

    val progressPercent: Int?
        get() = AsmoDownloadManager.computeProgressPercent(bytesDownloaded, totalBytes)

    val formattedProgressSummary: String
        get() = AsmoDownloadManager.formatProgressSummary(
            status = status,
            bytesDownloaded = bytesDownloaded,
            totalBytes = totalBytes,
        )
}

class AsmoDownloadManager(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val systemDownloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
    private val storeFile = File(appContext.filesDir, FILE_NAME)
    private val defaultUserAgent: String by lazy {
        runCatching { WebSettings.getDefaultUserAgent(appContext) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Mobile Safari/537.36"
    }

    private val _downloads = MutableStateFlow(loadRecords())
    val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    val activeDownloads: StateFlow<List<DownloadItem>> = downloads
        .map(::filterActiveDownloads)
        .stateIn(scope, SharingStarted.Eagerly, filterActiveDownloads(_downloads.value))

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var pollJob: Job? = null
    private var receiverRegistered = false
    private val completeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {
                refreshStatuses()
            }
        }
    }

    init {
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                completeReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                ContextCompat.RECEIVER_EXPORTED,
            )
            receiverRegistered = true
        }
        if (_downloads.value.any { it.isActive }) {
            refreshStatuses()
            ensurePollingLoopRunning()
        }
    }

    fun enqueueDownload(
        url: String,
        suggestedFileName: String? = null,
        referer: String? = null,
        userAgent: String? = null,
        cookieHeader: String? = null,
    ): DownloadItem? {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }

        val dm = systemDownloadManager ?: return null
        val fileName = deriveSafeFileName(cleanUrl, suggestedFileName)
        val mime = guessMimeType(fileName)

        val request = runCatching {
            DownloadManager.Request(Uri.parse(cleanUrl)).apply {
                setTitle(fileName)
                setDescription("Downloading with Asmo")
                if (!mime.isNullOrBlank()) {
                    setMimeType(mime)
                }
                val resolvedUa = userAgent?.trim()?.takeIf { it.isNotBlank() } ?: defaultUserAgent
                addRequestHeader("User-Agent", resolvedUa)
                referer?.trim()?.takeIf {
                    it.startsWith("http://", ignoreCase = true) ||
                        it.startsWith("https://", ignoreCase = true)
                }?.let { validReferer ->
                    addRequestHeader("Referer", validReferer)
                }
                cookieHeader?.trim()?.takeIf { it.isNotEmpty() }?.let { validCookie ->
                    addRequestHeader("Cookie", validCookie)
                }
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
        }.getOrNull() ?: return null

        val dmId = runCatching { dm.enqueue(request) }.getOrDefault(-1L)
        if (dmId < 0L) return null

        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            downloadManagerId = dmId,
            fileName = fileName,
            url = cleanUrl,
            mimeType = mime ?: "application/octet-stream",
            status = DownloadStatus.PENDING,
            bytesDownloaded = 0L,
            totalBytes = -1L,
            referer = referer?.trim()?.takeIf { it.isNotBlank() },
            createdAtMs = System.currentTimeMillis(),
        )
        val updated = listOf(item) + _downloads.value
        _downloads.value = updated
        saveRecords(updated)
        _events.tryEmit("Downloading ${item.fileName}...")
        ensurePollingLoopRunning()
        return item
    }

    fun refreshStatuses() {
        val dm = systemDownloadManager ?: return
        val current = _downloads.value
        if (current.isEmpty()) return

        val ids = current.map { it.downloadManagerId }.filter { it >= 0L }.toLongArray()
        if (ids.isEmpty()) return

        data class QuerySnapshot(
            val status: DownloadStatus,
            val downloaded: Long,
            val total: Long,
        )

        val snapshotByDmId = mutableMapOf<Long, QuerySnapshot>()
        runCatching {
            val query = DownloadManager.Query().setFilterById(*ids)
            dm.query(query)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val dlBytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalBytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                while (cursor.moveToNext()) {
                    if (idCol >= 0 && statusCol >= 0) {
                        val id = cursor.getLong(idCol)
                        val mappedStatus = when (cursor.getInt(statusCol)) {
                            DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETED
                            DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                            DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                            DownloadManager.STATUS_PENDING -> DownloadStatus.PENDING
                            DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING
                            else -> DownloadStatus.RUNNING
                        }
                        val dlBytes = if (dlBytesCol >= 0) cursor.getLong(dlBytesCol).coerceAtLeast(0L) else 0L
                        val totalBytes = if (totalBytesCol >= 0) cursor.getLong(totalBytesCol) else -1L
                        snapshotByDmId[id] = QuerySnapshot(
                            status = mappedStatus,
                            downloaded = dlBytes,
                            total = totalBytes,
                        )
                    }
                }
            }
        }

        var statusChanged = false
        val updated = current.map { item ->
            val snap = snapshotByDmId[item.downloadManagerId]
            if (snap != null) {
                val resolvedDownloaded = if (snap.status == DownloadStatus.COMPLETED && snap.total > 0L) {
                    maxOf(snap.downloaded, snap.total)
                } else {
                    snap.downloaded
                }
                if (snap.status != item.status) {
                    statusChanged = true
                }
                item.copy(
                    status = snap.status,
                    bytesDownloaded = resolvedDownloaded,
                    totalBytes = snap.total,
                )
            } else if (item.isActive) {
                // Entry was cleared externally from system DownloadManager
                statusChanged = true
                item.copy(status = DownloadStatus.FAILED)
            } else {
                item
            }
        }

        if (updated != current) {
            _downloads.value = updated
            if (statusChanged) {
                saveRecords(updated)
            }
        }
        if (updated.any { it.isActive }) {
            ensurePollingLoopRunning()
        }
    }

    fun cancelDownload(item: DownloadItem) {
        runCatching {
            if (item.downloadManagerId >= 0L) {
                systemDownloadManager?.remove(item.downloadManagerId)
            }
        }
        val next = _downloads.value.filterNot { it.id == item.id }
        _downloads.value = next
        saveRecords(next)
    }

    fun retryDownload(item: DownloadItem, userAgent: String? = null): DownloadItem? {
        cancelDownload(item)
        return enqueueDownload(
            url = item.url,
            suggestedFileName = item.fileName,
            referer = item.referer,
            userAgent = userAgent,
        )
    }

    fun openDownload(item: DownloadItem): Boolean {
        val dm = systemDownloadManager
        val dmUri = if (dm != null && item.downloadManagerId >= 0L) {
            runCatching { dm.getUriForDownloadedFile(item.downloadManagerId) }.getOrNull()
        } else {
            null
        }
        val uri = dmUri ?: run {
            @Suppress("DEPRECATION")
            val publicFile = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                item.fileName,
            )
            if (publicFile.exists() && publicFile.isFile) {
                runCatching {
                    FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        publicFile,
                    )
                }.getOrNull()
            } else {
                null
            }
        } ?: return false

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    fun deleteDownload(item: DownloadItem) {
        cancelDownload(item)
    }

    fun destroy() {
        pollJob?.cancel()
        pollJob = null
        if (receiverRegistered) {
            receiverRegistered = false
            runCatching { appContext.unregisterReceiver(completeReceiver) }
        }
    }

    private fun ensurePollingLoopRunning() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                refreshStatuses()
                if (_downloads.value.none { it.isActive }) {
                    break
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun loadRecords(): List<DownloadItem> {
        val raw = runCatching {
            if (storeFile.exists() && storeFile.isFile) storeFile.readText() else null
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").ifBlank { continue }
                    val statusWire = obj.optString("status", "")
                        .ifBlank { obj.optString("statusLabel", "completed") }
                    add(
                        DownloadItem(
                            id = id,
                            downloadManagerId = obj.optLong("dmId", -1L),
                            fileName = obj.optString("fileName", "download"),
                            url = obj.optString("url", ""),
                            mimeType = obj.optString("mimeType", "application/octet-stream"),
                            status = DownloadStatus.fromWireKey(statusWire),
                            bytesDownloaded = obj.optLong("bytesDownloaded", 0L).coerceAtLeast(0L),
                            totalBytes = obj.optLong("totalBytes", -1L),
                            referer = obj.optString("referer", "").ifBlank { null },
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRecords(list: List<DownloadItem>) {
        val array = JSONArray()
        list.take(200).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dmId", item.downloadManagerId)
                    put("fileName", item.fileName)
                    put("url", item.url)
                    put("mimeType", item.mimeType)
                    put("status", item.status.wireKey)
                    put("statusLabel", item.statusLabel)
                    put("bytesDownloaded", item.bytesDownloaded)
                    put("totalBytes", item.totalBytes)
                    put("referer", item.referer ?: "")
                    put("createdAtMs", item.createdAtMs)
                },
            )
        }
        runCatching {
            storeFile.writeText(array.toString())
        }
    }

    companion object {
        private const val FILE_NAME = "downloads.json"
        private const val POLL_INTERVAL_MS = 500L

        private val DOWNLOADABLE_EXTENSIONS = setOf(
            "apk", "zip", "rar", "7z", "tar", "tar.gz", "tgz", "gz",
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv",
            "mp3", "wav", "flac", "aac", "m4a", "ogg",
            "mp4", "mkv", "webm", "mov",
            "png", "jpg", "jpeg", "webp",
            "dmg", "exe", "iso", "epub", "torrent",
        )

        fun looksLikeDownloadableFileUrl(url: String): Boolean {
            val trimmed = url.trim()
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return false
            }
            val withoutQuery = trimmed.substringBefore('?').substringBefore('#').lowercase(Locale.US)
            val afterScheme = withoutQuery.substringAfter("://")
            val firstSlash = afterScheme.indexOf('/')
            if (firstSlash < 0 || firstSlash == afterScheme.lastIndex) return false
            val path = afterScheme.substring(firstSlash)
            return DOWNLOADABLE_EXTENSIONS.any { ext -> path.endsWith(".$ext") }
        }

        fun deriveSafeFileName(url: String, suggested: String?): String {
            val fromSuggested = suggested?.trim()?.takeIf { it.isNotBlank() }
            val fromPath = runCatching {
                val noQuery = url.substringBefore('?').substringBefore('#')
                noQuery.substringAfterLast('/', "").takeIf { it.isNotBlank() }
            }.getOrNull()
            val rawCandidate = fromSuggested ?: fromPath ?: "asmo_download_${System.currentTimeMillis()}"
            val sanitized = rawCandidate.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            return if (sanitized.contains('.')) sanitized else "$sanitized.bin"
        }

        fun guessMimeType(fileName: String): String? {
            val lower = fileName.lowercase(Locale.US)
            if (lower.endsWith(".tar.gz")) return "application/gzip"
            val ext = lower.substringAfterLast('.', "")
            if (ext.isEmpty()) return null
            return runCatching {
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            }.getOrNull() ?: when (ext) {
                "pdf" -> "application/pdf"
                "apk" -> "application/vnd.android.package-archive"
                "zip" -> "application/zip"
                "7z" -> "application/x-7z-compressed"
                "rar" -> "application/vnd.rar"
                "mp3" -> "audio/mpeg"
                "mp4" -> "video/mp4"
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                else -> null
            }
        }

        fun filterActiveDownloads(items: List<DownloadItem>): List<DownloadItem> {
            return items.filter { it.isActive }
        }

        fun computeProgressFraction(bytesDownloaded: Long, totalBytes: Long): Float? {
            if (totalBytes <= 0L) return null
            val safeDownloaded = bytesDownloaded.coerceAtLeast(0L)
            return (safeDownloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
        }

        fun computeProgressPercent(bytesDownloaded: Long, totalBytes: Long): Int? {
            val fraction = computeProgressFraction(bytesDownloaded, totalBytes) ?: return null
            return (fraction * 100f).roundToInt().coerceIn(0, 100)
        }

        fun formatByteCount(bytes: Long): String {
            val safe = bytes.coerceAtLeast(0L)
            return when {
                safe < 1024L -> "$safe B"
                safe < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024.0)
                safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
                else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            }
        }

        fun formatProgressSummary(
            status: DownloadStatus,
            bytesDownloaded: Long,
            totalBytes: Long,
        ): String {
            return when (status) {
                DownloadStatus.PENDING -> "Queued"
                DownloadStatus.COMPLETED -> {
                    if (totalBytes > 0L) "Completed · ${formatByteCount(totalBytes)}" else "Completed"
                }
                DownloadStatus.FAILED -> "Failed"
                DownloadStatus.PAUSED -> {
                    if (totalBytes > 0L) {
                        "Paused · ${formatByteCount(bytesDownloaded)} / ${formatByteCount(totalBytes)}"
                    } else {
                        "Paused · ${formatByteCount(bytesDownloaded)}"
                    }
                }
                DownloadStatus.RUNNING -> {
                    val pct = computeProgressPercent(bytesDownloaded, totalBytes)
                    if (totalBytes > 0L && pct != null) {
                        "${formatByteCount(bytesDownloaded)} / ${formatByteCount(totalBytes)} · $pct%"
                    } else if (bytesDownloaded > 0L) {
                        formatByteCount(bytesDownloaded)
                    } else {
                        "Starting..."
                    }
                }
            }
        }
    }
}
