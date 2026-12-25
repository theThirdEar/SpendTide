package com.spendtide.app.ui.settings

import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.core.Money
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private typealias SettingsTurbine = ReceiveTurbine<SettingsUiState>

class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadsBudgetAndHidePreference() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(
                    UserPreferences(monthlyBudgetMinor = 5_000, hideMoney = true),
                )
            val viewModel = SettingsViewModel(preferences)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(5_000L, state.monthlyBudgetMinor)
                assertTrue(state.hideMoney)
                assertFalse(state.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun validBudgetPersistsInvalidBudgetIsIgnoredAndNullClears() =
        runTest {
            val preferences = FakeUserPreferencesRepository()
            val viewModel = SettingsViewModel(preferences)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.setMonthlyBudget(1_234)
                awaitState { it.monthlyBudgetMinor == 1_234L }

                viewModel.setMonthlyBudget(0)
                assertEquals(1_234L, preferences.state.value.monthlyBudgetMinor)
                viewModel.setMonthlyBudget(Money.MAX_MINOR + 1)
                assertEquals(1_234L, preferences.state.value.monthlyBudgetMinor)

                viewModel.setMonthlyBudget(null)
                awaitState { it.monthlyBudgetMinor == null }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun hideMoneyUpdatesState() =
        runTest {
            val preferences = FakeUserPreferencesRepository()
            val viewModel = SettingsViewModel(preferences)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.setHideMoney(true)
                assertTrue(awaitState { it.hideMoney }.hideMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun temporaryRevealTogglesAndResetsWhenHideMoneyChanges() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = SettingsViewModel(preferences)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)

                viewModel.setHideMoney(false)
                awaitState { !it.hideMoney && !it.revealMoney }
                viewModel.setHideMoney(true)
                assertFalse(awaitState { it.hideMoney && !it.revealMoney }.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun loadsAndPersistsAppearancePreferences() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(
                    UserPreferences(themeMode = ThemeMode.LIGHT, dynamicColor = true),
                )
            val viewModel = SettingsViewModel(preferences)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(ThemeMode.LIGHT, state.themeMode)
                assertTrue(state.dynamicColor)

                viewModel.setThemeMode(ThemeMode.DARK)
                awaitState { it.themeMode == ThemeMode.DARK }
                viewModel.setDynamicColor(false)
                assertFalse(awaitState { !it.dynamicColor }.dynamicColor)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private suspend fun SettingsTurbine.awaitState(predicate: (SettingsUiState) -> Boolean): SettingsUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }
}
