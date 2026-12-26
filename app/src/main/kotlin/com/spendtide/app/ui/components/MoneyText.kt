@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.spendtide.app.R
import com.spendtide.app.core.Money

@Composable
internal fun MoneyText(
    display: String,
    visible: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val shown = if (visible) display else Money.MASK
    val hiddenDescription = stringResource(R.string.amount_hidden)
    val semanticsModifier =
        if (visible) {
            modifier
        } else {
            modifier.semantics { contentDescription = hiddenDescription }
        }
    Text(
        text = shown,
        modifier = semanticsModifier,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
    )
}
