package com.readinglist.service

import com.readinglist.shared.Book
import com.readinglist.shared.BookInput
import com.readinglist.shared.BookStatus
import java.sql.ResultSet
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

// Column positions in the INSERT statement; named so the SQL and the bindings
// cannot drift apart silently.
private const val CREATE_CREATED_AT_PARAM = 6

/**
 * Storage for reading-list entries.
 *
 * The repository knows nothing about HTTP: it accepts already-validated fields
 * and returns the domain model. Request validation lives in the routing layer,
 * so the persistence behaviour can be tested on its own.
 */
class BookRepository(private val dataSource: DataSource) {
    fun isHealthy(): Boolean =
        runCatching {
            dataSource.connection.use { it.isValid(2) }
        }.getOrDefault(false)

    fun create(input: BookInput): Book {
        val book =
            Book(
                id = UUID.randomUUID().toString(),
                title = input.title,
                author = input.author,
                status = input.status,
                rating = input.rating,
                createdAt = Instant.now().toString(),
            )

        dataSource.connection.use { connection ->
            connection.prepareStatement(
                """
                INSERT INTO books (id, title, author, status, rating, created_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                statement.setString(1, book.id)
                statement.setString(2, book.title)
                statement.setString(3, book.author)
                statement.setString(4, book.status.name)
                val rating = book.rating
                if (rating == null) {
                    statement.setNull(5, java.sql.Types.INTEGER)
                } else {
                    statement.setInt(5, rating)
                }
                statement.setString(CREATE_CREATED_AT_PARAM, book.createdAt)
                statement.executeUpdate()
            }
        }

        return book
    }

    /**
     * Entries in creation order.
     *
     * The timestamps are stored as the text of `Instant.toString()`, which leaves the fraction off
     * when it is zero: a whole second reads `...12:00:00Z` while the next millisecond reads
     * `...12:00:00.001Z`. Compared as text, `.` sorts before `Z`, so the later entry would come
     * first. SQLite's own reading of the stamp does not settle it either: `julianday()` keeps
     * milliseconds and answers the same value for two stamps a fraction of a millisecond apart.
     * The order is therefore built out of the text itself — the part up to the second, then the
     * fraction padded to nine digits, which compares in true time order — and the identifier only
     * breaks ties inside the same nanosecond. Stamps already in the table use the same format, so
     * nothing needs migrating.
     */
    fun list(): List<Book> =
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                """
                SELECT id, title, author, status, rating, created_at FROM books
                ORDER BY
                    substr(created_at, 1, 19) ASC,
                    substr(
                        CASE
                            WHEN substr(created_at, 20, 1) = '.'
                                THEN replace(substr(created_at, 21), 'Z', '')
                            ELSE ''
                        END || '000000000',
                        1,
                        9
                    ) ASC,
                    id ASC
                """.trimIndent(),
            ).use { statement ->
                statement.executeQuery().mapToBooks()
            }
        }

    fun get(id: String): Book? =
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                "SELECT id, title, author, status, rating, created_at FROM books WHERE id = ?",
            ).use { statement ->
                statement.setString(1, id)
                statement.executeQuery().mapToBooks().firstOrNull()
            }
        }

    /**
     * Replaces the mutable fields of the entry with [input] and returns the new value,
     * or `null` when no entry has that identifier.
     */
    fun update(
        id: String,
        input: BookInput,
    ): Book? {
        val changed =
            dataSource.connection.use { connection ->
                connection.prepareStatement(
                    """
                    UPDATE books
                    SET title = ?, author = ?, status = ?, rating = ?
                    WHERE id = ?
                    """.trimIndent(),
                ).use { statement ->
                    statement.setString(1, input.title)
                    statement.setString(2, input.author)
                    statement.setString(3, input.status.name)
                    val rating = input.rating
                    if (rating == null) {
                        statement.setNull(4, java.sql.Types.INTEGER)
                    } else {
                        statement.setInt(4, rating)
                    }
                    statement.setString(5, id)
                    statement.executeUpdate()
                }
            }
        return if (changed == 0) null else get(id)
    }

    fun delete(id: String): Boolean =
        dataSource.connection.use { connection ->
            connection.prepareStatement("DELETE FROM books WHERE id = ?").use { statement ->
                statement.setString(1, id)
                statement.executeUpdate() > 0
            }
        }
}

private fun ResultSet.mapToBooks(): List<Book> {
    val books = mutableListOf<Book>()
    while (next()) {
        books.add(
            Book(
                id = getString("id"),
                title = getString("title"),
                author = getString("author"),
                status = BookStatus.valueOf(getString("status")),
                rating = getInt("rating").takeIf { !wasNull() },
                createdAt = getString("created_at"),
            ),
        )
    }
    return books
}
