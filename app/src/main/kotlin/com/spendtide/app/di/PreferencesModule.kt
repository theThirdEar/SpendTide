package com.spendtide.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.spendtide.app.data.preferences.UserPreferencesDataStore
import com.spendtide.app.domain.preferences.BudgetPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.spendTidePreferences: DataStore<Preferences> by preferencesDataStore(
    name = "spendtide_preferences",
)

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {
    @Binds
    abstract fun bindUserPreferencesRepository(implementation: UserPreferencesDataStore): UserPreferencesRepository

    @Binds
    abstract fun bindBudgetPreferences(implementation: UserPreferencesDataStore): BudgetPreferences

    companion object {
        @Provides
        @Singleton
        fun provideDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = context.spendTidePreferences
    }
}
