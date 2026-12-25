package com.spendtide.app.data.local

import com.spendtide.app.domain.category.BuiltinCategoryIds
import com.spendtide.app.domain.category.DefaultCategories
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BuiltinCategorySeedTest {
    private lateinit var database: SpendTideDatabase

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedsAllBuiltinCategoriesWithFixedIdsAndOrder() =
        runBlocking {
            val categories = database.categoryDao().getAll()
            val byKey = categories.associateBy { it.builtinKey }

            assertEquals(25, categories.size)
            assertEquals(DefaultCategories.entries.size, byKey.size)
            DefaultCategories.entries.forEachIndexed { index, entry ->
                val category = byKey.getValue(entry.builtinKey)
                assertEquals(BuiltinCategoryIds.forKey(entry.builtinKey), category.id)
                assertEquals(entry.builtinKey, category.legacyUniqueName)
                assertEquals(entry.iconKey, category.iconKey)
                assertEquals(entry.type.name, category.type)
                assertEquals(index, category.sortOrder)
                assertEquals(entry.isSystem, category.isSystem)
                assertNull(category.name)
                assertNull(category.archivedAt)
                assertTrue(category.createdAt > 0L)
                assertTrue(category.updatedAt > 0L)
            }
        }

    @Test
    fun onlySystemProtectedCategoriesAreMarkedAsSystem() =
        runBlocking {
            val systemKeys =
                database
                    .categoryDao()
                    .getAll()
                    .filter { it.isSystem }
                    .map { it.builtinKey }
                    .toSet()

            assertEquals(setOf("Other", "OtherIncome"), systemKeys)
        }
}
