package com.readinglist.client

import com.readinglist.shared.Book
import com.readinglist.shared.BookStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RenderingTest {
    private val book =
        Book(
            id = "6f1c1d84-2e59-4c7a-9f88-2a1f4f8f7c11",
            title = "The Pragmatic Programmer",
            author = "Hunt and Thomas",
            status = BookStatus.READING,
            rating = 5,
            createdAt = "2026-12-05T12:00:00Z",
        )

    @Test
    fun `a table has one header line and one line per book`() {
        val lines = renderTable(listOf(book)).lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("ID"))
        assertTrue(lines[1].contains("The Pragmatic Programmer"))
    }

    @Test
    fun `an unrated book shows a dash instead of a rating`() {
        val unrated = book.copy(rating = null)
        assertTrue(renderTable(listOf(unrated)).contains("-"))
    }

    @Test
    fun `an empty list does not print a header`() {
        assertEquals("no books yet", renderTable(emptyList()))
    }

    @Test
    fun `a single book shows the full identifier and the creation time`() {
        val text = renderBook(book)
        assertTrue(text.contains(book.id))
        assertTrue(text.contains("created at: 2026-12-05T12:00:00Z"))
    }

    @Test
    fun `the json form of a list parses as an array`() {
        val array = Json.parseToJsonElement(booksJson(listOf(book))).jsonArray
        assertEquals(1, array.size)
    }

    @Test
    fun `a long title is shortened instead of pushing the columns apart`() {
        val long = book.copy(title = "A".repeat(120))
        val lines = renderTable(listOf(long)).lines()
        assertEquals(lines[0].indexOf("AUTHOR"), lines[1].indexOf("Hunt and Thomas"))
    }

    @Test
    fun `a table keeps one line per book in the given order`() {
        val second = book.copy(title = "Second Book", author = "Second Author")
        val lines = renderTable(listOf(book, second)).lines()

        assertEquals(3, lines.size)
        assertTrue(lines[1].contains("The Pragmatic Programmer"))
        assertTrue(lines[2].contains("Second Book"))
    }

    @Test
    fun `the detail view shows a dash when there is no rating`() {
        val unrated = book.copy(rating = null)

        assertTrue(renderBook(unrated).contains("-"))
    }

    @Test
    fun `the json list carries every book`() {
        val second = book.copy(title = "Second Book")
        val array = Json.parseToJsonElement(booksJson(listOf(book, second))).jsonArray

        assertEquals(2, array.size)
    }

    @Test
    fun `the deleted json names the removed identifier`() {
        val element = Json.parseToJsonElement(deletedJson("id-123")).jsonObject

        assertEquals("id-123", element["deleted"]?.jsonPrimitive?.content)
    }
}
