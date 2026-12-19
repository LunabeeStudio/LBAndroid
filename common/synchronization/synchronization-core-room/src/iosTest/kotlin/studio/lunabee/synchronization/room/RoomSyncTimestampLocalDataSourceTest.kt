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

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import studio.lunabee.synchronization.store.SyncKey
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

@OptIn(ExperimentalForeignApi::class)
class RoomSyncTimestampLocalDataSourceTest {
    private val directory: String = "${NSTemporaryDirectory()}${NSUUID().UUIDString}"
    private val syncKey: SyncKey = SyncKey("RunSyncManager")
    private val serverDate: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val localDate: Instant = Instant.fromEpochMilliseconds(1_700_000_100_000)

    @BeforeTest
    fun setUp() {
        NSFileManager.defaultManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
    }

    @AfterTest
    fun tearDown() {
        NSFileManager.defaultManager.removeItemAtPath(path = directory, error = null)
    }

    @Test
    fun unreadableDatabaseReadsAsNeverSyncedThenStoresNewDates() = runTest {
        writeNotADatabaseFile()
        val dataSource = newDataSource()

        assertNull(dataSource.lastSuccessfulSyncDate(syncKey))
        assertNull(dataSource.lastServerSyncDate(syncKey))

        dataSource.saveSyncDates(syncKey = syncKey, serverDate = serverDate, localDate = localDate)
        assertEquals(localDate, dataSource.lastSuccessfulSyncDate(syncKey))
        assertEquals(serverDate, newDataSource().lastServerSyncDate(syncKey))
    }

    @Test
    fun unreadableDatabaseAcceptsDatesWrittenBeforeAnyRead() = runTest {
        writeNotADatabaseFile()
        val dataSource = newDataSource()

        dataSource.saveSyncDates(syncKey = syncKey, serverDate = serverDate, localDate = localDate)

        assertEquals(localDate, dataSource.lastSuccessfulSyncDate(syncKey))
        assertEquals(serverDate, dataSource.lastServerSyncDate(syncKey))
    }

    private fun newDataSource(): RoomSyncTimestampLocalDataSource = RoomSyncTimestampLocalDataSource(
        platformBuilder = RoomPlatformBuilder(directory = directory),
        driver = BundledSQLiteDriver(),
        dispatcher = null,
    )

    @OptIn(BetaInteropApi::class)
    private fun writeNotADatabaseFile() {
        val content = NSString.create(string = "This file is not a SQLite database. ".repeat(NotADatabaseRepeat))
        NSFileManager.defaultManager.createFileAtPath(
            path = "$directory/$DatabaseName",
            contents = content.dataUsingEncoding(NSUTF8StringEncoding),
            attributes = null,
        )
    }

    private companion object {
        const val NotADatabaseRepeat: Int = 200
    }
}
