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

/**
 * Base class of the tests that touch the file system: they run with Robolectric on Android.
 */
expect abstract class PlatformTest()

/**
 * The database file of one test, at the path the platform builder opens. [delete] removes it.
 */
internal expect class TestDatabaseFile() {
    val path: String

    fun platformBuilder(): RoomPlatformBuilder

    /**
     * Writes a file that is not a SQLite database at [path].
     */
    fun writeNotADatabase()

    /**
     * Creates a directory at [path], which SQLite cannot open.
     */
    fun replaceWithDirectory()

    fun exists(): Boolean

    fun delete()
}

internal val NotADatabaseContent: String = "This file is not a SQLite database. ".repeat(200)
