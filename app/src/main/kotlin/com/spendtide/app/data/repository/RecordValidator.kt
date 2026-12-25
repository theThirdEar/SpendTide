package com.spendtide.app.data.repository

import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
import com.spendtide.app.domain.record.RecordRules
import java.time.Instant

internal object RecordValidator {
    fun validate(
        amountMinor: Long,
        note: String,
        occurredAt: Instant,
    ) {
        validateAmount(amountMinor)
        validateNote(note)
        validateTime(occurredAt)
    }

    private fun validateAmount(amountMinor: Long) {
        if (!RecordRules.isValidAmount(amountMinor)) {
            throw RecordRuleException(
                RecordRuleError.INVALID_AMOUNT,
                "金额必须为 1-9999999999 分",
            )
        }
    }

    private fun validateNote(note: String) {
        if (!RecordRules.isValidNote(note)) {
            throw RecordRuleException(
                RecordRuleError.INVALID_NOTE,
                "备注最多 200 个字符",
            )
        }
    }

    private fun validateTime(occurredAt: Instant) {
        if (!RecordRules.isValidTime(occurredAt)) {
            throw RecordRuleException(
                RecordRuleError.INVALID_TIME,
                "发生时间超出支持范围",
            )
        }
    }
}
