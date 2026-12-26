package com.spendtide.app.screenshots

import com.spendtide.app.core.AmountInput
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.bills.BillsDayGroup
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import com.spendtide.app.ui.bills.BillsUiState
import com.spendtide.app.ui.detail.RecordDetailUiState
import com.spendtide.app.ui.editor.RecordEditorUiState
import com.spendtide.app.ui.search.SearchUiState
import com.spendtide.app.ui.settings.SettingsUiState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

internal class Stage3ScreenshotFixtures(
    private val english: Boolean,
) {
    private val allCategories: List<LedgerCategory> =
        DefaultCategories.entries.mapIndexed { index, entry ->
            LedgerCategory(
                id = categoryId(entry.builtinKey),
                type = entry.type,
                iconKey = entry.iconKey,
                sortOrder = index,
                isSystem = entry.isSystem,
                builtinKey = entry.builtinKey,
                name = null,
                legacyUniqueName = entry.builtinKey,
            )
        }
    private val categoriesById: Map<String, LedgerCategory> = allCategories.associateBy { it.id }
    private val expenseCategories: List<LedgerCategory> = allCategories.filter { it.type == CategoryType.EXPENSE }
    private val lunch =
        record(
            id = "lunch",
            builtinKey = "CanYin",
            amountMinor = 1_234,
            occurredAt = "2026-12-25T04:00:00Z",
            note = localized("午餐", "Lunch"),
        )
    private val dinner =
        record(
            id = "dinner",
            builtinKey = "CanYin",
            amountMinor = 2_000,
            occurredAt = "2026-12-24T12:00:00Z",
            note = localized("晚餐", "Dinner"),
        )
    private val salary =
        record(
            id = "salary",
            builtinKey = "XinZi",
            amountMinor = 100_000,
            occurredAt = "2026-12-25T00:30:00Z",
            note = localized("工资", "Salary"),
        )
    private val groceries =
        record(
            id = "groceries",
            builtinKey = "ShiCai",
            amountMinor = 3_560,
            occurredAt = "2026-12-24T18:00:00Z",
            note = localized("食材", "Groceries"),
        )
    private val bus =
        record(
            id = "bus",
            builtinKey = "JiaoTong",
            amountMinor = 600,
            occurredAt = "2026-12-24T08:00:00Z",
            note = localized("公交", "Bus"),
        )

    val billsState: BillsUiState =
        BillsUiState(
            selectedMonth = YearMonth.of(2026, 12),
            today = LocalDate.of(2026, 12, 25),
            monthIncomeMinor = 100_000,
            monthExpenseMinor = 7_394,
            todayIncomeMinor = 100_000,
            todayExpenseMinor = 1_234,
            budgetRemainingMinor = 142_606,
            categories = categoriesById,
            dayGroups =
                listOf(
                    BillsDayGroup(date = LocalDate.of(2026, 12, 25), records = listOf(lunch, salary)),
                    BillsDayGroup(date = LocalDate.of(2026, 12, 24), records = listOf(groceries, dinner, bus)),
                ),
            hideMoney = false,
            revealMoney = false,
            markedRecordIds = setOf(lunch.id),
            isLoading = false,
            zone = ZoneOffset.UTC,
        )

    val editorState: RecordEditorUiState =
        RecordEditorUiState(
            isEditing = false,
            isLoading = false,
            type = CategoryType.EXPENSE,
            amount = AmountInput("12.34"),
            selectedCategoryId = categoryId("CanYin"),
            categories = expenseCategories,
            occurredAt = Instant.parse("2026-12-25T12:30:00Z"),
            note = localized("午餐", "Lunch"),
            zone = ZoneOffset.UTC,
        )

    val detailState: RecordDetailUiState =
        RecordDetailUiState(
            record = lunch,
            category = categoriesById[lunch.categoryId],
            isLoading = false,
            zone = ZoneOffset.UTC,
        )

    val searchState: SearchUiState =
        SearchUiState(
            query = localized("餐饮", "Dining"),
            submittedQuery = localized("餐饮", "Dining"),
            results = listOf(lunch, dinner),
            categories = categoriesById,
            recentSearches = listOf(localized("餐饮", "Dining"), localized("午餐", "Lunch")),
            hideMoney = false,
            revealMoney = false,
            markedRecordIds = setOf(lunch.id),
            isLoading = false,
            isSearching = false,
            zone = ZoneOffset.UTC,
        )

    val settingsState: SettingsUiState =
        SettingsUiState(
            monthlyBudgetMinor = 150_000,
            hideMoney = false,
            revealMoney = false,
            isLoading = false,
        )

    private fun record(
        id: String,
        builtinKey: String,
        amountMinor: Long,
        occurredAt: String,
        note: String,
    ): LedgerRecord {
        val category = categoriesById.getValue(categoryId(builtinKey))
        return LedgerRecord(
            id = id,
            categoryId = category.id,
            type = category.type,
            amountMinor = amountMinor,
            note = note,
            occurredAt = Instant.parse(occurredAt),
        )
    }

    private fun categoryId(builtinKey: String): String = "screenshot-$builtinKey"

    private fun localized(
        zh: String,
        en: String,
    ): String = if (english) en else zh
}
