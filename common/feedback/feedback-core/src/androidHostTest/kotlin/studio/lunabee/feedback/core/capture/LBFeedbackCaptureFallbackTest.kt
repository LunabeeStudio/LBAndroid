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

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LBFeedbackCaptureFallbackTest {
    private val copyFailure = LBFeedbackCaptureAttempt.Failed(reason = "PixelCopy failed with ERROR_SOURCE_NO_DATA")
    private val drawFailure = LBFeedbackCaptureAttempt.Failed(
        reason = "drawToBitmap failed",
        cause = IllegalArgumentException("Software rendering doesn't support hardware bitmaps"),
    )

    @Test
    fun copySuccessSkipsDraw() = runTest {
        val failures = mutableListOf<LBFeedbackCaptureAttempt.Failed>()
        var drawCalls = 0

        val result = captureFirst(
            copy = { LBFeedbackCaptureAttempt.Captured("copied") },
            draw = {
                drawCalls++
                LBFeedbackCaptureAttempt.Captured("drawn")
            },
            onFailed = failures::add,
        )

        assertEquals("copied", result)
        assertEquals(0, drawCalls)
        assertEquals(emptyList(), failures)
    }

    @Test
    fun copyFailureFallsBackToDraw() = runTest {
        val failures = mutableListOf<LBFeedbackCaptureAttempt.Failed>()

        val result = captureFirst(
            copy = { copyFailure },
            draw = { LBFeedbackCaptureAttempt.Captured("drawn") },
            onFailed = failures::add,
        )

        assertEquals("drawn", result)
        assertEquals(listOf(copyFailure), failures)
    }

    @Test
    fun everyFailureIsReportedAndResultIsNull() = runTest {
        val failures = mutableListOf<LBFeedbackCaptureAttempt.Failed>()

        val result = captureFirst<String>(
            copy = { copyFailure },
            draw = { drawFailure },
            onFailed = failures::add,
        )

        assertNull(result)
        assertEquals(listOf(copyFailure, drawFailure), failures)
    }

    @Test
    fun withoutCopyDrawIsTheOnlyAttempt() = runTest {
        val failures = mutableListOf<LBFeedbackCaptureAttempt.Failed>()

        val result = captureFirst(
            copy = null,
            draw = { LBFeedbackCaptureAttempt.Captured("drawn") },
            onFailed = failures::add,
        )

        assertEquals("drawn", result)
        assertEquals(emptyList(), failures)
    }

    @Test
    fun withoutCopyDrawFailureIsReportedAndResultIsNull() = runTest {
        val failures = mutableListOf<LBFeedbackCaptureAttempt.Failed>()

        val result = captureFirst<String>(copy = null, draw = { drawFailure }, onFailed = failures::add)

        assertNull(result)
        assertEquals(listOf(drawFailure), failures)
    }
}
