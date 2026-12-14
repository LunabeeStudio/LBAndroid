---
issue: LBA-6
phase:
type: bug
wiki:
note: Reported from RunMotion (internal build, Coil images on Home). RunMotion ships an app-side PixelCopy workaround to delete once this is released.
created: 2026-12-14
---

# Feedback capture hardware bitmaps

## Context / Decisions

**Spec**: pasted spec, 2026-12-14 (card description of LBA-6).

The Android screen capture of the feedback library fails on any screen that draws a hardware bitmap.
`LBFeedbackScreenCapture.snapshot()` calls `decorView.drawToBitmap()`, which renders the views in software. Software
rendering throws `IllegalArgumentException: Software rendering doesn't support hardware bitmaps` as soon as the view
tree draws a `Bitmap.Config.HARDWARE` bitmap. Coil and Glide use that config by default on API 26 and above. The
library catches the exception and returns `null`. The form then shows no "Attach screenshot" switch, and the app gets
neither an error nor a screenshot.

Code read while grilling:

- `feedback-core` `LBFeedbackScreenCapture.android.kt`: `snapshot()` (public, not suspend) draws with `drawToBitmap`,
  `capture()` (public, suspend) calls `snapshot()` then encodes.
- `feedback-ui` `LBFeedbackAndroid.kt`: `captureResumedActivity()` calls `snapshot()` synchronously, then encodes on
  `graph.scope`. It serves `LBFeedback.open`, the shake trigger (through `open`) and the notification path
  (`LBFeedbackActivity.onCreate` with `ExtraCapture`).
- `pending.screenshot` is a `StateFlow`, so the form already handles a screenshot that arrives after it opens.
- The feedback modules have no logger dependency, and the README says "The library has no log API".

Decisions:

- **Capture order.** On API 26 and above, `capture()` copies the tracked activity's window with
  `PixelCopy.request(window, bitmap, listener, Handler(mainLooper))`, wrapped in `suspendCancellableCoroutine`, into an
  `ARGB_8888` bitmap of the decor view size. Any result other than `PixelCopy.SUCCESS` falls back to `drawToBitmap`.
  Below API 26, `drawToBitmap` is the only path. PixelCopy also gives the real pixels for effects software rendering
  skips, such as `RenderEffect` blur.
- **Window resolved once.** The capture reads the tracked activity and its window at the start, so the fallback draws
  the same activity even if another one resumes while PixelCopy runs.
- **Background notification tap.** When the tracked activity is stopped, its surface is gone and PixelCopy fails. The
  fallback still draws its views. No special case needed. (afk assumption · read from `LBFeedbackActivity.onCreate` and
  the activity lifecycle order)
- **FLAG_SECURE.** PixelCopy reads the app's own window buffer, which FLAG_SECURE is not expected to blank. The demo
  `FlagSecureActivity` is checked on an emulator during coding. If PixelCopy returns an error there, the fallback
  covers it. If it returns a black frame with `SUCCESS`, secure windows (`FLAG_SECURE` set on the window attributes)
  try `drawToBitmap` first and PixelCopy second. The README states the behavior that ships. (afk assumption · to verify
  at code time)
- **No new public API, patch bumps.** `capture()` keeps its signature and gains the PixelCopy path. `snapshot()` keeps
  its signature and its software drawing, since PixelCopy is asynchronous. Its KDoc says it fails on screens with
  hardware bitmaps and points to `capture()`. `feedback-ui` stops calling `snapshot()`. (afk assumption · semver rule in
  AGENTS.MD: a new public function would be a minor bump, the spec asks for a patch)
- **feedback-ui flow.** `captureResumedActivity()` resets the pending screenshot, then launches
  `LBFeedbackScreenCapture.capture()` on `graph.scope` with `Dispatchers.Main.immediate`. The PixelCopy request starts
  before `LBFeedback.open` calls `startActivity`, while the captured window is still on screen. `open` keeps its
  signature and does not wait for the capture: the switch shows up once the screenshot is encoded, as today.
- **Failure is logged.** Each failed attempt and a final `null` are logged with `android.util.Log.w`, tag
  `LBFeedback`, with the PixelCopy result code or the exception. No logger dependency is added. A missing tracked
  activity is "no capture", not a failure, and is not logged as a warning. The README says capture failures go to
  Logcat. (afk assumption · no logger in the feedback modules, adding `logger-kermit` would move a transitive
  dependency)
- **iOS untouched.** The bug is Android only.
- **Testing.** The fallback order (PixelCopy result, fallback, final null) lives in a small internal function that takes
  the attempts as parameters. A JVM host test in `feedback-core` covers it with fakes: PixelCopy success, PixelCopy
  error then draw success, both failing, and API below 26. No Robolectric. (afk assumption · `feedback-core` declares
  `withHostTest`, no Robolectric in the feedback modules)
- **Demo.** New `HardwareBitmapActivity` in `demo-compose` `demo/feedback/`, opened from a "Open hardware bitmap
  screen" button on `FeedbackDemoScreen`, like `FlagSecureActivity`. It draws a generated bitmap copied to
  `Bitmap.Config.HARDWARE`, so it works offline and needs no image library. It has a "Send feedback" button. Below
  API 26 it shows a short text instead of the image. (afk assumption · demo has no Coil dependency)
- **Release.** `FEEDBACK_CORE_VERSION` 1.0.0 to 1.0.1 (`feedback-plane` follows it), `FEEDBACK_UI_VERSION` 1.1.0 to
  1.1.1, bom bumped as the repo does for every release. One CHANGELOG block.

## Acceptance criteria

- [ ] In the demo, "Send feedback" from the hardware bitmap screen opens the form with the "Attach screenshot" switch,
  and the preview shows that screen with the image.
- [ ] In the demo, "Send feedback" from `FlagSecureActivity` still offers a screenshot showing the secret balance, or
  the README says it no longer does.
- [ ] The notification "Send feedback" tap still offers a screenshot of the screen behind it.
- [ ] `LBFeedbackScreenCapture.capture()` returns an attachment on a screen with a hardware bitmap (API 26 and above).
- [ ] When every capture attempt fails, Logcat shows a warning with tag `LBFeedback` naming the PixelCopy result or the
  exception.
- [ ] A host test covers the fallback order: PixelCopy success, PixelCopy failure then draw, both failing, API below 26.
- [ ] `snapshot()` KDoc says it fails on hardware bitmaps and points to `capture()`.
- [ ] `common/feedback/README.md` describes the PixelCopy capture, the fallback, the FLAG_SECURE behavior that ships and
  the Logcat warning.
- [ ] `CHANGELOG.MD` has a block for feedback-core 1.0.1, feedback-plane 1.0.1, feedback-ui 1.1.1 and the bom.
- [ ] `./gradlew detekt -Pstudio.lunabee.detekt.skipDependencySorting` passes.

## Implementation

## Review

## Verification

## Feedback
