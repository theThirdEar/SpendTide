package com.spendtide.app.domain.backup

private const val BYTES_PER_MEBIBYTE = 1024 * 1024
private const val DEFAULT_MAX_FILE_MIB = 20
private const val DEFAULT_MAX_FILE_BYTES = DEFAULT_MAX_FILE_MIB * BYTES_PER_MEBIBYTE

enum class BackupFormat {
    MINE_LEGACY,
    SPENDTIDE_V1,
}

data class BackupLimits(
    val maxFileBytes: Int = DEFAULT_MAX_FILE_BYTES,
    val maxCategories: Int = 1_000,
    val maxRecords: Int = 200_000,
)

data class CategoryPreview(
    val sourceCount: Int,
    val newCategories: List<PlannedCategory>,
    val mergedCategories: List<MergedCategory>,
    val conflicts: List<CategoryConflict>,
    val illegalRows: List<RowIssue>,
)

data class RecordPreview(
    val sourceCount: Int,
    val importable: List<LedgerRecord>,
    val fileDuplicateCount: Int,
    val alreadyExistsCount: Int,
    val referenceConflictCount: Int,
    val illegalCount: Int,
    val illegalIssues: List<RowIssue>,
    val conflictIssues: List<RowIssue>,
)

enum class BudgetAction {
    USE_BACKUP,
    KEEP_LOCAL,
    SKIP,
    NONE,
}

data class BudgetPreview(
    val localBudgetMinor: Long?,
    val backupBudgetMinor: Long?,
    val defaultAction: BudgetAction,
    val availableActions: List<BudgetAction>,
    val effectiveBudgetMinor: Long?,
)

data class ImportPreview(
    val format: BackupFormat,
    val fileSha256: String,
    val mine: MineInfo?,
    val budget: BudgetPreview,
    val categories: CategoryPreview,
    val records: RecordPreview,
    val warnings: List<ImportWarning>,
    val canConfirm: Boolean,
)

enum class ImportFailureCode {
    FILE_TOO_LARGE,
    INVALID_UTF8,
    INVALID_JSON,
    INVALID_STRUCTURE,
    INVALID_FORMAT,
    UNSUPPORTED_FORMAT_VERSION,
    UNSUPPORTED_CURRENCY,
    INVALID_TOP_LEVEL_FIELD,
    EXCEEDS_LIMIT,
}

data class ImportFailure(
    val code: ImportFailureCode,
    val message: String,
)

sealed interface ImportPreviewResult {
    data class Ready(
        val preview: ImportPreview,
    ) : ImportPreviewResult

    data class Rejected(
        val failure: ImportFailure,
    ) : ImportPreviewResult
}
