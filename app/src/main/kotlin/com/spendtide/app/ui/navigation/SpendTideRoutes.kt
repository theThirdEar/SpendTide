package com.spendtide.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object BillsRoute

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data class RecordEditorRoute(
    val recordId: String? = null,
)

@Serializable
data class RecordDetailRoute(
    val recordId: String,
)

@Serializable
data object SearchRoute

@Serializable
data object AboutRoute

@Serializable
data object CategoriesRoute

@Serializable
data object BackupRoute
