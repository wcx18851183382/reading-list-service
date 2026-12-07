package com.readinglist.client

import com.readinglist.shared.Book
import com.readinglist.shared.BookInput
import com.readinglist.shared.ErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

private const val CONNECT_TIMEOUT_MS = 3_000L
private const val REQUEST_TIMEOUT_MS = 5_000L

/**
 * The five operations the service offers, in the terms the shared model uses.
 *
 * The commands talk to this interface rather than to the HTTP client so that the output and the
 * failure messages can be exercised without a server.
 */
interface BookApi {
    suspend fun list(): List<Book>

    suspend fun get(id: String): Book

    suspend fun create(input: BookInput): Book

    suspend fun update(
        id: String,
        input: BookInput,
    ): Book

    suspend fun delete(id: String)
}

/**
 * Talks to the service over HTTP exactly as `docs/api/openapi.yaml` describes it.
 *
 * The shared `Book`, `BookInput` and `ErrorResponse` types are used on both sides of the wire, so a
 * field renamed in the contract breaks the client at compile time instead of at run time.
 */
class KtorBookApi(
    private val baseUrl: String,
    private val client: HttpClient = defaultClient(),
) : BookApi {
    private val root: String = baseUrl.trimEnd('/')

    override suspend fun list(): List<Book> =
        guarded {
            read(client.get("$root/books"))
        }

    override suspend fun get(id: String): Book =
        guarded {
            read(client.get("$root/books/$id"))
        }

    override suspend fun create(input: BookInput): Book =
        guarded {
            read(
                client.post("$root/books") {
                    contentType(ContentType.Application.Json)
                    setBody(input)
                },
            )
        }

    override suspend fun update(
        id: String,
        input: BookInput,
    ): Book =
        guarded {
            read(
                client.put("$root/books/$id") {
                    contentType(ContentType.Application.Json)
                    setBody(input)
                },
            )
        }

    override suspend fun delete(id: String) {
        guarded {
            ensureSuccess(client.delete("$root/books/$id"))
        }
    }

    /**
     * Turns any failure of the transport into one of the three reported kinds.
     *
     * A refused connection, an unknown host and a timeout all mean the same thing to the person at
     * the terminal: the service is not answering where it was expected.
     */
    private suspend fun <T> guarded(block: suspend () -> T): T =
        try {
            block()
        } catch (failure: ClientFailure) {
            throw failure
        } catch (interrupted: CancellationException) {
            throw interrupted
        } catch (error: Exception) {
            throw ClientFailure.NotReachable(baseUrl)
        }

    /**
     * Reads the body of a successful answer.
     *
     * A 2xx answer whose body does not match the contract is a body this client cannot read, not a
     * service that failed to answer: reporting it as unreachable would send the person at the
     * terminal looking for a server that is running and answering. The distinction is what the three
     * exit codes exist for.
     */
    private suspend inline fun <reified T> read(response: HttpResponse): T {
        ensureSuccess(response)
        return try {
            response.body()
        } catch (interrupted: CancellationException) {
            throw interrupted
        } catch (unreadable: Exception) {
            throw ClientFailure.Unreadable(response.status.value)
        }
    }

    private suspend fun ensureSuccess(response: HttpResponse) {
        if (response.status.isSuccess()) {
            return
        }
        val rejection = runCatching { response.body<ErrorResponse>() }.getOrNull()
        throw if (rejection == null) {
            ClientFailure.Unreadable(response.status.value)
        } else {
            ClientFailure.Rejected(response.status.value, rejection)
        }
    }
}

private fun defaultClient(): HttpClient =
    HttpClient(CIO) {
        // Non-2xx answers are decisions, not transport errors: they are handled where the error body
        // can still be read.
        expectSuccess = false
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                },
            )
        }
        install(HttpTimeout) {
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
        }
    }
