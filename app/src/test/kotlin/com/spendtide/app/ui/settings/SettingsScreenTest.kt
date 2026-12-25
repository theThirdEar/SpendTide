package com.spendtide.app.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.spendtide.app.core.Money
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val baseState =
        SettingsUiState(
            monthlyBudgetMinor = 100_000,
            hideMoney = false,
            revealMoney = false,
            isLoading = false,
        )

    @Test
    fun showsBudgetAndDispatchesHideMoneyToggle() {
        var toggled: Boolean? = null
        setContent(actions = SettingsActions(onHideMoneyChanged = { toggled = it }))

        composeRule.onNodeWithText("设置").assertIsDisplayed()
        composeRule.onNodeWithText("每月预算").assertIsDisplayed()
        composeRule.onNodeWithText("预算全局适用于所有月份").assertIsDisplayed()
        composeRule
            .onNodeWithTag("settings-budget-value", useUnmergedTree = true)
            .assertTextEquals("¥1,000.00")
        composeRule.onNodeWithTag("settings-hide-money").assertIsOff().performClick()

        assertEquals(true, toggled)
    }

    @Test
    fun budgetDialogSavesParsedAmount() {
        var changed: Long? = null
        var called = false
        setContent(
            actions =
                SettingsActions(
                    onBudgetChanged = { value ->
                        changed = value
                        called = true
                    },
                ),
        )

        composeRule.onNodeWithTag("settings-budget").performClick()
        composeRule.onNodeWithText("设置每月预算").assertIsDisplayed()
        composeRule.onNodeWithTag("budget-input").assertTextContains("1000.00")
        composeRule.onNodeWithTag("budget-input").performTextReplacement("250.50")
        composeRule.onNodeWithTag("budget-save").performClick()

        assertTrue(called)
        assertEquals(25_050L, changed)
    }

    @Test
    fun unsetBudgetShowsUnsetMessageAndClearingDispatchesNull() {
        setContent(state = baseState.copy(monthlyBudgetMinor = null))
        composeRule.onNodeWithText("未设置预算").assertIsDisplayed()
    }

    @Test
    fun clearingBudgetDispatchesNull() {
        var called = false
        var changed: Long? = 1L
        setContent(
            actions =
                SettingsActions(
                    onBudgetChanged = { value ->
                        changed = value
                        called = true
                    },
                ),
        )

        composeRule.onNodeWithTag("settings-budget").performClick()
        composeRule.onNodeWithTag("budget-clear").performClick()

        assertTrue(called)
        assertNull(changed)
    }

    @Test
    fun invalidBudgetShowsErrorAndDoesNotSave() {
        var called = false
        setContent(actions = SettingsActions(onBudgetChanged = { called = true }))

        composeRule.onNodeWithTag("settings-budget").performClick()
        composeRule.onNodeWithTag("budget-input").performTextReplacement("0")
        composeRule.onNodeWithTag("budget-save").performClick()

        composeRule.onNodeWithText("请输入大于 0 的金额").assertIsDisplayed()
        assertFalse(called)
    }

    @Test
    fun hiddenBudgetIsMaskedAndDialogDoesNotPrefillOldAmount() {
        var toggled = false
        setContent(
            state = baseState.copy(hideMoney = true),
            actions = SettingsActions(onToggleReveal = { toggled = true }),
        )

        composeRule
            .onNodeWithTag("settings-budget-value", useUnmergedTree = true)
            .assertTextEquals(Money.MASK)
        composeRule.onNodeWithText("¥1,000.00").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("显示金额").performClick()
        assertTrue(toggled)

        composeRule.onNodeWithTag("settings-budget").performClick()
        composeRule.onNodeWithText("当前预算已隐藏，输入新金额或清除").assertIsDisplayed()
        composeRule.onNodeWithText("1000.00").assertDoesNotExist()
    }

    @Test
    fun themeModeAndDynamicColorDispatch() {
        var mode: ThemeMode? = null
        var dynamicColor: Boolean? = null
        setContent(
            actions =
                SettingsActions(
                    onThemeModeChanged = { mode = it },
                    onDynamicColorChanged = { dynamicColor = it },
                ),
        )

        composeRule.onNodeWithTag("settings-theme-dark").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings-dynamic-color").performScrollTo().performClick()

        assertEquals(ThemeMode.DARK, mode)
        assertEquals(true, dynamicColor)
    }

    @Test
    fun aboutEntryDispatchesNavigation() {
        var opened = false
        setContent(actions = SettingsActions(onOpenAbout = { opened = true }))

        composeRule.onNodeWithTag("settings-about").performScrollTo().performClick()

        assertTrue(opened)
    }

    @Test
    fun categoriesEntryDispatchesNavigation() {
        var opened = false
        setContent(actions = SettingsActions(onOpenCategories = { opened = true }))

        composeRule.onNodeWithTag("settings-categories").performScrollTo().performClick()

        assertTrue(opened)
    }

    @Test
    fun backupEntryDispatchesNavigation() {
        var opened = false
        setContent(actions = SettingsActions(onOpenBackup = { opened = true }))

        composeRule.onNodeWithTag("settings-backup").performScrollTo().performClick()

        assertTrue(opened)
    }

    private fun setContent(
        state: SettingsUiState = baseState,
        actions: SettingsActions = SettingsActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                SettingsScreen(state = state, actions = actions)
            }
        }
    }
}
