package com.spendtide.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CategoryEntity::class, RecordEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class SpendTideDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao

    abstract fun recordDao(): RecordDao

    abstract fun recordQueryDao(): RecordQueryDao

    companion object {
        const val NAME = "spendtide.db"
    }
}
