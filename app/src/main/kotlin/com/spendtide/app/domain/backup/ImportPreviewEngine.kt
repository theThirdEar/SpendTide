package com.spendtide.app.domain.backup

import java.io.IOException
import java.io.InputStream
import java.time.Instant

object ImportPreviewEngine {
    fun previewSpendTide(
        bytes: ByteArray,
        existing: ExistingLedger = ExistingLedger(),
        limits: BackupLimits = BackupLimits(),
    ): ImportPreviewResult =
        runImport {
            SpendTideV1Previewer.preview(bytes, existing, limits)
        }

    fun previewSpendTide(
        input: InputStream,
        existing: ExistingLedger = ExistingLedger(),
        limits: BackupLimits = BackupLimits(),
    ): ImportPreviewResult =
        try {
            val bytes = readLimitedBytes(input, limits)
            if (bytes == null) {
                fileTooLarge()
            } else {
                previewSpendTide(bytes, existing, limits)
            }
        } catch (_: IOException) {
            readFailure()
        }

    fun previewMine(
        bytes: ByteArray,
        existing: ExistingLedger = ExistingLedger(),
        limits: BackupLimits = BackupLimits(),
        importedAt: Instant = Instant.now(),
    ): ImportPreviewResult =
        runImport {
            MineBackupPreviewer.preview(bytes, existing, limits, importedAt)
        }

    fun previewMine(
        input: InputStream,
        existing: ExistingLedger = ExistingLedger(),
        limits: BackupLimits = BackupLimits(),
        importedAt: Instant = Instant.now(),
    ): ImportPreviewResult =
        try {
            val bytes = readLimitedBytes(input, limits)
            if (bytes == null) {
                fileTooLarge()
            } else {
                previewMine(bytes, existing, limits, importedAt)
            }
        } catch (_: IOException) {
            readFailure()
        }

    private fun runImport(block: () -> ImportPreview): ImportPreviewResult =
        try {
            ImportPreviewResult.Ready(block())
        } catch (error: ImportRejectedException) {
            ImportPreviewResult.Rejected(
                ImportFailure(error.code, error.message.orEmpty()),
            )
        }

    private fun fileTooLarge(): ImportPreviewResult =
        ImportPreviewResult.Rejected(
            ImportFailure(ImportFailureCode.FILE_TOO_LARGE, "备份文件超过大小上限"),
        )

    private fun readFailure(): ImportPreviewResult =
        ImportPreviewResult.Rejected(
            ImportFailure(ImportFailureCode.INVALID_STRUCTURE, "读取备份失败"),
        )
}
