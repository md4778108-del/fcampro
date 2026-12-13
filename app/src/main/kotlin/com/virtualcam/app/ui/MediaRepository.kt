package com.virtualcam.app.ui

import android.content.Context
import android.net.Uri
import com.virtualcam.app.hook.ConfigStore
import java.io.File

class MediaRepository(private val context: Context) {

    /** Copies the picked video/photo into the shared folder the hook reads from. */
    fun publish(uri: Uri, type: String): Boolean {
        return try {
            val extension = if (type == ConfigStore.TYPE_VIDEO) "mp4" else "jpg"
            val outFile = File(ConfigStore.mediaDir(), "current_media.$extension")
            outFile.parentFile?.mkdirs()

            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return false

            outFile.setReadable(true, false)
            ConfigStore.write(enabled = currentEnabled(), mediaPath = outFile.absolutePath, mediaType = type)
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun setEnabled(enabled: Boolean) {
        val cfg = ConfigStore.read()
        ConfigStore.write(enabled = enabled, mediaPath = cfg.mediaPath, mediaType = cfg.mediaType)
    }

    fun currentConfig() = ConfigStore.read()

    private fun currentEnabled() = ConfigStore.read().enabled
}
