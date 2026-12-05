package com.readinglist.client

import com.github.ajalt.clikt.core.CliktError
import com.readinglist.shared.BookStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StatusArgumentTest {
    @Test
    fun `the three names from the contract are accepted`() {
        assertEquals(BookStatus.TO_READ, parseStatus("TO_READ"))
        assertEquals(BookStatus.READING, parseStatus("READING"))
        assertEquals(BookStatus.FINISHED, parseStatus("FINISHED"))
    }

    @Test
    fun `lower case and dashes are accepted`() {
        assertEquals(BookStatus.TO_READ, parseStatus("to-read"))
        assertEquals(BookStatus.READING, parseStatus("reading"))
    }

    @Test
    fun `surrounding spaces and spaces inside are tolerated`() {
        assertEquals(BookStatus.TO_READ, parseStatus(" to read "))
    }

    @Test
    fun `a status outside the contract is refused with the usage exit code`() {
        val failure = assertFailsWith<CliktError> { parseStatus("COMPLETED") }
        assertEquals(2, failure.statusCode)
    }
}
