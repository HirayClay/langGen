// WsFactory.kt
package com.felo.ws

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object WsFactory {

    fun defaultClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .pingInterval(15, TimeUnit.SECONDS) // TCP层ping，配合服务端
            .retryOnConnectionFailure(true)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS) // WebSocket 不应有 readTimeout
            .build()
    }

    fun request(url: String, token: String? = null, extraHeaders: Map<String, String> = emptyMap()): Request {
        val builder = Request.Builder().url(url)
        token?.let { builder.addHeader("Authorization", "Bearer $it") }
        extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }
        return builder.build()
    }
}
