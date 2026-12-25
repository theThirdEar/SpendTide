package com.spendtide.app.domain.backup

internal object RecordPlanning {
    fun plan(
        candidates: List<IndexedRecord>,
        existing: List<LedgerRecord>,
        illegalIssues: List<RowIssue>,
        sourceCount: Int,
    ): RecordPreview {
        val accumulator = RecordAccumulator(existing, illegalIssues, sourceCount)
        duplicateGroups(candidates).forEach(accumulator::accept)
        return accumulator.build()
    }

    private fun duplicateGroups(candidates: List<IndexedRecord>): List<IndexedRecordGroup> {
        if (candidates.isEmpty()) return emptyList()
        val parent = IntArray(candidates.size) { it }

        fun find(index: Int): Int {
            var current = index
            while (parent[current] != current) {
                parent[current] = parent[parent[current]]
                current = parent[current]
            }
            return current
        }

        fun union(
            left: Int,
            right: Int,
        ) {
            val leftRoot = find(left)
            val rightRoot = find(right)
            if (leftRoot != rightRoot) parent[rightRoot] = leftRoot
        }

        val firstById = mutableMapOf<String, Int>()
        val firstByRef = mutableMapOf<String, Int>()
        candidates.forEachIndexed { index, row ->
            firstById.put(row.record.id, index)?.let { union(index, it) }
            row.record.externalRef?.let { ref ->
                firstByRef.put(ref, index)?.let { union(index, it) }
            }
        }

        return candidates.indices
            .groupBy { find(it) }
            .values
            .map { indexes ->
                IndexedRecordGroup(indexes.sorted().map { candidates[it] })
            }.sortedBy { it.rows.first().sourceIndex }
    }
}
