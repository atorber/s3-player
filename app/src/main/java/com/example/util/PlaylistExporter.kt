package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import com.example.data.model.S3AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Provides real Android clipboard writing and standard #EXTM3U playlist export to app storage.
 */
object PlaylistExporter {

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return try {
            val clipboard = context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun exportM3u8(
        context: Context,
        tracks: List<S3AudioTrack>,
        urlResolver: (S3AudioTrack) -> String
    ): Result<File> = withContext(Dispatchers.IO) {
        if (tracks.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("当前播放列表为空，无法导出"))
        }
        try {
            val docsDir = context.applicationContext.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: context.applicationContext.filesDir
            if (!docsDir.exists()) docsDir.mkdirs()

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(docsDir, "aether_playlist_$timestamp.m3u8")

            val builder = StringBuilder()
            builder.append("#EXTM3U\n")
            tracks.forEach { track ->
                val durationSec = (track.durationMs / 1000L).coerceAtLeast(-1L)
                val safeTitle = track.title.replace("\n", " ").replace("\r", " ")
                val safeArtist = track.artistOrProject.replace("\n", " ").replace("\r", " ")
                val playableUrl = urlResolver(track).ifBlank { track.streamUrl }
                builder.append("#EXTINF:$durationSec,$safeArtist - $safeTitle\n")
                builder.append(playableUrl).append("\n")
            }

            outFile.writeText(builder.toString(), Charsets.UTF_8)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
