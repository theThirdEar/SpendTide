package com.spendtide.app.data.backup

import android.content.Context
import android.net.Uri
import com.spendtide.app.core.AppInfo
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.toDomain
import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.ExistingLedger
import com.spendtide.app.domain.backup.V1ExportDocument
import com.spendtide.app.domain.backup.V1ExportValidationException
import com.spendtide.app.domain.backup.V1ExportValidator
import com.spendtide.app.domain.preferences.BudgetPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private val BACKUP_FILE_TIME: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)
private val EXPORTED_AT_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT)

@Singleton
class ExportService
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: SpendTideDatabase,
        private val budgetPreferences: BudgetPreferences,
        private val clock: Clock,
        private val zoneId: ZoneId,
        private val appInfo: AppInfo,
    ) {
        fun suggestedFileName(): String = backupFileName(clock.instant())

        suspend fun exportTo(target: BackupExportTarget): ExportResult = exportTo(target, BackupLimits())

        internal suspend fun exportTo(
            target: BackupExportTarget,
            limits: BackupLimits,
        ): ExportResult =
            withContext(Dispatchers.IO) {
                export(target, limits)
            }

        suspend fun exportToUri(uri: Uri): ExportResult {
            val target = ContentResolverBackupExportTarget(context.contentResolver, uri)
            return exportTo(target)
        }

        private suspend fun export(
            target: BackupExportTarget,
            limits: BackupLimits,
        ): ExportResult =
            try {
                val now = clock.instant()
                val ledger = loadLedger()
                validateForExport(ledger)
                val exportedAt = OffsetDateTime.ofInstant(now, zoneId).format(EXPORTED_AT_FORMAT)
                val fileName = backupFileName(now)
                val bytes =
                    V1ExportDocument
                        .build(ledger, exportedAt, appInfo.versionName)
                        .toByteArray(Charsets.UTF_8)
                if (bytes.size > limits.maxFileBytes) {
                    throw ExportFailureException(
                        ExportFailureStage.VALIDATION,
                        "导出文件超过 v1 大小上限",
                    )
                }
                val tempFile = createExportTempFile(context.cacheDir)
                try {
                    writeExportTempFile(tempFile, bytes)
                    writeExportTarget(target, tempFile)
                    ExportResult.Success(
                        fileName = fileName,
                        categoryCount = ledger.categories.size,
                        recordCount = ledger.records.size,
                    )
                } finally {
                    tempFile.delete()
                }
            } catch (failure: ExportFailureException) {
                ExportResult.Failure(failure.stage, failure.message ?: "导出失败")
            }

        private fun validateForExport(ledger: ExistingLedger) {
            try {
                V1ExportValidator.validate(ledger, appInfo.versionName)
            } catch (error: V1ExportValidationException) {
                throw ExportFailureException(
                    ExportFailureStage.VALIDATION,
                    error.message ?: "导出数据不符合 v1 契约",
                    error,
                )
            }
        }

        private suspend fun loadLedger(): ExistingLedger =
            ExistingLedger(
                categories = database.categoryDao().getAll().map { it.toDomain() },
                records = database.recordDao().getAll().map { it.toDomain() },
                monthlyBudgetMinor = budgetPreferences.getMonthlyBudget(),
            )

        private fun backupFileName(instant: Instant): String =
            "spendtide-backup-${BACKUP_FILE_TIME.format(OffsetDateTime.ofInstant(instant, zoneId))}.json"
    }
