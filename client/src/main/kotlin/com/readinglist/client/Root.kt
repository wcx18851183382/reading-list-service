package com.readinglist.client

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.help
import com.github.ajalt.clikt.parameters.options.option
import com.readinglist.shared.BookStatus
import kotlinx.coroutines.runBlocking

/** The address the service listens on when nothing else is given. */
const val DEFAULT_BASE_URL = "http://localhost:8080"

/** What the global options resolved to for this run. */
data class Settings(val baseUrl: String, val json: Boolean)

/**
 * Root command: holds the two global options and nothing else.
 *
 * Every subcommand reads the settings through a supplier rather than through its constructor, so
 * the values are the ones parsed from this run's arguments.
 */
class Root : CliktCommand(name = "reading-list-client") {
    private val baseUrl by option(
        "--base-url",
        envvar = "RLS_BASE_URL",
        help = "address of the service (default $DEFAULT_BASE_URL, also read from RLS_BASE_URL)",
    ).default(DEFAULT_BASE_URL)

    private val jsonOutput by option(
        "--json",
        help = "print the answer as JSON instead of text, so another program can read it",
    ).flag()

    val settings: Settings
        get() = Settings(baseUrl, jsonOutput)

    override fun run() = Unit
}

/**
 * Base for the five commands: one call to the service, the same failure reporting.
 *
 * A failure of the service becomes a [CliktError] carrying the exit code of that kind of failure,
 * which is how the process ends up with 2 or 3 without every command repeating the mapping.
 */
abstract class ApiCommand(
    name: String,
    private val readSettings: () -> Settings,
    private val apiFactory: (String) -> BookApi,
) : CliktCommand(name = name) {
    protected val settings: Settings
        get() = readSettings()

    protected fun <T> withApi(block: suspend (BookApi) -> T): T {
        val current = settings
        return try {
            runBlocking { block(apiFactory(current.baseUrl)) }
        } catch (failure: ClientFailure) {
            throw CliktError(
                message = failure.message ?: "the request failed",
                statusCode = failure.exitCode,
            )
        }
    }
}

/**
 * Reads a status written the way a person types it.
 *
 * `TO_READ`, `to-read` and `To Read` all mean the same entry, so the spelling in the terminal does
 * not have to match the enum exactly.
 */
internal fun parseStatus(text: String): BookStatus {
    val normalized = text.trim().uppercase().replace('-', '_').replace(' ', '_')
    return BookStatus.entries.firstOrNull { it.name == normalized }
        ?: throw CliktError(
            message = "unknown status '$text': use TO_READ, READING or FINISHED",
            statusCode = 2,
        )
}
