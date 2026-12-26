package com.spendtide.app.testutil

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class FakeCategoryRepository(
    initial: List<LedgerCategory> = emptyList(),
) : CategoryRepository {
    val categories = MutableStateFlow(initial)
    var reorderGate: CompletableDeferred<Unit>? = null
    private var nextId = 1

    override fun observeAll(): Flow<List<LedgerCategory>> = categories

    override suspend fun getAll(): List<LedgerCategory> = categories.value

    override suspend fun getById(id: String): LedgerCategory? = categories.value.firstOrNull { it.id == id }

    override suspend fun createCustom(
        name: String,
        type: CategoryType,
        iconKey: String,
    ): LedgerCategory {
        val normalized = name.trim()
        if (normalized.isEmpty() || normalized.codePointCount(0, normalized.length) > 20) {
            throw CategoryRuleException(CategoryRuleError.INVALID_NAME, "invalid name")
        }
        val timestamp = Instant.ofEpochMilli(0)
        val category =
            LedgerCategory(
                id = "fake-custom-${nextId++}",
                type = type,
                iconKey = iconKey,
                sortOrder = (categories.value.maxOfOrNull { it.sortOrder } ?: -1) + 1,
                isSystem = false,
                builtinKey = null,
                name = normalized,
                legacyUniqueName = null,
                createdAt = timestamp,
                updatedAt = timestamp,
            )
        categories.value += category
        return category
    }

    override suspend fun rename(
        id: String,
        name: String?,
    ): LedgerCategory {
        val current = requireCategory(id)
        if (name == null && current.builtinKey == null) {
            throw CategoryRuleException(CategoryRuleError.INVALID_NAME, "custom category name required")
        }
        val normalized = name?.trim()?.takeIf { it.isNotEmpty() }
        if (name != null && normalized == null) {
            throw CategoryRuleException(CategoryRuleError.INVALID_NAME, "invalid name")
        }
        val updated = current.copy(name = normalized, updatedAt = Instant.ofEpochMilli(0))
        replace(updated)
        return updated
    }

    override suspend fun setIcon(
        id: String,
        iconKey: String,
    ): LedgerCategory {
        val updated =
            requireCategory(id).copy(iconKey = iconKey, updatedAt = Instant.ofEpochMilli(0))
        replace(updated)
        return updated
    }

    override suspend fun archive(id: String): LedgerCategory {
        val current = requireCategory(id)
        if (current.isSystem) {
            throw CategoryRuleException(CategoryRuleError.PROTECTED, "protected category")
        }
        val updated = current.copy(archivedAt = Instant.ofEpochMilli(0), updatedAt = Instant.ofEpochMilli(0))
        replace(updated)
        return updated
    }

    override suspend fun restore(id: String): LedgerCategory {
        val current = requireCategory(id)
        val nextSortOrder =
            (
                categories.value
                    .filter {
                        it.type == current.type &&
                            it.archivedAt == null &&
                            it.id != current.id
                    }.maxOfOrNull { it.sortOrder } ?: -1
            ) + 1
        val updated =
            current.copy(
                archivedAt = null,
                sortOrder = nextSortOrder,
                updatedAt = Instant.ofEpochMilli(0),
            )
        replace(updated)
        return updated
    }

    override suspend fun delete(id: String) {
        val current = requireCategory(id)
        if (current.builtinKey != null) {
            throw CategoryRuleException(CategoryRuleError.PROTECTED, "builtin category")
        }
        categories.value = categories.value.filterNot { it.id == id }
    }

    override suspend fun reorder(
        type: CategoryType,
        orderedIds: List<String>,
    ) {
        reorderGate?.await()
        val active = categories.value.filter { it.type == type && it.archivedAt == null }
        val activeIds = active.mapTo(mutableSetOf()) { it.id }
        if (orderedIds.size != activeIds.size || orderedIds.toSet() != activeIds) {
            throw CategoryRuleException(CategoryRuleError.INVALID_ORDER, "invalid order")
        }
        val byId = active.associateBy { it.id }
        categories.value =
            categories.value.map { category ->
                val index = orderedIds.indexOf(category.id)
                if (index >= 0 && byId.containsKey(category.id)) {
                    category.copy(sortOrder = index)
                } else {
                    category
                }
            }
    }

    private fun requireCategory(id: String): LedgerCategory =
        categories.value.firstOrNull { it.id == id }
            ?: throw CategoryRuleException(CategoryRuleError.NOT_FOUND, "missing category")

    private fun replace(category: LedgerCategory) {
        categories.value = categories.value.map { if (it.id == category.id) category else it }
    }
}

class FakeRecordRepository(
    initial: List<LedgerRecord> = emptyList(),
    private val categoryType: (String) -> CategoryType = { CategoryType.EXPENSE },
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC),
) : RecordRepository {
    private val records = MutableStateFlow(initial)
    private var nextId = 1
    var deleteFailure: Throwable? = null
    var restoreFailure: Throwable? = null

    override fun observeAll(): Flow<List<LedgerRecord>> = records

    override suspend fun getAll(): List<LedgerRecord> = records.value

    override suspend fun getById(id: String): LedgerRecord? = records.value.firstOrNull { it.id == id }

    override fun observeBetween(
        startInclusive: Instant,
        endExclusive: Instant,
    ): Flow<List<LedgerRecord>> =
        records.map { list ->
            list
                .filter { it.occurredAt >= startInclusive && it.occurredAt < endExclusive }
                .sortedWith(newestFirst)
        }

    override fun observeById(id: String): Flow<LedgerRecord?> = records.map { list -> list.firstOrNull { it.id == id } }

    override fun search(
        noteQuery: String,
        categoryIds: Set<String>,
    ): Flow<List<LedgerRecord>> {
        val normalized = noteQuery.trim()
        if (normalized.isEmpty()) return flowOf(emptyList())
        return records.map { list ->
            list
                .filter { it.note.contains(normalized, ignoreCase = true) || it.categoryId in categoryIds }
                .sortedWith(newestFirst)
        }
    }

    override suspend fun create(
        categoryId: String,
        amountMinor: Long,
        note: String,
        occurredAt: Instant,
    ): LedgerRecord {
        val now = clock.instant()
        val record =
            LedgerRecord(
                id = "fake-record-${nextId++}",
                categoryId = categoryId,
                type = categoryType(categoryId),
                amountMinor = amountMinor,
                note = note,
                occurredAt = occurredAt,
                createdAt = now,
                updatedAt = now,
            )
        records.value += record
        return record
    }

    override suspend fun update(
        id: String,
        categoryId: String,
        amountMinor: Long,
        note: String,
        occurredAt: Instant,
    ): LedgerRecord {
        val current =
            records.value.firstOrNull { it.id == id }
                ?: throw RecordRuleException(RecordRuleError.NOT_FOUND, "record not found")
        val updated =
            current.copy(
                categoryId = categoryId,
                type = categoryType(categoryId),
                amountMinor = amountMinor,
                note = note,
                occurredAt = occurredAt,
                updatedAt = clock.instant(),
            )
        records.value = records.value.map { if (it.id == id) updated else it }
        return updated
    }

    override suspend fun delete(id: String) {
        deleteFailure?.let { throw it }
        records.value = records.value.filterNot { it.id == id }
    }

    override suspend fun restore(record: LedgerRecord) {
        restoreFailure?.let { throw it }
        check(records.value.none { it.id == record.id }) { "Record ${record.id} already exists" }
        records.value = records.value + record
    }

    private companion object {
        val newestFirst: Comparator<LedgerRecord> =
            compareByDescending<LedgerRecord> { it.occurredAt }.thenByDescending { it.id }
    }
}

class FakeUserPreferencesRepository(
    initial: UserPreferences = UserPreferences(),
) : UserPreferencesRepository {
    val state = MutableStateFlow(initial)

    override val preferences: Flow<UserPreferences> = state

    override suspend fun current(): UserPreferences = state.value

    override suspend fun getMonthlyBudget(): Long? = state.value.monthlyBudgetMinor

    override suspend fun setMonthlyBudget(value: Long?) {
        state.value = state.value.copy(monthlyBudgetMinor = value)
    }

    override suspend fun setHideMoney(value: Boolean) {
        state.value = state.value.copy(hideMoney = value)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setDynamicColor(value: Boolean) {
        state.value = state.value.copy(dynamicColor = value)
    }

    override suspend fun setRecentSearches(searches: List<String>) {
        state.value = state.value.copy(recentSearches = searches.take(10))
    }

    override suspend fun setLastCategory(
        type: CategoryType,
        categoryId: String?,
    ) {
        state.value =
            if (type == CategoryType.EXPENSE) {
                state.value.copy(lastExpenseCategoryId = categoryId)
            } else {
                state.value.copy(lastIncomeCategoryId = categoryId)
            }
    }

    override suspend fun setMarkedRecordIds(ids: Set<String>) {
        state.value = state.value.copy(markedRecordIds = ids)
    }
}

fun ledgerCategory(
    id: String,
    type: CategoryType,
    builtinKey: String,
    iconKey: String = "other",
    sortOrder: Int = 0,
): LedgerCategory =
    LedgerCategory(
        id = id,
        type = type,
        iconKey = iconKey,
        sortOrder = sortOrder,
        isSystem = false,
        builtinKey = builtinKey,
        name = null,
        legacyUniqueName = builtinKey,
    )

fun ledgerRecord(
    id: String,
    categoryId: String,
    type: CategoryType,
    amountMinor: Long,
    occurredAt: String,
): LedgerRecord =
    LedgerRecord(
        id = id,
        categoryId = categoryId,
        type = type,
        amountMinor = amountMinor,
        note = "",
        occurredAt = Instant.parse(occurredAt),
    )
