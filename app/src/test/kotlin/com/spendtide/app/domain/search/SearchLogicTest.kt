package com.spendtide.app.domain.search

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SearchLogicTest {
    private val food =
        ledgerCategory(
            id = "food",
            type = CategoryType.EXPENSE,
            builtinKey = "CanYin",
            iconKey = "food",
            sortOrder = 1,
        )
    private val renamedFood = food.copy(id = "renamed-food", name = "Lunch")
    private val archivedFood = food.copy(id = "archived-food", archivedAt = Instant.parse("2026-12-01T00:00:00Z"))
    private val custom =
        ledgerCategory(
            id = "custom",
            type = CategoryType.EXPENSE,
            builtinKey = "Other",
            iconKey = "other",
            sortOrder = 2,
        ).copy(builtinKey = null, name = "Coffee", legacyUniqueName = null)
    private val salary =
        ledgerCategory(
            id = "salary",
            type = CategoryType.INCOME,
            builtinKey = "XinZi",
            iconKey = "salary",
            sortOrder = 17,
        )
    private val categories: List<LedgerCategory> = listOf(food, renamedFood, archivedFood, custom, salary)

    @Test
    fun matchesBuiltinNamesInBothLanguagesAndCustomNames() {
        assertEquals(setOf("food", "renamed-food", "archived-food"), matchingSearchCategoryIds(categories, "餐饮"))
        assertEquals(setOf("food", "renamed-food", "archived-food"), matchingSearchCategoryIds(categories, "Dining"))
        assertEquals(setOf("renamed-food"), matchingSearchCategoryIds(categories, "Lunch"))
        assertEquals(setOf("custom"), matchingSearchCategoryIds(categories, "coffee"))
        assertEquals(emptySet<String>(), matchingSearchCategoryIds(categories, "zzz"))
        assertEquals(emptySet<String>(), matchingSearchCategoryIds(categories, "   "))
    }

    @Test
    fun recentSearchesAreDedupedAndLimitedToTen() {
        assertEquals(listOf("a", "b"), updatedRecentSearches(listOf("a", "b"), "   "))
        assertEquals(listOf("b", "a"), updatedRecentSearches(listOf("a", "b"), "b"))
        assertEquals(listOf("c", "a", "b"), updatedRecentSearches(listOf("a", "b"), "c"))

        val current = (1..10).map { "q$it" }
        val updated = updatedRecentSearches(current, "new")

        assertEquals(10, updated.size)
        assertEquals("new", updated.first())
        assertFalse(updated.contains("q10"))
        assertTrue(updated.contains("q1"))
    }
}
