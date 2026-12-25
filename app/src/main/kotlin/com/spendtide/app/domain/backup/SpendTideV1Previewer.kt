package com.spendtide.app.domain.backup

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val MAX_APP_VERSION_LENGTH = 32
private const val MAX_NOTE_LENGTH = 200
private const val MAX_EXTERNAL_REF_LENGTH = 128

private data class V1RecordOutcome(
    val candidates: List<IndexedRecord>,
    val illegalIssues: List<RowIssue>,
)

internal object SpendTideV1Previewer {
    fun preview(
        bytes: ByteArray,
        existing: ExistingLedger,
        limits: BackupLimits,
    ): ImportPreview {
        if (bytes.size > limits.maxFileBytes) {
            reject(ImportFailureCode.FILE_TOO_LARGE, "备份文件超过大小上限")
        }
        val root = parseJsonObject(bytes)
        readVersion(root)
        val backupBudget = readBudget(root)
        readMetadata(root)

        val categoriesElement = root["categories"]
        val recordsElement = root["records"]
        if (categoriesElement !is JsonArray || recordsElement !is JsonArray) {
            reject(ImportFailureCode.INVALID_STRUCTURE, "categories 与 records 必须是数组")
        }
        if (categoriesElement.size > limits.maxCategories || recordsElement.size > limits.maxRecords) {
            reject(ImportFailureCode.EXCEEDS_LIMIT, "分类或记录数量超过上限")
        }

        val categoryParse = parseCategories(categoriesElement)
        val categoryPlan = CategoryPlanner.plan(categoryParse, existing.categories)
        val recordOutcome = parseRecords(recordsElement, categoryPlan, existing.categories)
        val records =
            RecordPlanning.plan(
                candidates = recordOutcome.candidates,
                existing = existing.records,
                illegalIssues = recordOutcome.illegalIssues,
                sourceCount = recordsElement.size,
            )
        val budget = parseBudgetPreview(existing.monthlyBudgetMinor, backupBudget)

        return ImportPreview(
            format = BackupFormat.SPENDTIDE_V1,
            fileSha256 = sha256Hex(bytes),
            mine = null,
            budget = budget,
            categories = categoryPlan.preview,
            records = records,
            warnings = categoryPlan.warnings,
            canConfirm =
                categoryPlan.preview.newCategories.isNotEmpty() ||
                    records.importable.isNotEmpty() ||
                    backupBudget != null,
        )
    }

    private fun readVersion(root: JsonObject): Int {
        val format =
            root.stringField("format").let { field ->
                (field as? JsonValue.Valid)?.value
                    ?: reject(ImportFailureCode.INVALID_FORMAT, "format 缺失或类型错误")
            }
        if (format != "spendtide-backup") {
            reject(ImportFailureCode.INVALID_FORMAT, "format 值不匹配")
        }
        val version =
            root.intField("formatVersion").let { field ->
                (field as? JsonValue.Valid)?.value
                    ?: reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "formatVersion 缺失或类型错误")
            }
        if (version > 1) {
            reject(ImportFailureCode.UNSUPPORTED_FORMAT_VERSION, "备份格式版本更高，请升级应用")
        }
        if (version != 1) {
            reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "formatVersion 不受支持")
        }
        return version
    }

    private fun readMetadata(root: JsonObject) {
        val currency =
            root.stringField("currency").let { field ->
                (field as? JsonValue.Valid)?.value
                    ?: reject(ImportFailureCode.UNSUPPORTED_CURRENCY, "currency 缺失或类型错误")
            }
        if (currency != "CNY") {
            reject(ImportFailureCode.UNSUPPORTED_CURRENCY, "只接受 CNY 备份")
        }
        root.instantField("exportedAt").let { field ->
            (field as? JsonValue.Valid)?.value
                ?: reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "exportedAt 缺失或无时区")
        }
        val appVersion =
            root.stringField("appVersion").let { field ->
                (field as? JsonValue.Valid)?.value
                    ?: reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "appVersion 缺失或类型错误")
            }
        if (codePointLength(appVersion) !in 1..MAX_APP_VERSION_LENGTH) {
            reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "appVersion 长度不合法")
        }
    }

    private fun readBudget(root: JsonObject): Long? {
        val field = root.longField("monthlyBudgetMinor")
        val budget =
            when (field) {
                is JsonValue.Valid -> {
                    field.value
                }

                JsonValue.Absent, JsonValue.Null -> {
                    return null
                }

                JsonValue.Invalid -> {
                    reject(
                        ImportFailureCode.INVALID_TOP_LEVEL_FIELD,
                        "monthlyBudgetMinor 类型错误",
                    )
                }
            }
        if (budget !in 1..MAX_AMOUNT_MINOR) {
            reject(ImportFailureCode.INVALID_TOP_LEVEL_FIELD, "monthlyBudgetMinor 超出范围")
        }
        return budget
    }

    private fun parseCategories(array: JsonArray): CategoryParseResult {
        val drafts = mutableListOf<CategoryDraft>()
        val illegalRows = mutableListOf<RowIssue>()
        val illegalSourceIds = mutableSetOf<String>()
        val warnings = mutableListOf<ImportWarning>()
        val rowParser = V1CategoryRowParser()
        array.forEachIndexed { index, element ->
            val row = element as? JsonObject
            if (row == null) {
                illegalRows += RowIssue(index, "分类行不是 JSON 对象")
                return@forEachIndexed
            }
            val rowId =
                (row["id"] as? JsonPrimitive)
                    ?.takeIf { it.isString }
                    ?.content
                    ?.let(::normalizeUuid)
            try {
                val parsed = rowParser.parse(row, index)
                drafts += parsed.draft
                parsed.warning?.let { warnings += it }
            } catch (error: InvalidRowException) {
                rowId?.let { illegalSourceIds += it }
                illegalRows += RowIssue(index, error.message ?: "分类行非法")
            }
        }
        return CategoryParseResult(
            sourceCount = array.size,
            drafts = drafts,
            illegalRows = illegalRows,
            illegalSourceIds = illegalSourceIds,
            warnings = warnings,
        )
    }

    private fun parseRecords(
        array: JsonArray,
        categoryPlan: CategoryPlanResult,
        existingCategories: List<LedgerCategory>,
    ): V1RecordOutcome {
        val candidates = mutableListOf<IndexedRecord>()
        val illegal = mutableListOf<RowIssue>()
        array.forEachIndexed { index, element ->
            try {
                val row = element as? JsonObject ?: invalidRow("记录行不是 JSON 对象")
                val record = parseRecord(row, categoryPlan, existingCategories)
                candidates += IndexedRecord(index, record)
            } catch (error: InvalidRowException) {
                illegal += RowIssue(index, error.message ?: "记录行非法")
            }
        }
        return V1RecordOutcome(candidates, illegal)
    }

    private fun parseRecord(
        row: JsonObject,
        categoryPlan: CategoryPlanResult,
        existingCategories: List<LedgerCategory>,
    ): LedgerRecord {
        val id = normalizeUuid(row.stringField("id").requiredField("id")) ?: invalidRow("id 不是 UUID")
        val categoryId =
            normalizeUuid(
                row.stringField("categoryId").requiredField("categoryId"),
            ) ?: invalidRow("categoryId 不是 UUID")
        val type =
            parseCategoryType(row.stringField("type").requiredField("type"))
                ?: invalidRow("记录 type 不合法")
        val amountMinor = row.longField("amountMinor").requiredField("amountMinor")
        if (amountMinor !in 1..MAX_AMOUNT_MINOR) {
            invalidRow("amountMinor 超出范围")
        }
        val note = row.stringField("note").fieldOrDefault("note", "")
        if (codePointLength(note) > MAX_NOTE_LENGTH) {
            invalidRow("note 超过 200 个 Unicode 码点")
        }
        val occurredAt = parseRecordInstant(row, "occurredAt")
        val createdAt = parseRecordInstant(row, "createdAt")
        val updatedAt = parseRecordInstant(row, "updatedAt")
        val externalRef =
            row
                .stringField("externalRef")
                .optionalField("externalRef")
                ?.trim()
                ?.also { value ->
                    if (codePointLength(value) !in 1..MAX_EXTERNAL_REF_LENGTH) {
                        invalidRow("externalRef 长度不合法")
                    }
                }
        val category = resolveCategory(categoryId, categoryPlan, existingCategories)
        if (category.type != type) {
            invalidRow("记录 type 与分类 type 不一致")
        }
        return LedgerRecord(
            id = id,
            categoryId = category.id,
            type = type,
            amountMinor = amountMinor,
            note = note,
            occurredAt = occurredAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
            externalRef = externalRef,
        )
    }

    private fun resolveCategory(
        categoryId: String,
        categoryPlan: CategoryPlanResult,
        existingCategories: List<LedgerCategory>,
    ): LedgerCategory {
        if (categoryId in categoryPlan.blockedSourceIds) {
            invalidRow("categoryId 指向冲突或被跳过的分类")
        }
        return categoryPlan.resolvedBySourceId[categoryId]
            ?: existingCategories.firstOrNull { it.id == categoryId }
            ?: invalidRow("categoryId 无对应分类")
    }

    private fun parseRecordInstant(
        row: JsonObject,
        name: String,
    ): java.time.Instant {
        val instant = row.instantField(name).requiredField(name)
        if (instant < MIN_RECORD_INSTANT || instant > MAX_RECORD_INSTANT) {
            invalidRow("$name 超出时间范围")
        }
        return instant
    }
}
