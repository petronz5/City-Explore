package com.example.cityexplorer.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Classi DTO (Data Transfer Object) utilizzate da Gson per deserializzare
 * la complessa risposta JSON fornita dall'API GeoSearch di Wikipedia.
 */
data class WikiResponse(val query: WikiQuery?)
data class WikiQuery(val pages: Map<String, WikiPage>?)
data class WikiPage(
    val pageid: Long,
    val title: String,
    val extract: String?,
    val coordinates: List<WikiCoordinate>?,
    val thumbnail: WikiThumbnail?
)
data class WikiCoordinate(val lat: Double, val lon: Double, val dist: Double)
data class WikiThumbnail(
    @SerializedName("source") val source: String // Questo forza la lettura della foto vera!
)

/**
 * Interfaccia Retrofit che definisce gli endpoint di rete.
 * Le chiamate HTTP sono dichiarate come 'suspend fun' per essere eseguite
 * asincronamente all'interno delle Coroutines.
 */
interface PlaceApiService {
    @GET("api.php?action=query&prop=pageimages|coordinates|extracts&piprop=thumbnail&pithumbsize=500&pilimit=50&exintro=true&explaintext=true&exchars=150&generator=geosearch&ggslimit=50&format=json")
    suspend fun getNearbyPlaces(
        @Query("ggscoord") coordinate: String,
        @Query("ggsradius") radius: Int
    ): WikiResponse
}