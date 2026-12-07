package com.readinglist.client

import com.readinglist.shared.ErrorResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClientFailureTest {
    @Test
    fun `a rejection keeps the service wording and every detail`() {
        val details = listOf("title must not be blank", "rating must be between 1 and 5")
        val failure = ClientFailure.Rejected(400, ErrorResponse("Validation failed", details))
        val message = failure.message.orEmpty()
        assertTrue(message.contains("400"))
        assertTrue(message.contains("Validation failed"))
        assertTrue(message.contains("title must not be blank"))
        assertTrue(message.contains("rating must be between 1 and 5"))
    }

    @Test
    fun `a rejection without details still names the service wording`() {
        val failure = ClientFailure.Rejected(404, ErrorResponse("Book not found"))
        assertEquals("the service rejected the request (status 404, Book not found)", failure.message)
    }

    @Test
    fun `an unreachable service points at the address that was tried`() {
        val failure = ClientFailure.NotReachable("http://localhost:9999")
        assertTrue(failure.message.orEmpty().contains("http://localhost:9999"))
        assertEquals(3, failure.exitCode)
    }

    @Test
    fun `the three kinds have three different exit codes`() {
        assertEquals(3, ClientFailure.NotReachable("http://localhost:8080").exitCode)
        assertEquals(2, ClientFailure.Rejected(400, ErrorResponse("Validation failed")).exitCode)
        assertEquals(1, ClientFailure.Unreadable(500).exitCode)
    }

    @Test
    fun `an unreadable answer names the status it failed to read`() {
        val failure = ClientFailure.Unreadable(500)

        assertTrue(failure.message.orEmpty().contains("500"))
        assertEquals(1, failure.exitCode)
    }
}
