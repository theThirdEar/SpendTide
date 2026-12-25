package com.spendtide.app.di

import android.content.Context
import androidx.room.Room
import com.spendtide.app.data.local.BuiltinCategorySeedCallback
import com.spendtide.app.data.local.CategoryDao
import com.spendtide.app.data.local.RecordDao
import com.spendtide.app.data.local.RecordQueryDao
import com.spendtide.app.data.local.SpendTideDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): SpendTideDatabase =
        Room
            .databaseBuilder(context, SpendTideDatabase::class.java, SpendTideDatabase.NAME)
            .addCallback(BuiltinCategorySeedCallback)
            .build()

    @Provides
    fun provideCategoryDao(database: SpendTideDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideRecordDao(database: SpendTideDatabase): RecordDao = database.recordDao()

    @Provides
    fun provideRecordQueryDao(database: SpendTideDatabase): RecordQueryDao = database.recordQueryDao()
}
