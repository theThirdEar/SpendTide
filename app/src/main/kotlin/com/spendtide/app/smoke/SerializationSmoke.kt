package com.spendtide.app.smoke

import kotlinx.serialization.Serializable

@Serializable
data class SerializationSmoke(
    val note: String,
    val amountMinor: Long,
)
