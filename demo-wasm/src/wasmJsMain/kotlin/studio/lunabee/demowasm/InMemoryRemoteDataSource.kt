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

import studio.lunabee.synchronization.remote.LBPullRemoteDataSource
import studio.lunabee.synchronization.remote.LBRemotePage
import kotlin.time.Clock
import kotlin.time.Instant

class InMemoryRemoteDataSource(private val pageSize: Int, private val pageCount: Int) : LBPullRemoteDataSource<DemoItem> {
    override suspend fun fetchPage(cursor: String?, updatedAfter: Instant?): LBRemotePage<DemoItem> {
        val page = cursor?.toInt() ?: 0
        val firstId = page * pageSize
        return LBRemotePage(
            objects = List(pageSize) { DemoItem(id = firstId + it) },
            maxUpdatedAt = Clock.System.now(),
            nextCursor = (page + 1).takeIf { it < pageCount }?.toString(),
        )
    }
}
