package com.asmo.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AsmoDownloadManagerTest {

    @Test
    fun `progress fraction and percent handle determinate and indeterminate sizes cleanly`() {
        assertNull(AsmoDownloadManager.computeProgressFraction(0L, -1L))
        assertNull(AsmoDownloadManager.computeProgressPercent(1024L, 0L))

        assertEquals(0.30f, AsmoDownloadManager.computeProgressFraction(300L, 1000L)!!, 0.001f)
        assertEquals(30, AsmoDownloadManager.computeProgressPercent(300L, 1000L))

        assertEquals(1.0f, AsmoDownloadManager.computeProgressFraction(2500L, 1000L)!!, 0.001f)
        assertEquals(100, AsmoDownloadManager.computeProgressPercent(2500L, 1000L))
    }

    @Test
    fun `byte formatter formats B KB MB GB cleanly and summaries match active states`() {
        assertEquals("0 B", AsmoDownloadManager.formatByteCount(0L))
        assertEquals("512 B", AsmoDownloadManager.formatByteCount(512L))
        assertEquals("1.5 KB", AsmoDownloadManager.formatByteCount(1536L))
        assertEquals("14.2 MB", AsmoDownloadManager.formatByteCount((14.2 * 1024.0 * 1024.0).toLong()))
        assertEquals("1.50 GB", AsmoDownloadManager.formatByteCount((1.5 * 1024.0 * 1024.0 * 1024.0).toLong()))

        assertEquals("Queued", AsmoDownloadManager.formatProgressSummary(DownloadStatus.PENDING, 0L, -1L))
        assertEquals("Starting...", AsmoDownloadManager.formatProgressSummary(DownloadStatus.RUNNING, 0L, -1L))
        assertEquals(
            "14.2 MB / 48.0 MB · 30%",
            AsmoDownloadManager.formatProgressSummary(
                status = DownloadStatus.RUNNING,
                bytesDownloaded = (14.2 * 1024.0 * 1024.0).toLong(),
                totalBytes = (48.0 * 1024.0 * 1024.0).toLong(),
            ),
        )
        assertEquals("Failed", AsmoDownloadManager.formatProgressSummary(DownloadStatus.FAILED, 100L, 1000L))
        assertEquals("Completed · 2.0 MB", AsmoDownloadManager.formatProgressSummary(DownloadStatus.COMPLETED, 2L * 1024L * 1024L, 2L * 1024L * 1024L))
    }

    @Test
    fun `download url detector matches all supported extensions and skips normal html pages`() {
        val downloadableUrls = listOf(
            "https://example.com/files/manual.pdf",
            "https://example.com/builds/archive.zip?download=1",
            "https://github.com/uday-0/asmo/releases/download/v1.0/app-release.apk#top",
            "https://media.example.org/track.mp3",
            "https://video.example.org/clip.mp4",
            "https://img.example.org/photo.png",
            "https://img.example.org/cover.jpg",
            "https://img.example.org/avatar.webp",
            "https://docs.example.org/report.doc",
            "https://docs.example.org/report.docx",
            "https://docs.example.org/sheet.xls",
            "https://docs.example.org/sheet.xlsx",
            "https://releases.example.org/source.tar.gz",
            "https://releases.example.org/bundle.7z",
            "https://releases.example.org/bundle.rar",
        )
        downloadableUrls.forEach { url ->
            assertTrue("Expected downloadable URL: $url", AsmoDownloadManager.looksLikeDownloadableFileUrl(url))
        }

        val webPageUrls = listOf(
            "https://www.google.com/search?q=pdf",
            "https://m.youtube.com/watch?v=dQw4w9WgXcQ",
            "https://www.reddit.com/r/androiddev/comments/123/article.html",
            "https://github.com/uday-0/asmo",
            "https://example.com/",
            "ftp://example.com/file.zip",
            "not-a-url.pdf",
        )
        webPageUrls.forEach { url ->
            assertFalse("Expected non-downloadable webpage URL: $url", AsmoDownloadManager.looksLikeDownloadableFileUrl(url))
        }
    }

    @Test
    fun `active download filter controls pinned settings card visibility cleanly`() {
        val items = listOf(
            DownloadItem("1", 10L, "queued.zip", "https://a.com/queued.zip", "application/zip", DownloadStatus.PENDING, 0L, -1L, null, 1L),
            DownloadItem("2", 11L, "running.apk", "https://a.com/running.apk", "application/vnd.android.package-archive", DownloadStatus.RUNNING, 50L, 100L, null, 2L),
            DownloadItem("3", 12L, "paused.mp4", "https://a.com/paused.mp4", "video/mp4", DownloadStatus.PAUSED, 25L, 100L, null, 3L),
            DownloadItem("4", 13L, "done.pdf", "https://a.com/done.pdf", "application/pdf", DownloadStatus.COMPLETED, 100L, 100L, null, 4L),
            DownloadItem("5", 14L, "bad.rar", "https://a.com/bad.rar", "application/vnd.rar", DownloadStatus.FAILED, 10L, 100L, null, 5L),
        )
        val active = AsmoDownloadManager.filterActiveDownloads(items)
        assertEquals(listOf("1", "2", "3"), active.map { it.id })

        val doneOnly = items.filter { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED }
        assertTrue(AsmoDownloadManager.filterActiveDownloads(doneOnly).isEmpty())
    }
}
