package com.spendtide.app.data.local

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomSchemaContractTest {
    private lateinit var database: SpendTideDatabase

    @Before
    fun setUp() {
        database = buildSeededTestDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun categoriesTableMatchesPlan() {
        val columns = readColumns("categories")

        assertEquals(
            setOf(
                "id",
                "builtin_key",
                "name",
                "legacy_unique_name",
                "icon_key",
                "type",
                "sort_order",
                "is_system",
                "archived_at",
                "created_at",
                "updated_at",
            ),
            columns.keys,
        )
        assertEquals("TEXT", columns.getValue("id").type)
        assertEquals("TEXT", columns.getValue("builtin_key").type)
        assertEquals("TEXT", columns.getValue("name").type)
        assertEquals("TEXT", columns.getValue("legacy_unique_name").type)
        assertEquals("TEXT", columns.getValue("icon_key").type)
        assertEquals("TEXT", columns.getValue("type").type)
        assertEquals("INTEGER", columns.getValue("sort_order").type)
        assertEquals("INTEGER", columns.getValue("is_system").type)
        assertEquals("INTEGER", columns.getValue("archived_at").type)
        assertEquals("INTEGER", columns.getValue("created_at").type)
        assertEquals("INTEGER", columns.getValue("updated_at").type)
        assertTrue(columns.getValue("id").primaryKey)
        assertTrue(columns.getValue("id").notNull)
        assertTrue(columns.getValue("icon_key").notNull)
        assertTrue(columns.getValue("type").notNull)
        assertTrue(columns.getValue("sort_order").notNull)
        assertTrue(columns.getValue("is_system").notNull)
        assertTrue(columns.getValue("created_at").notNull)
        assertTrue(columns.getValue("updated_at").notNull)
        assertNull(columns.getValue("builtin_key").defaultValue)
        assertNull(columns.getValue("archived_at").defaultValue)
    }

    @Test
    fun recordsTableMatchesPlan() {
        val columns = readColumns("records")

        assertEquals(
            setOf(
                "id",
                "category_id",
                "type",
                "amount_minor",
                "note",
                "occurred_at",
                "created_at",
                "updated_at",
                "external_ref",
            ),
            columns.keys,
        )
        assertEquals("TEXT", columns.getValue("id").type)
        assertEquals("TEXT", columns.getValue("category_id").type)
        assertEquals("TEXT", columns.getValue("type").type)
        assertEquals("INTEGER", columns.getValue("amount_minor").type)
        assertEquals("TEXT", columns.getValue("note").type)
        assertEquals("INTEGER", columns.getValue("occurred_at").type)
        assertEquals("INTEGER", columns.getValue("created_at").type)
        assertEquals("INTEGER", columns.getValue("updated_at").type)
        assertEquals("TEXT", columns.getValue("external_ref").type)
        assertTrue(columns.getValue("id").primaryKey)
        assertTrue(columns.getValue("category_id").notNull)
        assertTrue(columns.getValue("type").notNull)
        assertTrue(columns.getValue("amount_minor").notNull)
        assertTrue(columns.getValue("note").notNull)
        assertTrue(columns.getValue("occurred_at").notNull)
        assertTrue(columns.getValue("created_at").notNull)
        assertTrue(columns.getValue("updated_at").notNull)
        assertEquals("''", columns.getValue("note").defaultValue)
    }

    @Test
    fun indexesMatchPlan() {
        val categoryIndexes = readIndexes("categories")
        val recordIndexes = readIndexes("records")

        assertEquals(
            mapOf(
                listOf("builtin_key") to true,
                listOf("legacy_unique_name") to true,
                listOf("type", "archived_at", "sort_order") to false,
            ),
            categoryIndexes.values.associate { it.columns to it.unique },
        )
        assertEquals(
            mapOf(
                listOf("occurred_at") to false,
                listOf("category_id") to false,
                listOf("type", "occurred_at") to false,
                listOf("external_ref") to true,
            ),
            recordIndexes.values.associate { it.columns to it.unique },
        )
    }

    @Test
    fun recordCategoryForeignKeyUsesRestrict() {
        val foreignKeys = readForeignKeys("records")

        assertEquals(1, foreignKeys.size)
        val foreignKey = foreignKeys.single()
        assertEquals("categories", foreignKey.table)
        assertEquals("category_id", foreignKey.from)
        assertEquals("id", foreignKey.to)
        assertEquals("RESTRICT", foreignKey.onDelete)
    }

    private fun readColumns(tableName: String): Map<String, ColumnSpec> {
        val result = linkedMapOf<String, ColumnSpec>()
        database.openHelper.readableDatabase
            .query("PRAGMA table_info(`$tableName`)")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    result[cursor.string("name")] =
                        ColumnSpec(
                            type = cursor.string("type"),
                            notNull = cursor.int("notnull") == 1,
                            primaryKey = cursor.int("pk") == 1,
                            defaultValue = cursor.stringOrNull("dflt_value"),
                        )
                }
            }
        return result
    }

    private fun readIndexes(tableName: String): Map<String, IndexSpec> {
        val result = linkedMapOf<String, IndexSpec>()
        database.openHelper.readableDatabase
            .query("PRAGMA index_list(`$tableName`)")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.string("name")
                    if (name.startsWith("sqlite_autoindex")) {
                        continue
                    }
                    result[name] =
                        IndexSpec(
                            name = name,
                            unique = cursor.int("unique") == 1,
                            columns = readIndexColumns(name),
                        )
                }
            }
        return result
    }

    private fun readIndexColumns(indexName: String): List<String> {
        val columns = mutableListOf<String>()
        database.openHelper.readableDatabase
            .query("PRAGMA index_info(`$indexName`)")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    columns += cursor.string("name")
                }
            }
        return columns
    }

    private fun readForeignKeys(tableName: String): List<ForeignKeySpec> {
        val result = mutableListOf<ForeignKeySpec>()
        database.openHelper.readableDatabase
            .query("PRAGMA foreign_key_list(`$tableName`)")
            .use { cursor ->
                while (cursor.moveToNext()) {
                    result +=
                        ForeignKeySpec(
                            table = cursor.string("table"),
                            from = cursor.string("from"),
                            to = cursor.string("to"),
                            onDelete = cursor.string("on_delete"),
                        )
                }
            }
        return result
    }

    private fun Cursor.string(columnName: String): String = getString(getColumnIndexOrThrow(columnName))

    private fun Cursor.stringOrNull(columnName: String): String? {
        val index = getColumnIndexOrThrow(columnName)
        return if (isNull(index)) null else getString(index)
    }

    private fun Cursor.int(columnName: String): Int = getInt(getColumnIndexOrThrow(columnName))

    private data class ColumnSpec(
        val type: String,
        val notNull: Boolean,
        val primaryKey: Boolean,
        val defaultValue: String?,
    )

    private data class IndexSpec(
        val name: String,
        val unique: Boolean,
        val columns: List<String>,
    )

    private data class ForeignKeySpec(
        val table: String,
        val from: String,
        val to: String,
        val onDelete: String,
    )
}
