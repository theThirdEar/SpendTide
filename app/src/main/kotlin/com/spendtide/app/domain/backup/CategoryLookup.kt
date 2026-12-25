package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType

internal class CategoryLookup(
    private val keys: Map<String, List<LedgerCategory>>,
    private val names: Map<String, List<LedgerCategory>>,
    private val all: List<LedgerCategory>,
) {
    fun byKey(key: String): List<LedgerCategory> = keys[key].orEmpty()

    fun byName(rawName: String): List<LedgerCategory> = names[normalizeName(rawName)].orEmpty()

    fun other(type: CategoryType): LedgerCategory? {
        val key = if (type == CategoryType.EXPENSE) "Other" else "OtherIncome"
        return all.firstOrNull { it.builtinKey == key }
    }
}
