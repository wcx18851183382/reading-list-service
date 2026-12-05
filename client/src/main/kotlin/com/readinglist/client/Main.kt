package com.readinglist.client

import com.github.ajalt.clikt.core.subcommands

/**
 * Client entry point.
 *
 * The commands are registered here and nowhere else; each one prints to standard output, so the
 * output can be piped, and reports failures through clikt with the exit code of the failure kind.
 */
fun main(args: Array<String>) {
    val root = Root()
    val settings: () -> Settings = { root.settings }
    val apiFactory: (String) -> BookApi = { baseUrl -> KtorBookApi(baseUrl) }

    root.subcommands(
        ListBooks(settings, apiFactory),
        GetBook(settings, apiFactory),
        AddBook(settings, apiFactory),
        UpdateBook(settings, apiFactory),
        DeleteBook(settings, apiFactory),
    ).main(args)
}
