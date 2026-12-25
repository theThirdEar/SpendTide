@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun StatsDestination(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsScreen(
        state = state,
        actions =
            StatsActions(
                onSelectInterval = viewModel::selectInterval,
                onPreviousPeriod = viewModel::previousPeriod,
                onNextPeriod = viewModel::nextPeriod,
                onGoToCurrentPeriod = viewModel::goToCurrentPeriod,
                onSelectType = viewModel::selectType,
                onToggleReveal = viewModel::toggleRevealMoney,
            ),
    )
}
