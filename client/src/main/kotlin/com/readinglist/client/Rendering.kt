package com.readinglist.client

import com.readinglist.shared.Book
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private const val ID_COLUMN = 36
private const val TITLE_COLUMN = 36
private const val AUTHOR_COLUMN = 24
private const val GAP = "  "
private const val NOT_RATED = "-"

private val jsonFormat =
    Json {
        prettyPrint = true
        encodeDefaults = true
    }

/** The body printed for a successful delete when `--json` is given. */
@Serializable
data class Deleted(val deleted: String)

/**
 * Renders a list as fixed-width columns, one line per entry.
 *
 * A terminal is read by eye, so the identifier is printed in full: it is what the person has to
 * type into `get`, `update` or `delete` next.
 */
fun renderTable(books: List<Book>): String {
    if (books.isEmpty()) {
        return "no books yet"
    }
    val header = listOf("ID", "TITLE", "AUTHOR", "STATUS", "RATING")
    val rows =
        books.map { book ->
            listOf(
                fit(book.id, ID_COLUMN),
                fit(book.title, TITLE_COLUMN),
                fit(book.author, AUTHOR_COLUMN),
                book.status.name,
                book.rating?.toString() ?: NOT_RATED,
            )
        }
    val widths =
        header.indices.map { column ->
            maxOf(header[column].length, rows.maxOf { row -> row[column].length })
        }
    return (listOf(header) + rows).joinToString("\n") { row ->
        row.mapIndexed { column, cell -> cell.padEnd(widths[column]) }
            .joinToString(GAP)
            .trimEnd()
    }
}

/** Renders one entry as labelled lines, with the identifier and the creation time spelled out. */
fun renderBook(book: Book): String =
    listOf(
        "id: ${book.id}",
        "title: ${book.title}",
        "author: ${book.author}",
        "status: ${book.status.name}",
        "rating: ${book.rating ?: NOT_RATED}",
        "created at: ${book.createdAt}",
    ).joinToString("\n")

fun bookJson(book: Book): String = jsonFormat.encodeToString(Book.serializer(), book)

fun booksJson(books: List<Book>): String = jsonFormat.encodeToString(ListSerializer(Book.serializer()), books)

fun deletedJson(id: String): String = jsonFormat.encodeToString(Deleted.serializer(), Deleted(id))

/**
 * Cuts a value to the column width, marking the cut.
 *
 * A title longer than its column is shortened rather than wrapped, so one entry stays on one line
 * and the columns below it stay aligned.
 */
private fun fit(
    text: String,
    width: Int,
): String = if (text.length <= width) text else text.take(width - 1) + "…"
