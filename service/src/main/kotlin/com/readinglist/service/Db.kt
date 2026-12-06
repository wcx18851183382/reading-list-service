package com.readinglist.service

import org.sqlite.SQLiteConfig
import org.sqlite.SQLiteDataSource
import java.io.File
import javax.sql.DataSource

private const val BUSY_TIMEOUT_MILLIS = 5_000

/**
 * Opens the SQLite database at [dbPath], creating the parent directory and the
 * `books` table when either is missing.
 *
 * The table shape mirrors the `Book` schema in `docs/api/openapi.yaml`:
 * the service assigns `id` and `created_at`, the client supplies the rest.
 */
fun initializeDatabase(dbPath: String): DataSource {
    File(dbPath).parentFile?.mkdirs()

    // The service opens a fresh connection for every request, so every write
    // pays a commit. The default synchronous=FULL asks the operating system to
    // flush the journal to the platter before the commit is acknowledged; on
    // this machine that flush is most of the 7 ms a create takes. NORMAL keeps
    // the journal consistent, and only risks the last transaction after a
    // power loss, which is a trade a reading list can make. The effect was
    // measured before and after the change; the numbers are in the report.
    val config =
        SQLiteConfig().apply {
            setSynchronous(SQLiteConfig.SynchronousMode.NORMAL)
            setBusyTimeout(BUSY_TIMEOUT_MILLIS)
        }

    val dataSource =
        SQLiteDataSource(config).apply {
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
