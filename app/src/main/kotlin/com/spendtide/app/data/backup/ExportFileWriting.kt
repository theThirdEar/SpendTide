package com.spendtide.app.data.backup

import kotlinx.coroutines.CancellationException
import java.io.File

private const val TEMP_FILE_PREFIX = "spendtide-export-"
private const val TEMP_FILE_SUFFIX = ".json"

internal class ExportFailureException(
    val stage: ExportFailureStage,
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

internal fun createExportTempFile(cacheDir: File): File =
    runCatching {
        File.createTempFile(TEMP_FILE_PREFIX, TEMP_FILE_SUFFIX, cacheDir)
    }.getOrElse { error ->
        throwFailure(
            error,
            ExportFailureStage.TEMP_FILE,
            "无法创建导出临时文件",
        )
    }

internal fun writeExportTempFile(
    tempFile: File,
    bytes: ByteArray,
) {
    runCatching {
        tempFile.outputStream().use { it.write(bytes) }
    }.exceptionOrNull()?.let { error ->
        throwFailure(
            error,
            ExportFailureStage.TEMP_FILE,
            "无法写入导出临时文件",
        )
    }
}

internal fun writeExportTarget(
    target: BackupExportTarget,
    tempFile: File,
) {
    val failure = runCatching { writeTargetStream(target, tempFile) }.exceptionOrNull()
    if (failure != null) {
        runCatching { target.delete() }
        throwFailure(
            failure,
            ExportFailureStage.TARGET_WRITE,
            "无法写入导出目标文件",
        )
    }
}

private fun writeTargetStream(
    target: BackupExportTarget,
    tempFile: File,
) {
    val output = target.openOutputStream()
    var closed = false
    try {
        tempFile.inputStream().use { input -> input.copyTo(output) }
        output.flush()
        output.close()
        closed = true
    } finally {
        if (!closed) {
            runCatching { output.close() }
        }
    }
}

private fun throwFailure(
    error: Throwable,
    stage: ExportFailureStage,
    message: String,
): Nothing {
    if (error is CancellationException || error is Error) throw error
    throw ExportFailureException(stage, message, error)
}
