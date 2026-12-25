package com.spendtide.app.ui.components

import com.spendtide.app.core.Money
import com.spendtide.app.domain.category.CategoryType
import java.util.Locale

internal fun formatSignedAmount(
    amountMinor: Long,
    type: CategoryType,
    locale: Locale,
): String {
    val formatted = Money(amountMinor).format(locale)
    return if (type == CategoryType.INCOME) "+$formatted" else "\u2212$formatted"
}
