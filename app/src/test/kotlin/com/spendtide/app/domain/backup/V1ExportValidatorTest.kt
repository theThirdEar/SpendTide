package com.spendtide.app.domain.backup

import com.spendtide.app.contract.CUSTOM_CATEGORY_ID
import com.spendtide.app.contract.VALID_CUSTOM_CATEGORY_ID
import com.spendtide.app.contract.builtinCategories
import com.spendtide.app.contract.builtinId
import com.spendtide.app.contract.testRecordId
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class V1ExportValidatorTest {
    @Test
    fun acceptsLedgerThatMatchesV1() {
        V1ExportValidator.validate(validLedger(), "1.0.0")
    }

    @Test
    fun rejectsOverlongCategoryName() {
        assertInvalid(
            "分类名称",
            ledgerWithCategory(customCategory(name = "a".repeat(21))),
        )
    }

    @Test
    fun rejectsOverlongLegacyUniqueName() {
        assertInvalid(
            "legacyUniqueName",
            ledgerWithCategory(customCategory(legacyUniqueName = "a".repeat(65))),
        )
    }

    @Test
    fun rejectsOverlongExternalRef() {
        assertInvalid(
            "externalRef",
            validLedger().copy(
                records = listOf(validRecord().copy(externalRef = "a".repeat(129))),
            ),
        )
    }

    @Test
    fun rejectsOverlongNote() {
        assertInvalid(
            "备注",
            validLedger().copy(
                records = listOf(validRecord().copy(note = "a".repeat(201))),
            ),
        )
    }

    @Test
    fun rejectsHeaderValuesOutsideV1Limits() {
        assertInvalid("预算", validLedger().copy(monthlyBudgetMinor = 0L))
        assertInvalid("appVersion", validLedger(), appVersion = "")
    }

    @Test
    fun rejectsUnknownBuiltinKey() {
        assertInvalid(
            "builtinKey",
            ledgerWithCategory(
                customCategory(
                    id = VALID_CUSTOM_CATEGORY_ID,
                    builtinKey = "NotARealKey",
                    name = "Unknown",
                ),
            ),
        )
    }

    @Test
    fun rejectsRecordTypeMismatch() {
        assertInvalid(
            "类型",
            validLedger().copy(
                records = listOf(validRecord().copy(type = CategoryType.INCOME)),
            ),
        )
    }

    @Test
    fun rejectsRecordWithMissingCategory() {
        assertInvalid(
            "categoryId",
            validLedger().copy(
                records = listOf(validRecord().copy(categoryId = "99999999-9999-4999-8999-000000000001")),
            ),
        )
    }

    @Test
    fun validatesActiveNameUniquenessAndAllowsArchivedReuse() {
        assertInvalid(
            "名称重复",
            ledgerWithCategory(customCategory(name = "Dining")),
        )
        V1ExportValidator.validate(
            ledgerWithCategory(
                customCategory(
                    name = "Dining",
                    archivedAt = Instant.parse("2026-12-01T00:00:00Z"),
                ),
            ),
            "1.0.0",
        )
    }

    @Test
    fun rejectsRecordValuesOutsideV1Limits() {
        assertInvalid(
            "金额",
            validLedger().copy(
                records = listOf(validRecord().copy(amountMinor = 0L)),
            ),
        )
        assertInvalid(
            "时间",
            validLedger().copy(
                records = listOf(validRecord().copy(occurredAt = Instant.parse("1969-12-31T23:59:59Z"))),
            ),
        )
    }

    private fun assertInvalid(
        messagePart: String,
        ledger: ExistingLedger,
        appVersion: String = "1.0.0",
    ) {
        val error =
            assertThrows(V1ExportValidationException::class.java) {
                V1ExportValidator.validate(ledger, appVersion)
            }
        assertTrue(
            "Expected '$messagePart' in '${error.message}'",
            error.message.orEmpty().contains(messagePart),
        )
    }

    private fun validLedger(): ExistingLedger =
        ExistingLedger(
            categories = builtinCategories(),
            records = listOf(validRecord()),
            monthlyBudgetMinor = 1_000L,
        )

    private fun validRecord(): LedgerRecord =
        LedgerRecord(
            id = testRecordId(1),
            categoryId = builtinId("CanYin"),
            type = CategoryType.EXPENSE,
            amountMinor = 100L,
            note = "",
            occurredAt = Instant.parse("2026-12-20T00:00:00Z"),
            createdAt = Instant.parse("2026-12-20T00:00:00Z"),
            updatedAt = Instant.parse("2026-12-20T00:00:00Z"),
        )

    private fun ledgerWithCategory(category: LedgerCategory): ExistingLedger =
        validLedger().copy(categories = builtinCategories() + category)

    private fun customCategory(
        id: String = CUSTOM_CATEGORY_ID,
        name: String? = "Coffee",
        legacyUniqueName: String? = null,
        builtinKey: String? = null,
        archivedAt: Instant? = null,
    ): LedgerCategory =
        LedgerCategory(
            id = id,
            type = CategoryType.EXPENSE,
            iconKey = "other",
            sortOrder = 100,
            isSystem = false,
            builtinKey = builtinKey,
            name = name,
            legacyUniqueName = legacyUniqueName,
            archivedAt = archivedAt,
        )
}
