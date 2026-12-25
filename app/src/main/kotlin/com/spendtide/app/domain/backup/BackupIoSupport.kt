package com.spendtide.app.domain.backup

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest

private const val READ_BUFFER_SIZE = 8_192
private const val BYTE_MASK = 0xff
private const val HEX_RADIX = 16
private const val HEX_BYTE_WIDTH = 2

internal fun decodeUtf8Strict(bytes: ByteArray): String {
    val decoder =
        Charsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
    return try {
        decoder.decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        reject(ImportFailureCode.INVALID_UTF8, "文件不是合法 UTF-8")
    }
}

internal fun parseJsonObject(bytes: ByteArray): JsonObject {
    val text = decodeUtf8Strict(bytes)
    val element =
        try {
            Json.parseToJsonElement(text)
        } catch (_: SerializationException) {
            reject(ImportFailureCode.INVALID_JSON, "JSON 无法解析")
        }
    return element as? JsonObject
        ?: reject(ImportFailureCode.INVALID_STRUCTURE, "备份顶层必须是 JSON 对象")
}

internal fun readLimitedBytes(
    input: InputStream,
    limits: BackupLimits,
): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(READ_BUFFER_SIZE)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        if (output.size() + read > limits.maxFileBytes) return null
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}

internal fun sha256Hex(bytes: ByteArray): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(bytes)
        .joinToString(separator = "") {
            (it.toInt() and BYTE_MASK).toString(HEX_RADIX).padStart(HEX_BYTE_WIDTH, '0')
        }

internal fun parseBudgetPreview(
    localBudgetMinor: Long?,
    backupBudgetMinor: Long?,
): BudgetPreview =
    when {
        backupBudgetMinor == null -> {
            BudgetPreview(
                localBudgetMinor = localBudgetMinor,
                backupBudgetMinor = null,
                defaultAction = BudgetAction.NONE,
                availableActions = emptyList(),
                effectiveBudgetMinor = localBudgetMinor,
            )
        }

        localBudgetMinor == null -> {
            BudgetPreview(
                localBudgetMinor = null,
                backupBudgetMinor = backupBudgetMinor,
                defaultAction = BudgetAction.USE_BACKUP,
                availableActions = listOf(BudgetAction.USE_BACKUP, BudgetAction.SKIP),
                effectiveBudgetMinor = backupBudgetMinor,
            )
        }

        else -> {
            BudgetPreview(
                localBudgetMinor = localBudgetMinor,
                backupBudgetMinor = backupBudgetMinor,
                defaultAction = BudgetAction.KEEP_LOCAL,
                availableActions = listOf(BudgetAction.KEEP_LOCAL, BudgetAction.USE_BACKUP),
                effectiveBudgetMinor = localBudgetMinor,
            )
        }
    }
