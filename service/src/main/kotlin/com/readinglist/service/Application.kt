package com.readinglist.service

import com.readinglist.shared.BookInput
import com.readinglist.shared.ErrorResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.util.UUID

private val log = LoggerFactory.getLogger("com.readinglist.service")

internal const val TITLE_MAX = 200
internal const val AUTHOR_MAX = 120
internal const val RATING_MIN = 1
internal const val RATING_MAX = 5

/**
 * Wires the HTTP layer to the repository.
 *
 * The route table is exactly the one described in `docs/api/openapi.yaml`:
 * `GET /books`, `POST /books`, `GET/PUT/DELETE /books/{id}`.
 */
fun Application.module(repository: BookRepository) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
            },
        )
    }

    routing {
        route("/books") {
            get { handleListBooks(call, repository) }
            post { handleCreateBook(call, repository) }
            route("/{id}") {
                get { handleGetBook(call, repository) }
                put { handleUpdateBook(call, repository) }
                delete { handleDeleteBook(call, repository) }
            }
        }
    }
}

private suspend fun handleListBooks(
    call: ApplicationCall,
    repository: BookRepository,
) {
    try {
        call.respond(repository.list())
    } catch (e: Exception) {
        log.error("list books failed", e)
        call.respondInternalError()
    }
}

private suspend fun handleCreateBook(
    call: ApplicationCall,
    repository: BookRepository,
) {
    val input = call.receiveBookInputOrNull() ?: return

    val violations = validateBookInput(input)
    if (violations.isNotEmpty()) {
        call.respondBadRequest(violations)
        return
    }

    try {
        val book = repository.create(input)
        call.response.headers.append(HttpHeaders.Location, "/books/${book.id}")
        call.respond(HttpStatusCode.Created, book)
    } catch (e: Exception) {
        log.error("create book failed", e)
        call.respondInternalError()
    }
}

private suspend fun handleGetBook(
    call: ApplicationCall,
    repository: BookRepository,
) {
    val id = call.requireBookId() ?: return

    try {
        val book = repository.get(id)
        if (book == null) {
            call.respondBookNotFound(id)
        } else {
            call.respond(book)
        }
    } catch (e: Exception) {
        log.error("get book failed", e)
        call.respondInternalError()
    }
}

private suspend fun handleUpdateBook(
    call: ApplicationCall,
    repository: BookRepository,
) {
    val id = call.requireBookId() ?: return

    val input = call.receiveBookInputOrNull() ?: return

    val violations = validateBookInput(input)
    if (violations.isNotEmpty()) {
        call.respondBadRequest(violations)
        return
    }

    try {
        val updated = repository.update(id, input)
        if (updated == null) {
            call.respondBookNotFound(id)
        } else {
            call.respond(updated)
        }
    } catch (e: Exception) {
        log.error("update book failed", e)
        call.respondInternalError()
    }
}

private suspend fun handleDeleteBook(
    call: ApplicationCall,
    repository: BookRepository,
) {
    val id = call.requireBookId() ?: return

    try {
        if (repository.delete(id)) {
            call.respond(HttpStatusCode.NoContent)
        } else {
            call.respondBookNotFound(id)
        }
    } catch (e: Exception) {
        log.error("delete book failed", e)
        call.respondInternalError()
    }
}

// ------------------------------------------------------------------- helpers

private suspend fun ApplicationCall.receiveBookInputOrNull(): BookInput? =
    try {
        receive<BookInput>()
    } catch (e: Exception) {
        respondBadRequest(listOf("the request body is not a valid BookInput"))
        null
    }

/** Reads the path identifier, answering 400 for a malformed UUID and returning null. */
private suspend fun ApplicationCall.requireBookId(): String? {
    val id = parameters["id"]
    if (id == null || !isUuid(id)) {
        respondBadRequest(listOf("id must be a UUID"))
        return null
    }
    return id
}

private suspend fun ApplicationCall.respondBadRequest(details: List<String>) =
    respond(HttpStatusCode.BadRequest, ErrorResponse(error = "Validation failed", details = details))

private suspend fun ApplicationCall.respondBookNotFound(id: String) =
    respond(
        HttpStatusCode.NotFound,
        ErrorResponse(error = "Book not found", details = listOf("no entry with id $id")),
    )

private suspend fun ApplicationCall.respondInternalError() =
    respond(HttpStatusCode.InternalServerError, ErrorResponse(error = "Internal server error"))

// ---------------------------------------------------------------- validation

/**
 * Returns one entry per violated contract rule; an empty list means the input is valid.
 */
internal fun validateBookInput(input: BookInput): List<String> {
    val details = mutableListOf<String>()
    if (input.title.isBlank() || input.title.length > TITLE_MAX) {
        details.add("title must be between 1 and $TITLE_MAX characters")
    }
    if (input.author.isBlank() || input.author.length > AUTHOR_MAX) {
        details.add("author must be between 1 and $AUTHOR_MAX characters")
    }
    if (input.rating != null && input.rating !in RATING_MIN..RATING_MAX) {
        details.add("rating must be between $RATING_MIN and $RATING_MAX")
    }
    return details
}

internal fun isUuid(raw: String): Boolean = runCatching { UUID.fromString(raw) }.isSuccess
