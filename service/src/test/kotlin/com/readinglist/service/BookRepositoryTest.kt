package com.readinglist.service

import com.readinglist.shared.BookInput
import com.readinglist.shared.BookStatus
import java.nio.file.Files
import java.nio.file.Path
import javax.sql.DataSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BookRepositoryTest {
    private lateinit var tempDir: Path
    private lateinit var dataSource: DataSource
    private lateinit var repository: BookRepository

    @BeforeTest
    fun setUp() {
        // A real file, not ":memory:", so every pooled connection sees the same database.
        tempDir = Files.createTempDirectory("reading-list-test")
        val dbPath = tempDir.resolve("books.db").toString()
        dataSource = initializeDatabase(dbPath)
        repository = BookRepository(dataSource)
    }

    @AfterTest
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    private fun input(
        title: String = "Designing Data-Intensive Applications",
        author: String = "Martin Kleppmann",
        status: BookStatus = BookStatus.TO_READ,
        rating: Int? = null,
    ) = BookInput(title = title, author = author, status = status, rating = rating)

    /** Writes a row straight into the table so the stored stamp is exactly [createdAt]. */
    private fun insertStamp(
        id: String,
        title: String,
        createdAt: String,
    ) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                """
                INSERT INTO books (id, title, author, status, rating, created_at)
                VALUES (?, ?, 'Author', 'TO_READ', NULL, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setString(1, id)
                statement.setString(2, title)
                statement.setString(3, createdAt)
                statement.executeUpdate()
            }
        }
    }

    @Test
    fun `create assigns an id and a creation time and stores the supplied fields`() {
        val book = repository.create(input(status = BookStatus.READING, rating = 4))

        assertEquals("Designing Data-Intensive Applications", book.title)
        assertEquals("Martin Kleppmann", book.author)
        assertEquals(BookStatus.READING, book.status)
        assertEquals(4, book.rating)
        assertTrue(book.id.isNotBlank())
        assertTrue(book.createdAt.isNotBlank())
    }

    @Test
    fun `list returns entries ordered by creation time`() {
        repository.create(input(title = "First"))
        repository.create(input(title = "Second"))

        val titles = repository.list().map { it.title }

        // Creation times are equal down to the millisecond in fast tests, so the
        // order falls back to the identifier; either way "First" was inserted before "Second".
        assertTrue(titles.indexOf("First") < titles.indexOf("Second"))
        assertEquals(2, repository.list().size)
    }

    @Test
    fun `list keeps a whole-second stamp before the next millisecond`() {
        // Two rows written in the same second. The whole second is stored without a fraction
        // ("...:00Z") and the next millisecond with one ("...:00.001Z"), which sorts the wrong way
        // as text because '.' is below 'Z'. Written straight to the table so the stamps are exact.
        insertStamp("00000000-0000-0000-0000-000000000001", "Whole second", "2026-12-06T12:00:00Z")
        insertStamp("00000000-0000-0000-0000-000000000002", "Sub second", "2026-12-06T12:00:00.001Z")

        assertEquals(
            listOf("Whole second", "Sub second"),
            repository.list().map { it.title },
        )
    }

    @Test
    fun `list keeps a whole-second stamp before a tenth of a millisecond`() {
        // The boundary the first fix missed. SQLite's julianday() keeps milliseconds and answers
        // the same value for 12:00:00.0001Z and 12:00:00Z, so the tie fell back to the text and
        // the later row came first. The fraction is now padded to nine digits and compared as
        // text, which holds at every width Instant.toString() can produce.
        insertStamp("00000000-0000-0000-0000-000000000001", "Whole second", "2026-12-06T12:00:00Z")
        insertStamp("00000000-0000-0000-0000-000000000003", "Microsecond", "2026-12-06T12:00:00.000001Z")
        insertStamp("00000000-0000-0000-0000-000000000002", "Tenth of a millisecond", "2026-12-06T12:00:00.0001Z")

        assertEquals(
            listOf("Whole second", "Microsecond", "Tenth of a millisecond"),
            repository.list().map { it.title },
        )
    }

    @Test
    fun `get returns the entry or null`() {
        val created = repository.create(input(title = "Clean Code"))

        val found = repository.get(created.id)
        val missing = repository.get("00000000-0000-0000-0000-000000000000")

        assertEquals("Clean Code", found?.title)
        assertNull(missing)
    }

    @Test
    fun `update replaces mutable fields and clears rating when it is null`() {
        val created = repository.create(input(status = BookStatus.READING, rating = 3))

        val updated =
            repository.update(
                created.id,
                input(title = "Clean Code", author = "Robert C. Martin", status = BookStatus.FINISHED, rating = 5),
            )

        assertEquals("Clean Code", updated?.title)
        assertEquals(BookStatus.FINISHED, updated?.status)
        assertEquals(5, updated?.rating)

        val cleared = repository.update(created.id, input(status = BookStatus.FINISHED))
        assertNull(cleared?.rating)
    }

    @Test
    fun `update returns null when the identifier is unknown`() {
        assertNull(repository.update("00000000-0000-0000-0000-000000000000", input()))
    }

    @Test
    fun `delete removes the entry and reports whether it existed`() {
        val created = repository.create(input())

        assertTrue(repository.delete(created.id))
        assertFalse(repository.delete(created.id))
        assertNull(repository.get(created.id))
    }

    @Test
    fun `two entries keep distinct identifiers`() {
        val one = repository.create(input(title = "One"))
        val two = repository.create(input(title = "Two"))

        assertNotEquals(one.id, two.id)
    }

    @Test
    fun `isHealthy reports true for an open database`() {
        assertTrue(repository.isHealthy())
    }

    @Test
    fun `an empty repository lists no entries`() {
        assertTrue(repository.list().isEmpty())
    }

    @Test
    fun `a created entry without a rating comes back as null`() {
        val created = repository.create(input())

        assertNull(repository.get(created.id)?.rating)
    }
}
