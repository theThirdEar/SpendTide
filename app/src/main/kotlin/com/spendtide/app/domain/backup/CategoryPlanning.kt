package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import java.time.Instant
import java.util.UUID

private const val REASON_NAME_DUPLICATE = "分类名称与现有或内置分类重复"
private const val REASON_TYPE_MISMATCH = "分类类型与已匹配分类不一致"
private const val REASON_IDENTITY_CONFLICT = "分类身份与已匹配分类不一致"
private const val REASON_DUPLICATE_ID = "同一分类 ID 内容不一致"

internal data class CategoryDraft(
    val sourceIndex: Int,
    val sourceId: String?,
    val builtinKey: String?,
    val name: String?,
    val legacyUniqueName: String?,
    val iconKey: String,
    val type: CategoryType,
    val sortOrder: Int?,
    val archivedAt: Instant?,
    val compareArchivedAt: Boolean,
    val allowBuiltinNameMatch: Boolean,
    val requiresUniqueLegacyName: Boolean,
)

internal data class CategoryParseResult(
    val sourceCount: Int,
    val drafts: List<CategoryDraft>,
    val illegalRows: List<RowIssue>,
    val illegalSourceIds: Set<String>,
    val warnings: List<ImportWarning>,
)

internal data class CategoryPlanResult(
    val preview: CategoryPreview,
    val resolvedBySourceId: Map<String, LedgerCategory>,
    val resolvedByIndex: Map<Int, LedgerCategory>,
    val blockedSourceIds: Set<String>,
    val allCategories: List<LedgerCategory>,
    val warnings: List<ImportWarning>,
)

private data class DuplicatePreprocessResult(
    val kept: List<CategoryDraft>,
    val conflicts: List<CategoryConflict>,
    val warnings: List<ImportWarning>,
    val blockedSourceIds: Set<String>,
)

internal object CategoryPlanner {
    private sealed interface Classification {
        data object New : Classification

        data class Conflict(
            val kind: CategoryConflictKind,
            val reason: String,
        ) : Classification

        data class Merge(
            val candidate: LedgerCategory,
        ) : Classification
    }

    fun plan(
        parse: CategoryParseResult,
        existing: List<LedgerCategory>,
    ): CategoryPlanResult {
        val preprocessed = removeFileDuplicates(parse.drafts)
        val pool = existing.toMutableList()
        val newCategories = mutableListOf<PlannedCategory>()
        val mergedCategories = mutableListOf<MergedCategory>()
        val conflicts = preprocessed.conflicts.toMutableList()
        val blocked = (parse.illegalSourceIds + preprocessed.blockedSourceIds).toMutableSet()
        val resolvedById = mutableMapOf<String, LedgerCategory>()
        val resolvedByIndex = mutableMapOf<Int, LedgerCategory>()
        for (draft in preprocessed.kept) {
            when (val classification = classify(draft, pool)) {
                is Classification.Conflict -> {
                    conflicts += draft.conflict(classification.kind, classification.reason)
                    blocked.addAll(listOfNotNull(draft.sourceId))
                }

                Classification.New -> {
                    val created = createCategory(draft, pool)
                    newCategories += created.first
                    pool += created.second
                    draft.sourceId?.let { resolvedById[it] = created.second }
                    resolvedByIndex[draft.sourceIndex] = created.second
                }

                is Classification.Merge -> {
                    mergedCategories +=
                        MergedCategory(
                            sourceIndex = draft.sourceIndex,
                            existing = classification.candidate,
                            differences = differences(draft, classification.candidate),
                        )
                    draft.sourceId?.let { resolvedById[it] = classification.candidate }
                    resolvedByIndex[draft.sourceIndex] = classification.candidate
                }
            }
        }
        return CategoryPlanResult(
            preview =
                CategoryPreview(
                    sourceCount = parse.sourceCount,
                    newCategories = newCategories,
                    mergedCategories = mergedCategories,
                    conflicts = conflicts,
                    illegalRows = parse.illegalRows,
                ),
            resolvedBySourceId = resolvedById,
            resolvedByIndex = resolvedByIndex,
            blockedSourceIds = blocked,
            allCategories = pool.toList(),
            warnings = parse.warnings + preprocessed.warnings,
        )
    }

    private fun removeFileDuplicates(drafts: List<CategoryDraft>): DuplicatePreprocessResult {
        val withIds = drafts.filter { it.sourceId != null }
        val withoutIds = drafts.filter { it.sourceId == null }
        val conflicts = mutableListOf<CategoryConflict>()
        val warnings = mutableListOf<ImportWarning>()
        val blocked = mutableSetOf<String>()
        val kept = mutableListOf<CategoryDraft>()

        withIds.groupBy { requireNotNull(it.sourceId) }.forEach { (sourceId, group) ->
            if (group.size == 1) {
                kept += group.single()
                return@forEach
            }
            val first = group.first()
            if (group.all { it.hasSameContentAs(first) }) {
                kept += first
                group.drop(1).forEach { duplicate ->
                    warnings +=
                        ImportWarning(
                            kind = WarningKind.DUPLICATE_CATEGORY_ROW,
                            rowIndex = duplicate.sourceIndex,
                            message = "分类 $sourceId 的内容重复，已合并",
                        )
                }
            } else {
                blocked += sourceId
                group.forEach { draft ->
                    conflicts +=
                        draft.conflict(CategoryConflictKind.DUPLICATE_ID_CONTENT, REASON_DUPLICATE_ID)
                }
            }
        }

        kept += withoutIds
        val afterIds = kept.sortedBy { it.sourceIndex }.toMutableList()
        val legacyGroups =
            afterIds
                .filter { it.requiresUniqueLegacyName && it.legacyUniqueName != null }
                .groupBy { requireNotNull(it.legacyUniqueName) }
        legacyGroups.forEach { (legacyName, group) ->
            if (group.size <= 1) return@forEach
            val indexes = group.mapTo(mutableSetOf()) { it.sourceIndex }
            afterIds.removeAll { it.sourceIndex in indexes }
            val legacyReason = "legacyUniqueName 在文件内重复：$legacyName"
            group.forEach { draft ->
                draft.sourceId?.let { blocked += it }
                conflicts +=
                    draft.conflict(
                        CategoryConflictKind.LEGACY_UNIQUE_NAME_DUPLICATE,
                        legacyReason,
                        legacyName,
                    )
            }
        }

        return DuplicatePreprocessResult(
            kept = afterIds.sortedBy { it.sourceIndex },
            conflicts = conflicts,
            warnings = warnings,
            blockedSourceIds = blocked,
        )
    }

    private fun CategoryDraft.hasSameContentAs(other: CategoryDraft): Boolean =
        builtinKey == other.builtinKey &&
            name == other.name &&
            legacyUniqueName == other.legacyUniqueName &&
            iconKey == other.iconKey &&
            type == other.type &&
            sortOrder == other.sortOrder &&
            (!compareArchivedAt || archivedAt == other.archivedAt)

    private fun findMatch(
        draft: CategoryDraft,
        pool: List<LedgerCategory>,
    ): LedgerCategory? =
        draft.sourceId?.let { sourceId -> pool.firstOrNull { it.id == sourceId } }
            ?: draft.builtinKey?.let { key -> pool.firstOrNull { it.builtinKey == key } }
            ?: draft.legacyUniqueName?.let { key ->
                pool.firstOrNull { it.legacyUniqueName == key }
            }
            ?: findByName(draft, pool)

    private fun classify(
        draft: CategoryDraft,
        pool: List<LedgerCategory>,
    ): Classification {
        val candidate = findMatch(draft, pool)
        return when {
            candidate == null -> {
                if (hasNameCollision(draft, pool)) {
                    Classification.Conflict(
                        CategoryConflictKind.NAME_DUPLICATE,
                        REASON_NAME_DUPLICATE,
                    )
                } else {
                    Classification.New
                }
            }

            candidate.type != draft.type -> {
                Classification.Conflict(
                    CategoryConflictKind.TYPE_MISMATCH,
                    REASON_TYPE_MISMATCH,
                )
            }

            draft.builtinKey != null && candidate.builtinKey != draft.builtinKey -> {
                Classification.Conflict(
                    CategoryConflictKind.IDENTITY_CONFLICT,
                    REASON_IDENTITY_CONFLICT,
                )
            }

            else -> {
                Classification.Merge(candidate)
            }
        }
    }

    private fun findByName(
        draft: CategoryDraft,
        pool: List<LedgerCategory>,
    ): LedgerCategory? {
        if (draft.name == null || draft.builtinKey != null) return null
        val target = normalizeName(draft.name)
        return pool
            .asSequence()
            .filter { it.type == draft.type }
            .filter { draft.allowBuiltinNameMatch || it.builtinKey == null }
            .filter { target in visibleNames(it) }
            .minWithOrNull(compareBy<LedgerCategory> { it.sortOrder }.thenBy { it.id })
    }

    private fun hasNameCollision(
        draft: CategoryDraft,
        pool: List<LedgerCategory>,
    ): Boolean {
        if (draft.name == null || draft.archivedAt != null) return false
        val target = normalizeName(draft.name)
        return pool.any { candidate ->
            candidate.type == draft.type &&
                candidate.archivedAt == null &&
                target in visibleNames(candidate)
        }
    }

    private fun createCategory(
        draft: CategoryDraft,
        pool: List<LedgerCategory>,
    ): Pair<PlannedCategory, LedgerCategory> {
        val id = draft.sourceId ?: UUID.randomUUID().toString()
        val sortOrder = draft.sortOrder ?: ((pool.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        val isSystem = draft.builtinKey?.let { DefaultCategories.byKey[it]?.isSystem } ?: false
        val planned =
            PlannedCategory(
                sourceIndex = draft.sourceIndex,
                id = id,
                builtinKey = draft.builtinKey,
                name = draft.name,
                legacyUniqueName = draft.legacyUniqueName,
                iconKey = draft.iconKey,
                type = draft.type,
                sortOrder = sortOrder,
                archivedAt = draft.archivedAt,
                isSystem = isSystem,
            )
        val ledgerCategory =
            LedgerCategory(
                id = id,
                type = draft.type,
                iconKey = draft.iconKey,
                sortOrder = sortOrder,
                isSystem = isSystem,
                builtinKey = draft.builtinKey,
                name = draft.name,
                legacyUniqueName = draft.legacyUniqueName,
                archivedAt = draft.archivedAt,
            )
        return planned to ledgerCategory
    }

    private fun differences(
        draft: CategoryDraft,
        existing: LedgerCategory,
    ): List<CategoryDifference> {
        val result = mutableListOf<CategoryDifference>()
        if (draft.name != existing.name) {
            result += CategoryDifference(CategoryField.NAME, existing.name, draft.name)
        }
        if (draft.iconKey != existing.iconKey) {
            result += CategoryDifference(CategoryField.ICON_KEY, existing.iconKey, draft.iconKey)
        }
        if (draft.sortOrder != null && draft.sortOrder != existing.sortOrder) {
            result +=
                CategoryDifference(
                    CategoryField.SORT_ORDER,
                    existing.sortOrder.toString(),
                    draft.sortOrder.toString(),
                )
        }
        if (draft.compareArchivedAt && draft.archivedAt != existing.archivedAt) {
            result +=
                CategoryDifference(
                    CategoryField.ARCHIVED_AT,
                    existing.archivedAt?.toString(),
                    draft.archivedAt?.toString(),
                )
        }
        if (draft.legacyUniqueName != null && draft.legacyUniqueName != existing.legacyUniqueName) {
            result +=
                CategoryDifference(
                    CategoryField.LEGACY_UNIQUE_NAME,
                    existing.legacyUniqueName,
                    draft.legacyUniqueName,
                )
        }
        return result
    }

    private fun CategoryDraft.conflict(
        kind: CategoryConflictKind,
        reason: String,
        detail: String? = null,
    ): CategoryConflict =
        CategoryConflict(
            sourceIndex = sourceIndex,
            sourceId = sourceId,
            reason = reason,
            kind = kind,
            detail = detail,
        )
}

private fun visibleNames(category: LedgerCategory): Set<String> {
    val names = mutableSetOf<String>()
    category.name?.let { names += normalizeName(it) }
    category.builtinKey?.let { key ->
        DefaultCategories.byKey[key]?.let { builtin ->
            names += normalizeName(builtin.zhName)
            names += normalizeName(builtin.englishName)
        }
    }
    return names
}
