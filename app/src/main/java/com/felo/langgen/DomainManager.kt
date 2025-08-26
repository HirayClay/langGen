package com.felo.langgen

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object DomainManager {

    private val domainMap = mutableMapOf<String, String>()       // 模块名 -> 当前域名
    private val retrofitCache = mutableMapOf<String, Retrofit>() // 域名 -> Retrofit

    /** 注册模块和默认域名 */
    fun registerModule(moduleName: String, baseUrl: String) {
        domainMap[moduleName] = baseUrl
    }

    /** 切换某个模块的域名 */
    fun switchDomain(moduleName: String, newBaseUrl: String) {
        val oldUrl = domainMap[moduleName]
        if (oldUrl != null) {
            retrofitCache.remove(oldUrl) // 清除旧的 Retrofit
        }
        domainMap[moduleName] = newBaseUrl
    }

    /** 获取 ApiService */
    fun <T> getService(moduleName: String, service: Class<T>): T {
        val baseUrl = domainMap[moduleName]
            ?: throw IllegalStateException("模块 $moduleName 未注册，请先调用 registerModule")

        return retrofitCache.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(provideOkHttpClient(baseUrl))
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }.create(service)
    }

    /** 提供 OkHttpClient，每个域名可以加统计拦截器 */
    private fun provideOkHttpClient(baseUrl: String): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(DomainStatisticInterceptor(baseUrl))
            .build()
    }

    /** 清空所有缓存 */
    fun clearAll() {
        retrofitCache.clear()
        domainMap.clear()
    }
}
