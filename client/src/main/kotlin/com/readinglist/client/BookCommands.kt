package com.readinglist.client

import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.int
import com.readinglist.shared.BookInput

private const val STATUS_HELP = "TO_READ, READING or FINISHED"
private const val RATING_HELP = "1 to 5; leave it out when the book has no rating yet"
private const val ID_HELP = "identifier printed by list"

/** `list`: every entry, oldest first, as the service returns them. */
class ListBooks(settingsSupplier: () -> Settings, apiFactory: (String) -> BookApi) :
    ApiCommand("list", settingsSupplier, apiFactory) {
    override fun run() {
        val books = withApi { api -> api.list() }
        echo(if (settings.json) booksJson(books) else renderTable(books))
    }
}

/** `get`: one entry by identifier. */
class GetBook(settingsSupplier: () -> Settings, apiFactory: (String) -> BookApi) :
    ApiCommand("get", settingsSupplier, apiFactory) {
    private val id by argument("id", help = ID_HELP)

    override fun run() {
        val book = withApi { api -> api.get(id) }
        echo(if (settings.json) bookJson(book) else renderBook(book))
    }
}

/** `add`: create an entry and print what the service stored, identifier included. */
class AddBook(settingsSupplier: () -> Settings, apiFactory: (String) -> BookApi) :
    ApiCommand("add", settingsSupplier, apiFactory) {
    private val title by option("--title", help = "book title, 1 to 200 characters").required()
    private val author by option("--author", help = "author, 1 to 120 characters").required()
    private val status by option("--status", help = STATUS_HELP).required()
    private val rating by option("--rating", help = RATING_HELP).int()

    override fun run() {
        val input = BookInput(title = title, author = author, status = parseStatus(status), rating = rating)
        val book = withApi { api -> api.create(input) }
        echo(if (settings.json) bookJson(book) else renderBook(book))
    }
}

/** `update`: replace the mutable fields of one entry, as the contract's PUT requires. */
class UpdateBook(settingsSupplier: () -> Settings, apiFactory: (String) -> BookApi) :
    ApiCommand("update", settingsSupplier, apiFactory) {
    private val id by argument("id", help = ID_HELP)
    private val title by option("--title", help = "book title, 1 to 200 characters").required()
    private val author by option("--author", help = "author, 1 to 120 characters").required()
    private val status by option("--status", help = STATUS_HELP).required()
    private val rating by option("--rating", help = RATING_HELP).int()

    override fun run() {
        val input = BookInput(title = title, author = author, status = parseStatus(status), rating = rating)
        val book = withApi { api -> api.update(id, input) }
        echo(if (settings.json) bookJson(book) else renderBook(book))
    }
}

/** `delete`: remove one entry; the service answers 204 and the client says what it removed. */
class DeleteBook(settingsSupplier: () -> Settings, apiFactory: (String) -> BookApi) :
    ApiCommand("delete", settingsSupplier, apiFactory) {
    private val id by argument("id", help = ID_HELP)

    override fun run() {
        withApi { api -> api.delete(id) }
        echo(if (settings.json) deletedJson(id) else "deleted $id")
    }
}
