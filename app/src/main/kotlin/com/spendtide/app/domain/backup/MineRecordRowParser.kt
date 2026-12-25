package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import kotlinx.serialization.json.JsonObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

private const val MAX_MINE_NOTE_LENGTH = 200
private const val MIN_CENTS = 1L

internal class MineRecordRowParser(
    private val context: MineRecordParseContext,
) {
    fun parse(
        row: JsonObject,
        index: Int,
        warnings: MutableList<ImportWarning>,
    ): LedgerRecord {
        readAccountId(row)
        val amountMinor = parseAmount(row)
        val note = parseNote(row, index, warnings)
        val categoryName = row.stringField("3").fieldOrDefault("3", "")
        val occurredAt = parseOccurredAt(row)
        val syncId = row.stringField("5").fieldOrDefault("5", "")
        val recordType = parseType(row)
        val categoryUniqueName =
            if (context.clientVersionCode < LEGACY_VERSION_CUTOFF) {
                ""
            } else {
                row.stringField("7").fieldOrDefault("7", "")
            }
        val category = resolveCategory(recordType, categoryUniqueName, categoryName, index, warnings)
        val externalRef =
            if (syncId.isNotBlank()) {
                "mine:sync:$syncId"
            } else {
                "mine:file:${context.fileSha}:$index"
            }
        return LedgerRecord(
            id = UUID.randomUUID().toString(),
            categoryId = category.id,
            type = recordType,
            amountMinor = amountMinor,
            note = note,
            occurredAt = occurredAt,
            createdAt = context.importedAt,
            updatedAt = context.importedAt,
            externalRef = externalRef,
        )
    }

    private fun parseAmount(row: JsonObject): Long {
        val amount = row.decimalField("1").requiredField("1")
        val cents = toCents(amount) ?: invalidRow("金额无法转换为分")
        if (cents !in MIN_CENTS..MAX_AMOUNT_MINOR) invalidRow("金额超出范围")
        return cents
    }

    private fun parseNote(
        row: JsonObject,
        index: Int,
        warnings: MutableList<ImportWarning>,
    ): String {
        val rawNote = row.stringField("2").fieldOrDefault("2", "")
        if (codePointLength(rawNote) <= MAX_MINE_NOTE_LENGTH) return rawNote
        warnings +=
            ImportWarning(
                WarningKind.NOTE_TRUNCATED,
                index,
                "备注超过 200 个 Unicode 码点，已截断",
            )
        return truncateToCodePoints(rawNote, MAX_MINE_NOTE_LENGTH)
    }

    private fun parseOccurredAt(row: JsonObject): Instant {
        val millis = row.longField("4").requiredField("4")
        val instant = Instant.ofEpochMilli(millis)
        if (instant < MIN_RECORD_INSTANT || instant > MAX_RECORD_INSTANT) {
            invalidRow("记录时间超出范围")
        }
        return instant
    }

    private fun parseType(row: JsonObject): CategoryType {
        if (context.clientVersionCode < LEGACY_VERSION_CUTOFF) return CategoryType.EXPENSE
        val value =
            when (val field = row.intField("9")) {
                is JsonValue.Valid -> field.value
                JsonValue.Absent, JsonValue.Null -> 0
                JsonValue.Invalid -> invalidRow("记录 type 类型错误")
            }
        return when (value) {
            0 -> CategoryType.EXPENSE
            1 -> CategoryType.INCOME
            else -> invalidRow("记录 type 不合法")
        }
    }

    private fun readAccountId(row: JsonObject) {
        val value =
            when (val field = row.longField("6")) {
                is JsonValue.Valid -> field.value
                JsonValue.Absent, JsonValue.Null -> 0L
                JsonValue.Invalid -> invalidRow("accountId 类型错误")
            }
        context.accountIds += value
    }

    private fun resolveCategory(
        recordType: CategoryType,
        categoryUniqueName: String,
        categoryName: String,
        index: Int,
        warnings: MutableList<ImportWarning>,
    ): LedgerCategory =
        when (val resolution = findResolution(recordType, categoryUniqueName, categoryName)) {
            is CategoryResolution.Resolved -> {
                resolution.category
            }

            CategoryResolution.TypeMismatch -> {
                invalidRow("分类类型与记录类型不一致")
            }

            CategoryResolution.Fallback -> {
                warnings +=
                    ImportWarning(
                        WarningKind.UNRESOLVED_CATEGORY,
                        index,
                        "分类未找到，已归入对应类型的其他",
                    )
                context.lookup.other(recordType) ?: invalidRow("缺少内置其他分类")
            }
        }

    private fun findResolution(
        recordType: CategoryType,
        categoryUniqueName: String,
        categoryName: String,
    ): CategoryResolution {
        if (context.clientVersionCode < LEGACY_VERSION_CUTOFF) {
            return context.lookup
                .byName(categoryName)
                .firstOrNull { it.type == CategoryType.EXPENSE }
                ?.let { CategoryResolution.Resolved(it) }
                ?: CategoryResolution.Fallback
        }
        val candidates =
            if (categoryUniqueName.isNotBlank()) {
                context.lookup.byKey(categoryUniqueName)
            } else {
                context.lookup.byName(categoryName)
            }
        return when {
            candidates.isEmpty() -> {
                CategoryResolution.Fallback
            }

            else -> {
                candidates
                    .firstOrNull { it.type == recordType }
                    ?.let { CategoryResolution.Resolved(it) }
                    ?: CategoryResolution.TypeMismatch
            }
        }
    }

    private fun toCents(amount: BigDecimal): Long? =
        try {
            amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (_: ArithmeticException) {
            null
        }
}
