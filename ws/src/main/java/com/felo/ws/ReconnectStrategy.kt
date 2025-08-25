package com.felo.ws

interface ReconnectStrategy {
    /**
     * @param retryCount 已重试次数（从0开始）。
     * @return 距离下一次重连的毫秒数；返回 null 表示不再重连。
     */
    fun nextDelayMillis(retryCount: Int): Long?
}

class NoRetry : ReconnectStrategy {
    override fun nextDelayMillis(retryCount: Int): Long? = null
}

class FixedIntervalRetry(
    private val intervalMillis: Long = 3000L,
    private val maxRetries: Int = Int.MAX_VALUE
) : ReconnectStrategy {
    override fun nextDelayMillis(retryCount: Int): Long? {
        return if (retryCount < maxRetries) intervalMillis else null
    }
}

class ExponentialBackoffRetry(
    private val baseMillis: Long = 1000L,
    private val maxMillis: Long = 8_000L,
    private val factor: Double = 2.0,
    private val maxRetries: Int = Int.MAX_VALUE,
    private val jitterRatio: Double = 0.2, // 随机抖动 20%
) : ReconnectStrategy {
    override fun nextDelayMillis(retryCount: Int): Long? {
        if (retryCount >= maxRetries) return null
        val pow = baseMillis * Math.pow(factor, retryCount.toDouble())
        val capped = pow.coerceAtMost(maxMillis.toDouble())
        val jitter = (capped * jitterRatio)
        val delta = (-jitter..jitter).random()
        return (capped + delta).toLong().coerceAtLeast(0L)
    }

    private fun ClosedRange<Double>.random(): Double {
        val start = this.start
        val endInclusive = this.endInclusive
        return start + Math.random() * (endInclusive - start)
    }
}