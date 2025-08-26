package com.felo.langgen

class SpotRepository {
    private val apiService = RetrofitFactory.createService("https://api.module1.com/", Module1Api::class.java)

    fun getSpotListInfo():Any{
        return DomainManager.getService("moduleA",Module1Api::class.java)
    }
}