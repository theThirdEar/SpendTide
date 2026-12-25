package com.spendtide.app.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordQueryDao {
    @Query("SELECT * FROM records WHERE id = :id")
    fun observeById(id: String): Flow<RecordEntity?>

    @Query(
        "SELECT * FROM records WHERE occurred_at >= :startInclusive AND occurred_at < :endExclusive " +
            "ORDER BY occurred_at DESC, id DESC",
    )
    fun observeBetween(
        startInclusive: Long,
        endExclusive: Long,
    ): Flow<List<RecordEntity>>

    @Query(
        """
        SELECT * FROM records
        WHERE LOWER(note) LIKE :notePattern ESCAPE '\'
           OR category_id IN (:categoryIds)
        ORDER BY occurred_at DESC, id DESC
        """,
    )
    fun observeSearch(
        notePattern: String,
        categoryIds: List<String>,
    ): Flow<List<RecordEntity>>
}
