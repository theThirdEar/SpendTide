package com.spendtide.app.domain.backup

enum class BudgetApplyStatus {
    APPLIED,
    SKIPPED,
    FAILED,
}

data class BudgetApplyResult(
    val status: BudgetApplyStatus,
    val errorMessage: String? = null,
)

data class ImportResult(
    val categoriesInserted: Int,
    val recordsInserted: Int,
    val budget: BudgetApplyResult,
)
