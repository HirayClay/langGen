package com.felo.ws

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

typealias TopicListener = (topic: Topic, jsonRaw: String) -> Unit

class SubscriptionManager(
    private val scope: CoroutineScope,
) {
    private val listeners = ConcurrentHashMap<String, CopyOnWriteArrayList<TopicListener>>()
    private val topicRefCount = ConcurrentHashMap<String, Int>() // 计数，用于真正发subscribe/unsubscribe

    fun addListener(topic: Topic, listener: TopicListener) {
        listeners.computeIfAbsent(topic.key) { CopyOnWriteArrayList() }.add(listener)
        topicRefCount.merge(topic.key, 1) { a, b -> a + b }
    }

    fun removeListener(topic: Topic?, listener: TopicListener) {
        //可以不传topic,不传topic的时候直接根据listener查找来删除
        if (topic != null) {
            listeners[topic.key]?.remove(listener)
            val remain = topicRefCount.merge(topic.key, -1) { a, b -> a + b } ?: 0
            if (remain <= 0) {
                listeners.remove(topic.key)
                topicRefCount.remove(topic.key)
            }
        } else {
            val key = listeners.entries.find { it.value.contains(listener) }?.key
            if (key != null) {
                listeners[key]?.remove(listener)
                val remain = topicRefCount.merge(key, -1) { a, b -> a + b } ?: 0
                if (remain <= 0) {
                    listeners.remove(key)
                    topicRefCount.remove(key)
                }
            }
        }
    }

//    fun refCount(topic: Topic): Int = topicRefCount[topic.key] ?: 0

    fun dispatch(topicKey: String, jsonRaw: String) {
        // 交给协程，避免阻塞 OkHttp 回调线程
        listeners[topicKey]?.forEach { li ->
            scope.launch(Dispatchers.Default) {
                li(Topic(topicKey), jsonRaw)
            }
        }
    }

    fun allSubscribedTopics(): Set<String> = topicRefCount.keys
}