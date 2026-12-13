package com.virtualcam.app.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import com.virtualcam.app.hook.ConfigStore

/**
 * Wraps whichever media the user picked (video or photo) and hands back
 * "the frame to show right now" for a given target resolution.
 *
 * For video this re-seeks a MediaMetadataRetriever by wall-clock time modulo
 * the clip's duration, so the loop is cheap but not frame-accurate — good
 * enough for a fake preview, not for anything that needs exact timing.
 */
class FrameSource(mediaPath: String, private val mediaType: String) {

    private var retriever: MediaMetadataRetriever? = null
    private var durationMs: Long = 0L
    private var staticBitmap: Bitmap? = null
    private val startedAt = System.currentTimeMillis()

    init {
        when (mediaType) {
            ConfigStore.TYPE_VIDEO -> {
                retriever = MediaMetadataRetriever().apply {
                    runCatching { setDataSource(mediaPath) }
                }
                durationMs = retriever
                    ?.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            }
            ConfigStore.TYPE_IMAGE -> {
                staticBitmap = BitmapFactory.decodeFile(mediaPath)
            }
        }
    }

    fun currentFrame(width: Int, height: Int): Bitmap? {
        return when (mediaType) {
            ConfigStore.TYPE_IMAGE -> staticBitmap
            ConfigStore.TYPE_VIDEO -> {
                val r = retriever ?: return null
                if (durationMs <= 0) return null
                val elapsed = (System.currentTimeMillis() - startedAt) % durationMs
                runCatching {
                    r.getFrameAtTime(elapsed * 1000, MediaMetadataRetriever.OPTION_CLOSEST)
                }.getOrNull()
            }
            else -> null
        }
    }

    fun currentFrameAsNv21(width: Int, height: Int): ByteArray? {
        val bmp = currentFrame(width, height) ?: return null
        return YuvUtils.bitmapToNv21(bmp, width, height)
    }

    fun release() {
        runCatching { retriever?.release() }
        staticBitmap?.recycle()
    }
}
