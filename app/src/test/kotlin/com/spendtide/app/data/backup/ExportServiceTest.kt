package com.spendtide.app.data.backup

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.spendtide.app.contract.MineRecordOptions
import com.spendtide.app.contract.mineBackupJson
import com.spendtide.app.contract.mineRecordJson
import com.spendtide.app.contract.ready
import com.spendtide.app.core.AppInfo
import com.spendtide.app.data.local.RecordEntity
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.buildSeededTestDatabase
import com.spendtide.app.data.repository.RoomCategoryRepository
import com.spendtide.app.data.repository.RoomRecordRepository
import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.ExistingLedger
import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.category.BuiltinCategoryIds
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.BudgetPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class ExportServiceTest {
    private lateinit var application: Application
    private lateinit var database: SpendTideDatabase
    private lateinit var budget: FixedBudgetPreferences
    private lateinit var clock: MutableClock
    private lateinit var categoryRepository: RoomCategoryRepository
    private lateinit var recordRepository: RoomRecordRepository
    private lateinit var exportService: ExportService

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        database = buildSeededTestDatabase()
        budget = FixedBudgetPreferences()
        clock = MutableClock(Instant.parse("2026-12-24T00:00:00Z"))
        categoryRepository = RoomCategoryRepository(database, database.categoryDao(), clock)
        recordRepository =
            RoomRecordRepository(
                database,
                database.categoryDao(),
                database.recordDao(),
                database.recordQueryDao(),
                clock,
            )
        exportService =
            ExportService(
                context = application,
                database = database,
                budgetPreferences = budget,
                clock = clock,
                zoneId = ZoneId.of("Asia/Shanghai"),
                appInfo = AppInfo("1.0.0"),
            )
        cleanExportTempFiles()
    }

    @After
    fun tearDown() {
        database.close()
        cleanExportTempFiles()
    }

    @Test
    fun exportsCompleteValidBackupIncludingArchivedRecordsAndBudget() {
        runBlocking {
            seedExportData()
            var tempPresentAtTargetOpen = false
            val target =
                RecordingExportTarget(
                    onOpen = { tempPresentAtTargetOpen = exportTempFiles().isNotEmpty() },
                )

            val result = exportService.exportTo(target)

            val success = result.success()
            assertEquals("spendtide-backup-20261224-080000.json", success.fileName)
            assertEquals(26, success.categoryCount)
            assertEquals(1, success.recordCount)
            assertEquals("spendtide-backup-20261224-080000.json", exportService.suggestedFileName())
            assertTrue(tempPresentAtTargetOpen)
            assertEquals(1, target.openCount)
            assertEquals(0, target.deleteCount)
            assertTrue(exportTempFiles().isEmpty())

            val json = target.bytes.toByteArray().toString(Charsets.UTF_8)
            assertExportedJson(json)
            assertExportedJsonRoundTrips(json)
        }
    }

    @Test
    fun safExportUsesTheActualDocumentDisplayName() {
        runBlocking {
            seedExportData()
            val outputFile = File(application.cacheDir, "saf-export-test.json")
            outputFile.delete()
            TestExportDocumentProvider.outputFile = outputFile
            TestExportDocumentProvider.displayName = "picked-by-user.json"
            Robolectric.setupContentProvider(TestExportDocumentProvider::class.java, "spendtide-export-test")

            val result =
                exportService.exportToUri(
                    Uri.parse("content://spendtide-export-test/backup"),
                )

            assertEquals("picked-by-user.json", result.success().fileName)
            assertTrue(outputFile.length() > 0)
            outputFile.delete()
        }
    }

    @Test
    fun safExportFallsBackToTheGeneratedNameWhenDisplayNameQueryFails() {
        runBlocking {
            seedExportData()
            val outputFile = File(application.cacheDir, "saf-export-query-failure.json")
            outputFile.delete()
            TestExportDocumentProvider.outputFile = outputFile
            TestExportDocumentProvider.displayName = "unreadable.json"
            TestExportDocumentProvider.failQuery = true
            try {
                Robolectric.setupContentProvider(
                    TestExportDocumentProvider::class.java,
                    "spendtide-export-test",
                )

                val result =
                    exportService.exportToUri(
                        Uri.parse("content://spendtide-export-test/backup"),
                    )

                assertEquals("spendtide-backup-20261224-080000.json", result.success().fileName)
                assertTrue(outputFile.length() > 0)
            } finally {
                TestExportDocumentProvider.failQuery = false
                outputFile.delete()
            }
        }
    }

    private fun assertExportedJson(json: String) {
        val root = Json.parseToJsonElement(json).jsonObject
        assertEquals(
            setOf(
                "format",
                "formatVersion",
                "exportedAt",
                "appVersion",
                "currency",
                "monthlyBudgetMinor",
                "categories",
                "records",
            ),
            root.keys,
        )
        assertEquals("spendtide-backup", root.getValue("format").jsonPrimitive.content)
        assertEquals(1, root.getValue("formatVersion").jsonPrimitive.int)
        assertEquals("2026-12-24T08:00:00+08:00", root.getValue("exportedAt").jsonPrimitive.content)
        assertEquals("1.0.0", root.getValue("appVersion").jsonPrimitive.content)
        assertEquals("CNY", root.getValue("currency").jsonPrimitive.content)
        assertEquals(500_000L, root.getValue("monthlyBudgetMinor").jsonPrimitive.long)

        val categories = root.getValue("categories").jsonArray.map { it.jsonObject }
        assertEquals(26, categories.size)
        val archivedCanYin = categories.single { it.getValue("builtinKey").jsonPrimitive.content == "CanYin" }
        assertFalse(archivedCanYin.getValue("archivedAt") is JsonNull)
        val coffee = categories.single { it.getValue("name").jsonPrimitive.content == "Coffee" }
        assertEquals("food", coffee.getValue("iconKey").jsonPrimitive.content)
        assertEquals(25, coffee.getValue("sortOrder").jsonPrimitive.int)

        val record =
            root
                .getValue("records")
                .jsonArray
                .single()
                .jsonObject
        val coffeeId = coffee.getValue("id").jsonPrimitive.content
        assertEquals(coffeeId, record.getValue("categoryId").jsonPrimitive.content)
        assertEquals(12345L, record.getValue("amountMinor").jsonPrimitive.long)
        assertEquals("午饭", record.getValue("note").jsonPrimitive.content)
        assertTrue(record.getValue("externalRef") is JsonNull)
    }

    private fun assertExportedJsonRoundTrips(json: String) {
        val imported =
            ImportPreviewEngine
                .previewSpendTide(json.toByteArray(Charsets.UTF_8), ExistingLedger())
                .ready()
        assertEquals(26, imported.categories.newCategories.size)
        assertTrue(imported.categories.conflicts.isEmpty())
        assertEquals(1, imported.records.importable.size)
        assertEquals(0, imported.records.illegalCount)
        assertEquals(500_000L, imported.budget.backupBudgetMinor)
    }

    @Test
    fun writeFailureDeletesTargetAndCleansTemp() {
        runBlocking { assertTargetFailure(TargetFailure.WRITE) }
    }

    @Test
    fun flushFailureDeletesTargetAndCleansTemp() {
        runBlocking { assertTargetFailure(TargetFailure.FLUSH) }
    }

    @Test
    fun closeFailureDeletesTargetAndCleansTemp() {
        runBlocking { assertTargetFailure(TargetFailure.CLOSE) }
    }

    @Test
    fun openSecurityFailureDeletesTargetAndReturnsFailure() {
        runBlocking { assertTargetFailure(TargetFailure.OPEN_SECURITY) }
    }

    @Test
    fun nonIoWriteFailureDeletesTargetAndReturnsFailure() {
        runBlocking { assertTargetFailure(TargetFailure.WRITE_SECURITY) }
    }

    @Test
    fun cancellationCleansTargetAndRethrows() {
        runBlocking {
            val target = RecordingExportTarget(failure = TargetFailure.CANCEL)

            assertThrows(CancellationException::class.java) {
                runBlocking { exportService.exportTo(target) }
            }

            assertEquals(1, target.openCount)
            assertEquals(1, target.deleteCount)
            assertTrue(exportTempFiles().isEmpty())
        }
    }

    @Test
    fun mineOverflowFailsV1ExportExplicitly() {
        runBlocking {
            val mineBytes =
                mineBackupJson(
                    expensesJson =
                        "[${mineRecordJson(MineRecordOptions(syncId = "s".repeat(124)))}]",
                ).toByteArray()
            val importService =
                ImportService(
                    database = database,
                    categoryDao = database.categoryDao(),
                    recordDao = database.recordDao(),
                    budgetPreferences = budget,
                    clock = clock,
                )
            val preview = importService.previewMine(mineBytes.inputStream()).ready()
            assertEquals(1, importService.confirm(preview, BudgetAction.NONE).recordsInserted)
            val target = RecordingExportTarget()

            val failure = exportService.exportTo(target).failure()

            assertEquals(ExportFailureStage.VALIDATION, failure.stage)
            assertTrue(failure.message.contains("externalRef"))
            assertEquals(0, target.openCount)
            assertEquals(0, target.deleteCount)
            assertTrue(exportTempFiles().isEmpty())
        }
    }

    @Test
    fun exportOverByteLimitFailsBeforeTarget() {
        runBlocking {
            val target = RecordingExportTarget()

            val failure =
                exportService
                    .exportTo(target, BackupLimits(maxFileBytes = 100))
                    .failure()

            assertEquals(ExportFailureStage.VALIDATION, failure.stage)
            assertTrue(failure.message.contains("大小上限"))
            assertEquals(0, target.openCount)
            assertEquals(0, target.deleteCount)
            assertTrue(exportTempFiles().isEmpty())
        }
    }

    private suspend fun seedExportData() {
        val coffee = categoryRepository.createCustom("Coffee", CategoryType.EXPENSE, "food")
        val canYin = categoryRepository.getAll().first { it.builtinKey == "CanYin" }
        categoryRepository.archive(canYin.id)
        recordRepository.create(
            categoryId = coffee.id,
            amountMinor = 12_345L,
            note = "午饭",
            occurredAt = Instant.parse("2026-12-20T12:30:00Z"),
        )
        budget.value = 500_000L
    }

    private suspend fun assertTargetFailure(targetFailure: TargetFailure) {
        val target = RecordingExportTarget(failure = targetFailure)

        val failure = exportService.exportTo(target).failure()

        assertEquals(ExportFailureStage.TARGET_WRITE, failure.stage)
        assertTrue(failure.message.contains("目标"))
        assertEquals(1, target.openCount)
        assertEquals(1, target.deleteCount)
        assertTrue(exportTempFiles().isEmpty())
    }

    private fun exportTempFiles(): List<File> =
        application.cacheDir
            .listFiles { file -> file.name.startsWith("spendtide-export-") }
            ?.toList()
            .orEmpty()

    private fun cleanExportTempFiles() {
        exportTempFiles().forEach { it.delete() }
    }

    private fun ExportResult.success(): ExportResult.Success {
        val success = this as? ExportResult.Success
        return success ?: error("Expected export success, got $this")
    }

    private fun ExportResult.failure(): ExportResult.Failure {
        val failure = this as? ExportResult.Failure
        return failure ?: error("Expected export failure, got $this")
    }
}

private class TestExportDocumentProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (failQuery) error("display-name query unavailable")
        return displayName?.let { name ->
            MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply {
                addRow(arrayOf(name))
            }
        }
    }

    override fun getType(uri: Uri): String = "application/json"

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor =
        ParcelFileDescriptor.open(
            outputFile,
            ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_READ_WRITE or
                ParcelFileDescriptor.MODE_TRUNCATE,
        )

    companion object {
        var displayName: String? = null
        var failQuery: Boolean = false
        lateinit var outputFile: File
    }
}

private class FixedBudgetPreferences(
    var value: Long? = null,
) : BudgetPreferences {
    override suspend fun getMonthlyBudget(): Long? = value

    override suspend fun setMonthlyBudget(value: Long?) {
        this.value = value
    }
}

private class MutableClock(
    var current: Instant,
) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    override fun instant(): Instant = current
}

private enum class TargetFailure {
    NONE,
    OPEN_SECURITY,
    WRITE,
    WRITE_SECURITY,
    FLUSH,
    CLOSE,
    CANCEL,
}

private class RecordingExportTarget(
    private val failure: TargetFailure = TargetFailure.NONE,
    private val onOpen: () -> Unit = {},
) : BackupExportTarget {
    val bytes = ByteArrayOutputStream()
    var openCount: Int = 0
    var deleteCount: Int = 0

    override fun openOutputStream(): OutputStream {
        openCount += 1
        onOpen()
        if (failure == TargetFailure.OPEN_SECURITY) throw SecurityException("open failure")
        val mode = failure
        return object : OutputStream() {
            override fun write(byte: Int) {
                if (mode == TargetFailure.WRITE) throw IOException("write failure")
                if (mode == TargetFailure.WRITE_SECURITY) throw SecurityException("write failure")
                if (mode == TargetFailure.CANCEL) throw CancellationException("cancelled")
                bytes.write(byte)
            }

            override fun write(
                buffer: ByteArray,
                offset: Int,
                length: Int,
            ) {
                if (mode == TargetFailure.WRITE) throw IOException("write failure")
                if (mode == TargetFailure.WRITE_SECURITY) throw SecurityException("write failure")
                if (mode == TargetFailure.CANCEL) throw CancellationException("cancelled")
                bytes.write(buffer, offset, length)
            }

            override fun flush() {
                if (mode == TargetFailure.FLUSH) throw IOException("flush failure")
                bytes.flush()
            }

            override fun close() {
                if (mode == TargetFailure.CLOSE) throw IOException("close failure")
                bytes.close()
            }
        }
    }

    override fun delete() {
        deleteCount += 1
    }
}
