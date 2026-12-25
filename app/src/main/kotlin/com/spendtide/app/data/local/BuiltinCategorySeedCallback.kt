package com.spendtide.app.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.spendtide.app.domain.category.BuiltinCategoryIds
import com.spendtide.app.domain.category.DefaultCategories

internal object BuiltinCategorySeedCallback : RoomDatabase.Callback() {
    private const val INSERT_SQL = """
        INSERT INTO `categories` (
            `id`, `builtin_key`, `name`, `legacy_unique_name`, `icon_key`,
            `type`, `sort_order`, `is_system`, `archived_at`, `created_at`, `updated_at`
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """

    override fun onCreate(db: SupportSQLiteDatabase) {
        val timestamp = System.currentTimeMillis()
        DefaultCategories.entries.forEachIndexed { index, entry ->
            db.execSQL(
                INSERT_SQL,
                arrayOf<Any?>(
                    BuiltinCategoryIds.forKey(entry.builtinKey),
                    entry.builtinKey,
                    null,
                    entry.builtinKey,
                    entry.iconKey,
                    entry.type.name,
                    index,
                    if (entry.isSystem) 1 else 0,
                    null,
                    timestamp,
                    timestamp,
                ),
            )
        }
    }
}
