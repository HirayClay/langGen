package com.felo.ws

import kotlinx.coroutines.*

class WsService(
    private val connection: WsConnection,
    private val subscriptionManager: SubscriptionManager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {

    fun connect() = connection.connect()
    fun disconnect() = connection.close()

    fun switchReconnectStrategy(strategy: ReconnectStrategy) {
        // 替换策略：这里演示一种方式——用lambda返回当前策略。
        // 也可以把策略直接下发给connection并保存引用。
        val field = connection::class.java.getDeclaredField("reconnectStrategyProvider")
        field.isAccessible = true
        field.set(connection) { strategy }
    }

    fun subscribe(topic: Topic, listener: TopicListener) {
        subscriptionManager.addListener(topic, listener)
        // 更新 desiredTopics
        val desired = subscriptionManager.allSubscribedTopics()
        connection.setDesiredTopics(desired)
    }

    fun unsubscribe(topic: Topic, listener: TopicListener) {
        subscriptionManager.removeListener(topic, listener)
        val desired = subscriptionManager.allSubscribedTopics()
        connection.setDesiredTopics(desired)
    }
}