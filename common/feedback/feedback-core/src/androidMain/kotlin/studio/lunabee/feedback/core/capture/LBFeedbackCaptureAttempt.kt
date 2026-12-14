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

/**
 * Outcome of one way of capturing the screen.
 */
internal sealed interface LBFeedbackCaptureAttempt<out T : Any> {
    data class Captured<out T : Any>(val value: T) : LBFeedbackCaptureAttempt<T>

    data class Failed(val reason: String, val cause: Throwable? = null) : LBFeedbackCaptureAttempt<Nothing>
}

/**
 * Tries [copy] (PixelCopy, `null` below API 26), then [draw] (software drawing), and returns the first capture.
 * Each failed attempt is passed to [onFailed]. Returns `null` when every attempt fails.
 */
internal suspend fun <T : Any> captureFirst(
    copy: (suspend () -> LBFeedbackCaptureAttempt<T>)?,
    draw: () -> LBFeedbackCaptureAttempt<T>,
    onFailed: (LBFeedbackCaptureAttempt.Failed) -> Unit,
): T? {
    if (copy != null) {
        when (val copied = copy()) {
            is LBFeedbackCaptureAttempt.Captured -> return copied.value
            is LBFeedbackCaptureAttempt.Failed -> onFailed(copied)
        }
    }
    return when (val drawn = draw()) {
        is LBFeedbackCaptureAttempt.Captured -> drawn.value

        is LBFeedbackCaptureAttempt.Failed -> {
            onFailed(drawn)
            null
        }
    }
}
