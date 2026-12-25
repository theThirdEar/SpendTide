package com.spendtide.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.core.Money
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
internal class SettingsViewModel
    @Inject
    constructor(
        private val userPreferencesRepository: UserPreferencesRepository,
    ) : ViewModel() {
        private val local = MutableStateFlow(LocalState())

        val uiState: StateFlow<SettingsUiState> =
            combine(
                userPreferencesRepository.preferences,
                local,
            ) { preferences, localState ->
                SettingsUiState(
                    monthlyBudgetMinor = preferences.monthlyBudgetMinor,
                    hideMoney = preferences.hideMoney,
                    revealMoney = preferences.hideMoney && localState.revealMoney,
                    themeMode = preferences.themeMode,
                    dynamicColor = preferences.dynamicColor,
                    isLoading = false,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SettingsUiState(isLoading = true),
            )

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hidden ->
                        local.update { current ->
                            if (!hidden || current.revealMoney) {
                                current.copy(revealMoney = false)
                            } else {
                                current
                            }
                        }
                    }
            }
        }

        fun setMonthlyBudget(value: Long?) {
            if (value != null && value !in 1..Money.MAX_MINOR) return
            viewModelScope.launch {
                userPreferencesRepository.setMonthlyBudget(value)
            }
        }

        fun setHideMoney(value: Boolean) {
            viewModelScope.launch {
                userPreferencesRepository.setHideMoney(value)
            }
        }

        fun toggleRevealMoney() {
            if (!uiState.value.hideMoney) return
            local.update { it.copy(revealMoney = !it.revealMoney) }
        }

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch {
                userPreferencesRepository.setThemeMode(mode)
            }
        }

        fun setDynamicColor(value: Boolean) {
            viewModelScope.launch {
                userPreferencesRepository.setDynamicColor(value)
            }
        }

        private data class LocalState(
            val revealMoney: Boolean = false,
        )
    }
