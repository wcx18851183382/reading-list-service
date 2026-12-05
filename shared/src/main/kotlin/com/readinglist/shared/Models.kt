package com.readinglist.shared

import kotlinx.serialization.Serializable

/**
 * Reading progress of a single entry.
 *
 * The three values are fixed by the OpenAPI contract in `docs/api/openapi.yaml`.
 */
@Serializable
enum class BookStatus {
    TO_READ,
    READING,
    FINISHED,
}

/**
 * A stored reading-list entry as returned by the service.
 *
 * The identifier and the creation time are assigned by the service, never by the client.
 */
@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String,
    val status: BookStatus,
    val rating: Int? = null,
    val createdAt: String,
)

/**
 * Fields a client may submit when creating or replacing an entry.
 *
 * `rating` is optional; when it is absent or null the entry has no rating.
 */
@Serializable
data class BookInput(
    val title: String,
    val author: String,
    val status: BookStatus,
    val rating: Int? = null,
)

/**
 * The single error shape returned by every failing operation.
 *
 * `error` is a one-sentence summary and `details` holds one entry per violated rule.
 */
@Serializable
data class ErrorResponse(
    val error: String,
    val details: List<String> = emptyList(),
)
