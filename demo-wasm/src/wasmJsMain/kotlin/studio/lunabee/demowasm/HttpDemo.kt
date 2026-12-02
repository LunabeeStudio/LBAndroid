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

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import studio.lunabee.ktor.LBKtorExceptionHandler
import studio.lunabee.ktor.LBKtorJson
import studio.lunabee.ktor.LBKtorKermit

private const val BodyPreviewLength: Int = 300

private val httpClient: HttpClient = HttpClient(Js) {
    install(LBKtorJson) { url = "https://dogapi.dog" }
    install(LBKtorExceptionHandler)
    install(LBKtorKermit)
}

suspend fun runHttpDemo(append: (String) -> Unit) {
    append("GET https://dogapi.dog/api/v2/breeds")
    try {
        val body = httpClient.get(urlString = "api/v2/breeds").bodyAsText()
        append("Response (${body.length} chars): ${body.take(BodyPreviewLength)}")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        append("Failed: ${e::class.simpleName}: ${e.message}")
    }
}
