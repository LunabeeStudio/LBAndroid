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

package studio.lunabee.ktor

/**
 * Whether this is the error Ktor's Kotlin/Wasm fetch engine raises when a request cannot reach the network (offline, DNS, CORS).
 * Always `false` on other platforms, where such failures are an `IOException`.
 */
internal expect fun Throwable.isFetchNetworkError(): Boolean
