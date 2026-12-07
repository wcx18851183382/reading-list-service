package com.readinglist.service

import com.readinglist.shared.BookInput
import com.readinglist.shared.BookStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValidationTest {
    private fun input(
        title: String = "Clean Code",
        author: String = "Robert C. Martin",
        status: BookStatus = BookStatus.TO_READ,
        rating: Int? = null,
    ) = BookInput(title = title, author = author, status = status, rating = rating)

    @Test
    fun `a valid input has no violations`() {
        assertTrue(validateBookInput(input()).isEmpty())
        assertTrue(validateBookInput(input(rating = 1)).isEmpty())
        assertTrue(validateBookInput(input(rating = 5)).isEmpty())
    }

    @Test
    fun `a blank title is rejected with the contract wording`() {
        assertEquals(
            listOf("title must be between 1 and 200 characters"),
            validateBookInput(input(title = "")),
        )
        assertEquals(
            listOf("title must be between 1 and 200 characters"),
            validateBookInput(input(title = "   ")),
        )
    }

    @Test
    fun `a title longer than the contract limit is rejected`() {
        val details = validateBookInput(input(title = "a".repeat(201)))

        assertTrue(details.contains("title must be between 1 and 200 characters"))
    }

    @Test
    fun `a blank author is rejected with the contract wording`() {
        assertEquals(
            listOf("author must be between 1 and 120 characters"),
            validateBookInput(input(author = "")),
        )
    }

    @Test
    fun `an author longer than the contract limit is rejected`() {
        val details = validateBookInput(input(author = "a".repeat(121)))

        assertTrue(details.contains("author must be between 1 and 120 characters"))
    }

    @Test
    fun `a rating outside one to five is rejected`() {
        assertEquals(
            listOf("rating must be between 1 and 5"),
            validateBookInput(input(rating = 0)),
        )
        assertEquals(
            listOf("rating must be between 1 and 5"),
            validateBookInput(input(rating = 6)),
        )
    }

    @Test
    fun `several violations are reported together`() {
        val details = validateBookInput(input(title = "", author = "", rating = 9))

        assertEquals(3, details.size)
        assertTrue(details.contains("title must be between 1 and 200 characters"))
        assertTrue(details.contains("author must be between 1 and 120 characters"))
        assertTrue(details.contains("rating must be between 1 and 5"))
    }

    @Test
    fun `a blank-only author is rejected with the contract wording`() {
        assertEquals(
            listOf("author must be between 1 and 120 characters"),
            validateBookInput(input(author = "   ")),
        )
    }

    @Test
    fun `title and author at the exact limit are accepted`() {
        val details =
            validateBookInput(
                input(title = "a".repeat(TITLE_MAX), author = "a".repeat(AUTHOR_MAX)),
            )

        assertTrue(details.isEmpty())
    }

    @Test
    fun `a uuid is recognised and everything else is rejected`() {
        assertTrue(isUuid("550e8400-e29b-41d4-a716-446655440000"))
        assertFalse(isUuid("not-a-uuid"))
        assertFalse(isUuid("123"))
        assertFalse(isUuid(""))
    }
}
