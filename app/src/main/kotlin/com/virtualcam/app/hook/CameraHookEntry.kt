package com.virtualcam.app.hook

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam

/**
 * Registered via assets/xposed_init. LSPosed calls handleLoadPackage once per
 * app process it has been told (in LSPosed Manager) to inject VirtualCam
 * into — it never runs inside apps the user hasn't ticked.
 */
class CameraHookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: LoadPackageParam) {
        // Don't hook our own app's process.
        if (lpparam.packageName == "com.virtualcam.app") return

        try {
            CameraHookModule.install(lpparam)
        } catch (t: Throwable) {
            XposedBridge.log("VirtualCam: failed to install hooks in ${lpparam.packageName}: $t")
        }
    }
}
