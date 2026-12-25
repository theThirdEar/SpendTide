package com.spendtide.app.smoke

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "smoke_records")
data class RoomSmokeRecord(
    @PrimaryKey val id: Long,
    val amountMinor: Long,
)

@Dao
interface RoomSmokeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(record: RoomSmokeRecord)

    @Query("SELECT * FROM smoke_records WHERE id = :id")
    fun find(id: Long): RoomSmokeRecord?
}

@Database(
    entities = [RoomSmokeRecord::class],
    version = 1,
    exportSchema = false,
)
abstract class RoomSmokeDatabase : RoomDatabase() {
    abstract fun smokeDao(): RoomSmokeDao
}
