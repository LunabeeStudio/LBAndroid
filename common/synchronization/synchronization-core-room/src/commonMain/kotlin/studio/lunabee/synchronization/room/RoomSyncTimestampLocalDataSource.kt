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

import androidx.sqlite.SQLiteDriver
import androidx.sqlite.SQLiteException
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import studio.lunabee.logger.LBLogger
import studio.lunabee.synchronization.LogTag
import studio.lunabee.synchronization.room.dao.SyncTimestampDao
import studio.lunabee.synchronization.store.SyncKey
import studio.lunabee.synchronization.store.SyncTimestampLocalDataSource
import kotlin.time.Instant

/**
 * [SyncTimestampLocalDataSource] backed by a Room database. Obtain one through a platform factory
 * (`Context.roomSyncTimestampLocalDataSource()` on Android, `roomSyncTimestampLocalDataSource()` on iOS) rather than
 * constructing it directly.
 *
 * The database only holds sync cursors. When SQLite reports its file as corrupt or not a database, the file is
 * deleted and created again empty, the failure is logged as an error, and the call runs again on the new file: every
 * manager then reads as never synced and its next sync downloads everything again.
 */
class RoomSyncTimestampLocalDataSource internal constructor(
    private val platformBuilder: RoomPlatformBuilder,
    private val driver: SQLiteDriver,
    private val dispatcher: CoroutineDispatcher?,
) : SyncTimestampLocalDataSource {

    private val databaseMutex: Mutex = Mutex()
    private var database: SyncRoomDatabase = openDatabase()

    override suspend fun lastServerSyncDate(syncKey: SyncKey): Instant? =
        withDao { getServerDate(syncKey) }

    override suspend fun lastSuccessfulSyncDate(syncKey: SyncKey): Instant? =
        withDao { getLocalDate(syncKey) }

    override suspend fun saveSyncDates(syncKey: SyncKey, serverDate: Instant?, localDate: Instant?) {
        withDao { saveSyncDates(syncKey = syncKey, serverDate = serverDate, localDate = localDate) }
    }

    override suspend fun clear(syncKey: SyncKey) {
        withDao { delete(syncKey) }
    }

    override suspend fun clearAll() {
        withDao { clearAll() }
    }

    private suspend fun <T> withDao(block: suspend SyncTimestampDao.() -> T): T = databaseMutex.withLock {
        try {
            database.syncTimestampDao().block()
        } catch (e: SQLiteException) {
            if (!e.isUnreadableDatabase()) throw e
            rebuildDatabase(cause = e)
            database.syncTimestampDao().block()
        }
    }

    private fun rebuildDatabase(cause: SQLiteException) {
        logger.e(
            messageString = "Sync timestamp database is unreadable, deleting it: every manager will sync from scratch",
            throwable = cause,
        )
        database.close()
        platformBuilder.deleteDatabaseFiles()
        database = openDatabase()
    }

    private fun openDatabase(): SyncRoomDatabase = getRoomDb(builder = platformBuilder, driver = driver, dispatcher = dispatcher)
}

private val logger: Logger = LBLogger.get("$LogTag ${RoomSyncTimestampLocalDataSource::class.simpleName}")

private val SQLiteErrorCodeRegex: Regex = Regex("^Error code: (\\d+)")
private const val PrimaryResultCodeMask: Int = 0xFF
private const val SQLiteCorrupt: Int = 11
private const val SQLiteNotADatabase: Int = 26

/**
 * Whether SQLite failed with `SQLITE_CORRUPT` or `SQLITE_NOTADB` (extended codes included), read from the
 * `Error code: <code>` message the androidx.sqlite drivers throw.
 */
internal fun SQLiteException.isUnreadableDatabase(): Boolean {
    val errorCode = sqliteErrorCode() ?: return false
    return (errorCode and PrimaryResultCodeMask) in setOf(SQLiteCorrupt, SQLiteNotADatabase)
}

/**
 * The SQLite result code of this exception, read from the `Error code: <code>` message the androidx.sqlite drivers
 * throw, or `null` when the message does not start that way.
 */
internal fun SQLiteException.sqliteErrorCode(): Int? = message
    ?.let { SQLiteErrorCodeRegex.find(it) }
    ?.groupValues
    ?.get(1)
    ?.toIntOrNull()
