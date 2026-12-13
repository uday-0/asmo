package com.asmo.browser.updater

import com.asmo.browser.config.AppConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException
import org.json.JSONObject

sealed interface ReleaseFetchResult {
    data class Success(val release: ReleaseInfo?) : ReleaseFetchResult
    data object NoReleaseFound : ReleaseFetchResult
    data class Error(val message: String, val httpCode: Int? = null) : ReleaseFetchResult
}

object GitHubReleaseClient {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 15_000

    fun fetchLatestRelease(
        userAgent: String,
        endpointUrl: String = AppConfig.GITHUB_LATEST_RELEASE_URL,
    ): ReleaseFetchResult {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", userAgent)
            }

            val statusCode = connection.responseCode
            when (statusCode) {
                HttpURLConnection.HTTP_OK -> {
                    val payload = connection.inputStream.bufferedReader().use { it.readText() }
                    ReleaseFetchResult.Success(parseReleaseJson(payload))
                }
                HttpURLConnection.HTTP_NOT_FOUND -> ReleaseFetchResult.NoReleaseFound
                else -> ReleaseFetchResult.Error(
                    message = "HTTP $statusCode",
                    httpCode = statusCode,
                )
            }
        } catch (e: IOException) {
            ReleaseFetchResult.Error(e.message ?: "Network error")
        } catch (e: JSONException) {
            ReleaseFetchResult.Error(e.message ?: "Invalid release metadata")
        } finally {
            connection?.disconnect()
        }
    }

    internal fun parseReleaseJson(jsonText: String): ReleaseInfo? {
        val json = JSONObject(jsonText)
        val rawTag = json.optString("tag_name", "").trim()
        if (rawTag.isEmpty()) return null

        val normalizedVersion = rawTag.removePrefix("v").removePrefix("V")
        val releaseNotes = json.optString("body", "").trim()
        val assets = json.optJSONArray("assets") ?: return null

        var apkUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name", "")
            val downloadUrl = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                apkUrl = downloadUrl
                break
            }
        }

        val resolvedApkUrl = apkUrl ?: return null
        return ReleaseInfo(
            versionName = normalizedVersion,
            tagName = rawTag,
            releaseNotes = releaseNotes,
            apkDownloadUrl = resolvedApkUrl,
        )
    }
}
