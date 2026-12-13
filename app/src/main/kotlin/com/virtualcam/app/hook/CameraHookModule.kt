package com.virtualcam.app.hook

import android.hardware.Camera
import android.media.Image
import android.media.ImageReader
import com.virtualcam.app.media.FrameSource
import com.virtualcam.app.media.YuvUtils
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam

object CameraHookModule {

    // One FrameSource per hooked process, rebuilt when the chosen media changes.
    @Volatile private var frameSource: FrameSource? = null
    @Volatile private var frameSourcePath: String? = null

    private fun currentFrameSource(): FrameSource? {
        val cfg = ConfigStore.read()
        if (!cfg.enabled || cfg.mediaPath.isNullOrBlank() || cfg.mediaType.isNullOrBlank()) {
            frameSource?.release()
            frameSource = null
            frameSourcePath = null
            return null
        }
        if (cfg.mediaPath != frameSourcePath) {
            frameSource?.release()
            frameSource = FrameSource(cfg.mediaPath, cfg.mediaType)
            frameSourcePath = cfg.mediaPath
        }
        return frameSource
    }

    fun install(lpparam: LoadPackageParam) {
        val classLoader = lpparam.classLoader

        // --- Legacy android.hardware.Camera preview path -------------------
        // Hooked on the *callback* rather than the Camera class itself, since
        // that's the one call every legacy-camera app goes through to get
        // pixel data, regardless of how it opened/configured the camera.
        XposedHelpers.findAndHookMethod(
            "android.hardware.Camera\$PreviewCallback",
            classLoader,
            "onPreviewFrame",
            ByteArray::class.java,
            Camera::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val source = currentFrameSource() ?: return
                    val camera = param.args[1] as? Camera ?: return
                    val size = runCatching { camera.parameters.previewSize }.getOrNull() ?: return
                    val fake = source.currentFrameAsNv21(size.width, size.height) ?: return
                    param.args[0] = fake
                }
            }
        )

        // --- Camera2 path ----------------------------------------------------
        // Apps read frames by calling acquireLatestImage()/acquireNextImage()
        // on their ImageReader; we let the real call happen, then overwrite
        // the Image's planes before handing it back.
        for (methodName in listOf("acquireLatestImage", "acquireNextImage")) {
            XposedHelpers.findAndHookMethod(
                ImageReader::class.java,
                methodName,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val image = param.result as? Image ?: return
                        val source = currentFrameSource() ?: return
                        val fake = source.currentFrameAsNv21(image.width, image.height) ?: return
                        runCatching { YuvUtils.writeNv21IntoImage(fake, image) }
                    }
                }
            )
        }
    }
}
