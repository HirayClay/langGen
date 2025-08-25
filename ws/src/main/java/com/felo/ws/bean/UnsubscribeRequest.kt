package com.felo.ws.bean

import kotlinx.serialization.Serializable

@Serializable
data class UnsubscribeRequest(
    val op: String = "unsubscribe",
    val args: List<String>
)