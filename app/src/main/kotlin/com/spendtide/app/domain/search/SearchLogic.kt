package com.spendtide.app.domain.search

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.DefaultCategories

private const val MAX_RECENT_SEARCHES = 10

internal fun matchingSearchCategoryIds(
    categories: List<LedgerCategory>,
    query: String,
): Set<String> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return emptySet()
    return categories
        .filter { category -> searchCategoryNames(category).any { it.contains(normalized, ignoreCase = true) } }
        .mapTo(mutableSetOf()) { it.id }
}

private fun searchCategoryNames(category: LedgerCategory): List<String> =
    buildList {
        category.name?.let(::add)
        category.builtinKey?.let { key ->
            DefaultCategories.byKey[key]?.let { builtin ->
                add(builtin.zhName)
                add(builtin.englishName)
            }
        }
    }

internal fun updatedRecentSearches(
    current: List<String>,
    query: String,
): List<String> {
    val normalized = query.trim()
    if (normalized.isEmpty()) return current
    return (listOf(normalized) + current.filterNot { it == normalized }).take(MAX_RECENT_SEARCHES)
}
