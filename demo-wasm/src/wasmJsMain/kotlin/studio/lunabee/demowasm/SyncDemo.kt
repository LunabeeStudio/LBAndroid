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

import studio.lunabee.core.model.LBResult
import studio.lunabee.synchronization.LBSyncOperator
import studio.lunabee.synchronization.remote.LBRemotePullSyncManager
import studio.lunabee.synchronization.store.SyncKey

private const val PageSize: Int = 3
private const val PageCount: Int = 2

suspend fun runSyncDemo(append: (String) -> Unit) {
    val localDataSource = InMemoryLocalDataSource()
    val manager = LBRemotePullSyncManager(
        syncKey = SyncKey("demo-items"),
        remoteDataSource = InMemoryRemoteDataSource(pageSize = PageSize, pageCount = PageCount),
        localDataSource = localDataSource,
    )
    append("Sync started")
    when (val result = LBSyncOperator.sync(manager = manager)) {
        is LBResult.Success -> append("Sync finished successfully, ${localDataSource.items.size} items pulled")
        is LBResult.Failure -> append("Sync failed: ${result.throwable}")
    }
}
