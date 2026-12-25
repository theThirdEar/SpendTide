@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun RecordEditorErrorText(
    error: RecordEditorError,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(error.messageRes),
        modifier =
            modifier
                .padding(vertical = 2.dp)
                .testTag("editor-error-${error.name}"),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.error,
    )
}
