package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import kotlinx.serialization.json.JsonObject

private const val CATEGORY_HASH_PREFIX_LENGTH = 40

internal class MineCategoryRowParser(
    private val clientVersionCode: Int,
    private val fileSha256: String,
    private val accountIds: MutableSet<Long>,
) {
    fun parse(
        row: JsonObject,
        index: Int,
    ): ParsedMineCategory {
        readAccountId(row)
        val rawName = row.stringField("name").fieldOrDefault("name", "").trim()
        val rawIcon = row.stringField("icon").fieldOrDefault("icon", "")
        val uniqueName = row.stringField("uniqueName").fieldOrDefault("uniqueName", "")
        val type =
            if (clientVersionCode < LEGACY_VERSION_CUTOFF) {
                CategoryType.EXPENSE
            } else {
                parseType(row)
            }
        val mappedIcon = DefaultCategories.iconKeyForLegacyIcon(rawIcon)
        val iconKey = mappedIcon ?: "other"
        val warning =
            if (mappedIcon == null) {
                ImportWarning(WarningKind.UNKNOWN_ICON, index, "未知旧图标 $rawIcon，已回退 other")
            } else {
                null
            }
        val displayName =
            when {
                rawName.isNotBlank() -> rawName
                rawIcon.isNotBlank() -> rawIcon
                else -> "未命名分类"
            }
        val legacyName =
            when {
                uniqueName.isNotBlank() -> uniqueName
                rawIcon.isNotBlank() -> rawIcon
                else -> "minecat:${fileSha256.take(CATEGORY_HASH_PREFIX_LENGTH)}:$index"
            }
        return ParsedMineCategory(
            draft =
                CategoryDraft(
                    sourceIndex = index,
                    sourceId = null,
                    builtinKey = null,
                    name = displayName,
                    legacyUniqueName = legacyName,
                    iconKey = iconKey,
                    type = type,
                    sortOrder = null,
                    archivedAt = null,
                    compareArchivedAt = false,
                    allowBuiltinNameMatch = true,
                    requiresUniqueLegacyName = false,
                ),
            warning = warning,
        )
    }

    private fun parseType(row: JsonObject): CategoryType {
        val value =
            when (val field = row.intField("type")) {
                is JsonValue.Valid -> field.value
                JsonValue.Absent, JsonValue.Null -> 0
                JsonValue.Invalid -> invalidRow("分类 type 类型错误")
            }
        return when (value) {
            0 -> CategoryType.EXPENSE
            1 -> CategoryType.INCOME
            else -> invalidRow("分类 type 不合法")
        }
    }

    private fun readAccountId(row: JsonObject) {
        val value =
            when (val field = row.longField("accountId")) {
                is JsonValue.Valid -> field.value
                JsonValue.Absent, JsonValue.Null -> 0L
                JsonValue.Invalid -> invalidRow("accountId 类型错误")
            }
        accountIds += value
    }
}
