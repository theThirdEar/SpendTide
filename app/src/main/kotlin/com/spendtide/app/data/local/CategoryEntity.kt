package com.spendtide.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [
        Index(
            value = ["builtin_key"],
            name = "index_categories_builtin_key",
            unique = true,
        ),
        Index(
            value = ["legacy_unique_name"],
            name = "index_categories_legacy_unique_name",
            unique = true,
        ),
        Index(
            value = ["type", "archived_at", "sort_order"],
            name = "index_categories_type_archived_at_sort_order",
        ),
    ],
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "builtin_key")
    val builtinKey: String?,
    val name: String?,
    @ColumnInfo(name = "legacy_unique_name")
    val legacyUniqueName: String?,
    @ColumnInfo(name = "icon_key")
    val iconKey: String,
    val type: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_system")
    val isSystem: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
