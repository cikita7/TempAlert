package edu.project.tempalert.network

import edu.project.tempalert.model.CuacaResponse

import retrofit2.Response

import retrofit2.http.GET

import retrofit2.http.Query

interface BmkgApiService {

    @GET("publik/prakiraan-cuaca")
    suspend fun getPrakiraanCuacaByKodeWilayah(
        @Query("adm4") kodeWilayah: String
    ): Response<CuacaResponse>

}