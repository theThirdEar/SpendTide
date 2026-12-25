package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories

private const val MAX_APP_VERSION_LENGTH = 32
private const val MAX_CATEGORIES = 1_000
private const val MAX_RECORDS = 200_000
private const val MAX_CATEGORY_NAME_LENGTH = 20
private const val MAX_ICON_KEY_LENGTH = 40
private const val MAX_LEGACY_NAME_LENGTH = 64

internal class V1ExportValidationException(
    message: String,
) : Exception(message)

internal object V1ExportValidator {
    fun validate(
        ledger: ExistingLedger,
        appVersion: String,
    ) {
        validateHeader(ledger, appVersion)
        validateCategories(ledger.categories)
        V1ExportRecordValidator.validate(ledger.categories, ledger.records)
    }

    private fun validateHeader(
        ledger: ExistingLedger,
        appVersion: String,
    ) {
        if (codePointLength(appVersion) !in 1..MAX_APP_VERSION_LENGTH) {
            invalid("appVersion 超出 v1 限制（1-32 字符）")
        }
        ledger.monthlyBudgetMinor?.let { budget ->
            if (budget !in 1..MAX_AMOUNT_MINOR) {
                invalid("预算超出 v1 限制（1-9999999999 分）")
            }
        }
        if (ledger.categories.size > MAX_CATEGORIES) invalid("分类数量超过 v1 上限")
        if (ledger.records.size > MAX_RECORDS) invalid("记录数量超过 v1 上限")
    }

    private fun validateCategories(categories: List<LedgerCategory>) {
        val ids = mutableSetOf<String>()
        val builtinKeys = mutableSetOf<String>()
        val legacyNames = mutableSetOf<String>()
        categories.forEach { category ->
            validateCategory(category, ids, builtinKeys, legacyNames)
        }
        validateVisibleNames(categories)
    }

    private fun validateCategory(
        category: LedgerCategory,
        ids: MutableSet<String>,
        builtinKeys: MutableSet<String>,
        legacyNames: MutableSet<String>,
    ) {
        if (normalizeUuid(category.id) != category.id) invalid("分类 ID 必须为规范 UUID")
        if (!ids.add(category.id)) invalid("分类 ID 重复")
        category.builtinKey?.let { key ->
            val builtin = DefaultCategories.byKey[key] ?: invalid("分类 builtinKey 不合法")
            if (!builtinKeys.add(key)) invalid("分类 builtinKey 重复")
            if (builtin.type != category.type) invalid("内置分类类型与内置键不匹配")
        }
        validateCategoryName(category)
        if (codePointLength(category.iconKey) !in 1..MAX_ICON_KEY_LENGTH) {
            invalid("分类 iconKey 长度不合法")
        }
        if (category.sortOrder !in 0..MAX_SORT_ORDER) invalid("分类 sortOrder 超出范围")
        category.legacyUniqueName?.let { legacyName ->
            if (codePointLength(legacyName) !in 1..MAX_LEGACY_NAME_LENGTH) {
                invalid("分类 legacyUniqueName 超出 v1 限制（1-64 字符）")
            }
            if (!legacyNames.add(legacyName)) invalid("分类 legacyUniqueName 重复")
        }
    }

    private fun validateCategoryName(category: LedgerCategory) {
        val name = category.name
        if (name == null) {
            if (category.builtinKey == null) invalid("自定义分类缺少名称")
            return
        }
        if (name != name.trim()) invalid("分类名称不能带首尾空白")
        if (codePointLength(name) !in 1..MAX_CATEGORY_NAME_LENGTH) {
            invalid("分类名称超出 v1 限制（1-20 字符）")
        }
    }

    private fun validateVisibleNames(categories: List<LedgerCategory>) {
        val activeNames = mutableSetOf<Pair<CategoryType, String>>()
        categories.filter { it.archivedAt == null }.forEach { category ->
            visibleNames(category).forEach { name ->
                if (!activeNames.add(category.type to name)) invalid("未归档分类名称重复")
            }
        }
    }

    private fun visibleNames(category: LedgerCategory): Set<String> =
        buildSet {
            category.name?.let { add(normalizeName(it)) }
            category.builtinKey?.let { key ->
                DefaultCategories.byKey[key]?.let { builtin ->
                    add(normalizeName(builtin.zhName))
                    add(normalizeName(builtin.englishName))
                }
            }
        }

    private fun invalid(message: String): Nothing = throw V1ExportValidationException(message)
}
