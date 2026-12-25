package com.spendtide.app.domain.category

enum class CategoryRuleError {
    NOT_FOUND,
    INVALID_NAME,
    NAME_CONFLICT,
    INVALID_ICON,
    PROTECTED,
    IN_USE,
    SORT_ORDER_LIMIT,
    INVALID_ORDER,
}

class CategoryRuleException(
    val rule: CategoryRuleError,
    message: String,
) : Exception(message)
