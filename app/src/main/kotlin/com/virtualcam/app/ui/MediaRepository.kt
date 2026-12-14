package com.virtualcam.app.ui

import android.content.Context
import android.net.Uri
import com.virtualcam.app.hook.ConfigStore
import java.io.File

class MediaRepository(private val context: Context) {

    /**
     * Copies the picked video/photo into the shared folder the hook reads from.
     * Returns null on success, or an error message to show the user on failure.
     */
    fun publish(uri: Uri, type: String): String? {
        return try {
            val extension = if (type == ConfigStore.TYPE_VIDEO) "mp4" else "jpg"
            val outFile = File(ConfigStore.mediaDir(), "current_media.$extension")
            outFile.parentFile?.mkdirs()

            val input = context.contentResolver.openInputStream(uri)
                ?: return "Couldn't open that file (no input stream)"
            input.use { stream ->
                outFile.outputStream().use { output -> stream.copyTo(output) }
            }

            outFile.setReadable(true, false)
            ConfigStore.write(enabled = currentEnabled(), mediaPath = outFile.absolutePath, mediaType = type)
            null
        } catch (t: Throwable) {
            "Couldn't read that file: ${t.javaClass.simpleName}: ${t.message}"
        }
    }

    fun setEnabled(enabled: Boolean) {
        val cfg = ConfigStore.read()
        ConfigStore.write(enabled = enabled, mediaPath = cfg.mediaPath, mediaType = cfg.mediaType)
    }

    fun currentConfig() = ConfigStore.read()

    private fun currentEnabled() = ConfigStore.read().enabled
}
