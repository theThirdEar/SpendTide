package com.spendtide.app.domain.backup

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.time.Instant

internal sealed interface JsonValue<out T> {
    data object Absent : JsonValue<Nothing>

    data object Null : JsonValue<Nothing>

    data object Invalid : JsonValue<Nothing>

    data class Valid<T>(
        val value: T,
    ) : JsonValue<T>
}

internal fun JsonObject.stringField(name: String): JsonValue<String> {
    val element = this[name] ?: return JsonValue.Absent
    return when {
        element is JsonNull -> JsonValue.Null
        element is JsonPrimitive && element.isString -> JsonValue.Valid(element.content)
        else -> JsonValue.Invalid
    }
}

internal fun JsonObject.longField(name: String): JsonValue<Long> {
    val element = this[name] ?: return JsonValue.Absent
    return when {
        element is JsonNull -> {
            JsonValue.Null
        }

        element is JsonPrimitive && !element.isString -> {
            element.content.toLongOrNull()?.let { JsonValue.Valid(it) } ?: JsonValue.Invalid
        }

        else -> {
            JsonValue.Invalid
        }
    }
}

internal fun JsonObject.intField(name: String): JsonValue<Int> =
    when (val field = longField(name)) {
        is JsonValue.Valid -> {
            field.value
                .takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }
                ?.let { JsonValue.Valid(it.toInt()) }
                ?: JsonValue.Invalid
        }

        JsonValue.Absent -> {
            JsonValue.Absent
        }

        JsonValue.Null -> {
            JsonValue.Null
        }

        JsonValue.Invalid -> {
            JsonValue.Invalid
        }
    }

internal fun JsonObject.decimalField(name: String): JsonValue<BigDecimal> {
    val element = this[name] ?: return JsonValue.Absent
    return when {
        element is JsonNull -> {
            JsonValue.Null
        }

        element is JsonPrimitive && !element.isString -> {
            runCatching { BigDecimal(element.content) }.getOrNull()?.let { JsonValue.Valid(it) }
                ?: JsonValue.Invalid
        }

        else -> {
            JsonValue.Invalid
        }
    }
}

internal fun JsonObject.booleanField(name: String): JsonValue<Boolean> {
    val element = this[name] ?: return JsonValue.Absent
    return when {
        element is JsonNull -> {
            JsonValue.Null
        }

        element is JsonPrimitive && !element.isString && element.content in setOf("true", "false") -> {
            JsonValue.Valid(element.content == "true")
        }

        else -> {
            JsonValue.Invalid
        }
    }
}

internal fun JsonObject.instantField(name: String): JsonValue<Instant> =
    when (val field = stringField(name)) {
        is JsonValue.Valid -> {
            parseOffsetInstant(field.value)?.let { JsonValue.Valid(it) } ?: JsonValue.Invalid
        }

        JsonValue.Absent -> {
            JsonValue.Absent
        }

        JsonValue.Null -> {
            JsonValue.Null
        }

        JsonValue.Invalid -> {
            JsonValue.Invalid
        }
    }

internal fun <T> JsonValue<T>.requiredField(field: String): T =
    when (this) {
        is JsonValue.Valid -> value
        JsonValue.Absent -> invalidRow("$field 缺失")
        JsonValue.Null -> invalidRow("$field 不能为 null")
        JsonValue.Invalid -> invalidRow("$field 类型错误")
    }

internal fun <T> JsonValue<T>.optionalField(field: String): T? =
    when (this) {
        is JsonValue.Valid -> value
        JsonValue.Absent, JsonValue.Null -> null
        JsonValue.Invalid -> invalidRow("$field 类型错误")
    }

internal fun <T> JsonValue<T>.fieldOrDefault(
    field: String,
    default: T,
): T =
    when (this) {
        is JsonValue.Valid -> value
        JsonValue.Absent -> default
        JsonValue.Null -> invalidRow("$field 不能为 null")
        JsonValue.Invalid -> invalidRow("$field 类型错误")
    }

internal fun <T> JsonValue<T>.validOrNull(): T? = (this as? JsonValue.Valid)?.value
