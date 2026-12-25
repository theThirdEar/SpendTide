package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import kotlinx.serialization.json.JsonObject
import java.time.Instant

private const val MAX_CATEGORY_NAME_LENGTH = 20
private const val MAX_ICON_KEY_LENGTH = 40
private const val MAX_LEGACY_NAME_LENGTH = 64

internal class V1CategoryRowParser {
    data class Result(
        val draft: CategoryDraft,
        val warning: ImportWarning?,
    )

    fun parse(
        row: JsonObject,
        index: Int,
    ): Result {
        val id = parseId(row)
        val builtinKey = parseBuiltinKey(row)
        val name = parseName(row, builtinKey)
        if (builtinKey == null && name == null) {
            invalidRow("自定义分类缺少 name")
        }
        val (iconKey, iconFellBack) = parseIcon(row)
        val type = parseType(row)
        val sortOrder = parseSortOrder(row)
        val archivedAt = parseArchivedAt(row)
        val legacyUniqueName = parseLegacyUniqueName(row)
        row.booleanField("isSystem").optionalField("isSystem")
        return Result(
            draft =
                CategoryDraft(
                    sourceIndex = index,
                    sourceId = id,
                    builtinKey = builtinKey,
                    name = name,
                    legacyUniqueName = legacyUniqueName,
                    iconKey = iconKey,
                    type = type,
                    sortOrder = sortOrder,
                    archivedAt = archivedAt,
                    compareArchivedAt = true,
                    allowBuiltinNameMatch = false,
                    requiresUniqueLegacyName = true,
                ),
            warning =
                if (iconFellBack) {
                    ImportWarning(WarningKind.UNKNOWN_ICON, index, "未知 iconKey，已回退 other")
                } else {
                    null
                },
        )
    }

    private fun parseId(row: JsonObject): String =
        normalizeUuid(row.stringField("id").requiredField("id"))
            ?: invalidRow("id 不是 UUID")

    private fun parseBuiltinKey(row: JsonObject): String? {
        val key = row.stringField("builtinKey").optionalField("builtinKey") ?: return null
        if (key !in DefaultCategories.byKey) invalidRow("未知 builtinKey")
        return key
    }

    private fun parseName(
        row: JsonObject,
        builtinKey: String?,
    ): String? {
        val name = row.stringField("name").optionalField("name")?.trim() ?: return null
        if (builtinKey == null) {
            if (name.isEmpty() || codePointLength(name) > MAX_CATEGORY_NAME_LENGTH) {
                invalidRow("自定义分类 name 必须为 1-20 字符")
            }
        } else if (name.isEmpty()) {
            invalidRow("name 不能为空字符串")
        } else if (codePointLength(name) > MAX_CATEGORY_NAME_LENGTH) {
            invalidRow("内置分类改名必须为 1-20 字符")
        }
        return name
    }

    private fun parseIcon(row: JsonObject): Pair<String, Boolean> {
        val rawIcon = row.stringField("iconKey").requiredField("iconKey")
        if (codePointLength(rawIcon) !in 1..MAX_ICON_KEY_LENGTH) {
            invalidRow("iconKey 长度不合法")
        }
        val known = rawIcon in DefaultCategories.knownIconKeys
        return (if (known) rawIcon else "other") to !known
    }

    private fun parseType(row: JsonObject): CategoryType =
        parseCategoryType(row.stringField("type").requiredField("type"))
            ?: invalidRow("type 不合法")

    private fun parseSortOrder(row: JsonObject): Int {
        val sortOrder = row.intField("sortOrder").requiredField("sortOrder")
        if (sortOrder !in 0..MAX_SORT_ORDER) invalidRow("sortOrder 超出范围")
        return sortOrder
    }

    private fun parseArchivedAt(row: JsonObject): Instant? = row.instantField("archivedAt").optionalField("archivedAt")

    private fun parseLegacyUniqueName(row: JsonObject): String? {
        val value =
            row.stringField("legacyUniqueName").optionalField("legacyUniqueName")
                ?: return null
        if (codePointLength(value) !in 1..MAX_LEGACY_NAME_LENGTH) {
            invalidRow("legacyUniqueName 长度不合法")
        }
        return value
    }
}
