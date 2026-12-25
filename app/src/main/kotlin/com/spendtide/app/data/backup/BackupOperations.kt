package com.spendtide.app.data.backup

import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult

interface BackupOperations {
    fun suggestedExportFileName(): String

    suspend fun previewMine(documentId: String): ImportPreviewResult

    suspend fun previewSpendTide(documentId: String): ImportPreviewResult

    suspend fun confirm(
        preview: ImportPreview,
        budgetAction: BudgetAction,
    ): ImportResult

    suspend fun retryBudget(
        preview: ImportPreview,
        budgetAction: BudgetAction,
    ): BudgetApplyResult

    suspend fun export(documentId: String): ExportResult
}
