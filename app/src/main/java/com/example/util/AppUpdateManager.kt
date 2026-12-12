package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val currentVersionName: String,
    val currentVersionCode: Int,
    val latestVersionName: String = "",
    val releaseTitle: String = "",
    val releaseNotes: String = "",
    val releaseUrl: String = "",
    val isUpdateAvailable: Boolean = false
)

sealed class UpdateStatus {
    object Idle : UpdateStatus()
    object Checking : UpdateStatus()
    data class Available(val info: AppUpdateInfo) : UpdateStatus()
    data class UpToDate(val info: AppUpdateInfo) : UpdateStatus()
    data class Error(val message: String) : UpdateStatus()
}

class AppUpdateManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _status = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status: StateFlow<UpdateStatus> = _status.asStateFlow()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun checkForUpdates(owner: String = "atorber", repo: String = "s3-player") {
        if (_status.value is UpdateStatus.Checking) return

        _status.value = UpdateStatus.Checking
        scope.launch(Dispatchers.IO) {
            try {
                val updateInfo = fetchLatestRelease(owner, repo)
                val isNewer = isNewerVersion(updateInfo.latestVersionName, BuildConfig.VERSION_NAME)
                val finalInfo = updateInfo.copy(isUpdateAvailable = isNewer)
                withContext(Dispatchers.Main) {
                    if (isNewer) {
                        _status.value = UpdateStatus.Available(finalInfo)
                    } else {
                        _status.value = UpdateStatus.UpToDate(finalInfo)
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _status.value = UpdateStatus.Error(e.message ?: "检查更新失败，请稍后重试")
                }
            }
        }
    }

    private fun fetchLatestRelease(owner: String, repo: String): AppUpdateInfo {
        val currentName = BuildConfig.VERSION_NAME
        val currentCode = BuildConfig.VERSION_CODE
        val fallbackReleasePageUrl = "https://github.com/$owner/$repo/releases/latest"

        // Strategy 1: GitHub REST API
        try {
            val apiUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"
            val req = Request.Builder()
                .url(apiUrl)
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "AetherS3Player/$currentName")
                .build()

            okHttpClient.newCall(req).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    val json = JSONObject(bodyStr)
                    val tagName = json.optString("tag_name", "").trim()
                    val title = json.optString("name", tagName).trim()
                    val notes = json.optString("body", "").trim()
                    val htmlUrl = json.optString("html_url", "").trim()
                        .ifBlank {
                            if (tagName.isNotBlank()) {
                                "https://github.com/$owner/$repo/releases/tag/$tagName"
                            } else {
                                fallbackReleasePageUrl
                            }
                        }

                    if (tagName.isNotBlank()) {
                        return AppUpdateInfo(
                            currentVersionName = currentName,
                            currentVersionCode = currentCode,
                            latestVersionName = tagName.removePrefix("v").removePrefix("V"),
                            releaseTitle = if (title.isNotBlank()) title else "Release $tagName",
                            releaseNotes = notes,
                            releaseUrl = htmlUrl
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to Strategy 2
        }

        // Strategy 2: Web 302 Redirect Check (No rate limits)
        val noRedirectClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        val webReq = Request.Builder()
            .url(fallbackReleasePageUrl)
            .header("User-Agent", "Mozilla/5.0")
            .build()

        noRedirectClient.newCall(webReq).execute().use { webResp ->
            val location = webResp.header("Location").orEmpty()
            val tag = location.substringAfterLast("/tag/").substringAfterLast("/").trim()

            if (tag.isNotBlank()) {
                val releasePageUrl = if (location.startsWith("http")) {
                    location
                } else {
                    "https://github.com/$owner/$repo/releases/tag/$tag"
                }
                return AppUpdateInfo(
                    currentVersionName = currentName,
                    currentVersionCode = currentCode,
                    latestVersionName = tag.removePrefix("v").removePrefix("V"),
                    releaseTitle = "Release $tag",
                    releaseNotes = "发现 GitHub Release 最新版本 $tag",
                    releaseUrl = releasePageUrl
                )
            }
        }

        throw IOException("无法获取最新版本信息，请检查网络连接")
    }

    fun openReleasePage(info: AppUpdateInfo) {
        val targetUrl = info.releaseUrl.ifBlank {
            "https://github.com/atorber/s3-player/releases/latest"
        }
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        } catch (e: Exception) {
            _status.value = UpdateStatus.Error("无法打开浏览器查看更新: ${e.message}")
        }
    }

    fun dismissUpdate() {
        _status.value = UpdateStatus.Idle
    }

    companion object {
        fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
            val rParts = remoteVersion.trim().removePrefix("v").removePrefix("V")
                .substringBefore("-").split(".")
                .mapNotNull { it.toIntOrNull() }
            val cParts = currentVersion.trim().removePrefix("v").removePrefix("V")
                .substringBefore("-").split(".")
                .mapNotNull { it.toIntOrNull() }

            val maxLen = maxOf(rParts.size, cParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val c = cParts.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }
            return false
        }
    }
}
