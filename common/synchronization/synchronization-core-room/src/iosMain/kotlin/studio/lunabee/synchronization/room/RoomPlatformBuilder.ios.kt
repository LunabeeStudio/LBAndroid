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

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

internal actual class RoomPlatformBuilder(directory: String = documentDirectory()) {
    private val dbFilePath: String = "$directory/$DatabaseName"

    actual fun builder(): RoomDatabase.Builder<SyncRoomDatabase> {
        return Room.databaseBuilder<SyncRoomDatabase>(name = dbFilePath)
    }

    @OptIn(ExperimentalForeignApi::class)
    actual fun deleteDatabaseFiles() {
        val fileManager = NSFileManager.defaultManager
        DatabaseFileSuffixes
            .map { suffix -> dbFilePath + suffix }
            .filter { path -> fileManager.fileExistsAtPath(path) }
            .forEach { path -> fileManager.removeItemAtPath(path = path, error = null) }
    }
}

private val DatabaseFileSuffixes: List<String> = listOf("", "-journal", "-wal", "-shm")

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val documentDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}
