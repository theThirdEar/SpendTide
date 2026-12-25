package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import java.time.Instant

internal data class IndexedRecord(
    val sourceIndex: Int,
    val record: LedgerRecord,
)

internal data class IndexedRecordGroup(
    val rows: List<IndexedRecord>,
)

data class LedgerCategory(
    val id: String,
    val type: CategoryType,
    val iconKey: String,
    val sortOrder: Int,
    val isSystem: Boolean,
    val builtinKey: String? = null,
    val name: String? = null,
    val legacyUniqueName: String? = null,
    val archivedAt: Instant? = null,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
)

data class LedgerRecord(
    val id: String,
    val categoryId: String,
    val type: CategoryType,
    val amountMinor: Long,
    val note: String,
    val occurredAt: Instant,
    val createdAt: Instant? = null,
    val updatedAt: Instant? = null,
    val externalRef: String? = null,
)

data class ExistingLedger(
    val categories: List<LedgerCategory> = emptyList(),
    val records: List<LedgerRecord> = emptyList(),
    val monthlyBudgetMinor: Long? = null,
)

data class PlannedCategory(
    val sourceIndex: Int,
    val id: String,
    val builtinKey: String?,
    val name: String?,
    val legacyUniqueName: String?,
    val iconKey: String,
    val type: CategoryType,
    val sortOrder: Int,
    val archivedAt: Instant?,
    val isSystem: Boolean,
)

enum class CategoryField {
    NAME,
    ICON_KEY,
    SORT_ORDER,
    ARCHIVED_AT,
    LEGACY_UNIQUE_NAME,
}

data class CategoryDifference(
    val field: CategoryField,
    val existingValue: String?,
    val importedValue: String?,
)

data class MergedCategory(
    val sourceIndex: Int,
    val existing: LedgerCategory,
    val differences: List<CategoryDifference>,
)

data class CategoryConflict(
    val sourceIndex: Int?,
    val sourceId: String?,
    val reason: String,
    val kind: CategoryConflictKind = CategoryConflictKind.OTHER,
    val detail: String? = null,
)

enum class CategoryConflictKind {
    NAME_DUPLICATE,
    TYPE_MISMATCH,
    IDENTITY_CONFLICT,
    DUPLICATE_ID_CONTENT,
    LEGACY_UNIQUE_NAME_DUPLICATE,
    OTHER,
}

data class RowIssue(
    val rowIndex: Int,
    val reason: String,
)

enum class WarningKind {
    UNKNOWN_ICON,
    NOTE_TRUNCATED,
    MULTIPLE_ACCOUNT_IDS,
    UNRESOLVED_CATEGORY,
    DUPLICATE_CATEGORY_ROW,
}

data class ImportWarning(
    val kind: WarningKind,
    val rowIndex: Int?,
    val message: String,
)

data class MineInfo(
    val clientVersionCode: Int,
    val clientVersion: String,
    val deviceName: String,
    val backupDate: Long,
    val declaredRecordCount: Int,
    val accountIds: Set<Long>,
)
