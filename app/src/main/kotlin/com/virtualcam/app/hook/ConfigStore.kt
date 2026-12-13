package com.virtualcam.app.hook

import java.io.File

/**
 * The companion app (its own process) and the LSPosed hook (running inside
 * whichever target app, e.g. Zoom, is a *different* process/UID. There is no
 * shared SharedPreferences between them, so settings are passed through a
 * small world-readable file instead.
 *
 * This only works because the file's "others" read bit is set explicitly
 * (see MediaRepository.publish()). No root is needed to read it — only to
 * install the LSPosed module that does the hooking in the first place.
 */
object ConfigStore {

    private const val DIR = "/storage/emulated/0/Android/data/com.virtualcam.app/files"
    private const val CONFIG_FILE = "$DIR/config.txt"

    const val TYPE_VIDEO = "video"
    const val TYPE_IMAGE = "image"

    data class Config(
        val enabled: Boolean,
        val mediaPath: String?,
        val mediaType: String?
    )

    fun read(): Config {
        return try {
            val file = File(CONFIG_FILE)
            if (!file.exists()) return Config(enabled = false, mediaPath = null, mediaType = null)

            val lines = file.readLines().associate { line ->
                val idx = line.indexOf('=')
                if (idx < 0) line to "" else line.substring(0, idx) to line.substring(idx + 1)
            }
            Config(
                enabled = lines["enabled"] == "true",
                mediaPath = lines["mediaPath"]?.takeIf { it.isNotBlank() },
                mediaType = lines["mediaType"]?.takeIf { it.isNotBlank() }
            )
        } catch (t: Throwable) {
            // Never let a bad/missing config crash whatever app we're hooked into.
            Config(enabled = false, mediaPath = null, mediaType = null)
        }
    }

    fun write(enabled: Boolean, mediaPath: String?, mediaType: String?) {
        val file = File(CONFIG_FILE)
        file.parentFile?.mkdirs()
        file.writeText(
            "enabled=$enabled\n" +
                "mediaPath=${mediaPath.orEmpty()}\n" +
                "mediaType=${mediaType.orEmpty()}\n"
        )
        // Readable by every app's UID, not just ours — this is what makes the
        // hook (running as the target app) able to see it at all.
        file.setReadable(true, false)
        file.parentFile?.setReadable(true, false)
        file.parentFile?.setExecutable(true, false)
    }

    fun mediaDir(): String = DIR
}
