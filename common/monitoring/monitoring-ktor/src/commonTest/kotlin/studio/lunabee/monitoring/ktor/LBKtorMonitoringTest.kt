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

package studio.lunabee.monitoring.ktor

import androidx.paging.PagingData
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import studio.lunabee.monitoring.core.LBMonitoring
import studio.lunabee.monitoring.core.LBRequest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class LBKtorMonitoringTest {
    private val monitoring = InMemoryMonitoring()

    @Test
    fun large_text_response_is_delivered_whole_and_recorded_capped_test() = runTest {
        val body = """{"results":"${"x".repeat(300_000)}"}"""
        val client = client(body = body.encodeToByteArray(), contentType = "application/json")

        val delivered = client.get("https://example.com/batch").bodyAsText()

        assertEquals(body, delivered)
        assertTrue(monitoring.response().incomingPayload?.body.orEmpty().length <= 100_000)
    }

    @Test
    fun large_text_response_size_is_the_whole_body_size_test() = runTest {
        val client = client(body = "x".repeat(300_000).encodeToByteArray(), contentType = "text/plain")

        client.get("https://example.com/batch").bodyAsText()

        assertTrue(monitoring.response().incomingPayload?.size ?: 0 >= 300_000)
    }

    @Test
    fun utf8_response_cut_in_the_middle_of_a_character_is_recorded_test() = runTest {
        // 3 + 2 × n bytes: the 100 000 bytes cut falls in the middle of an "é"
        val body = "a b" + "é".repeat(60_000)
        val client = client(body = body.encodeToByteArray(), contentType = "text/plain; charset=UTF-8")

        val delivered = client.get("https://example.com/batch").bodyAsText()

        assertEquals(body, delivered)
        assertTrue(monitoring.response().incomingPayload?.body.orEmpty().startsWith("a béé"))
    }

    @Test
    fun text_response_is_recorded_with_its_charset_test() = runTest {
        val latin1Cafe = byteArrayOf(0x75, 0x6E, 0x20, 0x63, 0x61, 0x66, 0xE9.toByte())
        val client = client(body = latin1Cafe, contentType = "text/plain; charset=ISO-8859-1")

        client.get("https://example.com/menu").bodyAsText()

        assertEquals("un café", monitoring.response().incomingPayload?.body)
    }

    @Test
    fun response_without_content_type_is_not_recorded_test() = runTest {
        val client = client(body = "no type".encodeToByteArray(), contentType = null)

        val delivered = client.get("https://example.com/unknown").bodyAsText()

        assertEquals("no type", delivered)
        assertEquals("<body not recorded: unknown type>", monitoring.response().incomingPayload?.body)
    }

    @Test
    fun binary_response_is_delivered_whole_and_not_recorded_test() = runTest {
        val picture = byteArrayOf(0x25, 0x00, 0xFF.toByte(), 0x25, 0x7A)
        val client = client(body = picture, contentType = "image/jpeg")

        val delivered = client.get("https://example.com/files/file").bodyAsBytes()

        assertContentEquals(picture, delivered)
        assertEquals("<body not recorded: image/jpeg>", monitoring.response().incomingPayload?.body)
    }

    @Test
    fun streamed_response_is_delivered_whole_and_not_recorded_test() = runTest {
        val client = client(body = "100% streamed".encodeToByteArray(), contentType = "text/plain")

        val delivered = client.prepareGet("https://example.com/stream").execute { it.bodyAsText() }

        assertEquals("100% streamed", delivered)
        assertEquals("<body not recorded: streamed>", monitoring.response().incomingPayload?.body)
    }

    @Test
    fun non_json_text_response_containing_a_percent_sign_is_recorded_as_is_test() = runTest {
        val client = client(body = "100% down".encodeToByteArray(), contentType = "text/plain")

        client.get("https://example.com/status").bodyAsText()

        assertEquals("100% down", monitoring.response().incomingPayload?.body)
    }

    @Test
    fun json_response_is_recorded_pretty_printed_test() = runTest {
        val client = client(body = """{"result":{"discount":"50%"}}""".encodeToByteArray(), contentType = "application/json")

        client.get("https://example.com/functions/getChallenges").bodyAsText()

        val expected = """
            {
                "result": {
                    "discount": "50%"
                }
            }
        """.trimIndent()
        assertEquals(expected, monitoring.response().incomingPayload?.body)
    }

    private fun client(body: ByteArray, contentType: String?): HttpClient {
        val recorder = monitoring
        return HttpClient(
            MockEngine {
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = contentType?.let { headersOf(HttpHeaders.ContentType, it) } ?: headersOf(),
                )
            },
        ) {
            install(LBKtorMonitoring) { monitoring = recorder }
        }
    }
}

@OptIn(ExperimentalUuidApi::class)
private class InMemoryMonitoring : LBMonitoring {
    private val requests = mutableMapOf<Uuid, LBRequest>()

    fun response(): LBRequest = requests.values.single()

    override suspend fun upsertRequest(request: LBRequest) {
        requests[request.id] = request
    }

    override suspend fun getRequestById(requestId: Uuid): LBRequest = requests.getValue(requestId)

    override fun getPagingRequests(): Flow<PagingData<LBRequest>> = error("unused")
    override fun getRequestsPaginatedAsFlow(pageSize: Int, skip: Int): Flow<List<LBRequest>> = error("unused")
    override fun getRequestsPaginatedAsFlow(): Flow<List<LBRequest>> = error("unused")
    override suspend fun getRequestsPaginated(pageSize: Int, skip: Int): List<LBRequest> = error("unused")
    override fun getRequestByIdAsFlow(requestId: Uuid): Flow<LBRequest> = error("unused")
    override suspend fun removeRequestById(requestId: Uuid): Unit = error("unused")
    override suspend fun flush(): Unit = error("unused")
    override fun getRequestCountAsFlow(): Flow<Int> = error("unused")
    override suspend fun getRequestCount(): Int = error("unused")
}
