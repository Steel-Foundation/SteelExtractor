package com.steelextractor

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.nio.file.Files
import java.nio.file.Path

/**
 * Pretty-prints JSON, keeping every array or object that fits within [MAX_WIDTH] columns on one line.
 * This keeps the extracted files compact while an added or changed entry still only touches its own lines.
 */
object JsonFormat {
    private const val MAX_WIDTH = 240
    private const val INDENT = "  "
    private val scalars = GsonBuilder().disableHtmlEscaping().create()

    fun write(json: JsonElement, path: Path) {
        Files.createDirectories(path.parent)
        Files.newBufferedWriter(path).use {
            it.append(json, 0, 0)
            it.newLine()
        }
    }

    private fun Appendable.append(json: JsonElement, depth: Int, column: Int) {
        val line = StringBuilder()
        if (line.appendInline(json, MAX_WIDTH - column)) {
            append(line)
            return
        }

        val childIndent = INDENT.repeat(depth + 1)
        when (json) {
            is JsonObject -> {
                append("{")
                json.presentEntries().forEachIndexed { index, (name, value) ->
                    val key = "$childIndent${scalars.toJson(name)}: "
                    append(if (index == 0) "\n" else ",\n").append(key)
                    append(value, depth + 1, key.length)
                }
                append("\n${INDENT.repeat(depth)}}")
            }
            is JsonArray -> {
                append("[")
                json.forEachIndexed { index, value ->
                    append(if (index == 0) "\n" else ",\n").append(childIndent)
                    append(value, depth + 1, childIndent.length)
                }
                append("\n${INDENT.repeat(depth)}]")
            }
            else -> append(scalars.toJson(json))
        }
    }

    /** Appends [json] without line breaks, giving up with `false` once the line exceeds [maxLength]. */
    private fun StringBuilder.appendInline(json: JsonElement, maxLength: Int): Boolean {
        when (json) {
            is JsonObject -> {
                append("{")
                json.presentEntries().forEachIndexed { index, (name, value) ->
                    if (index > 0) append(", ")
                    append(scalars.toJson(name)).append(": ")
                    if (!appendInline(value, maxLength)) return false
                }
                append("}")
            }
            is JsonArray -> {
                append("[")
                json.forEachIndexed { index, value ->
                    if (index > 0) append(", ")
                    if (!appendInline(value, maxLength)) return false
                }
                append("]")
            }
            else -> append(scalars.toJson(json))
        }
        return length <= maxLength
    }

    /** Absent values are omitted instead of being written as `null`. */
    private fun JsonObject.presentEntries() = entrySet().filterNot { it.value.isJsonNull }
}
