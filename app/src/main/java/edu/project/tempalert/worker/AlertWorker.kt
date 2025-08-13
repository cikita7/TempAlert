package edu.project.tempalert.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import edu.project.tempalert.data.local.CuacaDatabase
import edu.project.tempalert.data.local.toCuacaEntity
import edu.project.tempalert.model.CuacaDetail
import edu.project.tempalert.repository.WeatherRepository
import edu.project.tempalert.utils.NotificationUtils
import edu.project.tempalert.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class AlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val repository = WeatherRepository()
    private val cuacaDao = CuacaDatabase.getDatabase(appContext).cuacaDao()

    private companion object {
        const val AMBANG_BATAS_PANAS = 30.0
        const val AMBANG_BATAS_DINGIN = 19.0
        const val LOG_TAG = "AlertWorker"
    }

    override suspend fun doWork(): Result {
        Log.i(LOG_TAG, "AlertWorker memulai eksekusi.")

        val kodeWilayah = SharedPreferencesUtils.getKodeWilayahAdm4(applicationContext)
        val kodeWilayahFallback = SharedPreferencesUtils.getKodeWilayahAdm3(applicationContext)
        val namaLokasi = SharedPreferencesUtils.getLokasiNama(applicationContext)

        if (kodeWilayah.isNullOrBlank() || namaLokasi.isNullOrBlank()) {
            Log.e(LOG_TAG, "Kode wilayah atau nama lokasi tidak ditemukan di SharedPreferences. Pekerjaan dibatalkan.")
            return Result.failure()
        }

        return try {
            Log.i(LOG_TAG, "Mencoba mengambil data cuaca dengan kode wilayah PRIMARY: $kodeWilayah")
            var response = repository.getPrakiraanCuacaByKodeWilayah(kodeWilayah)

            if (!response.isSuccessful && response.code() == 404 && !kodeWilayahFallback.isNullOrBlank()) {
                Log.w(LOG_TAG, "Kode wilayah $kodeWilayah gagal (404). Mencoba dengan kode wilayah FALLBACK: $kodeWilayahFallback")
                response = withContext(Dispatchers.IO) {
                    repository.getPrakiraanCuacaByKodeWilayah(kodeWilayahFallback)
                }
            }

            if (response.isSuccessful) {
                val cuacaDetail = response.body()
                    ?.data
                    ?.firstOrNull()
                    ?.cuaca
                    ?.flatten()
                    ?.let { pilihJamTerdekat(it) }

                if (cuacaDetail != null) {
                    Log.d(LOG_TAG, "Data cuaca berhasil diambil. Menyimpan ke database...")
                    cuacaDao.insertCuaca(cuacaDetail.toCuacaEntity(namaLokasi))

                    val suhu = cuacaDetail.suhu ?: 0.0
                    Log.d(LOG_TAG, "Suhu terkini: $suhu°C di $namaLokasi")

                    val alertMessage = checkTemperatureAlert(suhu)
                    if (alertMessage != null) {
                        NotificationUtils.showNotification(
                            applicationContext,
                            "Peringatan Suhu di $namaLokasi",
                            alertMessage
                        )
                    }

                    Result.success()
                } else {
                    Log.e(LOG_TAG, "Data cuaca kosong dari API. Mencoba lagi nanti.")
                    Result.retry()
                }
            } else {
                Log.e(LOG_TAG, "Gagal mengambil data cuaca dari API: ${response.code()} - ${response.errorBody()?.string()}")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Terjadi kesalahan saat mengambil data atau memprosesnya.", e)
            Result.failure()
        }
    }

    private fun checkTemperatureAlert(suhu: Double): String? {
        return when {
            suhu > AMBANG_BATAS_PANAS -> "Waspada! Suhu saat ini $suhu°C. Lindungi diri dari panas."
            suhu < AMBANG_BATAS_DINGIN -> "Siaga! Suhu saat ini $suhu°C. Kenakan pakaian hangat."
            else -> null
        }
    }

    private fun pilihJamTerdekat(cuacaList: List<CuacaDetail>): CuacaDetail? {
        val sekarang = Calendar.getInstance().timeInMillis
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())

        return cuacaList.minByOrNull { cuaca ->
            try {
                val waktuPrakiraan = sdf.parse(cuaca.jamCuaca ?: "")?.time ?: Long.MAX_VALUE
                val diff = waktuPrakiraan - sekarang
                if (diff < 0) Long.MAX_VALUE else abs(diff)
            } catch (e: Exception) {
                Long.MAX_VALUE
            }
        }
    }
}