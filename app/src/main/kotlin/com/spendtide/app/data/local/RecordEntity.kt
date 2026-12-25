package com.spendtide.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "records",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["occurred_at"], name = "index_records_occurred_at"),
        Index(value = ["category_id"], name = "index_records_category_id"),
        Index(
            value = ["type", "occurred_at"],
            name = "index_records_type_occurred_at",
        ),
        Index(
            value = ["external_ref"],
            name = "index_records_external_ref",
            unique = true,
        ),
    ],
)
data class RecordEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
    val type: String,
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(defaultValue = "''")
    val note: String,
    @ColumnInfo(name = "occurred_at")
    val occurredAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "external_ref")
    val externalRef: String?,
)
