package edu.project.tempalert.viewmodel

import android.app.Application
import android.location.Location
import android.os.Looper
import android.util.Log
import androidx.lifecycle.*
import androidx.work.*
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import edu.project.tempalert.R
import edu.project.tempalert.data.model.WeeklyForecastItem
import edu.project.tempalert.model.CuacaDetail
import edu.project.tempalert.model.CuacaResponse
import edu.project.tempalert.model.HealthTip
import edu.project.tempalert.network.GeoapifyApiClient
import edu.project.tempalert.network.GeoapifyProperties
import edu.project.tempalert.repository.WeatherRepository
import edu.project.tempalert.utils.SharedPreferencesUtils
import edu.project.tempalert.worker.AlertWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

data class BmkgLocation(
    val kodeWilayah: String,
    val namaWilayah: String,
    val kodeProvinsi: String?,
    val kodeKabupaten: String?,
    val kodeKecamatan: String?,
    val kodeDesa: String?
)

data class CuacaDetailAnomali(
    val cuacaDetail: CuacaDetail,
    val anomaliSuhu: Double
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository()

    private val _cuacaDetail = MutableLiveData<CuacaDetail?>()
    val cuacaDetail: LiveData<CuacaDetail?> get() = _cuacaDetail

    private val _lokasi = MutableLiveData<String?>()
    val lokasi: LiveData<String?> get() = _lokasi

    private val _suhuStatus = MutableLiveData<String>()
    val suhuStatus: LiveData<String> get() = _suhuStatus

    private val _cuacaStation = MutableLiveData<CuacaDetail?>()
    val cuacaStation: LiveData<CuacaDetail?> get() = _cuacaStation

    private val _lokasiStation = MutableLiveData<String?>()
    val lokasiStation: LiveData<String?> get() = _lokasiStation

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    private val _healthTips = MutableLiveData<List<HealthTip>>()
    val healthTips: LiveData<List<HealthTip>> get() = _healthTips

    private val _allBmkgLocations = MutableLiveData<List<BmkgLocation>>()
    val allBmkgLocations: LiveData<List<BmkgLocation>> get() = _allBmkgLocations

    private val _specificLocations = MutableLiveData<List<BmkgLocation>>()
    val specificLocations: LiveData<List<BmkgLocation>> get() = _specificLocations

    private val _provincialCapitals = MutableLiveData<List<BmkgLocation>>()
    val provincialCapitals: LiveData<List<BmkgLocation>> get() = _provincialCapitals

    private val _weeklyForecast = MutableLiveData<List<WeeklyForecastItem>>()
    val weeklyForecast: LiveData<List<WeeklyForecastItem>> get() = _weeklyForecast

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(application)

    private companion object {
        const val AMBANG_BATAS_PANAS = 30.0
        const val AMBANG_BATAS_DINGIN = 19.0
        const val LOG_TAG = "WeatherViewModel"
        const val WORK_MANAGER_TAG = "weather_alert_worker"

        val CAPITAL_CODES = listOf(
            "11.71", "12.71", "13.71", "14.71", "15.71", "16.71", "17.71", "18.71", "19.71", "21.71",
            "31.71", "32.73", "33.74", "34.71", "35.78", "36.71", "51.71", "52.71", "53.71", "61.71",
            "62.71", "63.71", "64.72", "65.71", "71.71", "72.71", "73.71", "74.71", "75.71", "76.71",
            "81.71", "82.71", "91.71", "92.71"
        )
        val API_CODE_MAP = mapOf(
            "11.71" to "117100", "12.71" to "127100", "13.71" to "137100", "14.71" to "147100",
            "15.71" to "157100", "16.71" to "167100", "17.71" to "177100", "18.71" to "187100",
            "19.71" to "197100", "21.71" to "217100", "31.71" to "317100", "32.73" to "327300",
            "33.74" to "337400", "34.71" to "347100", "35.78" to "357800", "36.71" to "367100",
            "51.71" to "517100", "52.71" to "527100", "53.71" to "537100", "61.71" to "617100",
            "62.71" to "627100", "63.71" to "637100", "64.72" to "647200", "65.71" to "657100",
            "71.71" to "717100", "72.71" to "727100", "73.71" to "737100", "74.71" to "747100",
            "75.71" to "757100", "76.71" to "767100", "81.71" to "817100", "82.71" to "827100",
            "91.71" to "917100", "92.71" to "927100"
        )
    }

    init {
        loadBmkgLocations()
        fetchWeatherWithLocation(forceRefresh = false)
    }

    private fun loadBmkgLocations() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allLocations = mutableListOf<BmkgLocation>()
                val inputStream = getApplication<Application>().assets.open("bmkg_hasil.csv")
                val reader = BufferedReader(InputStreamReader(inputStream))
                reader.readLine()
                reader.forEachLine { line ->
                    if (line.isNotBlank()) {
                        val parts = line.split(",")
                        if (parts.size >= 6) {
                            allLocations.add(
                                BmkgLocation(
                                    kodeWilayah = parts[0].trim(),
                                    namaWilayah = parts[1].trim(),
                                    kodeProvinsi = parts.getOrNull(2)?.trim(),
                                    kodeKabupaten = parts.getOrNull(3)?.trim(),
                                    kodeKecamatan = parts.getOrNull(4)?.trim(),
                                    kodeDesa = parts.getOrNull(5)?.trim()
                                )
                            )
                        }
                    }
                }
                _allBmkgLocations.postValue(allLocations)
                Log.d(LOG_TAG, "All BMKG locations loaded: ${allLocations.size} entries.")
                val specificLocations = allLocations.filter { it.kodeDesa != null && it.kodeDesa.isNotBlank() }
                _specificLocations.postValue(specificLocations)
                Log.d(LOG_TAG, "Specific locations filtered: ${specificLocations.size} entries.")
                val capitals = allLocations.filter { CAPITAL_CODES.contains(it.kodeWilayah) }
                _provincialCapitals.postValue(capitals)
                Log.d(LOG_TAG, "Provincial capitals filtered: ${capitals.size} entries.")
            } catch (e: Exception) {
                _errorMessage.postValue("Gagal memuat lokasi BMKG: ${e.message}")
                Log.e(LOG_TAG, "Error loading BMKG locations", e)
            }
        }
    }

    fun fetchWeatherWithLocation(forceRefresh: Boolean = false) {
        if (_cuacaDetail.value == null || forceRefresh) {
            _isLoading.value = true
        }
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val location = getLocation()
                if (location != null) {
                    Log.d(LOG_TAG, "Lokasi diterima: Lat=${location.latitude}, Lon=${location.longitude}")
                    fetchAndSetDashboardWeather(location.latitude, location.longitude, forceRefresh)
                } else {
                    _errorMessage.postValue("Tidak dapat menemukan lokasi.")
                    _isLoading.postValue(false)
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Kesalahan Geocoder atau jaringan: ${e.message}", e)
                _errorMessage.postValue("Kesalahan Geocoder atau jaringan: ${e.message}")
                _isLoading.postValue(false)
            }
        }
    }

    private fun startAlertWorker() {
        Log.i(LOG_TAG, "Menjadwalkan AlertWorker dengan data lokasi yang valid.")
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val workRequest = PeriodicWorkRequestBuilder<AlertWorker>(
            1, TimeUnit.HOURS
        ).setConstraints(constraints).build()
        WorkManager.getInstance(getApplication()).enqueueUniquePeriodicWork(
            WORK_MANAGER_TAG,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    private suspend fun fetchAndSetDashboardWeather(latitude: Double, longitude: Double, forceRefresh: Boolean) {
        if (forceRefresh || _cuacaDetail.value == null) {
            _isLoading.postValue(true)
            _errorMessage.postValue(null)

            val geoapifyResponse = withContext(Dispatchers.IO) {
                GeoapifyApiClient.apiService.reverseGeocode(
                    lat = latitude,
                    lon = longitude
                )
            }

            if (geoapifyResponse.isSuccessful) {
                val properties = geoapifyResponse.body()?.features?.firstOrNull()?.properties
                if (properties != null) {
                    Log.d(LOG_TAG, "Geoapify API Response: city_district='${properties.city_district}', city='${properties.city}', state='${properties.state}'")
                    val matchedLocation = findMatchedBmkgLocation(properties)

                    if (matchedLocation != null) {
                        val fullLocationName = buildFullLocationName(properties)
                        val kodePrimary = matchedLocation.kodeWilayah
                        val kodeFallback = matchedLocation.kodeKabupaten ?: matchedLocation.kodeWilayah

                        Log.i(LOG_TAG, "Match ditemukan! Nama Wilayah BMKG: '${matchedLocation.namaWilayah}'. Kode Wilayah (Primary): '${kodePrimary}', Kode Fallback: '${kodeFallback}'")

                        SharedPreferencesUtils.saveLocationData(
                            getApplication(),
                            fullLocationName,
                            kodePrimary,
                            kodeFallback
                        )
                        _lokasi.postValue(fullLocationName)
                        fetchWeather(kodePrimary, kodeFallback)
                        startAlertWorker()
                    } else {
                        val errorMsg = "Tidak ada kode BMKG yang ditemukan untuk lokasi Anda."
                        Log.w(LOG_TAG, errorMsg)
                        _errorMessage.postValue(errorMsg)
                        _isLoading.postValue(false)
                    }
                } else {
                    val errorMsg = "Tidak dapat menemukan alamat untuk lokasi Anda."
                    Log.w(LOG_TAG, errorMsg)
                    _errorMessage.postValue(errorMsg)
                    _isLoading.postValue(false)
                }
            } else {
                val errorBody = geoapifyResponse.errorBody()?.string()
                val errorMsg = "Gagal mengambil data lokasi dari Geoapify: ${geoapifyResponse.code()} - $errorBody"
                Log.e(LOG_TAG, errorMsg)
                _errorMessage.postValue(errorMsg)
                _isLoading.postValue(false)
            }
        } else {
            _isLoading.postValue(false)
        }
    }

    private suspend fun fetchWeather(kodePrimary: String, kodeFallback: String) {
        try {
            Log.i(LOG_TAG, "Mencoba mengambil data cuaca dengan kode wilayah PRIMARY: $kodePrimary")
            var response = withContext(Dispatchers.IO) {
                repository.getPrakiraanCuacaByKodeWilayah(kodePrimary)
            }

            if (!response.isSuccessful && response.code() == 404 && kodePrimary != kodeFallback) {
                Log.w(LOG_TAG, "Kode wilayah $kodePrimary gagal (404). Mencoba dengan kode wilayah FALLBACK: $kodeFallback")
                response = withContext(Dispatchers.IO) {
                    repository.getPrakiraanCuacaByKodeWilayah(kodeFallback)
                }
                Log.i(LOG_TAG, "Hasil percobaan fallback: isSuccessful=${response.isSuccessful}, code=${response.code()}")
            }

            if (response.isSuccessful) {
                val body = response.body()
                val cuacaDetailData = body?.data
                    ?.firstOrNull()
                    ?.cuaca
                    ?.flatten()
                    ?.let { pilihJamTerdekat(it) }

                if (cuacaDetailData != null) {
                    Log.d(LOG_TAG, "Data cuaca berhasil diterima: ${cuacaDetailData.deskripsiCuaca}")
                    _cuacaDetail.postValue(cuacaDetailData)
                    _suhuStatus.postValue(checkTemperatureStatus(cuacaDetailData))
                } else {
                    Log.e(LOG_TAG, "Data cuaca kosong untuk kode wilayah: $kodePrimary atau $kodeFallback")
                    _errorMessage.postValue("Data cuaca kosong.")
                    _cuacaDetail.postValue(null)
                    _suhuStatus.postValue("Gagal")
                }

                body?.let { processCuacaResponse(it) }
            } else {
                val errorBody = response.errorBody()?.string()
                val errorMsg = "Gagal mengambil data cuaca: ${response.code()} - $errorBody"
                Log.e(LOG_TAG, errorMsg)
                _errorMessage.postValue(errorMsg)
                _cuacaDetail.postValue(null)
                _suhuStatus.postValue("Gagal")
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Kesalahan jaringan: ${e.message}", e)
            _errorMessage.postValue("Kesalahan jaringan: ${e.message}")
            _cuacaDetail.postValue(null)
            _suhuStatus.postValue("Gagal")
        } finally {
            delay(500)
            _isLoading.postValue(false)
            Log.d(LOG_TAG, "Selesai memuat data.")
        }
    }

    fun fetchWeatherByStation(kodeWilayah: String, namaWilayah: String) {
        _isLoading.postValue(true)
        _errorMessage.postValue(null)
        _lokasiStation.postValue(namaWilayah)

        viewModelScope.launch {
            try {
                val apiKodeWilayah = API_CODE_MAP.getOrDefault(kodeWilayah, kodeWilayah)
                Log.d(LOG_TAG, "Mencari cuaca untuk stasiun: $namaWilayah (Kode CSV: $kodeWilayah) -> API Kode: $apiKodeWilayah")

                val response = withContext(Dispatchers.IO) {
                    repository.getPrakiraanCuacaByKodeWilayah(apiKodeWilayah)
                }

                if (response.isSuccessful) {
                    val body = response.body()
                    val cuacaDetailData = body?.data
                        ?.firstOrNull()
                        ?.cuaca
                        ?.flatten()
                        ?.let { pilihJamTerdekat(it) }

                    if (cuacaDetailData != null) {
                        Log.d(LOG_TAG, "Data cuaca stasiun berhasil diterima: ${cuacaDetailData.deskripsiCuaca}")
                        _cuacaStation.postValue(cuacaDetailData)
                    } else {
                        val errorMsg = "Data cuaca kosong untuk stasiun $namaWilayah."
                        Log.e(LOG_TAG, errorMsg)
                        _errorMessage.postValue(errorMsg)
                        _cuacaStation.postValue(null)
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    val errorMsg = "Gagal mengambil data cuaca untuk stasiun $namaWilayah: ${response.code()} - $errorBody"
                    Log.e(LOG_TAG, errorMsg)
                    _errorMessage.postValue(errorMsg)
                    _cuacaStation.postValue(null)
                }
            } catch (e: Exception) {
                val errorMsg = "Kesalahan jaringan: ${e.message}"
                Log.e(LOG_TAG, errorMsg, e)
                _errorMessage.postValue(errorMsg)
                _cuacaStation.postValue(null)
            } finally {
                delay(500)
                _isLoading.postValue(false)
                Log.d(LOG_TAG, "Selesai memuat data stasiun.")
            }
        }
    }

    private suspend fun getLocation(): Location? = suspendCoroutine { continuation ->
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        continuation.resume(location)
                    } else {
                        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                            .setMinUpdateIntervalMillis(500)
                            .build()
                        val locationCallback = object : LocationCallback() {
                            override fun onLocationResult(locationResult: LocationResult) {
                                fusedLocationClient.removeLocationUpdates(this)
                                continuation.resume(locationResult.lastLocation)
                            }
                        }
                        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(LOG_TAG, "Gagal mendapatkan last location: ${e.message}", e)
                    continuation.resume(null)
                }
        } catch (e: SecurityException) {
            Log.e(LOG_TAG, "Izin lokasi tidak diberikan", e)
            continuation.resume(null)
        }
    }

    private fun findMatchedBmkgLocation(properties: GeoapifyProperties): BmkgLocation? {
        val allBmkgLocations = _allBmkgLocations.value ?: return null
        val normalizedVillage = normalizeWilayahNama(properties.village)
        val normalizedCityDistrict = normalizeWilayahNama(properties.city_district)
        val normalizedCity = normalizeWilayahNama(properties.city)
        val normalizedCounty = normalizeWilayahNama(properties.county)
        val normalizedState = normalizeWilayahNama(properties.state)
        Log.d(LOG_TAG, "Geoapify -> village='$normalizedVillage', city_district='$normalizedCityDistrict', city/county='${normalizedCity.ifBlank { normalizedCounty }}', state='$normalizedState'")
        if (normalizedVillage.isNotBlank() && normalizedCityDistrict.isNotBlank() && (normalizedCity.isNotBlank() || normalizedCounty.isNotBlank())) {
            val matchFullHierarchy = allBmkgLocations.find { bmkgLoc ->
                val isDesa = bmkgLoc.kodeDesa.isNullOrBlank().not()
                val bmkgVillageName = normalizeWilayahNama(bmkgLoc.namaWilayah)
                val bmkgKecamatanName = bmkgLoc.kodeKecamatan?.let { kecKode ->
                    allBmkgLocations.find { it.kodeWilayah == kecKode }?.let { normalizeWilayahNama(it.namaWilayah) }
                }
                val bmkgKabupatenName = bmkgLoc.kodeKabupaten?.let { kabKode ->
                    allBmkgLocations.find { it.kodeWilayah == kabKode }?.let { normalizeWilayahNama(it.namaWilayah) }
                }

                isDesa &&
                        bmkgVillageName == normalizedVillage &&
                        bmkgKecamatanName == normalizedCityDistrict &&
                        (bmkgKabupatenName == normalizedCity || bmkgKabupatenName == normalizedCounty)
            }
            if (matchFullHierarchy != null) {
                Log.d(LOG_TAG, "Prio 1 Match: Ditemukan kecocokan hierarki lengkap: '${matchFullHierarchy.namaWilayah}' (${matchFullHierarchy.kodeWilayah})")
                return matchFullHierarchy
            }
        }
        if (normalizedVillage.isNotBlank() && normalizedCityDistrict.isNotBlank()) {
            val matchVillageAndKecamatan = allBmkgLocations.find { bmkgLoc ->
                val isDesa = bmkgLoc.kodeDesa.isNullOrBlank().not()
                val bmkgVillageName = normalizeWilayahNama(bmkgLoc.namaWilayah)
                val bmkgKecamatanName = bmkgLoc.kodeKecamatan?.let { kecKode ->
                    allBmkgLocations.find { it.kodeWilayah == kecKode }?.let { normalizeWilayahNama(it.namaWilayah) }
                }

                isDesa &&
                        bmkgVillageName == normalizedVillage &&
                        bmkgKecamatanName == normalizedCityDistrict
            }
            if (matchVillageAndKecamatan != null) {
                Log.d(LOG_TAG, "Prio 2 Match: Ditemukan kecocokan Desa+Kecamatan: '${matchVillageAndKecamatan.namaWilayah}' (${matchVillageAndKecamatan.kodeWilayah})")
                return matchVillageAndKecamatan
            }
        }
        if (normalizedVillage.isNotBlank()) {
            val matchVillage = allBmkgLocations.find { bmkgLoc ->
                val isDesa = bmkgLoc.kodeDesa.isNullOrBlank().not()
                isDesa && normalizeWilayahNama(bmkgLoc.namaWilayah) == normalizedVillage
            }
            if (matchVillage != null) {
                Log.d(LOG_TAG, "Prio 3 Match: Ditemukan kecocokan nama desa saja: '${matchVillage.namaWilayah}' (${matchVillage.kodeWilayah}). Ada risiko ambiguitas.")
                return matchVillage
            }
        }
        if (normalizedCityDistrict.isNotBlank()) {
            val matchKecamatan = allBmkgLocations.find { bmkgLoc ->
                val isKecamatan = bmkgLoc.kodeKecamatan.isNullOrBlank().not() && bmkgLoc.kodeDesa.isNullOrBlank()
                isKecamatan && normalizeWilayahNama(bmkgLoc.namaWilayah) == normalizedCityDistrict
            }
            if (matchKecamatan != null) {
                val kodeKecamatan = matchKecamatan.kodeWilayah
                val desaDiKecamatan = allBmkgLocations.find { bmkgLoc ->
                    bmkgLoc.kodeKecamatan == kodeKecamatan && bmkgLoc.kodeDesa.isNullOrBlank().not()
                }
                if (desaDiKecamatan != null) {
                    Log.d(LOG_TAG, "Prio 4 Match: Fallback, ditemukan kecamatan '${matchKecamatan.namaWilayah}'. Menggunakan desa pertama yang cocok: '${desaDiKecamatan.namaWilayah}' (${desaDiKecamatan.kodeWilayah})")
                    return desaDiKecamatan
                }
            }
        }
        val targetCity = normalizedCity.ifBlank { normalizedCounty }
        if (targetCity.isNotBlank()) {
            val matchKabupatenKota = allBmkgLocations.find { bmkgLoc ->
                val isKabupatenKota = bmkgLoc.kodeKabupaten.isNullOrBlank().not() && bmkgLoc.kodeKecamatan.isNullOrBlank()
                isKabupatenKota && normalizeWilayahNama(bmkgLoc.namaWilayah) == targetCity
            }
            if (matchKabupatenKota != null) {
                val kodeKabupaten = matchKabupatenKota.kodeWilayah
                val desaDiKabupaten = allBmkgLocations.find { bmkgLoc ->
                    bmkgLoc.kodeKabupaten == kodeKabupaten && bmkgLoc.kodeDesa.isNullOrBlank().not()
                }
                if (desaDiKabupaten != null) {
                    Log.d(LOG_TAG, "Prio 5 Match: Fallback, ditemukan kabupaten/kota '${matchKabupatenKota.namaWilayah}'. Menggunakan desa pertama yang cocok: '${desaDiKabupaten.namaWilayah}' (${desaDiKabupaten.kodeWilayah})")
                    return desaDiKabupaten
                }
            }
        }
        Log.w(LOG_TAG, "Tidak ada match BMKG yang ditemukan untuk lokasi Geoapify yang dinormalisasi.")
        return null
    }

    private fun buildFullLocationName(properties: GeoapifyProperties): String {
        val parts = LinkedHashSet<String>()
        properties.village?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        properties.suburb?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        properties.city_district?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        properties.county?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        properties.city?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        properties.state?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        return parts.joinToString(", ")
    }

    private fun normalizeWilayahNama(nama: String?): String {
        return nama
            ?.lowercase(Locale.getDefault())
            ?.replace(Regex("\\b(kecamatan|kabupaten|kota|desa|provinsi|prop)\\b"), "")
            ?.replace(Regex("[\\s.]+"), "")
            ?.replace(Regex("^\\d+"), "")
            ?.trim()
            ?: ""
    }

    private fun pilihJamTerdekat(cuacaList: List<CuacaDetail>): CuacaDetail? {
        val sekarang = Calendar.getInstance().timeInMillis
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
        return cuacaList.minByOrNull { cuaca ->
            try {
                val waktuPrakiraan = sdf.parse(cuaca.jamCuaca ?: "")?.time ?: Long.MAX_VALUE
                val diff = waktuPrakiraan - sekarang
                if (diff < 0) Long.MAX_VALUE else diff
            } catch (e: Exception) {
                Long.MAX_VALUE
            }
        }
    }

    private fun checkTemperatureStatus(cuacaDetail: CuacaDetail?): String {
        val suhuTerkini = cuacaDetail?.suhu ?: 0.0
        val status = when {
            suhuTerkini > AMBANG_BATAS_PANAS -> "Waspada Panas"
            suhuTerkini < AMBANG_BATAS_DINGIN -> "Siaga Dingin"
            else -> "Normal"
        }
        selectHealthTips(status)
        return status
    }

    private fun selectHealthTips(status: String) {
        val tips = when (status) {
            "Waspada Panas" -> listOf(
                HealthTip("Minum Air yang Cukup", "Pastikan Anda minum air lebih banyak dari biasanya untuk mencegah dehidrasi, terutama saat beraktivitas."),
                HealthTip("Hindari Paparan Matahari", "Kurangi aktivitas di luar ruangan, terutama antara pukul 10 pagi hingga 4 sore, dan cari tempat yang sejuk."),
                HealthTip("Kenakan Pakaian yang Tepat", "Gunakan pakaian longgar, berwarna terang, dan berbahan katun untuk membantu sirkulasi udara."),
                HealthTip("Waspadai Tanda Dehidrasi", "Kenali gejala seperti pusing, mulut kering, atau kelelahan, dan segera cari pertolongan jika perlu."),
                HealthTip("Lindungi Kulit dari Sinar Matahari", "Gunakan tabir surya dengan SPF minimal 30 saat berada di luar ruangan."),
                HealthTip("Mandi dengan Air Dingin", "Mandi atau siram tubuh dengan air dingin untuk membantu menurunkan suhu tubuh."),
                HealthTip("Hindari Minuman Beralkohol dan Kafein", "Minuman ini dapat mempercepat dehidrasi, sebaiknya hindari saat cuaca panas.")
            )
            "Siaga Dingin" -> listOf(
                HealthTip("Kenakan Pakaian Berlapis", "Gunakan pakaian berlapis dan jaket tebal untuk menjaga suhu tubuh tetap hangat saat di luar ruangan."),
                HealthTip("Minum Minuman Hangat", "Konsumsi minuman hangat seperti teh atau jahe untuk membantu menghangatkan tubuh dari dalam."),
                HealthTip("Jaga Kehangatan Rumah", "Pastikan jendela dan pintu tertutup rapat untuk mencegah udara dingin masuk dan jaga suhu ruangan tetap nyaman."),
                HealthTip("Makan Makanan Berenergi", "Konsumsi makanan yang kaya kalori seperti sup hangat, protein, dan karbohidrat untuk membantu tubuh menghasilkan panas."),
                HealthTip("Bergerak Aktif di Dalam Ruangan", "Lakukan peregangan ringan atau aktivitas fisik lain di dalam rumah untuk meningkatkan sirkulasi darah.")
            )
            else -> listOf(
                HealthTip("Jaga Pola Tidur Teratur", "Pastikan Anda mendapatkan tidur yang cukup setiap malam untuk menjaga daya tahan tubuh."),
                HealthTip("Pola Makan Sehat", "Konsumsi makanan bergizi seimbang dan kaya vitamin untuk meningkatkan imunitas tubuh."),
                HealthTip("Olahraga Teratur", "Lakukan aktivitas fisik ringan secara rutin untuk menjaga kebugaran tubuh."),
                HealthTip("Manajemen Stres", "Kelola stres dengan baik melalui meditasi atau hobi untuk menjaga kesehatan mental dan fisik."),
                HealthTip("Hidrasi yang Cukup", "Meskipun tidak terlalu panas, minum air yang cukup tetap penting untuk menjaga fungsi tubuh optimal."),
                HealthTip("Perhatikan Kebersihan Diri", "Mencuci tangan secara teratur dapat membantu mencegah penyakit.")
            )
        }
        _healthTips.postValue(tips)
    }

    fun setErrorMessage(message: String) {
        _errorMessage.postValue(message)
        _isLoading.postValue(false)
    }

    fun setLokasi(namaWilayah: String) {
        _lokasiStation.postValue(namaWilayah)
    }

    private val _cuacaHarian = MutableLiveData<List<CuacaDetailAnomali>>()
    val cuacaHarian: LiveData<List<CuacaDetailAnomali>> = _cuacaHarian

    fun processCuacaResponse(response: CuacaResponse) {
        val weeklyData = response.data?.firstOrNull()?.cuaca ?: emptyList()
        Log.d(LOG_TAG, "Total hari dalam data mentah: ${weeklyData.size}")
        val cuacaDenganAnomali = mutableListOf<CuacaDetailAnomali>()
        weeklyData.forEach { dailyData ->
            val suhuList = dailyData.mapNotNull { it.suhu }
            val suhuRataRata = if (suhuList.isNotEmpty()) suhuList.average() else 0.0
            dailyData.forEach { cuacaDetail ->
                val anomali = (cuacaDetail.suhu ?: 0.0) - suhuRataRata
                cuacaDenganAnomali.add(CuacaDetailAnomali(cuacaDetail, anomali))
            }
        }
        _cuacaHarian.postValue(cuacaDenganAnomali)
        val forecastList = weeklyData.mapIndexedNotNull { i, dailyData ->
            if (dailyData.isNotEmpty()) {
                val dayName = getDayName(dailyData.firstOrNull()?.localDatetime, i)
                val highTemp = dailyData.maxByOrNull { it.suhu ?: Double.MIN_VALUE }?.suhu?.toInt()
                val lowTemp = dailyData.minByOrNull { it.suhu ?: Double.MAX_VALUE }?.suhu?.toInt()
                val weatherDescription = dailyData.firstOrNull()?.deskripsiCuaca
                val iconResId = getWeatherIcon(weatherDescription)
                WeeklyForecastItem(
                    day = dayName,
                    iconResId = iconResId,
                    tempHigh = "${highTemp ?: "--"}°",
                    tempLow = "${lowTemp ?: "--"}°"
                )
            } else {
                Log.w(LOG_TAG, "Data harian kosong untuk hari ke-${i + 1}. Item tidak ditambahkan ke daftar.")
                null
            }
        }
        Log.d(LOG_TAG, "Ukuran list prakiraan akhir: ${forecastList.size}")
        _weeklyForecast.postValue(forecastList)
    }

    private fun getDayName(datetime: String?, dayOffset: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, dayOffset)
        val dayFormat = SimpleDateFormat("EEE", Locale("id", "ID"))
        val defaultDayName = dayFormat.format(calendar.time)
        if (datetime.isNullOrBlank()) {
            return defaultDayName
        }
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            try {
                val format = SimpleDateFormat(pattern, Locale("id", "ID"))
                val date: Date? = format.parse(datetime)
                if (date != null) {
                    val dayFormatResult = SimpleDateFormat("EEE", Locale("id", "ID"))
                    return dayFormatResult.format(date)
                }
            } catch (e: Exception) {
                Log.d(LOG_TAG, "Gagal mengurai '$datetime' dengan pola '$pattern'")
            }
        }
        Log.e(LOG_TAG, "Gagal mengurai string tanggal dengan format apa pun: $datetime. Menggunakan nama hari default: $defaultDayName.")
        return defaultDayName
    }

    private fun getWeatherIcon(weatherDesc: String?): Int {
        return when {
            weatherDesc.isNullOrBlank() -> R.drawable.ic_cloud
            weatherDesc.contains("hujan", true) -> R.drawable.ic_rain
            weatherDesc.contains("cerah", true) && !weatherDesc.contains("berawan", true) -> R.drawable.ic_sunny
            weatherDesc.contains("berawan", true) && !weatherDesc.contains("cerah", true) -> R.drawable.ic_cloudy
            weatherDesc.contains("cerah berawan", true) -> R.drawable.ic_cloudy_sunny
            weatherDesc.contains("kabut", true) -> R.drawable.ic_cloud
            weatherDesc.contains("petir", true) -> R.drawable.ic_thunderstorm
            else -> R.drawable.ic_cloud
        }
    }
}