// WsRepository.kt
package com.felo.ws

import com.felo.ws.WsFactory.defaultClient
import com.felo.ws.WsFactory.request
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob


class WsRepository(
    private val url: String,
    private val token: String? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val subscriptionManager = SubscriptionManager(scope)

    private val connection = WsConnection(
        okHttpClient = defaultClient(),
        requestBuilder = { request(url, token) },
        subscriptionManager = subscriptionManager,
        reconnectStrategyProvider = { ExponentialBackoffRetry(baseMillis = 1_000, maxMillis = 20_000) },
        externalScope = scope
    )

    private val service = WsService(connection, subscriptionManager, scope)

    // 示例：订阅现货Ticker
    fun subscribeSpotTicker(symbol: String, onData: (price: Double, ts: Long) -> Unit): TopicListener {
        val topic = Topic("spot.ticker:$symbol")
        val listener: TopicListener = { _, raw ->
            BizParsers.parseTicker(raw)?.let { onData(it.last, it.ts) }
        }
        service.subscribe(topic, listener)
        return listener
    }

    fun unsubscribeSpotTicker(symbol: String, listener: TopicListener) {
        service.unsubscribe(Topic("spot.ticker:$symbol"), listener)
    }

    fun subscribeFuturesKline(symbol: String, interval: String, onData: (open:Double, high:Double, low:Double, close:Double, ts:Long) -> Unit): TopicListener {
        val topic = Topic("futures.kline:$symbol@$interval")
        val listener: TopicListener = { _, raw ->
            BizParsers.parseKline(raw)?.let { onData(it.open, it.high, it.low, it.close, it.ts) }
        }
        service.subscribe(topic, listener)
        return listener
    }

    fun unsubscribeFuturesKline(symbol: String, interval: String, listener: TopicListener) {
        service.unsubscribe(Topic("futures.kline:$symbol@$interval"), listener)
    }

    fun connect() = service.connect()
    fun disconnect() = service.disconnect()
    fun setNoRetry() = service.switchReconnectStrategy(NoRetry())
    fun setFixedRetry(ms: Long = 3000L) = service.switchReconnectStrategy(FixedIntervalRetry(ms))
    fun setExpoRetry() = service.switchReconnectStrategy(ExponentialBackoffRetry())
}
