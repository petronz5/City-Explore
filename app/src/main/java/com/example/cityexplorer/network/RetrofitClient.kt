package com.example.cityexplorer.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Singleton object che inizializza e configura il client HTTP Retrofit.
 * Utilizza un OkHttp Interceptor per iniettare l'header 'User-Agent' obbligatorio,
 * prevenendo il blocco delle richieste (HTTP 403) da parte dei server di Wikipedia.
 */
object RetrofitClient {
    private const val BASE_URL = "https://it.wikipedia.org/w/"

    // Creiamo un client personalizzato per "presentarci" a Wikipedia
    private val customClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                // Aggiungiamo l'header User-Agent richiesto da Wikipedia per non essere bloccati (Errore 403)
                .header("User-Agent", "CityExplorerApp/1.0 (progetto.universitario@studenti.it)")
                .build()
            chain.proceed(request)
        }
        .build()

    val apiService: PlaceApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(customClient) // <-- Diciamo a Retrofit di usare il nostro client con il biglietto da visita
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PlaceApiService::class.java)
    }
}