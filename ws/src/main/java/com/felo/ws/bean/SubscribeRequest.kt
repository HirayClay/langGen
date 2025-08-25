package com.felo.ws.bean

import kotlinx.serialization.Serializable

@Serializable
data class SubscribeRequest(
    val op: String = "subscribe",
    val args: List<String> // 每个元素都是Topic.key
)