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
import androidx.sqlite.execSQL
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [isUnreadableDatabase] reads the result code from the message of the driver's exception. The tests on a real
 * [BundledSQLiteDriver] fail if an androidx.sqlite update changes that message, instead of the rebuild silently
 * stopping.
 */
class SQLiteExceptionTest : PlatformTest() {
    private val databaseFile: TestDatabaseFile = TestDatabaseFile()

    @AfterTest
    fun tearDown() {
        databaseFile.delete()
    }

    @Test
    fun bundledDriverReportsNotADatabaseWithItsCode() {
        databaseFile.writeNotADatabase()

        val error = assertFailsWith<SQLiteException> {
            BundledSQLiteDriver().open(databaseFile.path).use { connection ->
                connection.execSQL("SELECT * FROM sqlite_master")
            }
        }

        assertEquals(SQLiteNotADatabase, error.sqliteErrorCode(), FormatChangedMessage + error.message)
        assertTrue(error.isUnreadableDatabase())
    }

    @Test
    fun bundledDriverReportsOtherErrorsWithTheirCode() {
        val error = assertFailsWith<SQLiteException> {
            BundledSQLiteDriver().open(InMemoryDatabase).use { connection ->
                connection.execSQL("SELECT * FROM missing_table")
            }
        }

        assertEquals(SQLiteError, error.sqliteErrorCode(), FormatChangedMessage + error.message)
        assertFalse(error.isUnreadableDatabase())
    }

    @Test
    fun corruptAndNotADatabaseCodesAreUnreadable() {
        listOf(SQLiteCorrupt, SQLiteCorruptVTab, SQLiteNotADatabase).forEach { code ->
            assertTrue(SQLiteException("Error code: $code, message: test").isUnreadableDatabase(), "code $code")
        }
    }

    @Test
    fun otherCodesAreNotUnreadable() {
        listOf(SQLiteError, SQLiteReadOnly, SQLiteIoErrShortRead, SQLiteCantOpen).forEach { code ->
            assertFalse(SQLiteException("Error code: $code, message: test").isUnreadableDatabase(), "code $code")
        }
    }

    @Test
    fun messageWithoutErrorCodeIsNotUnreadable() {
        val error = SQLiteException("file is not a database (code 26 SQLITE_NOTADB)")

        assertNull(error.sqliteErrorCode())
        assertFalse(error.isUnreadableDatabase())
    }

    private companion object {
        const val InMemoryDatabase: String = ":memory:"
        const val FormatChangedMessage: String = "The androidx.sqlite exception message changed, update " +
            "SQLiteErrorCodeRegex in RoomSyncTimestampLocalDataSource.kt: "
        const val SQLiteError: Int = 1
        const val SQLiteReadOnly: Int = 8
        const val SQLiteCorrupt: Int = 11
        const val SQLiteCantOpen: Int = 14
        const val SQLiteNotADatabase: Int = 26
        const val SQLiteCorruptVTab: Int = 267
        const val SQLiteIoErrShortRead: Int = 522
    }
}
