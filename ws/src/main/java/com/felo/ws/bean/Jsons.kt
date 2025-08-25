// Jsons.kt
package com.felo.ws.bean

import kotlinx.serialization.json.Json

object Jsons {
    val pretty = Json {
        prettyPrint = true
        ignoreUnknownKeys = true  // 服务端新增字段不崩
        isLenient = true
        encodeDefaults = true
    }
}
