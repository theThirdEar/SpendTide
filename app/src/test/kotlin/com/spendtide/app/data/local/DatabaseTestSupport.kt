package com.spendtide.app.data.local

import androidx.room.Room
import org.robolectric.RuntimeEnvironment

internal fun buildSeededTestDatabase(): SpendTideDatabase =
    Room
        .inMemoryDatabaseBuilder(
            RuntimeEnvironment.getApplication(),
            SpendTideDatabase::class.java,
        ).addCallback(BuiltinCategorySeedCallback)
        .allowMainThreadQueries()
        .build()
