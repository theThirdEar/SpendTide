package com.spendtide.app.data.backup

import android.content.Context
import android.net.Uri
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContentResolverBackupOperations
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val importService: ImportService,
        private val exportService: ExportService,
    ) : BackupOperations {
        override fun suggestedExportFileName(): String = exportService.suggestedFileName()

        override suspend fun previewMine(documentId: String): ImportPreviewResult =
            withInput(documentId) { input -> importService.previewMine(input) }

        override suspend fun previewSpendTide(documentId: String): ImportPreviewResult =
            withInput(documentId) { input -> importService.previewSpendTide(input) }

        override suspend fun confirm(
            preview: ImportPreview,
            budgetAction: BudgetAction,
        ): ImportResult = importService.confirm(preview, budgetAction)

        override suspend fun retryBudget(
            preview: ImportPreview,
            budgetAction: BudgetAction,
        ): BudgetApplyResult = importService.retryBudget(preview, budgetAction)

        override suspend fun export(documentId: String): ExportResult = exportService.exportToUri(Uri.parse(documentId))

        private suspend fun <T> withInput(
            documentId: String,
            block: suspend (InputStream) -> T,
        ): T {
            val input =
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(Uri.parse(documentId))
                } ?: throw IOException("无法读取选择的备份文件")
            return input.use { stream -> block(stream) }
        }
    }
