package com.felo.langgen

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitFactory {

    private val retrofitCache = mutableMapOf<String, Retrofit>()

    fun getRetrofit(baseUrl: String): Retrofit {
        return retrofitCache.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(provideOkHttpClient(baseUrl))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
    }

    fun <T> createService(baseUrl: String, service: Class<T>): T {
        return getRetrofit(baseUrl).create(service)
    }

    private fun provideOkHttpClient(baseUrl: String): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(DomainStatisticInterceptor(baseUrl))
            .build()
    }

    /** 清除某个域名的缓存 Retrofit (域名切换时调用) */
    fun clear(baseUrl: String) {
        retrofitCache.remove(baseUrl)
    }

    /** 全部清除 */
    fun clearAll() {
        retrofitCache.clear()
    }
}
