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

package studio.lunabee.compose.demo

import androidx.compose.material3.Text
import androidx.compose.ui.test.FailureArtifact
import androidx.compose.ui.test.FailureContext
import androidx.compose.ui.test.TestFailureHandler
import androidx.compose.ui.test.TestFailurePolicy
import studio.lunabee.compose.androidtest.LbcComposeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FailurePolicyDemoTest : LbcComposeTest() {
    private val failures: MutableList<FailureContext> = mutableListOf()

    override val failureHandlers: List<TestFailureHandler> = listOf(TestFailureHandler { failures += it })

    @Test
    fun default_policy_captures_screenshot_and_ui_hierarchy_on_failure_test() {
        val thrown = IllegalStateException("expected failure")

        assertFails {
            invoke {
                setContent { Text("foo") }
                throw thrown
            }
        }

        val failure = failures.single()
        assertSame(thrown, failure.error)
        assertEquals(
            listOf(FailureArtifact.Type.Screenshot, FailureArtifact.Type.UiHierarchy),
            failure.artifacts.map { it.type },
        )
        assertTrue(failure.artifacts.all { it.fileName.isNotEmpty() })
    }

    @Test
    fun disabled_captures_produce_no_artifacts_on_failure_test() {
        val disabledTest = DisabledCapturesComposeTest()

        assertFails {
            disabledTest {
                setContent { Text("foo") }
                throw IllegalStateException("expected failure")
            }
        }

        val failure = disabledTest.failures.single()
        assertTrue(failure.artifacts.isEmpty())
    }
}

private class DisabledCapturesComposeTest : LbcComposeTest() {
    val failures: MutableList<FailureContext> = mutableListOf()

    override val failurePolicy: TestFailurePolicy = TestFailurePolicy(
        screenshotCaptureMode = TestFailurePolicy.CaptureMode.Disabled,
        uiHierarchyCaptureMode = TestFailurePolicy.CaptureMode.Disabled,
        failureHandlers = listOf(TestFailureHandler { failures += it }),
    )
}
