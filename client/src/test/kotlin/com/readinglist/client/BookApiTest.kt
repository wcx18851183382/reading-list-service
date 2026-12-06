package com.readinglist.client

import com.readinglist.shared.BookInput
import com.readinglist.shared.BookStatus
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BookApiTest {
    // 127.0.0.1:1 is a port nothing can listen on, so the call fails the way it does when the
    // service has not been started, without waiting for a timeout.
    private val stoppedService = KtorBookApi("http://127.0.0.1:1")

    // The explicit `: Unit` is not decoration. JUnit ignores a test method that returns a value, and
    // `runBlocking { assertFailsWith<...> { ... } }` would return the failure object, so without it
    // this method and the one below were collected but never executed.
    @Test
    fun `a stopped service is reported as unreachable, not as a parsing accident`(): Unit =
        runBlocking {
            assertFailsWith<ClientFailure.NotReachable> { stoppedService.list() }
        }

    @Test
    fun `the other operations report the same kind of failure`(): Unit =
        runBlocking {
            val input = BookInput("Kotlin in Action", "Jemerov", BookStatus.TO_READ)
            assertFailsWith<ClientFailure.NotReachable> { stoppedService.get("missing") }
            assertFailsWith<ClientFailure.NotReachable> { stoppedService.create(input) }
            assertFailsWith<ClientFailure.NotReachable> { stoppedService.update("missing", input) }
            assertFailsWith<ClientFailure.NotReachable> { stoppedService.delete("missing") }
        }

    @Test
    fun `the message names the address that was tried`() =
        runBlocking {
            val failure = assertFailsWith<ClientFailure.NotReachable> { stoppedService.list() }
            assertTrue(failure.message.orEmpty().contains("http://127.0.0.1:1"))
        }
}
