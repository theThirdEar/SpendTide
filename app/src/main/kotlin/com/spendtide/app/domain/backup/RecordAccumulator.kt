package com.spendtide.app.domain.backup

internal class RecordAccumulator(
    existing: List<LedgerRecord>,
    private val illegalIssues: List<RowIssue>,
    private val sourceCount: Int,
) {
    private val existingById: Map<String, LedgerRecord> = existing.associateBy { it.id }
    private val existingByRef: Map<String, LedgerRecord> =
        buildMap {
            existing.forEach { record ->
                record.externalRef?.let { ref -> put(ref, record) }
            }
        }
    private var fileDuplicateCount = 0
    private var alreadyExistsCount = 0
    private var referenceConflictCount = 0
    private val importable = mutableListOf<IndexedRecord>()
    private val conflictIssues = mutableListOf<RowIssue>()

    fun accept(group: IndexedRecordGroup) {
        if (group.rows.size == 1) {
            evaluate(group.rows.single())
            return
        }
        val first = group.rows.first()
        if (group.rows.all { sameBusinessContent(it.record, first.record) }) {
            fileDuplicateCount += group.rows.size - 1
            evaluate(first)
            return
        }
        referenceConflictCount += group.rows.size
        group.rows.forEach { row ->
            conflictIssues += RowIssue(row.sourceIndex, "文件内重复引用但业务内容不一致")
        }
    }

    private fun evaluate(row: IndexedRecord) {
        val matching =
            buildList<LedgerRecord> {
                existingById[row.record.id]?.let(::add)
                row.record.externalRef?.let { ref ->
                    existingByRef[ref]?.let(::add)
                }
            }.distinctBy { it.id }
        when {
            matching.isEmpty() -> {
                importable += row
            }

            matching.all { sameBusinessContent(it, row.record) } -> {
                alreadyExistsCount++
            }

            else -> {
                referenceConflictCount++
                conflictIssues += RowIssue(row.sourceIndex, "库内已有记录内容不一致")
            }
        }
    }

    fun build(): RecordPreview =
        RecordPreview(
            sourceCount = sourceCount,
            importable = importable.sortedBy { it.sourceIndex }.map { it.record },
            fileDuplicateCount = fileDuplicateCount,
            alreadyExistsCount = alreadyExistsCount,
            referenceConflictCount = referenceConflictCount,
            illegalCount = illegalIssues.size,
            illegalIssues = illegalIssues,
            conflictIssues = conflictIssues,
        )
}

internal fun sameBusinessContent(
    left: LedgerRecord,
    right: LedgerRecord,
): Boolean =
    left.categoryId == right.categoryId &&
        left.type == right.type &&
        left.amountMinor == right.amountMinor &&
        left.note == right.note &&
        left.occurredAt == right.occurredAt
