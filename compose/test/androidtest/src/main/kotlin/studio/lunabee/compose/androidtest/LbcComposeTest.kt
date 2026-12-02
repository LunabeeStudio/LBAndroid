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

package studio.lunabee.compose.androidtest

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TestFailureHandler
import androidx.compose.ui.test.TestFailurePolicy
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import studio.lunabee.compose.androidtest.rule.LbcPrintRule

/**
 * This class abstracts some logic to run a test inside [ComposeUiTest]
 * Example:
 * ```
 * class MyComposeTest: LbcComposeTest() {
 *      override val failureHandlers: List<TestFailureHandler> = listOf(
 *          TestFailureHandler { context -> Log.e("MyComposeTest", "failed", context.error) },
 *      ) // not mandatory, the screenshot and the UI hierarchy are captured on failure by default.
 *
 *      @Test
 *      fun my_screen_test() {
 *          invoke {
 *              hasTestTag(getString(R.string.my_string_res))
 *                  .waitUntilOnlyOneExists(this) // not mandatory, you can also use directly onNodeWithTag if you don't need to wait.
 *                  .assertIsDisplayed()
 *          }
 *      }
 *
 *       @Test
 *      fun my_screen_test() {
 *          invoke(clazz = ComponentActivity::class.kotlin) { activity ->l
 *              hasTestTag(getString(R.string.my_string_res))
 *                  .waitUntilOnlyOneExists(this) // not mandatory, you can also use directly onNodeWithTag if you don't need to wait.
 *                  .assertIsDisplayed()
 *
 *              val insets = WindowInsetsCompat.toWindowInsetsCompat(activity.window.decorView.rootWindowInse
 *              // Do additional operations
 *          }
 *      }
 * }
 * ```
 */
@Suppress("UNUSED", "UnnecessaryAbstractClass")
@OptIn(ExperimentalTestApi::class)
abstract class LbcComposeTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val printRule: LbcPrintRule = LbcPrintRule.internalStorage()

    /**
     * Failure policy applied by [invoke] when no [ComposeUiTestConfig] is given. By default, the screenshot and the UI
     * hierarchy are captured when a test fails and every handler of [failureHandlers] is called.
     *
     * The capture modes are explicitly [TestFailurePolicy.CaptureMode.Enabled]: the runner arguments
     * (`androidx.compose.ui.test.failure.isScreenshotCaptureEnabled` and
     * `androidx.compose.ui.test.failure.isUiHierarchyCaptureEnabled`) cannot override them. Override this property to
     * turn a capture off.
     *
     * Captures are fully available on a device or an emulator only: under Robolectric the screenshot is not captured,
     * only the UI hierarchy is.
     */
    open val failurePolicy: TestFailurePolicy
        get() = TestFailurePolicy(
            screenshotCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
            uiHierarchyCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
            failureHandlers = failureHandlers,
        )

    /**
     * Handlers called, in order, when a test fails. They run after the test is torn down: they cannot query nodes.
     * Used by the default [failurePolicy]. Empty by default.
     */
    open val failureHandlers: List<TestFailureHandler> = emptyList()

    fun getString(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)

    fun getQuantityString(@PluralsRes id: Int, quantity: Int, vararg args: Any): String =
        context.resources.getQuantityString(id, quantity, *args)

    /**
     * Run a test in a [ComposeUiTest] with a default [androidx.activity.ComponentActivity].
     *
     * @param config configuration of the test. A custom config owns its failure policy: [failurePolicy] is not applied.
     * The test runs on a `StandardTestDispatcher`: a coroutine launched from [block] is queued until the next
     * synchronization (`waitForIdle()`, a finder, an assertion). Call `waitForIdle()` before checking its side effects,
     * or pass `ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher(), failurePolicy = failurePolicy)` to
     * dispatch eagerly.
     */
    operator fun invoke(
        config: ComposeUiTestConfig = ComposeUiTestConfig(failurePolicy = failurePolicy),
        block: ComposeUiTest.() -> Unit,
    ) {
        runComposeUiTest(config = config) {
            block()
        }
    }

    /**
     * Run a test in a [ComposeUiTest] with activity [clazz] you want.
     * You will be able to use the activity in your [block]. [invoke] without [clazz] should be preferred
     * if you don't need an activity in your [block].
     *
     * @param config configuration of the test. A custom config owns its failure policy: [failurePolicy] is not applied.
     * The test runs on a `StandardTestDispatcher`: a coroutine launched from [block] is queued until the next
     * synchronization (`waitForIdle()`, a finder, an assertion). Call `waitForIdle()` before checking its side effects,
     * or pass `ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher(), failurePolicy = failurePolicy)` to
     * dispatch eagerly.
     */
    inline operator fun <reified A : ComponentActivity> invoke(
        clazz: Class<A>,
        config: ComposeUiTestConfig = ComposeUiTestConfig(failurePolicy = failurePolicy),
        noinline block: AndroidComposeUiTest<A>.() -> Unit,
    ) {
        runAndroidComposeUiTest(
            activityClass = clazz,
            config = config,
        ) {
            block()
        }
    }
}
