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

package studio.lunabee.monitoring.room

import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.SQLiteDriver
import studio.lunabee.monitoring.room.dao.RoomRequestDao
import studio.lunabee.monitoring.room.entity.RoomRequest
import kotlinx.coroutines.CoroutineDispatcher

@ColumnTypeConverters(
    UuidConverter::class,
)
@Database(
    entities = [
        RoomRequest::class,
    ],
    version = 1,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class RoomMonitoringDatabase : RoomDatabase() {
    internal abstract fun requestDao(): RoomRequestDao
}

internal expect class RoomPlatformBuilder {
    fun builder(): RoomDatabase.Builder<RoomMonitoringDatabase>

    fun getDriver(): SQLiteDriver
}

/**
 * Automatically generated actual implementation.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<RoomMonitoringDatabase> {
    // Needed as compilation error might randomly occurred (i.e with Dokka for example).
    override fun initialize(): RoomMonitoringDatabase
}

internal const val DatabaseName: String = "studio.lunabee.monitoring.db"

internal fun getRoomDb(builder: RoomPlatformBuilder, dispatcher: CoroutineDispatcher): RoomMonitoringDatabase {
    return builder
        .builder()
        // Here goes manual migration if needed.
        .setDriver(builder.getDriver())
        .setQueryCoroutineContext(dispatcher)
        .build()
}
