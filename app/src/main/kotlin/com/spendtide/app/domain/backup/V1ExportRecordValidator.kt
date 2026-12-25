package com.spendtide.app.domain.backup

private const val MAX_NOTE_LENGTH = 200
private const val MAX_EXTERNAL_REF_LENGTH = 128

internal object V1ExportRecordValidator {
    fun validate(
        categories: List<LedgerCategory>,
        records: List<LedgerRecord>,
    ) {
        val categoriesById = categories.associateBy { it.id }
        val ids = mutableSetOf<String>()
        val externalRefs = mutableSetOf<String>()
        records.forEach { record ->
            validateRecord(record, categoriesById, ids, externalRefs)
        }
    }

    private fun validateRecord(
        record: LedgerRecord,
        categoriesById: Map<String, LedgerCategory>,
        ids: MutableSet<String>,
        externalRefs: MutableSet<String>,
    ) {
        if (normalizeUuid(record.id) != record.id) invalid("记录 ID 必须为规范 UUID")
        if (!ids.add(record.id)) invalid("记录 ID 重复")
        if (normalizeUuid(record.categoryId) != record.categoryId) {
            invalid("记录 categoryId 必须为规范 UUID")
        }
        val category = categoriesById[record.categoryId] ?: invalid("记录的 categoryId 找不到分类")
        if (record.type != category.type) invalid("记录类型与分类类型不一致")
        validateAmountAndNote(record)
        validateTime(record)
        record.externalRef?.let { validateExternalRef(it, externalRefs) }
    }

    private fun validateAmountAndNote(record: LedgerRecord) {
        if (record.amountMinor !in 1..MAX_AMOUNT_MINOR) invalid("记录金额超出 v1 限制（1-9999999999 分）")
        if (codePointLength(record.note) > MAX_NOTE_LENGTH) {
            invalid("记录备注超出 v1 限制（最多 200 字符）")
        }
    }

    private fun validateTime(record: LedgerRecord) {
        val createdAt = record.createdAt ?: invalid("记录 createdAt 缺失")
        val updatedAt = record.updatedAt ?: invalid("记录 updatedAt 缺失")
        if (
            record.occurredAt !in MIN_RECORD_INSTANT..MAX_RECORD_INSTANT ||
            createdAt !in MIN_RECORD_INSTANT..MAX_RECORD_INSTANT ||
            updatedAt !in MIN_RECORD_INSTANT..MAX_RECORD_INSTANT
        ) {
            invalid("记录时间超出 v1 限制")
        }
    }

    private fun validateExternalRef(
        externalRef: String,
        externalRefs: MutableSet<String>,
    ) {
        if (externalRef != externalRef.trim()) {
            invalid("记录 externalRef 不能带首尾空白")
        }
        if (codePointLength(externalRef) !in 1..MAX_EXTERNAL_REF_LENGTH) {
            invalid("记录 externalRef 超出 v1 限制（1-128 字符）")
        }
        if (!externalRefs.add(externalRef)) invalid("记录 externalRef 重复")
    }

    private fun invalid(message: String): Nothing = throw V1ExportValidationException(message)
}
