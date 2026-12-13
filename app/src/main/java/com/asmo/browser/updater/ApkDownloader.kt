package com.asmo.browser.updater

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object ApkDownloader {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val BUFFER_SIZE_BYTES = 8 * 1024
    private const val MAX_REDIRECTS = 5

    suspend fun download(
        downloadUrl: String,
        destinationFile: File,
        userAgent: String,
        onProgress: (Float?) -> Unit,
    ): Result<File> {
        if (destinationFile.exists()) {
            destinationFile.delete()
        }
        destinationFile.parentFile?.mkdirs()

        return try {
            val connection = openFollowingRedirects(downloadUrl, userAgent)
            try {
                val contentLength = connection.contentLengthLong
                if (contentLength <= 0L) {
                    onProgress(null)
                } else {
                    onProgress(0f)
                }

                connection.inputStream.use { input ->
                    FileOutputStream(destinationFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE_BYTES)
                        var totalRead = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break
                            output.write(buffer, 0, bytesRead)
                            totalRead += bytesRead
                            if (contentLength > 0L) {
                                val fraction = (totalRead.toFloat() / contentLength.toFloat())
                                    .coerceIn(0f, 1f)
                                onProgress(fraction)
                            }
                        }
                        output.flush()
                    }
                }
                Result.success(destinationFile)
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            destinationFile.delete()
            throw e
        } catch (e: Exception) {
            destinationFile.delete()
            Result.failure(e)
        }
    }

    private fun openFollowingRedirects(initialUrl: String, userAgent: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", userAgent)
            }

            val code = connection.responseCode
            if (code in listOf(
                    HttpURLConnection.HTTP_MOVED_PERM,
                    HttpURLConnection.HTTP_MOVED_TEMP,
                    HttpURLConnection.HTTP_SEE_OTHER,
                    307,
                    308,
                )
            ) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw IOException("Redirect missing Location header (HTTP $code)")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code == HttpURLConnection.HTTP_OK) {
                return connection
            } else {
                connection.disconnect()
                throw IOException("Download failed with HTTP $code")
            }
        }
        throw IOException("Too many redirects while downloading APK")
    }
}
