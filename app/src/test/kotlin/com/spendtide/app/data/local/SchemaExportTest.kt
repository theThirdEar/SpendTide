package com.spendtide.app.data.local

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SchemaExportTest {
    @Test
    fun exportsRoomSchemaVersionOne() {
        val file =
            File(
                "schemas/com.spendtide.app.data.local.SpendTideDatabase/1.json",
            )
        assertTrue("Missing Room schema export: ${file.absolutePath}", file.isFile)

        val database =
            Json
                .parseToJsonElement(file.readText())
                .jsonObject
                .getValue("database")
                .jsonObject
        assertEquals(1, database.getValue("version").jsonPrimitive.int)
        val tables =
            database
                .getValue("entities")
                .jsonArray
                .map {
                    it.jsonObject
                        .getValue("tableName")
                        .jsonPrimitive.content
                }.toSet()
        assertEquals(setOf("categories", "records"), tables)
    }
}
