# VirtualCam

An original virtual-camera app: pick a video or photo, and apps you choose
see that instead of your real camera feed. Companion app UI is in English.

This is **not** a modified/cracked copy of any existing app (like the
FakeCam APK you uploaded) — every file here is written from scratch.

## How it works

- **Companion app** (`MainActivity`): pick a video or photo, flip the
  "Enable fake camera" switch. It copies the media to
  `Android/data/com.virtualcam.app/files/` and writes a small world-readable
  config file there.
- **Hook module** (`hook/CameraHookEntry.kt`, `hook/CameraHookModule.kt`):
  the *same APK* also acts as an **LSPosed module**. For whichever apps you
  tick in LSPosed Manager (e.g. Zoom, Google Meet, WhatsApp), it intercepts
  the camera frame right before that app receives it and overwrites it with
  a frame from your chosen video/photo.

Two intercept points are implemented:
1. Legacy `android.hardware.Camera.PreviewCallback#onPreviewFrame` — the old
   Camera API, still used by some apps.
2. `android.media.ImageReader#acquireLatestImage` / `acquireNextImage` — the
   Camera2 path most modern video-call apps use.

## This needs root

There is **no way to swap another app's camera feed on stock, non-rooted
Android** — Android doesn't expose a public API for that, by design. Every
"fake camera" app that actually works across other apps does it the way
this one does: root + a Magisk/LSPosed module. Setup:

1. Root the device (Magisk) and install **LSPosed** (via Magisk module).
2. Build and install VirtualCam (see below).
3. Open **LSPosed Manager → Modules → VirtualCam**, tick it on, and under
   its scope select the apps you want affected (Zoom, Meet, WhatsApp, …).
4. Soft-reboot (or reboot) so LSPosed re-injects into those apps.
5. Open VirtualCam, pick a video or photo, flip the switch on.
6. Open the target app and select the camera as usual — it will see your
   chosen media instead of the real feed.

If the device isn't rooted, this app still installs and its own UI works,
but the "Enable fake camera" switch will have nothing to hook into, so
other apps keep using the real camera.

## Building (no Android Studio needed)

Push this folder to a GitHub repo — `.github/workflows/build.yml` builds a
debug APK on every push to `main` (or via "Run workflow") and attaches it
as a downloadable artifact. Locally, any machine with JDK 17 and the
Android SDK can also run `gradle assembleDebug`.

## Known rough edges (worth testing on your actual target apps)

- **Camera2 plane strides**: `YuvUtils.writeNv21IntoImage` writes into each
  YUV plane using its own `rowStride`/`pixelStride`, which is the correct
  general approach, but different camera HALs pad planes slightly
  differently. If the fake frame comes out skewed/green-tinted in a
  specific app, that's the first place to adjust.
- **Video looping**: frames are pulled from `MediaMetadataRetriever` keyed
  by wall-clock time, which is simple and cheap but not frame-accurate —
  fine for a fake preview, not for anything timing-sensitive.
- **Apps with their own camera HAL bypass** (some banking/verification
  apps deliberately detect Xposed/root and refuse to run at all) will
  likely just refuse to start, independent of this module.
- Tested conceptually, not yet run against a specific device/app — expect
  to spend an iteration or two tuning against whichever app you care about
  most.

## Permissions

Only `READ_MEDIA_VIDEO`/`READ_MEDIA_IMAGES` (to pick your file) and the
foreground-service ones for the status notification. No `INTERNET`
permission — nothing here phones home.
