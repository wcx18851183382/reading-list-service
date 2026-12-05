package com.readinglist.e2e

import org.yaml.snakeyaml.Yaml
import java.nio.file.Files
import java.nio.file.Path

/** One path and method pair the contract declares, with the answer codes it allows. */
data class ContractOperation(val path: String, val method: String, val statusCodes: Set<Int>)

/** One field of a schema, as the document declares it. */
data class ContractField(
    val name: String,
    val required: Boolean,
    val minimum: Int?,
    val maximum: Int?,
    val allowedValues: List<String>,
)

/**
 * The part of `docs/api/openapi.yaml` this suite asserts against.
 *
 * The document is read at run time, so every expectation below comes from the contract itself: if
 * a bound, an enumerated value or a required field changes there, the suite starts checking the new
 * rule instead of the one it was written with. A service that stops agreeing with the document
 * fails; a service that agrees with an edited document does not have to be told twice.
 */
class Contract private constructor(private val root: Map<String, Any?>) {
    fun operations(): List<ContractOperation> =
        map(root["paths"]).flatMap { (path, node) ->
            map(node)
                .filterKeys { it in HTTP_METHODS }
                .map { (method, operation) ->
                    ContractOperation(path, method.uppercase(), answerCodes(operation))
                }.sortedWith(compareBy({ it.path }, { it.method }))
        }

    fun requiredFields(schema: String): List<String> = strings(map(schemaNode(schema))["required"])

    fun fields(schema: String): List<ContractField> {
        val node = map(schemaNode(schema))
        val required = requiredFields(schema).toSet()
        return map(node["properties"]).map { (name, raw) ->
            val property = dereference(raw)
            ContractField(
                name = name,
                required = name in required,
                minimum = number(property["minLength"]) ?: number(property["minimum"]),
                maximum = number(property["maxLength"]) ?: number(property["maximum"]),
                allowedValues = strings(property["enum"]),
            )
        }
    }

    fun field(
        schema: String,
        name: String,
    ): ContractField =
        fields(schema).firstOrNull { it.name == name }
            ?: error("the contract does not declare $schema.$name")

    /** Every value an enumerated schema allows, for example the three `BookStatus` names. */
    fun allowedValues(schema: String): List<String> = strings(map(schemaNode(schema))["enum"])

    /** The single path the document gives a server for, so the suite can name it in a failure. */
    fun serverUrl(): String {
        val servers = (root["servers"] as? List<*>).orEmpty()
        return map(servers.firstOrNull())["url"]?.toString() ?: ""
    }

    private fun schemaNode(schema: String): Any? {
        val schemas = map(map(root["components"])["schemas"])
        return schemas[schema] ?: error("the contract does not declare a schema named $schema")
    }

    private fun answerCodes(operation: Any?): Set<Int> = map(map(operation)["responses"]).keys.mapNotNull { it.toIntOrNull() }.toSet()

    /** Follows an internal `$ref` such as `#/components/schemas/BookStatus` to the node it names. */
    private fun dereference(raw: Any?): Map<String, Any?> {
        val node = map(raw)
        val reference = node["\$ref"]?.toString() ?: return node
        var current: Any? = root
        reference.removePrefix("#/").split("/").forEach { step -> current = map(current)[step] }
        return map(current)
    }

    companion object {
        private val HTTP_METHODS = setOf("get", "post", "put", "delete", "patch")

        fun load(path: Path): Contract {
            check(Files.exists(path)) { "the contract was not found at $path" }
            val text = Files.readString(path)
            val root = map(Yaml().load<Any?>(text))
            check(root.isNotEmpty()) { "the contract at $path is empty" }
            return Contract(root)
        }

        private fun map(value: Any?): Map<String, Any?> =
            (value as? Map<*, *>)?.entries?.associate { it.key.toString() to it.value } ?: emptyMap()

        private fun number(value: Any?): Int? = (value as? Number)?.toInt()

        private fun strings(value: Any?): List<String> = (value as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
    }
}
