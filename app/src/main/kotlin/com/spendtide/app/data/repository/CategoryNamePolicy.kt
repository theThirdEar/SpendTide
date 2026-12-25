package com.spendtide.app.data.repository

import com.spendtide.app.data.local.CategoryEntity
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import java.util.Locale

private const val MAX_CATEGORY_NAME_CODE_POINTS = 20

internal object CategoryNamePolicy {
    fun validatedName(
        rawName: String?,
        allowNull: Boolean,
    ): String? {
        if (rawName == null) {
            if (allowNull) return null
            throw CategoryRuleException(
                CategoryRuleError.INVALID_NAME,
                "自定义分类必须提供名称",
            )
        }
        val trimmed = rawName.trim()
        if (trimmed.isEmpty() || trimmed.codePointCount(0, trimmed.length) > MAX_CATEGORY_NAME_CODE_POINTS) {
            throw CategoryRuleException(
                CategoryRuleError.INVALID_NAME,
                "分类名称必须为 1-20 个字符",
            )
        }
        return trimmed
    }

    fun validateIcon(iconKey: String) {
        if (iconKey !in DefaultCategories.knownIconKeys) {
            throw CategoryRuleException(
                CategoryRuleError.INVALID_ICON,
                "未知分类图标：$iconKey",
            )
        }
    }

    fun requireNameAvailable(
        id: String?,
        type: CategoryType,
        name: String?,
        builtinKey: String?,
        categories: List<CategoryEntity>,
    ) {
        val candidateNames = visibleNames(name, builtinKey)
        val conflict =
            categories.any { other ->
                other.id != id &&
                    other.type == type.name &&
                    other.archivedAt == null &&
                    visibleNames(other.name, other.builtinKey).any { it in candidateNames }
            }
        if (conflict) {
            throw CategoryRuleException(
                CategoryRuleError.NAME_CONFLICT,
                "同类型未归档分类名称重复",
            )
        }
    }

    private fun visibleNames(
        name: String?,
        builtinKey: String?,
    ): Set<String> =
        buildSet {
            name?.let { add(normalizeName(it)) }
            builtinKey?.let { key ->
                DefaultCategories.byKey[key]?.let { builtin ->
                    add(normalizeName(builtin.zhName))
                    add(normalizeName(builtin.englishName))
                }
            }
        }

    private fun normalizeName(value: String): String = value.trim().lowercase(Locale.ROOT)
}
