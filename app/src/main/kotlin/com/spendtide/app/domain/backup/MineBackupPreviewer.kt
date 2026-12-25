package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.DefaultCategories
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import java.time.Instant

private const val ACCOUNT_WARNING_THRESHOLD = 1

internal object MineBackupPreviewer {
    fun preview(
        bytes: ByteArray,
        existing: ExistingLedger,
        limits: BackupLimits,
        importedAt: Instant,
    ): ImportPreview {
        if (bytes.size > limits.maxFileBytes) {
            reject(ImportFailureCode.FILE_TOO_LARGE, "备份文件超过大小上限")
        }
        val root = parseJsonObject(bytes)
        val header = readHeader(root)
        val document = readDocument(root, limits)
        val sha = sha256Hex(bytes)
        val accountIds = mutableSetOf<Long>()
        val categoryParse = parseCategories(document.categories, header, sha, accountIds)
        val categoryPlan = CategoryPlanner.plan(categoryParse, existing.categories)
        val lookup = buildLookup(categoryParse.drafts, categoryPlan)
        val recordContext =
            MineRecordParseContext(
                clientVersionCode = header.clientVersionCode,
                fileSha = sha,
                lookup = lookup,
                importedAt = importedAt,
                accountIds = accountIds,
            )
        val recordOutcome = parseRecords(document.expenses, recordContext)
        val records =
            RecordPlanning.plan(
                candidates = recordOutcome.candidates,
                existing = existing.records,
                illegalIssues = recordOutcome.illegalIssues,
                sourceCount = document.expenses.size,
            )
        val warnings = (categoryPlan.warnings + recordOutcome.warnings).toMutableList()
        if (accountIds.size > ACCOUNT_WARNING_THRESHOLD) {
            warnings +=
                ImportWarning(
                    WarningKind.MULTIPLE_ACCOUNT_IDS,
                    null,
                    "文件包含多个 accountId：${accountIds.sorted()}",
                )
        }
        return ImportPreview(
            format = BackupFormat.MINE_LEGACY,
            fileSha256 = sha,
            mine =
                MineInfo(
                    clientVersionCode = header.clientVersionCode,
                    clientVersion = header.clientVersion,
                    deviceName = header.deviceName,
                    backupDate = header.backupDate,
                    declaredRecordCount = header.declaredRecordCount,
                    accountIds = accountIds.toSet(),
                ),
            budget = parseBudgetPreview(existing.monthlyBudgetMinor, null),
            categories = categoryPlan.preview,
            records = records,
            warnings = warnings,
            canConfirm =
                categoryPlan.preview.newCategories.isNotEmpty() ||
                    records.importable.isNotEmpty(),
        )
    }

    private fun readHeader(root: JsonObject): MineHeader {
        val metadata =
            when (val element = root["metadata"]) {
                null, is JsonNull -> JsonObject(emptyMap())
                is JsonObject -> element
                else -> reject(ImportFailureCode.INVALID_STRUCTURE, "metadata 必须是对象")
            }
        val code =
            when (val field = metadata.intField("client_version_code")) {
                is JsonValue.Valid -> {
                    field.value
                }

                JsonValue.Absent, JsonValue.Null -> {
                    0
                }

                JsonValue.Invalid -> {
                    reject(
                        ImportFailureCode.INVALID_STRUCTURE,
                        "client_version_code 类型错误",
                    )
                }
            }
        return MineHeader(
            clientVersionCode = code,
            clientVersion = metadata.stringField("client_version").validOrNull().orEmpty(),
            deviceName = metadata.stringField("device_name").validOrNull().orEmpty(),
            backupDate = metadata.longField("backup_date").validOrNull() ?: 0L,
            declaredRecordCount = metadata.intField("expense_number").validOrNull() ?: 0,
        )
    }

    private fun readDocument(
        root: JsonObject,
        limits: BackupLimits,
    ): MineDocument {
        val categories =
            when (val element = root["category_list"]) {
                null, is JsonNull -> JsonArray(emptyList())
                is JsonArray -> element
                else -> reject(ImportFailureCode.INVALID_STRUCTURE, "category_list 必须是数组")
            }
        val expenses =
            root["expense_list"] as? JsonArray
                ?: reject(ImportFailureCode.INVALID_STRUCTURE, "expense_list 必须是数组")
        if (expenses.size > limits.maxRecords) {
            reject(ImportFailureCode.EXCEEDS_LIMIT, "记录数量超过上限")
        }
        if (categories.size > limits.maxCategories) {
            reject(ImportFailureCode.EXCEEDS_LIMIT, "分类数量超过上限")
        }
        return MineDocument(categories, expenses)
    }

    private fun parseCategories(
        array: JsonArray,
        header: MineHeader,
        sha: String,
        accountIds: MutableSet<Long>,
    ): CategoryParseResult {
        val drafts = mutableListOf<CategoryDraft>()
        val illegalRows = mutableListOf<RowIssue>()
        val warnings = mutableListOf<ImportWarning>()
        val parser = MineCategoryRowParser(header.clientVersionCode, sha, accountIds)
        array.forEachIndexed { index, element ->
            try {
                val row = element as? JsonObject ?: invalidRow("分类行不是 JSON 对象")
                val parsed = parser.parse(row, index)
                drafts += parsed.draft
                parsed.warning?.let { warnings += it }
            } catch (error: InvalidRowException) {
                illegalRows += RowIssue(index, error.message ?: "分类行非法")
            }
        }
        return CategoryParseResult(
            sourceCount = array.size,
            drafts = drafts,
            illegalRows = illegalRows,
            illegalSourceIds = emptySet(),
            warnings = warnings,
        )
    }

    private fun buildLookup(
        drafts: List<CategoryDraft>,
        plan: CategoryPlanResult,
    ): CategoryLookup {
        val keys = mutableMapOf<String, MutableList<LedgerCategory>>()
        val names = mutableMapOf<String, MutableList<LedgerCategory>>()

        fun add(
            map: MutableMap<String, MutableList<LedgerCategory>>,
            key: String,
            category: LedgerCategory,
        ) {
            val entries = map.getOrPut(key) { mutableListOf() }
            if (entries.none { it.id == category.id }) entries += category
        }

        plan.allCategories.forEach { category ->
            category.builtinKey?.let { key ->
                add(keys, key, category)
                DefaultCategories.byKey[key]?.let { builtin ->
                    add(names, normalizeName(builtin.zhName), category)
                    add(names, normalizeName(builtin.englishName), category)
                }
            }
            category.legacyUniqueName?.let { add(keys, it, category) }
            category.name?.let { add(names, normalizeName(it), category) }
        }
        drafts.forEach { draft ->
            val resolved = plan.resolvedByIndex[draft.sourceIndex] ?: return@forEach
            draft.legacyUniqueName?.let { add(keys, it, resolved) }
            draft.name?.let { add(names, normalizeName(it), resolved) }
        }
        return CategoryLookup(
            keys = keys.mapValues { it.value.distinctBy { category -> category.id } },
            names = names.mapValues { it.value.distinctBy { category -> category.id } },
            all = plan.allCategories,
        )
    }

    private fun parseRecords(
        array: JsonArray,
        context: MineRecordParseContext,
    ): MineRecordOutcome {
        val candidates = mutableListOf<IndexedRecord>()
        val illegal = mutableListOf<RowIssue>()
        val warnings = mutableListOf<ImportWarning>()
        val parser = MineRecordRowParser(context)
        array.forEachIndexed { index, element ->
            try {
                val row = element as? JsonObject ?: invalidRow("记录行不是 JSON 对象")
                val recordWarnings = mutableListOf<ImportWarning>()
                val record = parser.parse(row, index, recordWarnings)
                candidates += IndexedRecord(index, record)
                warnings += recordWarnings
            } catch (error: InvalidRowException) {
                illegal += RowIssue(index, error.message ?: "记录行非法")
            }
        }
        return MineRecordOutcome(candidates, illegal, warnings)
    }
}
