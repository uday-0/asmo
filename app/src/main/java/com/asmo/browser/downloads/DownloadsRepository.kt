package com.asmo.browser.downloads

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.MimeTypeMap
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class DownloadRecord(
    val id: String,
    val downloadManagerId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val statusLabel: String,
    val createdAtMs: Long,
)

class DownloadsRepository(context: Context) {
    private val appContext = context.applicationContext
    private val downloadManager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
    private val storeFile = File(appContext.filesDir, FILE_NAME)

    private val _records = MutableStateFlow(loadRecords())
    val records: StateFlow<List<DownloadRecord>> = _records.asStateFlow()

    fun enqueueDownload(
        url: String,
        suggestedFileName: String? = null,
    ): DownloadRecord? {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }

        val dm = downloadManager ?: return null
        val fileName = deriveSafeFileName(cleanUrl, suggestedFileName)
        val mime = guessMimeType(fileName)

        val request = runCatching {
            DownloadManager.Request(Uri.parse(cleanUrl)).apply {
                setTitle(fileName)
                setDescription("Downloading with Asmo")
                if (!mime.isNullOrBlank()) {
                    setMimeType(mime)
                }
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
            }
        }.getOrNull() ?: return null

        val dmId = runCatching { dm.enqueue(request) }.getOrDefault(-1L)
        if (dmId < 0L) return null

        val record = DownloadRecord(
            id = UUID.randomUUID().toString(),
            downloadManagerId = dmId,
            fileName = fileName,
            url = cleanUrl,
            mimeType = mime ?: "application/octet-stream",
            statusLabel = "Downloading",
            createdAtMs = System.currentTimeMillis(),
        )
        val updated = listOf(record) + _records.value
        _records.value = updated
        saveRecords(updated)
        return record
    }

    fun refreshStatuses() {
        val dm = downloadManager ?: return
        val current = _records.value
        if (current.isEmpty()) return

        val ids = current.map { it.downloadManagerId }.filter { it >= 0L }.toLongArray()
        if (ids.isEmpty()) return

        val statusByDmId = mutableMapOf<Long, String>()
        runCatching {
            val query = DownloadManager.Query().setFilterById(*ids)
            dm.query(query)?.use { cursor ->
                val idCol = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                while (cursor.moveToNext()) {
                    if (idCol >= 0 && statusCol >= 0) {
                        val id = cursor.getLong(idCol)
                        val label = when (cursor.getInt(statusCol)) {
                            DownloadManager.STATUS_SUCCESSFUL -> "Completed"
                            DownloadManager.STATUS_FAILED -> "Failed"
                            DownloadManager.STATUS_PAUSED -> "Paused"
                            DownloadManager.STATUS_PENDING -> "Pending"
                            else -> "Downloading"
                        }
                        statusByDmId[id] = label
                    }
                }
            }
        }

        val updated = current.map { item ->
            val nextLabel = statusByDmId[item.downloadManagerId]
            if (nextLabel != null && nextLabel != item.statusLabel) {
                item.copy(statusLabel = nextLabel)
            } else {
                item
            }
        }
        if (updated != current) {
            _records.value = updated
            saveRecords(updated)
        }
    }

    fun openDownload(record: DownloadRecord): Boolean {
        val dm = downloadManager ?: return false
        val uri = runCatching { dm.getUriForDownloadedFile(record.downloadManagerId) }.getOrNull()
            ?: return false

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, record.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    fun deleteDownload(record: DownloadRecord) {
        runCatching {
            if (record.downloadManagerId >= 0L) {
                downloadManager?.remove(record.downloadManagerId)
            }
        }
        val next = _records.value.filterNot { it.id == record.id }
        _records.value = next
        saveRecords(next)
    }

    private fun deriveSafeFileName(url: String, suggested: String?): String {
        val rawCandidate = suggested?.trim()?.takeIf { it.isNotBlank() }
            ?: Uri.parse(url).lastPathSegment?.substringBefore('?')?.takeIf { it.isNotBlank() }
            ?: "asmo_download_${System.currentTimeMillis()}"
        val sanitized = rawCandidate.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return if (sanitized.contains('.')) sanitized else "$sanitized.bin"
    }

    private fun guessMimeType(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isEmpty()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }

    private fun loadRecords(): List<DownloadRecord> {
        val raw = runCatching {
            if (storeFile.exists() && storeFile.isFile) storeFile.readText() else null
        }.getOrNull() ?: return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").ifBlank { continue }
                    add(
                        DownloadRecord(
                            id = id,
                            downloadManagerId = obj.optLong("dmId", -1L),
                            fileName = obj.optString("fileName", "download"),
                            url = obj.optString("url", ""),
                            mimeType = obj.optString("mimeType", "application/octet-stream"),
                            statusLabel = obj.optString("statusLabel", "Completed"),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRecords(list: List<DownloadRecord>) {
        val array = JSONArray()
        list.take(200).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("dmId", item.downloadManagerId)
                    put("fileName", item.fileName)
                    put("url", item.url)
                    put("mimeType", item.mimeType)
                    put("statusLabel", item.statusLabel)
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

        fun looksLikeDownloadableFileUrl(url: String): Boolean {
            val path = url.substringBefore('?').substringBefore('#').lowercase()
            return DOWNLOADABLE_EXTENSIONS.any { path.endsWith(".$it") }
        }

        private val DOWNLOADABLE_EXTENSIONS = setOf(
            "apk", "zip", "rar", "7z", "tar", "gz", "pdf", "doc", "docx",
            "xls", "xlsx", "ppt", "pptx", "csv", "mp3", "wav", "flac",
            "mp4", "mkv", "webm", "dmg", "exe", "iso", "epub", "torrent",
        )
    }
}
