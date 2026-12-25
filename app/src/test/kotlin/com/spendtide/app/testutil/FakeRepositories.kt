package com.spendtide.app.testutil

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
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

    override fun observeAll(): Flow<List<LedgerCategory>> = categories

    override suspend fun getAll(): List<LedgerCategory> = categories.value

    override suspend fun getById(id: String): LedgerCategory? = categories.value.firstOrNull { it.id == id }

    override suspend fun createCustom(
        name: String,
        type: CategoryType,
        iconKey: String,
    ): LedgerCategory = error("FakeCategoryRepository does not implement createCustom")

    override suspend fun rename(
        id: String,
        name: String?,
    ): LedgerCategory = error("FakeCategoryRepository does not implement rename")

    override suspend fun setIcon(
        id: String,
        iconKey: String,
    ): LedgerCategory = error("FakeCategoryRepository does not implement setIcon")

    override suspend fun archive(id: String): LedgerCategory {
        error("FakeCategoryRepository does not implement archive")
    }

    override suspend fun restore(id: String): LedgerCategory {
        error("FakeCategoryRepository does not implement restore")
    }

    override suspend fun delete(id: String) = error("FakeCategoryRepository does not implement delete")
}

class FakeRecordRepository(
    initial: List<LedgerRecord> = emptyList(),
    private val categoryType: (String) -> CategoryType = { CategoryType.EXPENSE },
    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-24T00:00:00Z"), ZoneOffset.UTC),
) : RecordRepository {
    private val records = MutableStateFlow(initial)
    private var nextId = 1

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
        records.value = records.value.filterNot { it.id == id }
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
