package com.readinglist.service

import org.sqlite.SQLiteDataSource
import java.io.File
import javax.sql.DataSource

/**
 * Opens the SQLite database at [dbPath], creating the parent directory and the
 * `books` table when either is missing.
 *
 * The table shape mirrors the `Book` schema in `docs/api/openapi.yaml`:
 * the service assigns `id` and `created_at`, the client supplies the rest.
 */
fun initializeDatabase(dbPath: String): DataSource {
    File(dbPath).parentFile?.mkdirs()

    val dataSource =
        SQLiteDataSource().apply {
            url = "jdbc:sqlite:$dbPath"
        }

    dataSource.connection.use { connection ->
        connection.createStatement().use { statement ->
            statement.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS books (
                    id         TEXT PRIMARY KEY,
                    title      TEXT NOT NULL,
                    author     TEXT NOT NULL,
                    status     TEXT NOT NULL,
                    rating     INTEGER,
                    created_at TEXT NOT NULL
                )
                """.trimIndent(),
            )
            // The only list order the contract promises is "by creation time";
            // this index lets SQLite answer it without a temporary sort.
            statement.executeUpdate(
                "CREATE INDEX IF NOT EXISTS idx_books_created_id ON books(created_at, id)",
            )
        }
    }

    return dataSource
}
