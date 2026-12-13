package com.virtualcam.app.media

import android.graphics.Bitmap
import android.media.Image
import kotlin.math.max

object YuvUtils {

    /** Standard ARGB_8888 Bitmap -> NV21 (Y plane then interleaved VU) conversion. */
    fun bitmapToNv21(bitmap: Bitmap, width: Int, height: Int): ByteArray {
        val scaled = if (bitmap.width != width || bitmap.height != height) {
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } else bitmap

        val argb = IntArray(width * height)
        scaled.getPixels(argb, 0, width, 0, 0, width, height)

        val yuv = ByteArray(width * height * 3 / 2)
        var yIndex = 0
        var uvIndex = width * height

        var index = 0
        for (j in 0 until height) {
            for (i in 0 until width) {
                val pixel = argb[index]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if (j % 2 == 0 && i % 2 == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                }
                index++
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return yuv
    }

    /**
     * Writes an NV21 frame into a Camera2 Image's YUV_420_888 planes, honouring
     * each plane's own row/pixel stride. Camera HALs differ on stride padding,
     * so this is the part most worth double-checking on a real device/app.
     */
    fun writeNv21IntoImage(nv21: ByteArray, image: Image) {
        val width = image.width
        val height = image.height
        val planes = image.planes
        if (planes.size < 3) return

        // Y plane
        run {
            val plane = planes[0]
            val buffer = plane.buffer
            buffer.rewind()
            var pos = 0
            for (row in 0 until height) {
                val rowStart = row * width
                buffer.position(row * plane.rowStride)
                buffer.put(nv21, rowStart, width)
            }
        }

        // U / V planes (NV21 stores interleaved V,U after the Y plane)
        val chromaHeight = height / 2
        val chromaWidth = width / 2
        val vuStart = width * height

        for (planeIndex in 1..2) {
            val plane = planes[planeIndex]
            val buffer = plane.buffer
            buffer.rewind()
            val pixelStride = max(plane.pixelStride, 1)
            for (row in 0 until chromaHeight) {
                for (col in 0 until chromaWidth) {
                    val nv21Index = vuStart + row * width + col * 2 +
                        if (planeIndex == 1) 1 /* U follows V in NV21 */ else 0
                    val value = nv21.getOrElse(nv21Index) { 128.toByte() }
                    val outPos = row * plane.rowStride + col * pixelStride
                    if (outPos < buffer.limit()) {
                        buffer.put(outPos, value)
                    }
                }
            }
        }
    }
}
