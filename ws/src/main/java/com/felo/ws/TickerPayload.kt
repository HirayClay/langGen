// BizModels.kt
package com.felo.ws

import kotlinx.serialization.Serializable

@Serializable
data class TickerPayload(
    val symbol: String,
    val last: Double,
    val ts: Long
)

@Serializable
data class KlinePayload(
    val symbol: String,
    val interval: String, // "1m","5m"...
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val ts: Long
)
