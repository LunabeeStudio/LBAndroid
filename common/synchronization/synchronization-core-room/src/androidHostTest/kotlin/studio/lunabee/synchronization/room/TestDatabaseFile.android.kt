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

package studio.lunabee.synchronization.room

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [RobolectricSdk])
actual abstract class PlatformTest actual constructor()

internal actual class TestDatabaseFile actual constructor() {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val file: File = context.getDatabasePath(DatabaseName)

    actual val path: String = file.absolutePath

    actual fun platformBuilder(): RoomPlatformBuilder = RoomPlatformBuilder(context = context)

    actual fun writeNotADatabase() {
        file.parentFile?.mkdirs()
        file.writeText(NotADatabaseContent)
    }

    actual fun replaceWithDirectory() {
        file.mkdirs()
    }

    actual fun exists(): Boolean = file.exists()

    actual fun delete() {
        file.parentFile?.deleteRecursively()
    }
}

private const val RobolectricSdk: Int = 34
