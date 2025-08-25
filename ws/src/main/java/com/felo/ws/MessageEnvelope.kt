package com.felo.ws

import kotlinx.serialization.Serializable

@Serializable
data class MessageEnvelope<T>(
    val topic: String? = null,
    val type: String? = null,   // e.g. "ticker", "kline", "depth"
    val data: T? = null
)