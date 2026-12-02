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

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Declares the `wasmJs` target with browser and Node.js support.
 *
 * Tests run on Node.js only (`wasmJsNodeTest`): the browser test task is disabled because CI agents have no headless browser.
 */
@OptIn(ExperimentalWasmDsl::class)
fun KotlinMultiplatformExtension.lunabeeWasmJs() {
    wasmJs {
        browser {
            testTask {
                enabled = false
            }
        }
        nodejs()
    }
}
