package com.example.devkit.engine

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.TreeMap

sealed class JsonEngineResult {
    data class Success(val output: String, val meta: String = "") : JsonEngineResult()
    data class Error(val message: String) : JsonEngineResult()
}

data class JsonTreeNode(
    val key: String,
    val valuePreview: String,
    val typeLabel: String,
    val depth: Int,
    val path: String
)

object JsonProcessingEngine {
    const val MAX_INPUT_BYTES = 2 * 1024 * 1024 // 2 MB safety limit

    private fun parseStrict(raw: String): Any {
        if (raw.toByteArray(Charsets.UTF_8).size > MAX_INPUT_BYTES) {
            throw IllegalArgumentException("Input exceeds 2 MB safety limit.")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("JSON input is empty.")
        val tokener = JSONTokener(trimmed)
        val parsed = tokener.nextValue()
        if (parsed !is JSONObject && parsed !is JSONArray) {
            throw IllegalArgumentException("Root JSON must be an object {} or array [].")
        }
        if (tokener.more() && tokener.nextClean() != '\u0000') {
            throw IllegalArgumentException("Unexpected trailing characters after JSON root.")
        }
        return parsed
    }

    fun format(raw: String, indentSpaces: Int = 2, useTabs: Boolean = false): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val spaces = if (useTabs) 2 else indentSpaces.coerceIn(1, 8)
            val formatted = when (parsed) {
                is JSONObject -> parsed.toString(spaces)
                is JSONArray -> parsed.toString(spaces)
                else -> parsed.toString()
            }
            val finalStr = if (useTabs) {
                formatted.lines().joinToString("\n") { line ->
                    val leading = line.takeWhile { it == ' ' }.length
                    "\t".repeat(leading / spaces) + line.drop(leading)
                }
            } else formatted
            JsonEngineResult.Success(finalStr, "Valid JSON · ${finalStr.lines().size} lines")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Invalid JSON") }
    }

    fun minify(raw: String): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val minified = when (parsed) {
                is JSONObject -> parsed.toString()
                is JSONArray -> parsed.toString()
                else -> parsed.toString()
            }
            JsonEngineResult.Success(minified, "Minified · ${minified.length} chars")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Invalid JSON") }
    }

    fun sortKeys(raw: String, indentSpaces: Int = 2): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val sorted = sortRecursively(parsed)
            val out = when (sorted) {
                is JSONObject -> sorted.toString(indentSpaces)
                is JSONArray -> sorted.toString(indentSpaces)
                else -> sorted.toString()
            }
            JsonEngineResult.Success(out, "Keys sorted A→Z")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Invalid JSON") }
    }

    private fun sortRecursively(value: Any?): Any? {
        return when (value) {
            is JSONObject -> {
                val map = TreeMap<String, Any?>()
                val keys = value.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = sortRecursively(value.get(k))
                }
                JSONObject().apply {
                    map.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) }
                }
            }
            is JSONArray -> {
                JSONArray().apply {
                    for (i in 0 until value.length()) {
                        put(sortRecursively(value.get(i)) ?: JSONObject.NULL)
                    }
                }
            }
            else -> value
        }
    }

    fun flatten(raw: String): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val out = linkedMapOf<String, Any?>()
            flattenHelper("", parsed, out)
            val obj = JSONObject()
            out.forEach { (k, v) -> obj.put(k, v ?: JSONObject.NULL) }
            JsonEngineResult.Success(obj.toString(2), "${out.size} flattened entries")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Cannot flatten JSON") }
    }

    private fun flattenHelper(prefix: String, node: Any?, target: MutableMap<String, Any?>) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                if (!keys.hasNext() && prefix.isNotEmpty()) {
                    target[prefix] = "{}"
                }
                while (keys.hasNext()) {
                    val k = keys.next()
                    val nextKey = if (prefix.isEmpty()) k else "$prefix.$k"
                    flattenHelper(nextKey, node.get(k), target)
                }
            }
            is JSONArray -> {
                if (node.length() == 0 && prefix.isNotEmpty()) {
                    target[prefix] = "[]"
                }
                for (i in 0 until node.length()) {
                    flattenHelper("$prefix[$i]", node.get(i), target)
                }
            }
            else -> target[prefix.ifEmpty { "$" }] = node
        }
    }

    /**
     * Simple dot/bracket path query supporting `$.user.roles[0]` or `user.name`.
     */
    fun queryPath(raw: String, pathExpr: String): JsonEngineResult {
        return runCatching {
            var current: Any? = parseStrict(raw)
            val normalized = pathExpr.trim().removePrefix("$").removePrefix(".")
            if (normalized.isEmpty()) {
                return format(raw)
            }
            val segments = normalized.split(".").filter { it.isNotEmpty() }
            for (seg in segments) {
                val arrayMatch = Regex("^([^\\[]*)\\[(\\d+)]$").matchEntire(seg)
                if (arrayMatch != null) {
                    val field = arrayMatch.groupValues[1]
                    val idx = arrayMatch.groupValues[2].toInt()
                    if (field.isNotEmpty()) {
                        current = (current as? JSONObject)?.opt(field)
                            ?: throw IllegalArgumentException("Key '$field' not found")
                    }
                    val arr = current as? JSONArray
                        ?: throw IllegalArgumentException("Expected JSON array before [$idx]")
                    if (idx !in 0 until arr.length()) {
                        throw IndexOutOfBoundsException("Array index $idx out of bounds (size ${arr.length()})")
                    }
                    current = arr.get(idx)
                } else {
                    val obj = current as? JSONObject
                        ?: throw IllegalArgumentException("Expected JSON object at '$seg'")
                    if (!obj.has(seg)) throw IllegalArgumentException("Key '$seg' not found")
                    current = obj.get(seg)
                }
            }
            val rendered = when (current) {
                is JSONObject -> current.toString(2)
                is JSONArray -> current.toString(2)
                JSONObject.NULL, null -> "null"
                else -> current.toString()
            }
            JsonEngineResult.Success(rendered, "Matched path: $pathExpr")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Path query failed") }
    }

    fun buildTreeNodes(raw: String, maxNodes: Int = 250): List<JsonTreeNode> {
        val parsed = runCatching { parseStrict(raw) }.getOrNull() ?: return emptyList()
        val list = mutableListOf<JsonTreeNode>()
        fun walk(key: String, value: Any?, depth: Int, path: String) {
            if (list.size >= maxNodes) return
            when (value) {
                is JSONObject -> {
                    list.add(JsonTreeNode(key, "{ ${value.length()} keys }", "Object", depth, path))
                    val keys = value.keys()
                    while (keys.hasNext() && list.size < maxNodes) {
                        val k = keys.next()
                        walk(k, value.get(k), depth + 1, "$path.$k")
                    }
                }
                is JSONArray -> {
                    list.add(JsonTreeNode(key, "[ ${value.length()} items ]", "Array", depth, path))
                    for (i in 0 until value.length()) {
                        if (list.size >= maxNodes) break
                        walk("[$i]", value.get(i), depth + 1, "$path[$i]")
                    }
                }
                is String -> list.add(JsonTreeNode(key, "\"$value\"", "String", depth, path))
                is Number -> list.add(JsonTreeNode(key, value.toString(), "Number", depth, path))
                is Boolean -> list.add(JsonTreeNode(key, value.toString(), "Boolean", depth, path))
                else -> list.add(JsonTreeNode(key, "null", "Null", depth, path))
            }
        }
        walk("$", parsed, 0, "$")
        return list
    }

    fun toKotlinDataClass(raw: String, rootName: String = "RootModel"): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val rootObj = when (parsed) {
                is JSONObject -> parsed
                is JSONArray -> (0 until parsed.length()).map { parsed.get(it) }.firstOrNull { it is JSONObject } as? JSONObject
                    ?: throw IllegalArgumentException("Array must contain an object to infer Kotlin model.")
                else -> throw IllegalArgumentException("Expected JSON object.")
            }
            val sb = StringBuilder()
            val nested = mutableListOf<Pair<String, JSONObject>>()

            fun emitClass(name: String, obj: JSONObject) {
                sb.appendLine("data class $name(")
                val keys = obj.keys().asSequence().toList()
                keys.forEachIndexed { idx, key ->
                    val v = obj.get(key)
                    val propName = toCamelIdentifier(key)
                    val type = inferKotlinType(key, v, nested)
                    val comma = if (idx < keys.lastIndex) "," else ""
                    sb.appendLine("    val $propName: $type$comma")
                }
                sb.appendLine(")")
                sb.appendLine()
            }

            emitClass(rootName, rootObj)
            var cursor = 0
            while (cursor < nested.size && cursor < 20) {
                val (nName, nObj) = nested[cursor++]
                emitClass(nName, nObj)
            }
            JsonEngineResult.Success(sb.toString().trimEnd(), "Inferred Kotlin data classes")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "Model generation failed") }
    }

    private fun inferKotlinType(key: String, value: Any?, nested: MutableList<Pair<String, JSONObject>>): String {
        return when (value) {
            is String -> "String"
            is Boolean -> "Boolean"
            is Int -> "Int"
            is Long -> "Long"
            is Double, is Float -> "Double"
            is JSONObject -> {
                val className = toPascalIdentifier(key)
                if (nested.none { it.first == className }) nested.add(className to value)
                className
            }
            is JSONArray -> {
                val first = if (value.length() > 0) value.get(0) else null
                "List<${inferKotlinType(key.removeSuffix("s").ifEmpty { "Item" }, first, nested)}>"
            }
            else -> "Any?"
        }
    }

    fun toTypeScriptInterface(raw: String, rootName: String = "RootModel"): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val rootObj = when (parsed) {
                is JSONObject -> parsed
                is JSONArray -> (0 until parsed.length()).map { parsed.get(it) }.firstOrNull { it is JSONObject } as? JSONObject
                    ?: throw IllegalArgumentException("Array must contain an object to infer TypeScript interface.")
                else -> throw IllegalArgumentException("Expected JSON object.")
            }
            val sb = StringBuilder()
            val nested = mutableListOf<Pair<String, JSONObject>>()

            fun inferTsType(key: String, v: Any?): String = when (v) {
                is String -> "string"
                is Number -> "number"
                is Boolean -> "boolean"
                is JSONObject -> {
                    val iName = toPascalIdentifier(key)
                    if (nested.none { it.first == iName }) nested.add(iName to v)
                    iName
                }
                is JSONArray -> {
                    val first = if (v.length() > 0) v.get(0) else null
                    "${inferTsType(key.removeSuffix("s").ifEmpty { "Item" }, first)}[]"
                }
                else -> "unknown | null"
            }

            fun emitInterface(name: String, obj: JSONObject) {
                sb.appendLine("export interface $name {")
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val safeKey = if (k.matches(Regex("^[A-Za-z_$][A-Za-z0-9_$]*$"))) k else "\"$k\""
                    sb.appendLine("  $safeKey: ${inferTsType(k, obj.get(k))};")
                }
                sb.appendLine("}")
                sb.appendLine()
            }

            emitInterface(rootName, rootObj)
            var cursor = 0
            while (cursor < nested.size && cursor < 20) {
                val (nName, nObj) = nested[cursor++]
                emitInterface(nName, nObj)
            }
            JsonEngineResult.Success(sb.toString().trimEnd(), "Inferred TypeScript interfaces")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "TypeScript generation failed") }
    }

    fun toYaml(raw: String): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val sb = StringBuilder()
            emitYaml(parsed, 0, sb)
            JsonEngineResult.Success(sb.toString().trimEnd(), "Converted JSON → YAML")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "YAML conversion failed") }
    }

    private fun emitYaml(node: Any?, indent: Int, sb: StringBuilder) {
        val pad = "  ".repeat(indent)
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = node.get(k)
                    if (v is JSONObject || v is JSONArray) {
                        sb.appendLine("$pad$k:")
                        emitYaml(v, indent + 1, sb)
                    } else {
                        sb.appendLine("$pad$k: ${formatYamlScalar(v)}")
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    val item = node.get(i)
                    if (item is JSONObject || item is JSONArray) {
                        sb.appendLine("$pad-")
                        emitYaml(item, indent + 1, sb)
                    } else {
                        sb.appendLine("$pad- ${formatYamlScalar(item)}")
                    }
                }
            }
            else -> sb.appendLine("$pad${formatYamlScalar(node)}")
        }
    }

    private fun formatYamlScalar(v: Any?): String = when (v) {
        null, JSONObject.NULL -> "null"
        is Boolean, is Number -> v.toString()
        is String -> if (v.isEmpty() || v.contains(':') || v.contains('#') || v.contains('\n')) {
            "\"${v.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")}\""
        } else v
        else -> "\"$v\""
    }

    fun toCsv(raw: String): JsonEngineResult {
        return runCatching {
            val parsed = parseStrict(raw)
            val arr = when (parsed) {
                is JSONArray -> parsed
                is JSONObject -> JSONArray().put(parsed)
                else -> throw IllegalArgumentException("Expected JSON object or array of objects.")
            }
            val headers = linkedSetOf<String>()
            val rows = mutableListOf<JSONObject>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                rows.add(obj)
                obj.keys().forEachRemaining { headers.add(it) }
            }
            if (rows.isEmpty()) throw IllegalArgumentException("No JSON objects found for CSV export.")
            val headerList = headers.toList()
            val sb = StringBuilder()
            sb.appendLine(headerList.joinToString(",") { csvEscape(it) })
            rows.forEach { row ->
                sb.appendLine(headerList.joinToString(",") { key ->
                    val v = if (row.has(key) && !row.isNull(key)) row.get(key).toString() else ""
                    csvEscape(v)
                })
            }
            JsonEngineResult.Success(sb.toString().trimEnd(), "${rows.size} CSV rows · ${headerList.size} columns")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "CSV conversion failed") }
    }

    fun toSqlInsert(raw: String, tableName: String = "records"): JsonEngineResult {
        return runCatching {
            val safeTable = tableName.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "records" }
            val parsed = parseStrict(raw)
            val arr = when (parsed) {
                is JSONArray -> parsed
                is JSONObject -> JSONArray().put(parsed)
                else -> throw IllegalArgumentException("Expected JSON object or array.")
            }
            val sb = StringBuilder()
            var count = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val cols = obj.keys().asSequence().toList()
                if (cols.isEmpty()) continue
                val colSql = cols.joinToString(", ") { it.replace(Regex("[^A-Za-z0-9_]"), "_") }
                val valSql = cols.joinToString(", ") { k ->
                    when (val v = obj.get(k)) {
                        JSONObject.NULL, null -> "NULL"
                        is Number -> v.toString()
                        is Boolean -> if (v) "TRUE" else "FALSE"
                        else -> "'${v.toString().replace("'", "''")}'"
                    }
                }
                sb.appendLine("INSERT INTO $safeTable ($colSql) VALUES ($valSql);")
                count++
            }
            if (count == 0) throw IllegalArgumentException("No objects found for SQL generation.")
            JsonEngineResult.Success(sb.toString().trimEnd(), "Generated $count SQL INSERT statements")
        }.getOrElse { JsonEngineResult.Error(it.message ?: "SQL generation failed") }
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value
    }

    private fun toCamelIdentifier(raw: String): String {
        val parts = raw.split(Regex("[^A-Za-z0-9]+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "field"
        return parts.first().replaceFirstChar { it.lowercase() } +
            parts.drop(1).joinToString("") { it.replaceFirstChar { c -> c.uppercase() } }
    }

    private fun toPascalIdentifier(raw: String): String {
        val parts = raw.split(Regex("[^A-Za-z0-9]+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "NestedModel"
        return parts.joinToString("") { it.replaceFirstChar { c -> c.uppercase() } }
    }
}
