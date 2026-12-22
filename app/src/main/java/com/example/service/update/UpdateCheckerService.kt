package com.example.service.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestTag: String,
    val downloadUrl: String,
    val releaseNotesSummary: String
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Checks GitHub Releases ONLY when triggered by the user or when the opt-in
 * auto-check preference is enabled (OFF by default). Never uploads any user data.
 */
class UpdateCheckerService {

    companion object {
        private const val REPO_OWNER = "nelymsjnrprog"
        private const val REPO_NAME = "PayAlarm-2"
        private const val EXPECTED_APK_NAME = "PayAlarm.apk"
        private const val LATEST_API_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val ALLOWED_DOWNLOAD_PREFIX =
            "https://github.com/$REPO_OWNER/$REPO_NAME/"
        const val FALLBACK_DOWNLOAD_URL =
            "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest/download/$EXPECTED_APK_NAME"

        private const val TIMEOUT_MS = 10_000
    }

    suspend fun checkForUpdate(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PayAlarm-Android/$currentVersionName")
            }

            val code = connection.responseCode
            if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext UpdateCheckResult.Error("No published release found yet.")
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("Could not reach GitHub (HTTP $code).")
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.Error("Invalid release response.")
            }

            if (compareVersions(tagName, currentVersionName) <= 0) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val downloadUrl = extractSafeApkUrl(json) ?: FALLBACK_DOWNLOAD_URL
            val rawNotes = json.optString("body").trim()
            val summary = rawNotes.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                .orEmpty()
                .take(180)

            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    latestTag = tagName,
                    downloadUrl = downloadUrl,
                    releaseNotesSummary = summary
                )
            )
        } catch (_: Exception) {
            UpdateCheckResult.Error("Offline or unable to check GitHub right now.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractSafeApkUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (name.equals(EXPECTED_APK_NAME, ignoreCase = true) &&
                url.startsWith(ALLOWED_DOWNLOAD_PREFIX)
            ) {
                return url
            }
        }
        return null
    }

    internal fun compareVersions(remote: String, local: String): Int {
        val rParts = normalizeVersion(remote)
        val lParts = normalizeVersion(local)
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun normalizeVersion(version: String): List<Int> {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .split(".")
            .map { segment -> segment.filter { it.isDigit() }.toIntOrNull() ?: 0 }
    }
}
