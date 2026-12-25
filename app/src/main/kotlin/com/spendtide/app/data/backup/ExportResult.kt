package com.spendtide.app.data.backup

enum class ExportFailureStage {
    VALIDATION,
    TEMP_FILE,
    TARGET_WRITE,
}

sealed interface ExportResult {
    data class Success(
        val fileName: String,
        val categoryCount: Int,
        val recordCount: Int,
    ) : ExportResult

    data class Failure(
        val stage: ExportFailureStage,
        val message: String,
    ) : ExportResult
}
