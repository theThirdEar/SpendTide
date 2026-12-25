package com.spendtide.app.domain.category

import com.spendtide.app.domain.backup.LedgerCategory
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAll(): Flow<List<LedgerCategory>>

    suspend fun getAll(): List<LedgerCategory>

    suspend fun getById(id: String): LedgerCategory?

    suspend fun createCustom(
        name: String,
        type: CategoryType,
        iconKey: String,
    ): LedgerCategory

    suspend fun rename(
        id: String,
        name: String?,
    ): LedgerCategory

    suspend fun setIcon(
        id: String,
        iconKey: String,
    ): LedgerCategory

    suspend fun archive(id: String): LedgerCategory

    suspend fun restore(id: String): LedgerCategory

    suspend fun delete(id: String)

    suspend fun reorder(
        type: CategoryType,
        orderedIds: List<String>,
    )
}
