package com.readinglist.e2e

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Instant
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The service checked against the document it promises to implement.
 *
 * Every number, allowed value and required field below is read from `docs/api/openapi.yaml` first,
 * so the assertions follow the contract rather than a second copy of it. A rule added to the
 * document is a rule this suite starts enforcing in the next run.
 */
class ContractTest {
    @TempDir
    lateinit var directory: Path

    private lateinit var contract: Contract
    private lateinit var service: ServiceProcess
    private lateinit var http: ServiceHttp
    private lateinit var defaultStatus: String

    @BeforeEach
    fun startService() {
        contract = Contract.load(Path.of(System.getProperty("rls.contract")))
        defaultStatus = contract.allowedValues("BookStatus").first()
        service = ServiceProcess(ServiceProcess.freePort(), directory.resolve("reading-list.db")).start()
        service.awaitReady()
        http = ServiceHttp(service.baseUrl)
    }

    @AfterEach
    fun stopService() = service.stop()

    @Test
    fun `every operation in the contract answers with a status the contract declares`() {
        val operations = contract.operations()
        assertTrue(operations.isNotEmpty(), "the contract declares no operations")

        operations.forEach { operation ->
            val identifier = createEntry()
            val path = operation.path.replace("{id}", identifier)
            val answer =
                when (operation.method) {
                    "GET" -> http.get(path)
                    "POST" -> http.post(path, input())
                    "PUT" -> http.put(path, input())
                    "DELETE" -> http.delete(path)
                    else -> error("the contract declares ${operation.method} $path, which this suite does not drive")
                }
            assertTrue(
                answer.status in operation.statusCodes,
                "${operation.method} $path answered ${answer.status}; the contract declares ${operation.statusCodes}",
            )
        }
    }

    @Test
    fun `a created entry carries every field the contract requires`() {
        val answer = http.post("/books", input())

        assertEquals(201, answer.status, answer.body)
        val book = answer.json().jsonObject
        contract.requiredFields("Book").forEach { field ->
            assertTrue(book.containsKey(field), "the contract requires Book.$field in every entry")
        }
        assertUuid(book["id"]!!.jsonPrimitive.content)
        assertDateTime(book["createdAt"]!!.jsonPrimitive.content)

        val declared = contract.fields("Book").map { it.name }.toSet()
        assertTrue(book.keys.all { it in declared }, "the entry carries ${book.keys - declared}, which the contract does not document")
    }

    @Test
    fun `status only takes the values the contract enumerates`() {
        val allowed = contract.allowedValues("BookStatus")
        assertTrue(allowed.isNotEmpty(), "the contract enumerates no status values")

        allowed.forEach { value ->
            val answer = http.post("/books", input(status = value))
            assertEquals(201, answer.status, "status $value is in the contract but was refused: ${answer.body}")
            assertEquals(value, answer.json().jsonObject["status"]!!.jsonPrimitive.content)
        }

        val outside = allowed.joinToString("") { it.first().toString() } + "-NOT-A-STATUS"
        val refused = http.post("/books", input(status = outside))
        assertEquals(400, refused.status, "status $outside is not in the contract but was accepted")
        assertErrorShape(refused)
    }

    @Test
    fun `title and author stay inside the lengths the contract gives them`() {
        val title = contract.field("BookInput", "title")
        val author = contract.field("BookInput", "author")
        val longestTitle = "t".repeat(title.maximum!!)
        val longestAuthor = "a".repeat(author.maximum!!)

        val atBounds = http.post("/books", input(title = longestTitle, author = longestAuthor))
        assertEquals(201, atBounds.status, "the longest title and author the contract allows were refused: ${atBounds.body}")
        assertEquals(longestTitle, atBounds.json().jsonObject["title"]!!.jsonPrimitive.content)

        val tooLong =
            mapOf(
                "an empty title" to input(title = ""),
                "a title one character past its bound" to input(title = longestTitle + "t"),
                "an empty author" to input(author = ""),
                "an author one character past its bound" to input(author = longestAuthor + "a"),
            )
        tooLong.forEach { (what, body) ->
            val answer = http.post("/books", body)
            assertEquals(400, answer.status, "$what was accepted, the answer was ${answer.status}: ${answer.body}")
            assertErrorShape(answer)
        }
    }

    @Test
    fun `rating stays inside the range the contract gives it`() {
        val rating = contract.field("BookInput", "rating")
        val lowest = rating.minimum!!
        val highest = rating.maximum!!

        listOf(lowest, highest).forEach { value ->
            val answer = http.post("/books", input(rating = value))
            assertEquals(201, answer.status, "rating $value is in the contract but was refused: ${answer.body}")
            assertEquals(value, answer.json().jsonObject["rating"]!!.jsonPrimitive.content.toInt())
        }

        listOf(lowest - 1, highest + 1).forEach { value ->
            val answer = http.post("/books", input(rating = value))
            assertEquals(400, answer.status, "rating $value is outside the contract but was accepted")
            assertErrorShape(answer)
        }
    }

    @Test
    fun `an identifier the service does not hold answers 404 in the shape the contract requires`() {
        val missing = UUID.randomUUID().toString()

        mapOf(
            "GET" to http.get("/books/$missing"),
            "PUT" to http.put("/books/$missing", input()),
            "DELETE" to http.delete("/books/$missing"),
        ).forEach { (method, answer) ->
            assertEquals(404, answer.status, "$method /books/{id} with an identifier nothing holds")
            assertErrorShape(answer)
        }
    }

    @Test
    fun `an identifier that is not a UUID is refused as a bad request rather than as a missing entry`() {
        val malformed = "not-a-uuid"

        mapOf(
            "GET" to http.get("/books/$malformed"),
            "PUT" to http.put("/books/$malformed", input()),
            "DELETE" to http.delete("/books/$malformed"),
        ).forEach { (method, answer) ->
            assertEquals(
                400,
                answer.status,
                "$method /books/{id} with an identifier that is not a UUID answered ${answer.status}: ${answer.body}",
            )
            assertErrorShape(answer)
            val details = answer.json().jsonObject["details"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
            assertTrue(
                details.any { it.contains("UUID") },
                "$method /books/{id} refused the identifier without naming the rule it broke: ${answer.body}",
            )
        }
    }

    @Test
    fun `a creation names the new entry in the header the contract declares`() {
        val answer = http.post("/books", input())

        assertEquals(201, answer.status, answer.body)
        val location = answer.header("Location")
        assertNotNull(location, "the contract declares a Location header on 201")
        val identifier = answer.json().jsonObject["id"]!!.jsonPrimitive.content
        assertEquals("/books/$identifier", location)
    }

    @Test
    fun `the list is an array ordered by creation time`() {
        val identifiers = listOf("First", "Second", "Third").map { createEntry(title = it) }

        val answer = http.get("/books")
        assertEquals(200, answer.status, answer.body)

        val books = answer.json().jsonArray
        assertEquals(identifiers, books.map { it.jsonObject["id"]!!.jsonPrimitive.content })
        val created = books.map { Instant.parse(it.jsonObject["createdAt"]!!.jsonPrimitive.content) }
        assertEquals(created.sorted(), created, "the contract says the list is ordered by creation time")
    }

    @Test
    fun `a deletion answers without a body`() {
        val identifier = createEntry()

        val answer = http.delete("/books/$identifier")
        assertEquals(204, answer.status, answer.body)
        assertTrue(answer.body.isBlank(), "the contract declares no body for 204, the answer carried '${answer.body}'")
        assertEquals(404, http.get("/books/$identifier").status)
    }

    @Test
    fun `an update replaces every field the contract marks as input`() {
        val identifier = createEntry(title = "Draft", author = "Someone")
        val reading = contract.allowedValues("BookStatus").last()
        val rating = contract.field("BookInput", "rating").maximum!!
        val replacement = input(title = "Finished", author = "Someone Else", status = reading, rating = rating)

        val answer = http.put("/books/$identifier", replacement)
        assertEquals(200, answer.status, answer.body)

        val updated = answer.json().jsonObject
        assertEquals("Finished", updated["title"]!!.jsonPrimitive.content)
        assertEquals("Someone Else", updated["author"]!!.jsonPrimitive.content)
        assertEquals(reading, updated["status"]!!.jsonPrimitive.content)
        assertEquals(rating, updated["rating"]!!.jsonPrimitive.content.toInt())
        assertEquals(identifier, updated["id"]!!.jsonPrimitive.content, "an update must not change the identifier")
        assertEquals(updated, http.get("/books/$identifier").json().jsonObject, "the update was not stored")
    }

    // ------------------------------------------------------------------ helpers

    private fun createEntry(
        title: String = "The Dispossessed",
        author: String = "Ursula K. Le Guin",
    ): String {
        val answer = http.post("/books", input(title = title, author = author))
        assertEquals(201, answer.status, answer.body)
        return answer.json().jsonObject["id"]!!.jsonPrimitive.content
    }

    /** A request body built from the fields the contract declares, so an unknown field cannot creep in. */
    private fun input(
        title: String = "The Dispossessed",
        author: String = "Ursula K. Le Guin",
        status: String = defaultStatus,
        rating: Int? = null,
    ): String {
        val body: JsonObject =
            buildJsonObject {
                put("title", title)
                put("author", author)
                put("status", status)
                if (rating != null) {
                    put("rating", rating)
                }
            }
        return body.toString()
    }

    private fun assertErrorShape(answer: Answer) {
        val body = answer.json().jsonObject
        contract.requiredFields("ErrorResponse").forEach { field ->
            assertTrue(body.containsKey(field), "the contract requires ErrorResponse.$field in every error body")
        }
        val details = body["details"]
        if (details is JsonArray) {
            details.forEach { detail ->
                assertTrue(detail is kotlinx.serialization.json.JsonPrimitive, "ErrorResponse.details holds strings")
            }
        }
    }

    private fun assertUuid(value: String) {
        assertTrue(runCatching { UUID.fromString(value) }.isSuccess, "'$value' is not the UUID the contract declares")
    }

    private fun assertDateTime(value: String) {
        assertTrue(runCatching { Instant.parse(value) }.isSuccess, "'$value' is not the date-time the contract declares")
    }
}
