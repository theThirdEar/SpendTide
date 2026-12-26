package com.spendtide.app.ui.categories

import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

private typealias CategoryTurbine = ReceiveTurbine<CategoryManagementUiState>
private typealias CategoryPredicate = (CategoryManagementUiState) -> Boolean

class CategoryManagementViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun exposesActiveAndArchivedCategoriesByTypeInSortOrderAndSwitchesType() =
        runTest {
            val categories =
                listOf(
                    category("expense-b", CategoryType.EXPENSE, "GouWu", sortOrder = 1),
                    category("expense-a", CategoryType.EXPENSE, "CanYin", sortOrder = 0),
                    category(
                        "expense-archived",
                        CategoryType.EXPENSE,
                        "ShiCai",
                        sortOrder = 2,
                        archivedAt = Instant.parse("2026-12-20T00:00:00Z"),
                    ),
                    category("income-a", CategoryType.INCOME, "XinZi", sortOrder = 0),
                )
            val viewModel = CategoryManagementViewModel(FakeCategoryRepository(categories))

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(listOf("expense-a", "expense-b"), state.active.map { it.id })
                assertEquals(listOf("expense-archived"), state.archived.map { it.id })

                viewModel.selectType(CategoryType.INCOME)
                val income = awaitState { it.selectedType == CategoryType.INCOME }
                assertEquals(listOf("income-a"), income.active.map { it.id })
                assertTrue(income.archived.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun moveUpMoveDownAndMoveToReorderActiveCategories() =
        runTest {
            val categories =
                listOf(
                    category("a", CategoryType.EXPENSE, "CanYin", sortOrder = 0),
                    category("b", CategoryType.EXPENSE, "GouWu", sortOrder = 1),
                    category("c", CategoryType.EXPENSE, "ShiCai", sortOrder = 2),
                )
            val viewModel = CategoryManagementViewModel(FakeCategoryRepository(categories))

            viewModel.uiState.test {
                awaitState { !it.isLoading }

                viewModel.moveDown("a")
                assertEquals(
                    listOf("b", "a", "c"),
                    awaitState {
                        it.active.map { c ->
                            c.id
                        } == listOf("b", "a", "c")
                    }.active.map { it.id },
                )

                viewModel.moveUp("a")
                awaitState { it.active.map { c -> c.id } == listOf("a", "b", "c") }

                viewModel.moveTo("a", 2)
                awaitState { it.active.map { c -> c.id } == listOf("b", "c", "a") }

                viewModel.moveDown("a")
                assertEquals(
                    listOf("b", "c", "a"),
                    viewModel.uiState.value.active
                        .map { it.id },
                )
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun rapidMoveDownClicksAreSerializedAndBothMovesApply() =
        runTest {
            val repository =
                FakeCategoryRepository(
                    listOf(
                        category("a", CategoryType.EXPENSE, "CanYin", sortOrder = 0),
                        category("b", CategoryType.EXPENSE, "GouWu", sortOrder = 1),
                        category("c", CategoryType.EXPENSE, "ShiCai", sortOrder = 2),
                    ),
                )
            val gate = CompletableDeferred<Unit>()
            repository.reorderGate = gate
            val viewModel = CategoryManagementViewModel(repository)

            viewModel.uiState.test {
                awaitState { !it.isLoading }

                viewModel.moveDown("a")
                viewModel.moveDown("a")
                gate.complete(Unit)
                awaitState { it.active.map { category -> category.id } == listOf("b", "c", "a") }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun createRenameIconArchiveRestoreAndDeleteUpdateTheList() =
        runTest {
            val repository =
                FakeCategoryRepository(
                    listOf(category("a", CategoryType.EXPENSE, "CanYin", sortOrder = 0)),
                )
            val viewModel = CategoryManagementViewModel(repository)

            viewModel.uiState.test {
                awaitState { !it.isLoading }

                viewModel.create("Coffee")
                val created =
                    awaitState { it.active.any { category -> category.name == "Coffee" } }
                        .active
                        .first { it.name == "Coffee" }
                viewModel.rename(created.id, "Tea")
                awaitState { it.active.any { category -> category.id == created.id && category.name == "Tea" } }

                viewModel.changeIcon(created.id, "card")
                awaitState { it.active.any { category -> category.id == created.id && category.iconKey == "card" } }

                viewModel.archive(created.id)
                awaitState {
                    it.active.none { category -> category.id == created.id } &&
                        it.archived.any { category -> category.id == created.id }
                }

                viewModel.restore(created.id)
                awaitState { it.active.any { category -> category.id == created.id } }

                viewModel.delete(created.id)
                awaitState {
                    it.active.none { category -> category.id == created.id } &&
                        it.archived.none { category -> category.id == created.id }
                }

                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun ruleFailureIsExposedAsUiErrorAndCanBeDismissed() =
        runTest {
            val viewModel =
                CategoryManagementViewModel(
                    FakeCategoryRepository(
                        listOf(category("a", CategoryType.EXPENSE, "CanYin", sortOrder = 0)),
                    ),
                )

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.create("   ")
                assertEquals(
                    CategoryManagementError.INVALID_NAME,
                    awaitState { it.error == CategoryManagementError.INVALID_NAME }.error,
                )
                viewModel.dismissError()
                assertNull(awaitState { it.error == null }.error)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun builtinDefaultCategoryCanBeRenamedIconChangedAndReset() =
        runTest {
            val repository =
                FakeCategoryRepository(
                    listOf(
                        category("food", CategoryType.EXPENSE, "CanYin", sortOrder = 0),
                        category("salary", CategoryType.INCOME, "XinZi", sortOrder = 1),
                    ),
                )
            val viewModel = CategoryManagementViewModel(repository)

            viewModel.uiState.test {
                awaitState { !it.isLoading }

                viewModel.rename("food", "美食")
                val renamed =
                    awaitState { it.active.any { category -> category.id == "food" && category.name == "美食" } }
                assertEquals("CanYin", renamed.active.first { it.id == "food" }.builtinKey)
                assertEquals(
                    "美食",
                    repository.categories.value
                        .first { it.id == "food" }
                        .name,
                )

                viewModel.changeIcon("food", "card")
                awaitState { it.active.any { category -> category.id == "food" && category.iconKey == "card" } }
                assertEquals(
                    "card",
                    repository.categories.value
                        .first { it.id == "food" }
                        .iconKey,
                )

                viewModel.rename("food", null)
                val reset =
                    awaitState { it.active.any { category -> category.id == "food" && category.name == null } }
                assertEquals("CanYin", reset.active.first { it.id == "food" }.builtinKey)
                assertNull(
                    repository.categories.value
                        .first { it.id == "food" }
                        .name,
                )

                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun createAddsCategoryOnlyToTheSelectedType() =
        runTest {
            val repository =
                FakeCategoryRepository(
                    listOf(
                        category("food", CategoryType.EXPENSE, "CanYin", sortOrder = 0),
                        category("salary", CategoryType.INCOME, "XinZi", sortOrder = 1),
                    ),
                )
            val viewModel = CategoryManagementViewModel(repository)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.selectType(CategoryType.INCOME)
                awaitState { it.selectedType == CategoryType.INCOME }

                viewModel.create("奖金")
                val bonus =
                    awaitState { it.active.any { category -> category.name == "奖金" } }
                        .active
                        .first { it.name == "奖金" }
                assertEquals(CategoryType.INCOME, bonus.type)

                viewModel.selectType(CategoryType.EXPENSE)
                val expense = awaitState { it.selectedType == CategoryType.EXPENSE }
                assertTrue(expense.active.none { category -> category.name == "奖金" })
                assertTrue(expense.archived.none { category -> category.name == "奖金" })
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private suspend fun CategoryTurbine.awaitState(predicate: CategoryPredicate): CategoryManagementUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }

    private fun category(
        id: String,
        type: CategoryType,
        builtinKey: String,
        sortOrder: Int,
        archivedAt: Instant? = null,
    ): LedgerCategory =
        LedgerCategory(
            id = id,
            type = type,
            iconKey = "food",
            sortOrder = sortOrder,
            isSystem = false,
            builtinKey = builtinKey,
            archivedAt = archivedAt,
            legacyUniqueName = builtinKey,
        )
}
