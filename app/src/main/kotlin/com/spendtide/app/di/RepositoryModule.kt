package com.spendtide.app.di

import com.spendtide.app.data.repository.RoomCategoryRepository
import com.spendtide.app.data.repository.RoomRecordRepository
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.record.RecordRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindRecordRepository(implementation: RoomRecordRepository): RecordRepository

    @Binds
    @Singleton
    abstract fun bindCategoryRepository(implementation: RoomCategoryRepository): CategoryRepository
}
