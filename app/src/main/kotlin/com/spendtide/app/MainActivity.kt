package com.spendtide.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.ui.SpendTideApp
import com.spendtide.app.ui.theme.SpendTideTheme
import com.spendtide.app.ui.theme.resolveDarkTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by
                userPreferencesRepository.preferences.collectAsStateWithLifecycle(
                    initialValue = UserPreferences(),
                )
            SpendTideTheme(
                darkTheme = resolveDarkTheme(preferences.themeMode, isSystemInDarkTheme()),
                dynamicColor = preferences.dynamicColor,
            ) {
                SpendTideApp()
            }
        }
    }
}
