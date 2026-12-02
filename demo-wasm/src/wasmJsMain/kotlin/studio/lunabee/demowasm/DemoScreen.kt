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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
fun DemoScreen() {
    val scope = rememberCoroutineScope()
    val output: SnapshotStateList<String> = remember { mutableStateListOf() }
    val append: (String) -> Unit = { line -> output += line }

    MaterialTheme {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { scope.launch { runLogDemo(append) } },
                    modifier = Modifier.testTag(DemoTestTags.LogButton),
                ) {
                    Text("Log")
                }
                Button(
                    onClick = { scope.launch { runHttpDemo(append) } },
                    modifier = Modifier.testTag(DemoTestTags.HttpButton),
                ) {
                    Text("HTTP")
                }
                Button(
                    onClick = { scope.launch { runSyncDemo(append) } },
                    modifier = Modifier.testTag(DemoTestTags.SyncButton),
                ) {
                    Text("Sync")
                }
            }
            LazyColumn(
                modifier = Modifier.testTag(DemoTestTags.Output),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(output) { line -> Text(line) }
            }
        }
    }
}
