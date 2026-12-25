package com.spendtide.app.domain.backup

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal object V1ExportDocument {
    fun build(
        ledger: ExistingLedger,
        exportedAt: String,
        appVersion: String,
    ): String =
        buildJsonObject {
            put("format", "spendtide-backup")
            put("formatVersion", 1)
            put("exportedAt", exportedAt)
            put("appVersion", appVersion)
            put("currency", "CNY")
            put("monthlyBudgetMinor", ledger.monthlyBudgetMinor?.let(::JsonPrimitive) ?: JsonNull)
            put(
                "categories",
                buildJsonArray {
                    ledger.categories.forEach { add(categoryJson(it)) }
                },
            )
            put(
                "records",
                buildJsonArray {
                    ledger.records.forEach { add(recordJson(it)) }
                },
            )
        }.toString()

    private fun categoryJson(category: LedgerCategory): JsonObject =
        buildJsonObject {
            put("id", category.id)
            put("builtinKey", category.builtinKey?.let(::JsonPrimitive) ?: JsonNull)
            put("name", category.name?.let(::JsonPrimitive) ?: JsonNull)
            put("iconKey", category.iconKey)
            put("type", category.type.name)
            put("sortOrder", category.sortOrder)
            put("isSystem", category.isSystem)
            put("archivedAt", category.archivedAt?.let { JsonPrimitive(it.toString()) } ?: JsonNull)
            put("legacyUniqueName", category.legacyUniqueName?.let(::JsonPrimitive) ?: JsonNull)
        }

    private fun recordJson(record: LedgerRecord): JsonObject =
        buildJsonObject {
            put("id", record.id)
            put("categoryId", record.categoryId)
            put("type", record.type.name)
            put("amountMinor", record.amountMinor)
            put("note", record.note)
            put("occurredAt", record.occurredAt.toString())
            put("createdAt", checkNotNull(record.createdAt).toString())
            put("updatedAt", checkNotNull(record.updatedAt).toString())
            put("externalRef", record.externalRef?.let(::JsonPrimitive) ?: JsonNull)
        }
}
