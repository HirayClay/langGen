// BizHandlers.kt
package com.felo.ws

import com.felo.ws.bean.Jsons

object BizParsers {
    fun parseTicker(json: String): TickerPayload? {
        return runCatching {
            val env = Jsons.pretty.decodeFromString<MessageEnvelope<TickerPayload>>(json)
            env.data
        }.getOrNull()
    }

    fun parseKline(json: String): KlinePayload? {
        return runCatching {
            val env = Jsons.pretty.decodeFromString<MessageEnvelope<KlinePayload>>(json)
            env.data
        }.getOrNull()
    }
}
