/*
 * Copyright (c) 2026 Lunabee Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package studio.lunabee.feedback.core.capture

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import android.view.View
import android.view.Window
import androidx.annotation.RequiresApi
import androidx.core.graphics.createBitmap
import androidx.core.view.drawToBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import studio.lunabee.feedback.core.model.LBFeedbackAttachment
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

private const val LogTag: String = "LBFeedback"

actual object LBFeedbackScreenCapture {
    private val encoder: LBFeedbackBitmapDataSource = LBFeedbackBitmapDataSource()
    private var registered: Boolean = false
    private var current: WeakReference<Activity>? = null

    /**
     * Whether an activity marked with [LBFeedbackCaptureExcluded] is resumed.
     */
    var isExcludedActivityResumed: Boolean = false
        private set

    /**
     * Starts tracking the resumed activity. Safe to call more than once.
     */
    fun install(application: Application) {
        if (registered) return
        registered = true
        application.registerActivityLifecycleCallbacks(Tracker())
    }

    /**
     * Draws the tracked activity into a bitmap in software. Call it from the main thread. Returns `null` without a
     * tracked activity, or when the view cannot be drawn, for example on a screen showing a hardware bitmap (the default
     * of Coil and Glide on API 26 and above). The failure is logged with the tag `LBFeedback`. Prefer [capture], which
     * copies the window and handles hardware bitmaps. Pass the bitmap to [encode].
     */
    fun snapshot(): Bitmap? {
        val decorView = current?.get()?.window?.decorView ?: return null
        return when (val drawn = draw(decorView)) {
            is LBFeedbackCaptureAttempt.Captured -> drawn.value

            is LBFeedbackCaptureAttempt.Failed -> {
                logFailure(drawn)
                null
            }
        }
    }

    /**
     * Encodes [bitmap] as a JPEG attachment under [LBFeedbackAttachment.MaxBytes], off the main thread.
     */
    suspend fun encode(bitmap: Bitmap): LBFeedbackAttachment = encoder.encode(bitmap)

    /**
     * On API 26 and above, copies the tracked activity's window with `PixelCopy`, which handles hardware bitmaps. When
     * the copy fails, or below API 26, draws the views in software as [snapshot] does. Each failure is logged with the
     * tag `LBFeedback`.
     */
    actual suspend fun capture(): LBFeedbackAttachment? = captureBitmap()?.let { encode(it) }

    private suspend fun captureBitmap(): Bitmap? {
        val window = current?.get()?.window ?: return null
        val copy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            suspend { copy(window) }
        } else {
            null
        }
        val bitmap = captureFirst(copy = copy, draw = { draw(window.decorView) }, onFailed = ::logFailure)
        if (bitmap == null) Log.w(LogTag, "Screen capture failed, no screenshot")
        return bitmap
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private suspend fun copy(window: Window): LBFeedbackCaptureAttempt<Bitmap> {
        val decorView = window.decorView
        if (decorView.width == 0 || decorView.height == 0) {
            return LBFeedbackCaptureAttempt.Failed(reason = "PixelCopy skipped, the window has no size")
        }
        val bitmap = createBitmap(decorView.width, decorView.height)
        return try {
            val result = suspendCancellableCoroutine<Int> { continuation ->
                PixelCopy.request(window, bitmap, { continuation.resume(it) }, Handler(Looper.getMainLooper()))
            }
            if (result == PixelCopy.SUCCESS) {
                LBFeedbackCaptureAttempt.Captured(bitmap)
            } else {
                LBFeedbackCaptureAttempt.Failed(reason = "PixelCopy failed with ${pixelCopyResultName(result)}")
            }
        } catch (e: IllegalArgumentException) {
            LBFeedbackCaptureAttempt.Failed(reason = "PixelCopy refused the window", cause = e)
        }
    }

    private fun draw(decorView: View): LBFeedbackCaptureAttempt<Bitmap> = try {
        LBFeedbackCaptureAttempt.Captured(decorView.drawToBitmap())
    } catch (e: IllegalStateException) {
        LBFeedbackCaptureAttempt.Failed(reason = "drawToBitmap failed", cause = e)
    } catch (e: IllegalArgumentException) {
        LBFeedbackCaptureAttempt.Failed(reason = "drawToBitmap failed", cause = e)
    }

    private fun logFailure(failure: LBFeedbackCaptureAttempt.Failed) {
        Log.w(LogTag, failure.reason, failure.cause)
    }

    private fun pixelCopyResultName(result: Int): String = when (result) {
        PixelCopy.ERROR_UNKNOWN -> "ERROR_UNKNOWN"
        PixelCopy.ERROR_TIMEOUT -> "ERROR_TIMEOUT"
        PixelCopy.ERROR_SOURCE_NO_DATA -> "ERROR_SOURCE_NO_DATA"
        PixelCopy.ERROR_SOURCE_INVALID -> "ERROR_SOURCE_INVALID"
        PixelCopy.ERROR_DESTINATION_INVALID -> "ERROR_DESTINATION_INVALID"
        else -> "result $result"
    }

    private class Tracker : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            if (activity is LBFeedbackCaptureExcluded) {
                isExcludedActivityResumed = true
            } else {
                current = WeakReference(activity)
            }
        }

        override fun onActivityPaused(activity: Activity) {
            if (activity is LBFeedbackCaptureExcluded) isExcludedActivityResumed = false
        }

        override fun onActivityDestroyed(activity: Activity) {
            if (current?.get() === activity) current = null
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

        override fun onActivityStarted(activity: Activity) = Unit

        override fun onActivityStopped(activity: Activity) = Unit

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    }
}
