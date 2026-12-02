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

import studio.lunabee.synchronization.remote.LBPullLocalDataSource

class InMemoryLocalDataSource : LBPullLocalDataSource<DemoItem> {
    private val _items: MutableList<DemoItem> = mutableListOf()
    val items: List<DemoItem> get() = _items

    override suspend fun savePulled(objects: List<DemoItem>) {
        _items += objects
    }

    override suspend fun clear() {
        _items.clear()
    }
}
