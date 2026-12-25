package com.spendtide.app.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
@Suppress("TooManyFunctions")
internal class CategoryManagementViewModel
    @Inject
    constructor(
        private val categoryRepository: CategoryRepository,
    ) : ViewModel() {
        private val local = MutableStateFlow(LocalState())
        private val actionMutex = Mutex()

        val uiState: StateFlow<CategoryManagementUiState> =
            combine(
                categoryRepository.observeAll(),
                local,
            ) { categories, localState ->
                val byType = categories.filter { it.type == localState.selectedType }
                CategoryManagementUiState(
                    selectedType = localState.selectedType,
                    active =
                        byType
                            .filter { it.archivedAt == null }
                            .sortedWith(categoryOrder),
                    archived = byType.filter { it.archivedAt != null }.sortedWith(categoryOrder),
                    isLoading = false,
                    error = localState.error,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    CategoryManagementUiState(
                        selectedType = local.value.selectedType,
                        isLoading = true,
                    ),
            )

        fun selectType(type: CategoryType) {
            local.update { it.copy(selectedType = type, error = null) }
        }

        fun moveUp(id: String) {
            moveBy(id, -1)
        }

        fun moveDown(id: String) {
            moveBy(id, 1)
        }

        fun moveTo(
            id: String,
            targetIndex: Int,
        ) {
            val type = uiState.value.selectedType
            runAction {
                val active = loadActive(type)
                val from = active.indexOfFirst { it.id == id }
                if (from >= 0) {
                    val to = targetIndex.coerceIn(active.indices)
                    if (from != to) {
                        reorderActive(type, active, from, to)
                    }
                }
            }
        }

        fun create(name: String) {
            val type = uiState.value.selectedType
            runAction {
                categoryRepository.createCustom(
                    name = name,
                    type = type,
                    iconKey = DEFAULT_CUSTOM_ICON,
                )
            }
        }

        fun rename(
            id: String,
            name: String?,
        ) {
            runAction { categoryRepository.rename(id, name) }
        }

        fun changeIcon(
            id: String,
            iconKey: String,
        ) {
            runAction { categoryRepository.setIcon(id, iconKey) }
        }

        fun archive(id: String) {
            runAction { categoryRepository.archive(id) }
        }

        fun restore(id: String) {
            runAction { categoryRepository.restore(id) }
        }

        fun delete(id: String) {
            runAction { categoryRepository.delete(id) }
        }

        fun dismissError() {
            local.update { it.copy(error = null) }
        }

        private fun moveBy(
            id: String,
            direction: Int,
        ) {
            val type = uiState.value.selectedType
            runAction {
                val active = loadActive(type)
                val from = active.indexOfFirst { it.id == id }
                val to = from + direction
                if (from >= 0 && to in active.indices) {
                    reorderActive(type, active, from, to)
                }
            }
        }

        private suspend fun loadActive(type: CategoryType): List<LedgerCategory> =
            categoryRepository
                .getAll()
                .filter { it.type == type && it.archivedAt == null }
                .sortedWith(categoryOrder)

        private suspend fun reorderActive(
            type: CategoryType,
            active: List<LedgerCategory>,
            from: Int,
            to: Int,
        ) {
            val orderedIds = active.map { it.id }.toMutableList()
            val moved = orderedIds.removeAt(from)
            orderedIds.add(to, moved)
            categoryRepository.reorder(type, orderedIds)
        }

        private fun runAction(block: suspend () -> Unit) {
            local.update { it.copy(error = null) }
            viewModelScope.launch {
                actionMutex.withLock {
                    try {
                        block()
                    } catch (error: CategoryRuleException) {
                        local.update { it.copy(error = error.rule.toUiError()) }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        local.update { it.copy(error = CategoryManagementError.UNKNOWN) }
                    }
                }
            }
        }

        private fun CategoryRuleError.toUiError(): CategoryManagementError =
            when (this) {
                CategoryRuleError.NOT_FOUND -> CategoryManagementError.NOT_FOUND
                CategoryRuleError.INVALID_NAME -> CategoryManagementError.INVALID_NAME
                CategoryRuleError.NAME_CONFLICT -> CategoryManagementError.NAME_CONFLICT
                CategoryRuleError.INVALID_ICON -> CategoryManagementError.INVALID_ICON
                CategoryRuleError.PROTECTED -> CategoryManagementError.PROTECTED
                CategoryRuleError.IN_USE -> CategoryManagementError.IN_USE
                CategoryRuleError.SORT_ORDER_LIMIT -> CategoryManagementError.SORT_ORDER_LIMIT
                CategoryRuleError.INVALID_ORDER -> CategoryManagementError.INVALID_ORDER
            }

        private data class LocalState(
            val selectedType: CategoryType = CategoryType.EXPENSE,
            val error: CategoryManagementError? = null,
        )

        private companion object {
            val categoryOrder: Comparator<LedgerCategory> =
                compareBy<LedgerCategory> { it.sortOrder }.thenBy { it.id }
            const val DEFAULT_CUSTOM_ICON = "other"
        }
    }
