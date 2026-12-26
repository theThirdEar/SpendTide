@file:Suppress("FunctionNaming", "MagicNumber", "TooManyFunctions", "LongMethod", "LongParameterList")

package com.spendtide.app.ui.backup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.Money
import com.spendtide.app.data.backup.ExportFailureStage
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.BudgetPreview
import com.spendtide.app.domain.backup.CategoryConflict
import com.spendtide.app.domain.backup.CategoryConflictKind
import com.spendtide.app.domain.backup.CategoryField
import com.spendtide.app.domain.backup.ImportFailure
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.backup.ImportWarning
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.PlannedCategory
import com.spendtide.app.domain.backup.RowIssue
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.components.formatDateTime
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

private const val MAX_PREVIEW_LINES = 20

@Composable
internal fun BackupScreen(
    state: BackupUiState,
    actions: BackupActions,
) {
    var exportWarningOpen by rememberSaveable { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val activeImport = state.importState
    val blockingBack =
        activeImport is BackupImportState.Previewing &&
            (activeImport.isConfirming || activeImport.isRetryingBudget)
    BackHandler(enabled = blockingBack) {}

    Column(modifier = Modifier.fillMaxSize()) {
        BackupTopBar(state = state, actions = actions)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            when (val importState = state.importState) {
                BackupImportState.Idle -> {
                    BackupIdleContent(
                        state = state,
                        actions = actions,
                        onExportClick = { exportWarningOpen = true },
                    )
                }

                BackupImportState.Loading -> {
                    BackupLoadingContent()
                }

                is BackupImportState.Rejected -> {
                    BackupRejectedContent(importState, actions)
                }

                is BackupImportState.Failed -> {
                    BackupFailedContent(importState, actions)
                }

                is BackupImportState.Previewing -> {
                    BackupPreviewContent(
                        state = importState,
                        hiddenMoney = state.hideMoney && !state.revealMoney,
                        locale = locale,
                        actions = actions,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (exportWarningOpen) {
        BackupExportWarningDialog(
            onDismiss = { exportWarningOpen = false },
            onConfirm = {
                exportWarningOpen = false
                actions.onExportRequest()
            },
        )
    }
}

@Composable
private fun BackupTopBar(
    state: BackupUiState,
    actions: BackupActions,
) {
    val activeImport = state.importState
    val blockingBack =
        activeImport is BackupImportState.Previewing &&
            (activeImport.isConfirming || activeImport.isRetryingBudget)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = actions.onBack,
            enabled = !blockingBack,
            modifier = Modifier.testTag("backup-back"),
        ) {
            Icon(
                imageVector = SpendTideIcons.arrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = stringResource(R.string.backup_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (state.hideMoney) {
            val visible = state.revealMoney
            IconButton(
                onClick = actions.onToggleReveal,
                modifier = Modifier.testTag("backup-reveal"),
            ) {
                Icon(
                    imageVector =
                        if (visible) {
                            SpendTideIcons.visibilityOff
                        } else {
                            SpendTideIcons.visibility
                        },
                    contentDescription =
                        stringResource(
                            if (visible) {
                                R.string.action_hide_amounts
                            } else {
                                R.string.action_show_amounts
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun BackupIdleContent(
    state: BackupUiState,
    actions: BackupActions,
    onExportClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.backup_plaintext_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        BackupSectionCard(title = stringResource(R.string.backup_mine_title)) {
            Text(
                text = stringResource(R.string.backup_mine_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = actions.onPickMineFile,
                modifier = Modifier.fillMaxWidth().testTag("backup-mine-import"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.importData,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.backup_mine_choose))
            }
        }
        BackupSectionCard(title = stringResource(R.string.backup_v1_title)) {
            OutlinedButton(
                onClick = actions.onPickSpendTideFile,
                modifier = Modifier.fillMaxWidth().testTag("backup-v1-import"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.importData,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.backup_v1_import))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onExportClick,
                enabled = state.exportState !is BackupExportState.Exporting,
                modifier = Modifier.fillMaxWidth().testTag("backup-v1-export"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.exportData,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.backup_v1_export))
            }
        }
        BackupExportStatus(state = state)
    }
}

@Composable
private fun BackupLoadingContent() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.backup_loading))
        }
    }
}

@Composable
private fun BackupRejectedContent(
    state: BackupImportState.Rejected,
    actions: BackupActions,
) {
    BackupSectionCard(title = stringResource(R.string.backup_import_failed_title)) {
        Text(
            text = backupFailureMessage(state.failure),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = actions.onCancelImport,
            modifier = Modifier.fillMaxWidth().testTag("backup-choose-other"),
        ) {
            Text(stringResource(R.string.backup_choose_other))
        }
    }
}

@Composable
private fun BackupFailedContent(
    state: BackupImportState.Failed,
    actions: BackupActions,
) {
    BackupSectionCard(title = stringResource(R.string.backup_import_failed_title)) {
        Text(
            text = backupErrorMessage(state.error),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = actions.onCancelImport,
            modifier = Modifier.fillMaxWidth().testTag("backup-choose-other"),
        ) {
            Text(stringResource(R.string.backup_choose_other))
        }
    }
}

@Composable
private fun BackupPreviewContent(
    state: BackupImportState.Previewing,
    hiddenMoney: Boolean,
    locale: Locale,
    actions: BackupActions,
) {
    val preview = state.preview
    val result = state.result
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.backup_preview_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            text = formatLabel(preview.format),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        preview.mine?.let { mine ->
            BackupSectionCard(title = stringResource(R.string.backup_section_info)) {
                val backupDateText =
                    mine.backupDate
                        .takeIf { it > 0L }
                        ?.let { epochMillis ->
                            runCatching {
                                formatDateTime(
                                    Instant.ofEpochMilli(epochMillis),
                                    ZoneId.systemDefault(),
                                    locale,
                                )
                            }.getOrNull()
                        }
                        ?: stringResource(R.string.backup_value_unset)
                val deviceText =
                    if (mine.deviceName.isBlank()) {
                        stringResource(R.string.backup_value_unset)
                    } else {
                        mine.deviceName
                    }
                Text(
                    text = stringResource(R.string.backup_mine_version, mine.clientVersion, mine.clientVersionCode),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.backup_mine_date,
                            backupDateText,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.backup_mine_device,
                            deviceText,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.backup_mine_record_counts,
                            mine.declaredRecordCount,
                            preview.records.sourceCount,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text =
                        stringResource(
                            R.string.backup_account_ids,
                            mine.accountIds
                                .sorted()
                                .joinToString(", ")
                                .ifEmpty { "-" },
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        BackupBudgetSection(
            budget = preview.budget,
            format = preview.format,
            selectedAction = state.selectedBudgetAction,
            hiddenMoney = hiddenMoney,
            locale = locale,
            enabled = !state.isConfirming && result == null,
            onActionSelected = actions.onBudgetActionSelected,
        )
        BackupCategorySection(preview = preview, locale = locale)
        BackupRecordSection(preview = preview, locale = locale)
        if (preview.warnings.isNotEmpty()) {
            BackupSectionCard(title = stringResource(R.string.backup_section_warnings)) {
                BackupDetailList(
                    title = null,
                    lines =
                        preview.warnings.map { warning ->
                            warningText(warning, preview.mine?.accountIds.orEmpty())
                        },
                )
            }
        }
        if (!preview.canConfirm) {
            Text(
                text = stringResource(R.string.backup_cannot_confirm),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        state.error?.let { error ->
            Text(
                text = backupErrorMessage(error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (result == null) {
            BackupConfirmButtons(
                state = state,
                actions = actions,
            )
        } else {
            BackupResultSection(
                state = state,
                result = result,
                actions = actions,
            )
        }
    }
}

@Composable
private fun BackupBudgetSection(
    budget: BudgetPreview,
    format: BackupFormat,
    selectedAction: BudgetAction,
    hiddenMoney: Boolean,
    locale: Locale,
    enabled: Boolean,
    onActionSelected: (BudgetAction) -> Unit,
) {
    BackupSectionCard(title = stringResource(R.string.backup_section_budget)) {
        BackupBudgetValueRow(
            labelRes = R.string.backup_budget_local,
            amountMinor = budget.localBudgetMinor,
            hiddenMoney = hiddenMoney,
            locale = locale,
            valueTag = "backup-local-budget",
        )
        BackupBudgetValueRow(
            labelRes = R.string.backup_budget_backup,
            amountMinor = budget.backupBudgetMinor,
            hiddenMoney = hiddenMoney,
            locale = locale,
            valueTag = "backup-backup-budget",
        )
        Spacer(Modifier.height(6.dp))
        if (budget.backupBudgetMinor == null) {
            Text(
                text =
                    stringResource(
                        if (format == BackupFormat.MINE_LEGACY) {
                            R.string.backup_budget_mine_note
                        } else {
                            R.string.backup_budget_absent_note
                        },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        budget.availableActions.forEach { action ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selectedAction == action,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onActionSelected(action) },
                        ).testTag("backup-budget-${action.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selectedAction == action,
                    onClick = null,
                    enabled = enabled,
                )
                Text(
                    text = budgetActionLabel(action),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        if (budget.availableActions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = stringResource(R.string.backup_budget_final),
            style = MaterialTheme.typography.labelLarge,
        )
        val finalBudget = budgetAfterImport(budget, selectedAction)
        if (finalBudget == null) {
            Text(
                text = stringResource(R.string.backup_budget_unset),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.testTag("backup-final-budget-unset"),
            )
        } else {
            MoneyText(
                display = Money(finalBudget).format(locale),
                visible = !hiddenMoney,
                modifier = Modifier.testTag("backup-final-budget"),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun BackupBudgetValueRow(
    labelRes: Int,
    amountMinor: Long?,
    hiddenMoney: Boolean,
    locale: Locale,
    valueTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        if (amountMinor == null) {
            Text(
                text = stringResource(R.string.backup_budget_unset),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.testTag("$valueTag-unset"),
            )
        } else {
            MoneyText(
                display = Money(amountMinor).format(locale),
                visible = !hiddenMoney,
                modifier = Modifier.testTag(valueTag),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BackupCategorySection(
    preview: ImportPreview,
    locale: Locale,
) {
    val newCategoryLabels = mutableListOf<String>()
    for (category in preview.categories.newCategories) {
        newCategoryLabels += plannedLabel(category)
    }
    val mergedCategoryLines = mutableListOf<String>()
    for (merged in preview.categories.mergedCategories) {
        mergedCategoryLines += categoryDisplayName(merged.existing)
        for (difference in merged.differences) {
            val existing = difference.existingValue ?: stringResource(R.string.backup_value_unset)
            val imported = difference.importedValue ?: stringResource(R.string.backup_value_unset)
            mergedCategoryLines +=
                stringResource(
                    R.string.backup_category_difference,
                    categoryFieldLabel(difference.field),
                    existing,
                    imported,
                )
        }
    }
    BackupSectionCard(title = stringResource(R.string.backup_section_categories)) {
        BackupCountRow(stringResource(R.string.backup_count_new_categories), preview.categories.newCategories.size)
        BackupCountRow(
            stringResource(R.string.backup_count_merged_categories),
            preview.categories.mergedCategories.size,
        )
        BackupCountRow(stringResource(R.string.backup_count_problem_categories), preview.categories.conflicts.size)
        BackupCountRow(
            stringResource(R.string.backup_count_problem_category_rows),
            preview.categories.illegalRows.size,
        )
        BackupDetailList(
            title = stringResource(R.string.backup_count_new_categories),
            lines = newCategoryLabels,
        )
        BackupDetailList(
            title = stringResource(R.string.backup_count_merged_categories),
            lines = mergedCategoryLines,
        )
        val conflictLines = mutableListOf<String>()
        for (conflict in preview.categories.conflicts) {
            conflictLines += categoryConflictText(conflict, locale)
        }
        val illegalCategoryLines = mutableListOf<String>()
        for (issue in preview.categories.illegalRows) {
            illegalCategoryLines +=
                rowIssueText(issue, locale, R.string.backup_issue_invalid_category_row)
        }
        BackupDetailList(
            title = stringResource(R.string.backup_category_conflicts),
            lines = conflictLines,
        )
        BackupDetailList(
            title = stringResource(R.string.backup_illegal_category_rows),
            lines = illegalCategoryLines,
        )
    }
}

@Composable
private fun BackupRecordSection(
    preview: ImportPreview,
    locale: Locale,
) {
    BackupSectionCard(title = stringResource(R.string.backup_section_records)) {
        BackupCountRow(stringResource(R.string.backup_count_importable), preview.records.importable.size)
        BackupCountRow(stringResource(R.string.backup_count_file_duplicates), preview.records.fileDuplicateCount)
        BackupCountRow(stringResource(R.string.backup_count_already_exists), preview.records.alreadyExistsCount)
        BackupCountRow(
            stringResource(R.string.backup_count_reference_conflicts),
            preview.records.referenceConflictCount,
        )
        BackupCountRow(stringResource(R.string.backup_count_illegal_rows), preview.records.illegalCount)
        val conflictLines = mutableListOf<String>()
        for (issue in preview.records.conflictIssues) {
            conflictLines +=
                rowIssueText(issue, locale, R.string.backup_issue_record_conflict)
        }
        val illegalRecordLines = mutableListOf<String>()
        for (issue in preview.records.illegalIssues) {
            illegalRecordLines +=
                rowIssueText(issue, locale, R.string.backup_issue_invalid_record_row)
        }
        BackupDetailList(
            title = stringResource(R.string.backup_record_conflicts),
            lines = conflictLines,
        )
        BackupDetailList(
            title = stringResource(R.string.backup_illegal_record_rows),
            lines = illegalRecordLines,
        )
    }
}

@Composable
private fun BackupConfirmButtons(
    state: BackupImportState.Previewing,
    actions: BackupActions,
) {
    Button(
        onClick = actions.onConfirmImport,
        enabled = state.preview.canConfirm && !state.isConfirming,
        modifier = Modifier.fillMaxWidth().testTag("backup-confirm"),
    ) {
        Text(
            stringResource(
                if (state.isConfirming) R.string.backup_importing else R.string.backup_confirm_import,
            ),
        )
    }
    OutlinedButton(
        onClick = actions.onCancelImport,
        enabled = !state.isConfirming,
        modifier = Modifier.fillMaxWidth().testTag("backup-cancel"),
    ) {
        Text(stringResource(R.string.action_cancel))
    }
}

@Composable
private fun BackupResultSection(
    state: BackupImportState.Previewing,
    result: ImportResult,
    actions: BackupActions,
) {
    BackupSectionCard(title = stringResource(R.string.backup_import_result_title)) {
        Text(
            text =
                stringResource(
                    R.string.backup_import_result_summary,
                    result.categoriesInserted,
                    result.recordsInserted,
                ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))
        when (result.budget.status) {
            BudgetApplyStatus.APPLIED -> {
                Text(
                    text = stringResource(R.string.backup_budget_applied),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            BudgetApplyStatus.SKIPPED -> {
                Text(
                    text = stringResource(R.string.backup_budget_skipped),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            BudgetApplyStatus.FAILED -> {
                Text(
                    text = stringResource(R.string.backup_budget_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = actions.onRetryBudget,
                    enabled = !state.isRetryingBudget,
                    modifier = Modifier.fillMaxWidth().testTag("backup-budget-retry"),
                ) {
                    Text(stringResource(R.string.backup_budget_retry))
                }
            }
        }
        if (result.budget.status == BudgetApplyStatus.FAILED) {
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = actions.onFinishImport,
            modifier = Modifier.fillMaxWidth().testTag("backup-finish"),
        ) {
            Text(stringResource(R.string.action_confirm))
        }
    }
}

@Composable
private fun BackupExportStatus(state: BackupUiState) {
    when (val export = state.exportState) {
        BackupExportState.Idle -> {}

        BackupExportState.Exporting -> {
            Text(
                text = stringResource(R.string.backup_exporting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        is BackupExportState.Success -> {
            BackupSectionCard(title = stringResource(R.string.backup_export_success_title)) {
                Text(
                    text =
                        stringResource(
                            R.string.backup_export_success_summary,
                            export.categoryCount,
                            export.recordCount,
                        ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = export.fileName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        is BackupExportState.Failure -> {
            BackupSectionCard(title = stringResource(R.string.backup_section_info)) {
                Text(
                    text = exportFailureMessage(export.stage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun BackupSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun BackupCountRow(
    label: String,
    value: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun BackupDetailList(
    title: String?,
    lines: List<String>,
) {
    if (lines.isEmpty()) return
    Spacer(Modifier.height(8.dp))
    if (title != null) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
        )
        Spacer(Modifier.height(2.dp))
    }
    lines.take(MAX_PREVIEW_LINES).forEach { line ->
        Text(
            text = "• $line",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 1.dp),
        )
    }
    if (lines.size > MAX_PREVIEW_LINES) {
        Text(
            text = stringResource(R.string.backup_more_items, lines.size - MAX_PREVIEW_LINES),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BackupExportWarningDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backup_export_warning_title)) },
        text = { Text(stringResource(R.string.backup_export_warning_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("backup-export-confirm"),
            ) {
                Text(stringResource(R.string.backup_export_continue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun formatLabel(format: BackupFormat): String =
    stringResource(
        if (format == BackupFormat.MINE_LEGACY) {
            R.string.backup_format_mine
        } else {
            R.string.backup_format_v1
        },
    )

@Composable
private fun budgetActionLabel(action: BudgetAction): String =
    stringResource(
        when (action) {
            BudgetAction.KEEP_LOCAL -> R.string.backup_budget_keep
            BudgetAction.USE_BACKUP -> R.string.backup_budget_use
            BudgetAction.SKIP -> R.string.backup_budget_skip
            BudgetAction.NONE -> R.string.backup_budget_absent_note
        },
    )

private fun budgetAfterImport(
    budget: BudgetPreview,
    action: BudgetAction,
): Long? =
    when (action) {
        BudgetAction.USE_BACKUP -> budget.backupBudgetMinor
        BudgetAction.KEEP_LOCAL -> budget.localBudgetMinor
        BudgetAction.SKIP -> null
        BudgetAction.NONE -> budget.localBudgetMinor
    }

@Composable
private fun backupFailureMessage(failure: ImportFailure): String =
    stringResource(
        when (failure.code) {
            ImportFailureCode.FILE_TOO_LARGE -> R.string.backup_failure_file_too_large
            ImportFailureCode.INVALID_UTF8 -> R.string.backup_failure_invalid_utf8
            ImportFailureCode.INVALID_JSON -> R.string.backup_failure_invalid_json
            ImportFailureCode.INVALID_STRUCTURE -> R.string.backup_failure_invalid_structure
            ImportFailureCode.INVALID_FORMAT -> R.string.backup_failure_invalid_format
            ImportFailureCode.UNSUPPORTED_FORMAT_VERSION -> R.string.backup_failure_unsupported_version
            ImportFailureCode.UNSUPPORTED_CURRENCY -> R.string.backup_failure_unsupported_currency
            ImportFailureCode.INVALID_TOP_LEVEL_FIELD -> R.string.backup_failure_invalid_top_level_field
            ImportFailureCode.EXCEEDS_LIMIT -> R.string.backup_failure_exceeds_limit
        },
    )

@Composable
private fun backupErrorMessage(error: BackupError): String =
    stringResource(
        when (error) {
            BackupError.PREVIEW_FAILED -> R.string.backup_preview_failed
            BackupError.CONFIRM_FAILED -> R.string.backup_confirm_failed
            BackupError.BUDGET_RETRY_FAILED -> R.string.backup_budget_retry_failed
            BackupError.EXPORT_FAILED -> R.string.backup_export_failed_target
        },
    )

@Composable
private fun exportFailureMessage(stage: ExportFailureStage): String =
    stringResource(
        when (stage) {
            ExportFailureStage.VALIDATION -> R.string.backup_export_failed_validation
            ExportFailureStage.TEMP_FILE -> R.string.backup_export_failed_temp
            ExportFailureStage.TARGET_WRITE -> R.string.backup_export_failed_target
        },
    )

@Composable
private fun plannedLabel(category: PlannedCategory): String {
    val name = category.name
    val builtinKey = category.builtinKey
    return when {
        name != null -> {
            name
        }

        builtinKey != null -> {
            categoryDisplayName(
                LedgerCategory(
                    id = category.id,
                    type = category.type,
                    iconKey = category.iconKey,
                    sortOrder = category.sortOrder,
                    isSystem = category.isSystem,
                    builtinKey = builtinKey,
                    name = null,
                ),
            )
        }

        else -> {
            category.id
        }
    }
}

@Composable
private fun categoryFieldLabel(field: CategoryField): String =
    stringResource(
        when (field) {
            CategoryField.NAME -> R.string.backup_category_field_name
            CategoryField.ICON_KEY -> R.string.backup_category_field_icon
            CategoryField.SORT_ORDER -> R.string.backup_category_field_sort
            CategoryField.ARCHIVED_AT -> R.string.backup_category_field_archived
            CategoryField.LEGACY_UNIQUE_NAME -> R.string.backup_category_field_legacy
        },
    )

@Composable
private fun warningText(
    warning: ImportWarning,
    accountIds: Set<Long>,
): String {
    val row = warning.rowIndex?.plus(1)
    return when (warning.kind) {
        WarningKind.UNKNOWN_ICON -> {
            if (row != null) {
                stringResource(R.string.backup_warning_unknown_icon, row)
            } else {
                stringResource(R.string.backup_warning_generic)
            }
        }

        WarningKind.NOTE_TRUNCATED -> {
            if (row != null) {
                stringResource(R.string.backup_warning_note_truncated, row)
            } else {
                stringResource(R.string.backup_warning_generic)
            }
        }

        WarningKind.MULTIPLE_ACCOUNT_IDS -> {
            val ids = accountIds.sorted().joinToString(", ")
            if (ids.isBlank()) {
                stringResource(R.string.backup_warning_generic)
            } else {
                stringResource(R.string.backup_warning_multiple_accounts, ids)
            }
        }

        WarningKind.UNRESOLVED_CATEGORY -> {
            if (row != null) {
                stringResource(R.string.backup_warning_unresolved_category, row)
            } else {
                stringResource(R.string.backup_warning_generic)
            }
        }

        WarningKind.DUPLICATE_CATEGORY_ROW -> {
            if (row != null) {
                stringResource(R.string.backup_warning_duplicate_category, row)
            } else {
                stringResource(R.string.backup_warning_generic)
            }
        }
    }
}

@Composable
private fun categoryConflictText(
    conflict: CategoryConflict,
    locale: Locale,
): String =
    when (conflict.kind) {
        CategoryConflictKind.NAME_DUPLICATE -> {
            stringResource(R.string.backup_conflict_name_duplicate)
        }

        CategoryConflictKind.TYPE_MISMATCH -> {
            stringResource(R.string.backup_conflict_type_mismatch)
        }

        CategoryConflictKind.IDENTITY_CONFLICT -> {
            stringResource(R.string.backup_conflict_identity)
        }

        CategoryConflictKind.DUPLICATE_ID_CONTENT -> {
            stringResource(R.string.backup_conflict_duplicate_id)
        }

        CategoryConflictKind.LEGACY_UNIQUE_NAME_DUPLICATE -> {
            stringResource(
                R.string.backup_conflict_legacy_duplicate,
                conflict.detail ?: stringResource(R.string.backup_value_unset),
            )
        }

        CategoryConflictKind.OTHER -> {
            if (locale.language == "zh") {
                conflict.reason
            } else {
                stringResource(R.string.backup_conflict_other)
            }
        }
    }

@Composable
private fun rowIssueText(
    issue: RowIssue,
    locale: Locale,
    genericRes: Int,
): String =
    if (locale.language == "zh") {
        issue.reason
    } else {
        stringResource(genericRes, issue.rowIndex + 1)
    }
