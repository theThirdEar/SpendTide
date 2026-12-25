package com.spendtide.app.domain.record

enum class RecordRuleError {
    NOT_FOUND,
    CATEGORY_NOT_FOUND,
    INVALID_AMOUNT,
    INVALID_NOTE,
    INVALID_TIME,
}

class RecordRuleException(
    val rule: RecordRuleError,
    message: String,
) : Exception(message)
