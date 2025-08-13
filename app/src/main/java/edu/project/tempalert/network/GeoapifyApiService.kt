package edu.project.tempalert.network

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

data class GeoapifyResponse(val features: List<GeoapifyFeature>)
data class GeoapifyFeature(val properties: GeoapifyProperties)
data class GeoapifyProperties(
    @SerializedName("suburb")
    val suburb: String?,
    @SerializedName("city_district")
    val city_district: String?,
    @SerializedName("city")
    val city: String?,
    @SerializedName("state")
    val state: String?,

    @SerializedName("county")
    val county: String?,
    @SerializedName("village")
    val village: String?
)

interface GeoapifyApiService {
    @GET("v1/geocode/reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("lang") lang: String = "id"
    ): Response<GeoapifyResponse>
}