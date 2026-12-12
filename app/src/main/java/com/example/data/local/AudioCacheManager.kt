package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.S3AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Manages real local audio file caching inside app-private cacheDir/aether_audio_cache.
 * Uses deterministic SHA-256 filenames so S3 keys with Unicode/spaces/slashes are always safe.
 */
class AudioCacheManager(
    context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    private val cacheDir = File(context.applicationContext.cacheDir, "aether_audio_cache").apply {
        if (!exists()) mkdirs()
    }

    private fun targetFileFor(track: S3AudioTrack): File {
        val ext = track.key.substringAfterLast('.', track.format.lowercase())
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "audio" }
        val hash = sha256("${track.bucketName}:${track.key}")
        return File(cacheDir, "$hash.$ext")
    }

    fun getCachedFile(track: S3AudioTrack): File? {
        val file = targetFileFor(track)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun isCached(track: S3AudioTrack): Boolean = getCachedFile(track) != null

    suspend fun cacheTrack(track: S3AudioTrack, downloadUrl: String): Result<File> = withContext(Dispatchers.IO) {
        if (downloadUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("无效的音频下载地址"))
        }
        val target = targetFileFor(track)
        if (target.exists() && target.length() > 0L) {
            return@withContext Result.success(target)
        }
        val tmpFile = File(cacheDir, "${target.name}.tmp")
        try {
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val request = Request.Builder().url(downloadUrl).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        Exception("下载失败 [HTTP ${response.code}]")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(Exception("远端响应体为空"))

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!tmpFile.renameTo(target)) {
                tmpFile.copyTo(target, overwrite = true)
                tmpFile.delete()
            }
            Result.success(target)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cache track ${track.key}: ${e.message}", e)
            runCatching { tmpFile.delete() }
            Result.failure(e)
        }
    }

    suspend fun removeCachedTrack(track: S3AudioTrack): Boolean = withContext(Dispatchers.IO) {
        val target = targetFileFor(track)
        if (target.exists()) target.delete() else false
    }

    suspend fun clearAllCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        cacheDir.listFiles()?.forEach { file ->
            val len = file.length()
            if (file.delete()) {
                freed += len
            }
        }
        freed
    }

    suspend fun calculateCacheSizeBytes(): Long = withContext(Dispatchers.IO) {
        cacheDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".tmp") }
            ?.sumOf { it.length() }
            ?: 0L
    }

    private fun sha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "AudioCacheManager"
    }
}
