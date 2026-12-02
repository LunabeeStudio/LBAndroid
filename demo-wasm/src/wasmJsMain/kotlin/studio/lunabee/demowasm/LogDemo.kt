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

package studio.lunabee.demowasm

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import studio.lunabee.logger.LBLogger

private var screenWriterInstalled: Boolean = false

fun runLogDemo(append: (String) -> Unit) {
    if (!screenWriterInstalled) {
        Logger.addLogWriter(ScreenLogWriter(append))
        screenWriterInstalled = true
    }
    val logger = LBLogger.get(name = "LogDemo")
    logger.v("verbose message")
    logger.d("debug message")
    logger.i("info message")
    logger.w("warn message")
    logger.e("error message")
    logger.a("assert message")
}

private class ScreenLogWriter(private val append: (String) -> Unit) : LogWriter() {
    override fun log(severity: Severity, message: String, tag: String, throwable: Throwable?) {
        append("$severity/$tag: $message")
    }
}
