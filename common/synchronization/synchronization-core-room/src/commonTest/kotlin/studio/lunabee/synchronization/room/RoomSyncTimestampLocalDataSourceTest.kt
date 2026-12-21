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

import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import studio.lunabee.synchronization.store.SyncKey
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class RoomSyncTimestampLocalDataSourceTest : PlatformTest() {
    private val databaseFile: TestDatabaseFile = TestDatabaseFile()
    private val syncKey: SyncKey = SyncKey("RunSyncManager")
    private val serverDate: Instant = Instant.fromEpochMilliseconds(1_700_000_000_000)
    private val localDate: Instant = Instant.fromEpochMilliseconds(1_700_000_100_000)

    @AfterTest
    fun tearDown() {
        databaseFile.delete()
    }

    @Test
    fun unreadableDatabaseReadsAsNeverSyncedThenStoresNewDates() = runTest {
        databaseFile.writeNotADatabase()
        val dataSource = newDataSource()

        assertNull(dataSource.lastSuccessfulSyncDate(syncKey))
        assertNull(dataSource.lastServerSyncDate(syncKey))

        dataSource.saveSyncDates(syncKey = syncKey, serverDate = serverDate, localDate = localDate)
        assertEquals(localDate, dataSource.lastSuccessfulSyncDate(syncKey))
        assertEquals(serverDate, newDataSource().lastServerSyncDate(syncKey))
    }

    @Test
    fun unreadableDatabaseAcceptsDatesWrittenBeforeAnyRead() = runTest {
        databaseFile.writeNotADatabase()
        val dataSource = newDataSource()

        dataSource.saveSyncDates(syncKey = syncKey, serverDate = serverDate, localDate = localDate)

        assertEquals(localDate, dataSource.lastSuccessfulSyncDate(syncKey))
        assertEquals(serverDate, dataSource.lastServerSyncDate(syncKey))
    }

    @Test
    fun otherSQLiteErrorIsThrownAndKeepsTheFile() = runTest {
        databaseFile.replaceWithDirectory()
        val dataSource = newDataSource()

        val error = assertFailsWith<SQLiteException> { dataSource.lastSuccessfulSyncDate(syncKey) }

        assertFalse(error.isUnreadableDatabase(), "Unexpected error: ${error.message}")
        assertTrue(databaseFile.exists(), "The database path was deleted on a non-corruption error")
    }

    private fun newDataSource(): RoomSyncTimestampLocalDataSource = RoomSyncTimestampLocalDataSource(
        platformBuilder = databaseFile.platformBuilder(),
        driver = BundledSQLiteDriver(),
        dispatcher = null,
    )
}
