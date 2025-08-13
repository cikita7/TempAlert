package edu.project.tempalert.repository

import edu.project.tempalert.model.CuacaResponse

import edu.project.tempalert.network.ApiClient

import retrofit2.Response

class WeatherRepository {
    suspend fun getPrakiraanCuacaByKodeWilayah(kodeWilayah: String): Response<CuacaResponse> {
        return ApiClient.apiService.getPrakiraanCuacaByKodeWilayah(kodeWilayah)
    }
}