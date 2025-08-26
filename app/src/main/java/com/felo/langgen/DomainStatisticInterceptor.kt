package com.felo.langgen

import okhttp3.Interceptor
import okhttp3.Response

class DomainStatisticInterceptor(private val baseUrl: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val start = System.nanoTime()

        return try {
            val response = chain.proceed(request)
            val end = System.nanoTime()
            val durationMs = (end - start) / 1_000_000
            //TODO 统计成功请求,业务错误码等
            response
        } catch (e: Exception) {
            val end = System.nanoTime()
            val durationMs = (end - start) / 1_000_000
            //TODO 统计失败请求
            throw e
        }
    }
}
