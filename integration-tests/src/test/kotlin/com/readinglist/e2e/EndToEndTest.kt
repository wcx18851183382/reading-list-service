package com.readinglist.e2e

import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.InetSocketAddress
import java.nio.file.Path
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The three pieces as they ship: the service JAR in one process, the client JAR in another, and the
 * only thing between them the socket they agree on.
 *
 * The suite never calls into a module, so it can only use what a user of the released artefacts can
 * use: the five commands, the documented options and the exit codes the client promises.
 */
class EndToEndTest {
    @TempDir
    lateinit var directory: Path

    private lateinit var service: ServiceProcess

    @BeforeEach
    fun startService() {
        service = ServiceProcess(ServiceProcess.freePort(), directory.resolve("reading-list.db")).start()
        service.awaitReady()
    }

    @AfterEach
    fun stopService() = service.stop()

    @Test
    fun `an empty reading list says so instead of printing a header`() {
        val run = Cli.run(service.baseUrl, "list")

        assertEquals(0, run.exitCode, run.err)
        assertEquals("no books yet", run.out)
    }

    @Test
    fun `add prints the stored entry and list shows the same entry`() {
        val added = add(title = "The Left Hand of Darkness", author = "Ursula K. Le Guin", status = "reading")

        assertEquals(0, added.exitCode, added.err)
        val entry = added.entry()
        val identifier = entry["id"]!!.jsonPrimitive.content
        assertTrue(runCatching { UUID.fromString(identifier) }.isSuccess, "add printed '$identifier' as an identifier")
        assertEquals("The Left Hand of Darkness", entry["title"]!!.jsonPrimitive.content)
        assertEquals("READING", entry["status"]!!.jsonPrimitive.content, "a lower-case spelling must reach the contract's value")

        val listed = Cli.run(service.baseUrl, "--json", "list")
        assertEquals(0, listed.exitCode, listed.err)
        val rows = Json.parseToJsonElement(listed.stdout).jsonArray
        assertEquals(listOf(identifier), rows.map { it.jsonObject["id"]!!.jsonPrimitive.content })
    }

    @Test
    fun `get reads back what add stored`() {
        val identifier = add(title = "Solaris", author = "Stanisław Lem", status = "TO_READ").entry()["id"]!!.jsonPrimitive.content

        val run = Cli.run(service.baseUrl, "--json", "get", identifier)

        assertEquals(0, run.exitCode, run.err)
        assertEquals("Solaris", run.entry()["title"]!!.jsonPrimitive.content)
    }

    @Test
    fun `update moves the entry to FINISHED and the table shows the new status`() {
        val identifier = add(title = "Piranesi", author = "Susanna Clarke", status = "READING").entry()["id"]!!.jsonPrimitive.content

        val updated =
            Cli.run(
                service.baseUrl,
                "--json",
                "update",
                identifier,
                "--title",
                "Piranesi",
                "--author",
                "Susanna Clarke",
                "--status",
                "FINISHED",
                "--rating",
                "5",
            )

        assertEquals(0, updated.exitCode, updated.err)
        assertEquals("FINISHED", updated.entry()["status"]!!.jsonPrimitive.content)
        assertEquals("5", updated.entry()["rating"]!!.jsonPrimitive.content)

        val table = Cli.run(service.baseUrl, "list")
        assertEquals(0, table.exitCode, table.err)
        assertTrue(table.out.contains("FINISHED"), "the table did not show the new status:\n${table.out}")
        assertTrue(table.out.contains(identifier), "the table did not show the identifier:\n${table.out}")
    }

    @Test
    fun `delete removes the entry and a second read reports it as missing`() {
        val identifier =
            add(
                title = "Roadside Picnic",
                author = "Arkady Strugatsky",
                status = "READING",
            ).entry()["id"]!!.jsonPrimitive.content

        val deleted = Cli.run(service.baseUrl, "delete", identifier)
        assertEquals(0, deleted.exitCode, deleted.err)
        assertEquals("deleted $identifier", deleted.out)

        val missing = Cli.run(service.baseUrl, "--json", "get", identifier)
        assertEquals(2, missing.exitCode, "a request the service refused must exit 2: ${missing.err}")
        assertTrue(missing.err.contains("Book not found"), "the service's own wording was not printed: ${missing.err}")

        assertEquals("no books yet", Cli.run(service.baseUrl, "list").out)
    }

    @Test
    fun `a request the service refuses exits 2 and keeps the service's own message`() {
        val refused = add(title = "", author = "Nobody", status = "TO_READ")

        assertEquals(2, refused.exitCode, "a refused request must exit 2: ${refused.err}")
        assertTrue(refused.err.contains("Validation failed"), "the service's own message was not printed: ${refused.err}")
        assertTrue(refused.out.isBlank(), "a failed command must not write to stdout: '${refused.out}'")
    }

    @Test
    fun `a service that is not running is reported with exit 3 and the address that was tried`() {
        val silent = "http://127.0.0.1:${ServiceProcess.freePort()}"

        val run = Cli.run(silent, "list")

        assertEquals(3, run.exitCode, "an unreachable service must exit 3: ${run.err}")
        assertTrue(run.err.contains("cannot reach the service at $silent"), "the address was not named: ${run.err}")
    }

    @Test
    fun `an answer the client cannot read exits 1 instead of blaming the service`() {
        // A service that answers 200 with a body outside the contract: the client must report a body
        // it cannot read (exit 1), not a service that is not there (exit 3).
        val fake = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        fake.createContext("/books") { exchange ->
            val body = "{}".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        fake.start()
        val address = "http://127.0.0.1:${fake.address.port}"
        try {
            val run = Cli.run(address, "list")

            assertEquals(1, run.exitCode, "an unreadable answer must exit 1: ${run.err}")
            assertTrue(run.err.contains("cannot read"), "the failure was not named: ${run.err}")
            assertTrue(
                !run.err.contains("cannot reach the service"),
                "a service that answered was reported as unreachable: ${run.err}",
            )
        } finally {
            fake.stop(0)
        }
    }

    @Test
    fun `the address can come from the environment instead of the command line`() {
        add(title = "Dune", author = "Frank Herbert", status = "TO_READ")

        val run = Cli.runWithEnv(service.baseUrl, "--json", "list")

        assertEquals(0, run.exitCode, run.err)
        assertEquals(1, Json.parseToJsonElement(run.stdout).jsonArray.size)
    }

    @Test
    fun `the reading list survives a restart of the service`() {
        val identifier =
            add(
                title = "The Dispossessed",
                author = "Ursula K. Le Guin",
                status = "READING",
            ).entry()["id"]!!.jsonPrimitive.content

        service.stop()
        service.start()
        service.awaitReady()

        val listed = Cli.run(service.baseUrl, "--json", "list")
        assertEquals(0, listed.exitCode, listed.err)
        val rows = Json.parseToJsonElement(listed.stdout).jsonArray
        assertEquals(listOf(identifier), rows.map { it.jsonObject["id"]!!.jsonPrimitive.content })
    }

    // ------------------------------------------------------------------ helpers

    private fun add(
        title: String,
        author: String,
        status: String,
    ): CliRun = Cli.run(service.baseUrl, "--json", "add", "--title", title, "--author", author, "--status", status)

    /** The single entry the client printed, parsed; a non-JSON line would fail here. */
    private fun CliRun.entry(): Map<String, JsonElement> = Json.parseToJsonElement(stdout).jsonObject
}
