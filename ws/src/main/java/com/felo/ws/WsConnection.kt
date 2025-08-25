// WsConnection.kt
package com.felo.ws

import com.felo.ws.bean.Jsons
import com.felo.ws.bean.PingPong
import com.felo.ws.bean.SubscribeRequest
import com.felo.ws.bean.UnsubscribeRequest
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import okhttp3.*
import okio.ByteString
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

sealed class ConnectionState {
    data object Idle : ConnectionState()
    data object Connecting : ConnectionState()
    data class Connected(val url: String) : ConnectionState()
    data class Closed(val reason: String? = null) : ConnectionState()
    data class Failed(val t: Throwable) : ConnectionState()
}

class WsConnection(
    private val okHttpClient: OkHttpClient,
    private val requestBuilder: () -> Request,
    private val subscriptionManager: SubscriptionManager,
    private val reconnectStrategyProvider: () -> ReconnectStrategy = { ExponentialBackoffRetry() },
    private val externalScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : WebSocketListener() {

    @Volatile
    private var reconnectStrategySetter: () -> ReconnectStrategy = reconnectStrategyProvider

    @Volatile
    var state: ConnectionState = ConnectionState.Idle
        private set

    private var webSocket: WebSocket? = null
    private val connected = AtomicBoolean(false)
    private val retryCount = AtomicInteger(0)
    private var reconnectJob: Job? = null
    private var heartbeatJob: Job? = null
    private val desiredTopics = mutableSetOf<String>() // 目标订阅（来源于SubscriptionManager）


    fun connect() {
        if (connected.get()) return
        state = ConnectionState.Connecting
        val req = requestBuilder()
        webSocket = okHttpClient.newWebSocket(req, this)
    }

    fun close(code: Int = 1000, reason: String = "Normal Closure") {
        reconnectJob?.cancel()
        heartbeatJob?.cancel()
        connected.set(false)
        webSocket?.close(code, reason)
        webSocket = null
        state = ConnectionState.Closed(reason)
    }

    fun sendText(text: String): Boolean {
        val ws = webSocket ?: return false
        return ws.send(text)
    }

    /**
     * 添加/删除主题时调用，用于维护 desiredTopics。
     * 实际发送 subscribe/unsubscribe 由 syncSubscriptions() 处理。
     */
    fun setDesiredTopics(topics: Set<String>) {
        synchronized(desiredTopics) {
            desiredTopics.clear()
            desiredTopics.addAll(topics)
        }
        // 如果在线，立刻同步订阅
        if (connected.get()) externalScope.launch { syncSubscriptions() }
    }

    // endregion

    // region WebSocketListener

    override fun onOpen(webSocket: WebSocket, response: Response) {
        connected.set(true)
        retryCount.set(0)
        state = ConnectionState.Connected(webSocket.request().url.toString())

        // 连接成功后，同步订阅
        externalScope.launch { syncSubscriptions() }

        //（可选）启动业务层心跳
        heartbeatJob?.cancel()
        heartbeatJob = externalScope.launch {
            // 如果需要自定义心跳（除了OkHttp pingInterval），可在此发送 Ping
            while (isActive && connected.get()) {
                delay(30_000)
                runCatching {
                    sendText(PingPong.PING)
                }
            }
        }
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        // 简单解析 topic 并分发；这里不强行解析data，交给各自监听者处理
        // 若你的服务端Envelope不同，请自行修改
        // 为避免阻塞OkHttp线程，不要做重活；路由给 SubscriptionManager
        val topicKey = extractTopic(text)
        if (topicKey != null) {
            subscriptionManager.dispatch(topicKey, text)
        } else {
            // 未带topic的系统消息，比如pong/ack等，你可以在这里处理
        }
    }

    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {

        //TODO 支持二进制
//        onMessage(webSocket, bytes.utf8())
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        connected.set(false)
        state = ConnectionState.Closed("closing: $code/$reason")
        webSocket.close(code, reason)
    }

    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        connected.set(false)
        state = ConnectionState.Closed("closed: $code/$reason")
        scheduleReconnectIfNeeded(Throwable("Closed: $code/$reason"))
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        connected.set(false)
        state = ConnectionState.Failed(t)
        scheduleReconnectIfNeeded(t)
    }


    private fun scheduleReconnectIfNeeded(cause: Throwable) {
        heartbeatJob?.cancel()
        reconnectJob?.cancel()

        val strategy = reconnectStrategySetter()
        val attempt = retryCount.getAndIncrement()
        val delayMs = strategy.nextDelayMillis(attempt)

        if (delayMs == null) {
            // 不再重连
            return
        }

        reconnectJob = externalScope.launch {
            delay(delayMs)
            connect() // 再次连接
        }
    }

    private suspend fun syncSubscriptions() = withContext(Dispatchers.IO) {
        val onlineTopics = subscriptionManager.allSubscribedTopics()
        val want = synchronized(desiredTopics) { desiredTopics.toSet() }

        val toSub = want - onlineTopics
        val toUnsub = onlineTopics - want

        if (toSub.isNotEmpty()) {
            val req = SubscribeRequest(args = toSub.toList())
            sendText(Jsons.pretty.encodeToString(req))
        }
        if (toUnsub.isNotEmpty()) {
            val req = UnsubscribeRequest(args = toUnsub.toList())
            sendText(Jsons.pretty.encodeToString(req))
        }
    }

    private fun extractTopic(json: String): String? {
        // 极简提取，避免为了效率在此强解析；真正消费方自行解析 data。
        // 若消息体固定，可换成 kotlinx.serialization 解析 MessageEnvelope<...>。
        // 这里用正则或轻量json方式也行；为通用起见，我们尝试快速找 "topic":"..."
        val key = "\"topic\""
        val idx = json.indexOf(key)
        if (idx < 0) return null
        val colon = json.indexOf(':', idx)
        if (colon < 0) return null
        val firstQuote = json.indexOf('"', colon + 1)
        if (firstQuote < 0) return null
        val secondQuote = json.indexOf('"', firstQuote + 1)
        if (secondQuote < 0) return null
        return json.substring(firstQuote + 1, secondQuote)
    }

    fun setReconnectStrategyProvider(strategyProvider: () -> ReconnectStrategy) {
        reconnectStrategySetter = strategyProvider
    }
}
