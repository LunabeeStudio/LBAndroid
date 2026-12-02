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

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.request.get
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFailsWith

class LBKtorFetchErrorTest {

    @Test
    fun fetch_error_is_mapped_to_io() = runTest {
        val client = clientFailingWith(Error("Fail to fetch", IllegalStateException("fetch rejected")))

        assertFailsWith<LBKtorException.IO> { client.get("https://example.com") }
    }

    @Test
    fun other_error_is_mapped_to_unexpected() = runTest {
        val client = clientFailingWith(Error("boom"))

        assertFailsWith<LBKtorException.Unexpected> { client.get("https://example.com") }
    }

    private fun clientFailingWith(error: Throwable): HttpClient = HttpClient(MockEngine { throw error }) {
        install(LBKtorExceptionHandler)
    }
}
