package com.spendtide.app.domain.backup

import kotlinx.serialization.json.JsonArray
import java.time.Instant

internal const val LEGACY_VERSION_CUTOFF = 60

internal data class MineHeader(
    val clientVersionCode: Int,
    val clientVersion: String,
    val deviceName: String,
    val backupDate: Long,
    val declaredRecordCount: Int,
)

internal data class ParsedMineCategory(
    val draft: CategoryDraft,
    val warning: ImportWarning?,
)

internal data class MineDocument(
    val categories: JsonArray,
    val expenses: JsonArray,
)

internal data class MineRecordParseContext(
    val clientVersionCode: Int,
    val fileSha: String,
    val lookup: CategoryLookup,
    val importedAt: Instant,
    val accountIds: MutableSet<Long>,
)

internal data class MineRecordOutcome(
    val candidates: List<IndexedRecord>,
    val illegalIssues: List<RowIssue>,
    val warnings: List<ImportWarning>,
)

internal sealed interface CategoryResolution {
    data class Resolved(
        val category: LedgerCategory,
    ) : CategoryResolution

    data object Fallback : CategoryResolution

    data object TypeMismatch : CategoryResolution
}
