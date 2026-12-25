package com.spendtide.app.data.repository

import androidx.room.withTransaction
import com.spendtide.app.data.local.CategoryDao
import com.spendtide.app.data.local.CategoryEntity
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.toDomain
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryRuleError
import com.spendtide.app.domain.category.CategoryRuleException
import com.spendtide.app.domain.category.CategoryType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_SORT_ORDER = 1_000_000
private val SYSTEM_PROTECTED_KEYS = setOf("Other", "OtherIncome")

@Singleton
class RoomCategoryRepository
    @Inject
    constructor(
        private val database: SpendTideDatabase,
        private val categoryDao: CategoryDao,
        private val clock: Clock,
    ) : CategoryRepository {
        override fun observeAll(): Flow<List<LedgerCategory>> =
            categoryDao.observeAll().map { categories ->
                categories.map { it.toDomain() }
            }

        override suspend fun getAll(): List<LedgerCategory> = categoryDao.getAll().map { it.toDomain() }

        override suspend fun getById(id: String): LedgerCategory? = categoryDao.getById(id)?.toDomain()

        override suspend fun createCustom(
            name: String,
            type: CategoryType,
            iconKey: String,
        ): LedgerCategory =
            database.withTransaction {
                val normalizedName =
                    checkNotNull(CategoryNamePolicy.validatedName(name, allowNull = false))
                CategoryNamePolicy.validateIcon(iconKey)
                val categories = categoryDao.getAll()
                CategoryNamePolicy.requireNameAvailable(
                    id = null,
                    type = type,
                    name = normalizedName,
                    builtinKey = null,
                    categories = categories,
                )
                val nextSortOrder = (categories.maxOfOrNull { it.sortOrder } ?: -1) + 1
                if (nextSortOrder > MAX_SORT_ORDER) {
                    throw CategoryRuleException(
                        CategoryRuleError.SORT_ORDER_LIMIT,
                        "分类排序号超过上限",
                    )
                }
                val now = clock.instant().toEpochMilli()
                val entity =
                    CategoryEntity(
                        id = UUID.randomUUID().toString(),
                        builtinKey = null,
                        name = normalizedName,
                        legacyUniqueName = null,
                        iconKey = iconKey,
                        type = type.name,
                        sortOrder = nextSortOrder,
                        isSystem = false,
                        archivedAt = null,
                        createdAt = now,
                        updatedAt = now,
                    )
                categoryDao.insert(entity)
                entity.toDomain()
            }

        override suspend fun rename(
            id: String,
            name: String?,
        ): LedgerCategory =
            database.withTransaction {
                val current = categoryDao.requireCategory(id)
                val normalizedName =
                    CategoryNamePolicy.validatedName(name, allowNull = current.builtinKey != null)
                val categories = categoryDao.getAll()
                if (current.archivedAt == null) {
                    CategoryNamePolicy.requireNameAvailable(
                        id = current.id,
                        type = CategoryType.valueOf(current.type),
                        name = normalizedName,
                        builtinKey = current.builtinKey,
                        categories = categories,
                    )
                }
                val updated = current.copy(name = normalizedName, updatedAt = clock.instant().toEpochMilli())
                categoryDao.update(updated)
                updated.toDomain()
            }

        override suspend fun setIcon(
            id: String,
            iconKey: String,
        ): LedgerCategory =
            database.withTransaction {
                val current = categoryDao.requireCategory(id)
                CategoryNamePolicy.validateIcon(iconKey)
                val updated =
                    current.copy(
                        iconKey = iconKey,
                        updatedAt = clock.instant().toEpochMilli(),
                    )
                categoryDao.update(updated)
                updated.toDomain()
            }

        override suspend fun archive(id: String): LedgerCategory =
            database.withTransaction {
                val current = categoryDao.requireCategory(id)
                if (current.builtinKey in SYSTEM_PROTECTED_KEYS) {
                    throw CategoryRuleException(
                        CategoryRuleError.PROTECTED,
                        "系统保护分类不可归档",
                    )
                }
                if (current.archivedAt != null) {
                    return@withTransaction current.toDomain()
                }
                val now = clock.instant().toEpochMilli()
                val updated = current.copy(archivedAt = now, updatedAt = now)
                categoryDao.update(updated)
                updated.toDomain()
            }

        override suspend fun restore(id: String): LedgerCategory =
            database.withTransaction {
                val current = categoryDao.requireCategory(id)
                if (current.archivedAt == null) {
                    return@withTransaction current.toDomain()
                }
                val categories = categoryDao.getAll()
                CategoryNamePolicy.requireNameAvailable(
                    id = current.id,
                    type = CategoryType.valueOf(current.type),
                    name = current.name,
                    builtinKey = current.builtinKey,
                    categories = categories,
                )
                val nextSortOrder =
                    (
                        categories
                            .filter {
                                it.type == current.type &&
                                    it.archivedAt == null &&
                                    it.id != current.id
                            }.maxOfOrNull { it.sortOrder } ?: -1
                    ) + 1
                if (nextSortOrder > MAX_SORT_ORDER) {
                    throw CategoryRuleException(
                        CategoryRuleError.SORT_ORDER_LIMIT,
                        "分类排序号超过上限",
                    )
                }
                val now = clock.instant().toEpochMilli()
                val updated =
                    current.copy(
                        archivedAt = null,
                        sortOrder = nextSortOrder,
                        updatedAt = now,
                    )
                categoryDao.update(updated)
                updated.toDomain()
            }

        override suspend fun delete(id: String) {
            database.withTransaction {
                val current = categoryDao.requireCategory(id)
                if (current.builtinKey != null) {
                    throw CategoryRuleException(
                        CategoryRuleError.PROTECTED,
                        "内置分类不可永久删除",
                    )
                }
                if (categoryDao.countRecords(id) > 0) {
                    throw CategoryRuleException(
                        CategoryRuleError.IN_USE,
                        "分类仍被记录引用，只能归档",
                    )
                }
                categoryDao.delete(current)
            }
        }

        override suspend fun reorder(
            type: CategoryType,
            orderedIds: List<String>,
        ) {
            database.withTransaction {
                val active =
                    categoryDao
                        .getAll()
                        .filter { it.type == type.name && it.archivedAt == null }
                val activeIds = active.mapTo(mutableSetOf()) { it.id }
                if (orderedIds.size != activeIds.size || orderedIds.toSet() != activeIds) {
                    throw CategoryRuleException(
                        CategoryRuleError.INVALID_ORDER,
                        "排序列表必须精确覆盖该类型的未归档分类",
                    )
                }
                val categoriesById = active.associateBy { it.id }
                val now = clock.instant().toEpochMilli()
                orderedIds.forEachIndexed { index, id ->
                    val current = checkNotNull(categoriesById[id])
                    categoryDao.update(current.copy(sortOrder = index, updatedAt = now))
                }
            }
        }
    }

private suspend fun CategoryDao.requireCategory(id: String): CategoryEntity =
    getById(id)
        ?: throw CategoryRuleException(
            CategoryRuleError.NOT_FOUND,
            "分类不存在：$id",
        )
