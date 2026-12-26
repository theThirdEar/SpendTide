package com.spendtide.app.contract

import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportPreviewEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Arrays

class V1ContractTest {
    private val builtins = builtinsLedger()

    @Test
    fun futureFormatVersionIsRejected() {
        val failure =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(options = V1BackupOptions(formatVersion = "2")).toByteArray(),
                    builtins,
                ).rejected()

        assertEquals(ImportFailureCode.UNSUPPORTED_FORMAT_VERSION, failure.code)
    }

    @Test
    fun unknownTopLevelFieldsAreIgnored() {
        val json =
            v1BackupJson().replaceFirst(
                "\"format\":",
                "\"futureTopLevelField\": 123,\n  \"format\":",
            )

        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    json.toByteArray(),
                    builtins,
                ).ready()

        assertFalse(preview.canConfirm)
        assertTrue(preview.categories.newCategories.isEmpty())
    }

    @Test
    fun nonCnyIsRejected() {
        val failure =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(options = V1BackupOptions(currency = "USD")).toByteArray(),
                    builtins,
                ).rejected()

        assertEquals(ImportFailureCode.UNSUPPORTED_CURRENCY, failure.code)
    }

    @Test
    fun zeroNegativeAndOversizedBudgetsAreRejected() {
        listOf("0", "-1", "10000000000").forEach { value ->
            val failure =
                ImportPreviewEngine
                    .previewSpendTide(
                        v1BackupJson(
                            options = V1BackupOptions(budgetProperty = "\"monthlyBudgetMinor\": $value"),
                        ).toByteArray(),
                        builtins,
                    ).rejected()
            assertEquals(
                "budget=$value",
                ImportFailureCode.INVALID_TOP_LEVEL_FIELD,
                failure.code,
            )
        }
    }

    @Test
    fun missingOrNullBudgetIsNoBudgetChange() {
        val existing = builtinsLedger().copy(monthlyBudgetMinor = 777L)
        listOf(
            v1BackupJson(),
            v1BackupJson(
                options = V1BackupOptions(budgetProperty = "\"monthlyBudgetMinor\": null"),
            ),
        ).forEach { json ->
            val preview = ImportPreviewEngine.previewSpendTide(json.toByteArray(), existing).ready()
            assertNull(preview.budget.backupBudgetMinor)
            assertEquals(777L, preview.budget.effectiveBudgetMinor)
            assertEquals(BudgetAction.NONE, preview.budget.defaultAction)
            assertTrue(preview.budget.availableActions.isEmpty())
        }
    }

    @Test
    fun localBudgetDefaultsToKeepLocal() {
        val existing = builtinsLedger().copy(monthlyBudgetMinor = 999_999L)
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    fixtureBytes("v1-valid.json"),
                    existing,
                ).ready()

        assertEquals(999_999L, preview.budget.localBudgetMinor)
        assertEquals(1_234_567L, preview.budget.backupBudgetMinor)
        assertEquals(BudgetAction.KEEP_LOCAL, preview.budget.defaultAction)
        assertEquals(
            listOf(BudgetAction.KEEP_LOCAL, BudgetAction.USE_BACKUP),
            preview.budget.availableActions,
        )
        assertEquals(999_999L, preview.budget.effectiveBudgetMinor)
    }

    @Test
    fun invalidUtf8IsRejected() {
        val badUtf8 = byteArrayOf(0x7B, 0xC3.toByte(), 0x7D)
        val failure = ImportPreviewEngine.previewSpendTide(badUtf8, builtins).rejected()

        assertEquals(ImportFailureCode.INVALID_UTF8, failure.code)
    }

    @Test
    fun malformedJsonAndNonObjectAreRejected() {
        assertEquals(
            ImportFailureCode.INVALID_JSON,
            ImportPreviewEngine.previewSpendTide("{".toByteArray(), builtins).rejected().code,
        )
        assertEquals(
            ImportFailureCode.INVALID_STRUCTURE,
            ImportPreviewEngine.previewSpendTide("[]".toByteArray(), builtins).rejected().code,
        )
    }

    @Test
    fun fileSizeLimitIsEnforced() {
        val max = BackupLimits().maxFileBytes
        val base = v1BackupJson().toByteArray()
        assertTrue(base.size < max)

        val atLimit = ByteArray(max) { ' '.code.toByte() }
        System.arraycopy(base, 0, atLimit, 0, base.size)
        assertTrue(
            ImportPreviewEngine
                .previewSpendTide(atLimit, builtins)
                .ready()
                .records.importable
                .isEmpty(),
        )
        assertTrue(
            ImportPreviewEngine
                .previewSpendTide(atLimit.inputStream(), builtins)
                .ready()
                .records.importable
                .isEmpty(),
        )

        val overLimit = atLimit.copyOf(max + 1)
        Arrays.fill(overLimit, max, max + 1, ' '.code.toByte())
        assertEquals(
            ImportFailureCode.FILE_TOO_LARGE,
            ImportPreviewEngine.previewSpendTide(overLimit, builtins).rejected().code,
        )
        assertEquals(
            ImportFailureCode.FILE_TOO_LARGE,
            ImportPreviewEngine.previewSpendTide(overLimit.inputStream(), builtins).rejected().code,
        )
    }

    @Test
    fun categoryAndRecordCountLimitsAreEnforced() {
        val tooManyCategories = List(1_001) { "null" }.joinToString(",", "[", "]")
        assertEquals(
            ImportFailureCode.EXCEEDS_LIMIT,
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = tooManyCategories).toByteArray(),
                    builtins,
                ).rejected()
                .code,
        )

        val tooManyRecords = List(200_001) { "null" }.joinToString(",", "[", "]")
        assertEquals(
            ImportFailureCode.EXCEEDS_LIMIT,
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(recordsJson = tooManyRecords).toByteArray(),
                    builtins,
                ).rejected()
                .code,
        )
    }

    @Test
    fun recordFieldValidationKeepsValidRowAndCountsIllegal() {
        val category =
            v1CategoryJson(
                CUSTOM_CATEGORY_ID,
                V1CategoryOptions(name = "测试分类", legacyUniqueName = "Test"),
            )
        val records =
            (
                listOf(
                    v1RecordJson(testRecordId(1), CUSTOM_CATEGORY_ID, V1RecordOptions(note = "有效")),
                ) + invalidFieldRecords()
            ).joinToString(",", "[", "]")
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(categoriesJson = "[$category]", recordsJson = records).toByteArray(),
                    builtins,
                ).ready()

        assertEquals(10, preview.records.sourceCount)
        assertEquals(1, preview.records.importable.size)
        assertEquals(9, preview.records.illegalCount)
        assertEquals(9, preview.records.illegalIssues.size)
        assertEquals(0, preview.records.referenceConflictCount)
        assertEquals(
            testRecordId(1),
            preview.records.importable
                .single()
                .id,
        )
        assertEquals(1, preview.categories.newCategories.size)
    }

    @Test
    fun exportedAtRequiresOffsetAndAppVersionHasBounds() {
        assertEquals(
            ImportFailureCode.INVALID_TOP_LEVEL_FIELD,
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(
                        options = V1BackupOptions(exportedAt = "2026-12-20T10:15:30"),
                    ).toByteArray(),
                    builtins,
                ).rejected()
                .code,
        )
        assertEquals(
            ImportFailureCode.INVALID_TOP_LEVEL_FIELD,
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson(
                        options = V1BackupOptions(appVersion = "x".repeat(33)),
                    ).toByteArray(),
                    builtins,
                ).rejected()
                .code,
        )
    }

    @Test
    fun canConfirmIsDisabledWhenNothingToApply() {
        val preview =
            ImportPreviewEngine
                .previewSpendTide(
                    v1BackupJson().toByteArray(),
                    builtins,
                ).ready()

        assertTrue(preview.records.importable.isEmpty())
        assertTrue(preview.categories.newCategories.isEmpty())
        assertFalse(preview.canConfirm)
    }

    private fun invalidFieldRecords(): List<String> =
        listOf(
            v1RecordJson(testRecordId(2), CUSTOM_CATEGORY_ID, V1RecordOptions(amountMinorJson = "0")),
            v1RecordJson(
                testRecordId(3),
                CUSTOM_CATEGORY_ID,
                V1RecordOptions(amountMinorJson = "10000000000"),
            ),
            v1RecordJson(
                testRecordId(4),
                CUSTOM_CATEGORY_ID,
                V1RecordOptions(amountMinorJson = jsonString("100")),
            ),
            v1RecordJson(
                testRecordId(5),
                "99999999-9999-4999-8999-000000000999",
            ),
            v1RecordJson(testRecordId(6), CUSTOM_CATEGORY_ID, V1RecordOptions(type = "TRANSFER")),
            v1RecordJson(
                testRecordId(7),
                CUSTOM_CATEGORY_ID,
                V1RecordOptions(occurredAt = "not-a-time"),
            ),
            v1RecordJson(
                testRecordId(8),
                CUSTOM_CATEGORY_ID,
                V1RecordOptions(occurredAt = "1969-12-31T23:59:59Z"),
            ),
            v1RecordJson(
                testRecordId(9),
                CUSTOM_CATEGORY_ID,
                V1RecordOptions(note = "a".repeat(201)),
            ),
            v1RecordJson(testRecordId(10), CUSTOM_CATEGORY_ID, V1RecordOptions(type = "INCOME")),
        )
}
