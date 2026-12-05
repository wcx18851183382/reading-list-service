package com.readinglist.e2e

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

/** One raw answer: the status, the headers and the body exactly as they arrived. */
data class Answer(val status: Int, private val headers: Map<String, List<String>>, val body: String) {
    fun header(name: String): String? = headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

    fun json(): JsonElement = Json.parseToJsonElement(body)
}

/**
 * Talks to the running service over its own socket.
 *
 * The contract suite checks the wire, not the client's view of it, so these calls are made with the
 * JDK's HTTP client and nothing else: no shared serialisation, no shared route table.
 */
class ServiceHttp(private val baseUrl: String) {
    private val client: HttpClient = HttpClient.newHttpClient()

    fun get(path: String): Answer = send("GET", path, null)

    fun post(
        path: String,
        body: String,
    ): Answer = send("POST", path, body)

    fun put(
        path: String,
        body: String,
    ): Answer = send("PUT", path, body)

    fun delete(path: String): Answer = send("DELETE", path, null)

    private fun send(
        method: String,
        path: String,
        body: String?,
    ): Answer {
        val publisher =
            if (body == null) {
                HttpRequest.BodyPublishers.noBody()
            } else {
                HttpRequest.BodyPublishers.ofString(body)
            }
        val builder =
            HttpRequest
                .newBuilder(URI.create(baseUrl + path))
                .header("Accept", "application/json")
                .method(method, publisher)
        if (body != null) {
            builder.header("Content-Type", "application/json")
        }
        val answer = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
        return Answer(answer.statusCode(), answer.headers().map(), answer.body())
    }
}
