package com.readinglist.shared

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `a book with a rating round-trips through json`() {
        val book =
            Book(
                id = "8b6f4c1e-3d7a-4f9e-9c3b-2a5d1f8e6c7a",
                title = "Designing Data-Intensive Applications",
                author = "Martin Kleppmann",
                status = BookStatus.READING,
                rating = 5,
                createdAt = "2026-12-05T10:00:00Z",
            )

        val encoded = json.encodeToString(Book.serializer(), book)
        val decoded = json.decodeFromString(Book.serializer(), encoded)

        assertEquals(book, decoded)
        assertTrue(encoded.contains("\"rating\":5"))
    }

    @Test
    fun `a book without a rating omits the rating field`() {
        val book =
            Book(
                id = "8b6f4c1e-3d7a-4f9e-9c3b-2a5d1f8e6c7a",
                title = "The Pragmatic Programmer",
                author = "Andrew Hunt",
                status = BookStatus.TO_READ,
                rating = null,
                createdAt = "2026-12-05T10:00:00Z",
            )

        val encoded = json.encodeToString(Book.serializer(), book)
        val root: JsonElement = json.parseToJsonElement(encoded)

        assertNull(root.jsonObject["rating"])
    }

    @Test
    fun `book input defaults rating to null and keeps the required fields`() {
        val input = BookInput(title = "Clean Code", author = "Robert C. Martin", status = BookStatus.TO_READ)

        val encoded = json.encodeToString(BookInput.serializer(), input)
        val root: JsonElement = json.parseToJsonElement(encoded)

        assertEquals("Clean Code", root.jsonObject["title"]?.jsonPrimitive?.content)
        assertEquals("TO_READ", root.jsonObject["status"]?.jsonPrimitive?.content)
        assertNull(root.jsonObject["rating"])
    }

    @Test
    fun `an error response without details serializes to the error field only`() {
        val error = ErrorResponse(error = "Book not found")

        val encoded = json.encodeToString(ErrorResponse.serializer(), error)
        val root: JsonElement = json.parseToJsonElement(encoded)

        assertEquals("Book not found", root.jsonObject["error"]?.jsonPrimitive?.content)
        assertNull(root.jsonObject["details"])
    }

    @Test
    fun `status enum uses exactly the three contract values`() {
        assertEquals(listOf("TO_READ", "READING", "FINISHED"), BookStatus.values().map { it.name })
    }

    @Test
    fun `an error response with details round-trips through json`() {
        val error =
            ErrorResponse(
                "Validation failed",
                listOf("title must not be blank", "rating must be between 1 and 5"),
            )

        val encoded = json.encodeToString(ErrorResponse.serializer(), error)
        val decoded = json.decodeFromString(ErrorResponse.serializer(), encoded)

        assertEquals(error, decoded)
        assertEquals(2, decoded.details.size)
    }

    @Test
    fun `each contract status decodes from its serialized name`() {
        assertEquals(BookStatus.TO_READ, json.decodeFromString<BookStatus>("\"TO_READ\""))
        assertEquals(BookStatus.READING, json.decodeFromString<BookStatus>("\"READING\""))
        assertEquals(BookStatus.FINISHED, json.decodeFromString<BookStatus>("\"FINISHED\""))
    }
}
