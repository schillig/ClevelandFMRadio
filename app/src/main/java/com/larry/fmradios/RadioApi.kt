package com.larry.fmradios

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

interface RadioApi {
    // This is the EXACT path from your link
    @GET("schillig/cleveland-radio-config/refs/heads/main/stations.json")
    suspend fun getStations(): StationList
}

object RetrofitInstance {
    val api: RadioApi by lazy {
        Retrofit.Builder()
            // The first part of the URL (The Domain)
            .baseUrl("https://raw.githubusercontent.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RadioApi::class.java)
    }
}
