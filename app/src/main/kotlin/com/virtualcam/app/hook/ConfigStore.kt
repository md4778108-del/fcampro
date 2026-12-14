package com.virtualcam.app.hook

import android.os.Environment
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
 *
 * The directory is resolved at runtime via Environment.getExternalStorageDirectory()
 * rather than hardcoded to "/storage/emulated/0": some devices/emulators (seen on
 * LDPlayer) mount primary storage under a different user index, so a hardcoded
 * "0" silently points at a path that was never created, and every read/write
 * fails with FileNotFoundException. This call needs no Context and no
 * permission, and resolves to the same physical path in both the companion
 * app's process and whichever process the hook is running inside, as long as
 * both run under the same device user.
 *
 * It lives in a plain top-level "VirtualCam" folder (e.g. "Internal storage/
 * VirtualCam") rather than under the hidden Android/data/<package> path, so
 * the user can see it, browse it, and manually drop/replace a file in it from
 * any ordinary file manager app.
 */
object ConfigStore {

    private val DIR: String
        get() = "${Environment.getExternalStorageDirectory().absolutePath}/VirtualCam"
    private val CONFIG_FILE: String
        get() = "$DIR/config.txt"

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
