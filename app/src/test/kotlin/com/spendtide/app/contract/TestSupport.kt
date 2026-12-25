package com.spendtide.app.contract

import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.ExistingLedger
import com.spendtide.app.domain.backup.ImportFailure
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.backup.PlannedCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import java.security.MessageDigest

internal object TestSupport

internal const val CUSTOM_CATEGORY_ID = "44444444-4444-4444-8444-000000000001"
internal const val VALID_CUSTOM_CATEGORY_ID = "22222222-2222-4222-8222-000000000001"
internal const val EXISTING_CUSTOM_CATEGORY_ID = "77777777-7777-4777-8777-000000000001"

internal fun builtinId(key: String): String {
    val index = DefaultCategories.entries.indexOfFirst { it.builtinKey == key }
    check(index >= 0) { "Unknown builtin key: $key" }
    return "00000000-0000-4000-8000-" + (index + 1).toString().padStart(12, '0')
}

internal fun builtinCategories(): List<LedgerCategory> =
    DefaultCategories.entries.mapIndexed { index, entry ->
        LedgerCategory(
            id = builtinId(entry.builtinKey),
            type = entry.type,
            iconKey = entry.iconKey,
            sortOrder = index,
            isSystem = entry.isSystem,
            builtinKey = entry.builtinKey,
            legacyUniqueName = entry.builtinKey,
        )
    }

internal fun builtinsLedger(): ExistingLedger = ExistingLedger(categories = builtinCategories())

internal fun ledgerWithCustomCategory(
    id: String = EXISTING_CUSTOM_CATEGORY_ID,
    name: String = "Coffee",
): ExistingLedger {
    val custom =
        LedgerCategory(
            id = id,
            type = CategoryType.EXPENSE,
            iconKey = "other",
            sortOrder = 100,
            isSystem = false,
            builtinKey = null,
            name = name,
        )
    return ExistingLedger(categories = builtinCategories() + custom)
}

internal fun fixtureBytes(name: String): ByteArray {
    val classLoader = checkNotNull(TestSupport::class.java.classLoader)
    val stream = checkNotNull(classLoader.getResourceAsStream("fixtures/$name"))
    return stream.use { it.readBytes() }
}

internal fun sha256Hex(bytes: ByteArray): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(bytes)
        .joinToString(separator = "") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

internal fun ImportPreviewResult.ready(): ImportPreview =
    when (this) {
        is ImportPreviewResult.Ready -> preview
        is ImportPreviewResult.Rejected -> error("Expected Ready, got Rejected: ${failure.code} ${failure.message}")
    }

internal fun ImportPreviewResult.rejected(): ImportFailure =
    when (this) {
        is ImportPreviewResult.Ready -> error("Expected Rejected, got Ready")
        is ImportPreviewResult.Rejected -> failure
    }

internal fun ExistingLedger.withImported(preview: ImportPreview): ExistingLedger =
    copy(
        categories = categories + preview.categories.newCategories.map { it.toLedgerCategory() },
        records = records + preview.records.importable,
    )

private fun PlannedCategory.toLedgerCategory(): LedgerCategory =
    LedgerCategory(
        id = id,
        type = type,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isSystem = isSystem,
        builtinKey = builtinKey,
        name = name,
        legacyUniqueName = legacyUniqueName,
        archivedAt = archivedAt,
    )

internal fun testRecordId(n: Int): String = "55555555-5555-4555-8555-" + n.toString().padStart(12, '0')

internal fun jsonString(value: String): String =
    buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> {
                    append("\\\"")
                }

                '\\' -> {
                    append("\\\\")
                }

                '\n' -> {
                    append("\\n")
                }

                '\r' -> {
                    append("\\r")
                }

                '\t' -> {
                    append("\\t")
                }

                else -> {
                    if (ch.code < 0x20) {
                        append("\\u%04x".format(ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

internal data class V1BackupOptions(
    val formatVersion: String = "1",
    val currency: String = "CNY",
    val budgetProperty: String? = null,
    val exportedAt: String = "2026-12-20T10:15:30Z",
    val appVersion: String = "1.0.0",
)

internal fun v1BackupJson(
    categoriesJson: String = "[]",
    recordsJson: String = "[]",
    options: V1BackupOptions = V1BackupOptions(),
): String {
    val budgetLine = options.budgetProperty?.let { "$it," }.orEmpty()
    return """
        {
          "format": "spendtide-backup",
          "formatVersion": ${options.formatVersion},
          "exportedAt": ${jsonString(options.exportedAt)},
          "appVersion": ${jsonString(options.appVersion)},
          "currency": ${jsonString(options.currency)},
          $budgetLine
          "categories": $categoriesJson,
          "records": $recordsJson
        }
        """.trimIndent()
}

internal data class V1CategoryOptions(
    val builtinKey: String? = null,
    val name: String? = null,
    val iconKey: String = "other",
    val type: String = "EXPENSE",
    val sortOrder: Int = 100,
    val legacyUniqueName: String? = null,
)

internal fun v1CategoryJson(
    id: String,
    options: V1CategoryOptions = V1CategoryOptions(),
): String {
    val fields =
        mutableListOf(
            "\"id\": ${jsonString(id)}",
            "\"builtinKey\": ${options.builtinKey?.let(::jsonString) ?: "null"}",
            "\"name\": ${options.name?.let(::jsonString) ?: "null"}",
            "\"iconKey\": ${jsonString(options.iconKey)}",
            "\"type\": ${jsonString(options.type)}",
            "\"sortOrder\": ${options.sortOrder}",
        )
    if (options.legacyUniqueName != null) {
        fields += "\"legacyUniqueName\": ${jsonString(options.legacyUniqueName)}"
    }
    return fields.joinToString(prefix = "{", postfix = "}", separator = ",")
}

internal data class V1RecordOptions(
    val type: String = "EXPENSE",
    val amountMinorJson: String = "100",
    val note: String? = "note",
    val occurredAt: String = "2026-12-20T00:00:00Z",
    val createdAt: String = "2026-12-20T00:00:00Z",
    val updatedAt: String = "2026-12-20T00:00:00Z",
    val externalRef: String? = null,
)

internal fun v1RecordJson(
    id: String,
    categoryId: String,
    options: V1RecordOptions = V1RecordOptions(),
): String {
    val fields =
        mutableListOf(
            "\"id\": ${jsonString(id)}",
            "\"categoryId\": ${jsonString(categoryId)}",
            "\"type\": ${jsonString(options.type)}",
            "\"amountMinor\": ${options.amountMinorJson}",
        )
    if (options.note != null) {
        fields += "\"note\": ${jsonString(options.note)}"
    }
    fields += "\"occurredAt\": ${jsonString(options.occurredAt)}"
    fields += "\"createdAt\": ${jsonString(options.createdAt)}"
    fields += "\"updatedAt\": ${jsonString(options.updatedAt)}"
    if (options.externalRef != null) {
        fields += "\"externalRef\": ${jsonString(options.externalRef)}"
    }
    return fields.joinToString(prefix = "{", postfix = "}", separator = ",")
}

internal fun mineBackupJson(
    metadataJson: String? = """{"client_version_code":62}""",
    categoriesJson: String? = "[]",
    expensesJson: String = "[]",
): String {
    val sections = mutableListOf<String>()
    if (metadataJson != null) {
        sections += "\"metadata\": $metadataJson"
    }
    if (categoriesJson != null) {
        sections += "\"category_list\": $categoriesJson"
    }
    sections += "\"expense_list\": $expensesJson"
    return sections.joinToString(prefix = "{", postfix = "}", separator = ",")
}

internal fun mineCategoryJson(
    type: String? = "0",
    name: String = "餐饮",
    icon: String = "CanYin",
    uniqueName: String? = "CanYin",
    accountId: String? = "0",
): String {
    val fields = mutableListOf("\"name\": ${jsonString(name)}", "\"icon\": ${jsonString(icon)}")
    if (type != null) fields += "\"type\": $type"
    if (uniqueName != null) fields += "\"uniqueName\": ${jsonString(uniqueName)}"
    if (accountId != null) fields += "\"accountId\": $accountId"
    return fields.joinToString(prefix = "{", postfix = "}", separator = ",")
}

internal data class MineRecordOptions(
    val amount: String? = "12.34",
    val note: String? = "note",
    val categoryName: String? = "餐饮",
    val occurredAt: String? = "1700000000000",
    val syncId: String? = null,
    val accountId: String? = "0",
    val categoryUniqueName: String? = null,
    val type: String? = "0",
)

internal fun mineRecordJson(options: MineRecordOptions = MineRecordOptions()): String {
    val fields = mutableListOf<String>()
    if (options.amount != null) fields += "\"1\": ${options.amount}"
    if (options.note != null) fields += "\"2\": ${jsonString(options.note)}"
    if (options.categoryName != null) fields += "\"3\": ${jsonString(options.categoryName)}"
    if (options.occurredAt != null) fields += "\"4\": ${options.occurredAt}"
    if (options.syncId != null) fields += "\"5\": ${jsonString(options.syncId)}"
    if (options.accountId != null) fields += "\"6\": ${options.accountId}"
    if (options.categoryUniqueName != null) fields += "\"7\": ${jsonString(options.categoryUniqueName)}"
    if (options.type != null) fields += "\"9\": ${options.type}"
    return fields.joinToString(prefix = "{", postfix = "}", separator = ",")
}

internal fun defaultLimits(): BackupLimits = BackupLimits()
