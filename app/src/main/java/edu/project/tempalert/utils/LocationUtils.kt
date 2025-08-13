package edu.project.tempalert.utils

import android.content.Context
import android.content.SharedPreferences

object LocationUtils {
    private const val PREFS_NAME = "tempalert_prefs"
    private const val KEY_LATITUDE = "latitude"
    private const val KEY_LONGITUDE = "longitude"
    private const val KEY_KODE_WILAYAH = "kode_wilayah"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLocation(context: Context, latitude: Double, longitude: Double) {
        getPrefs(context).edit().apply {
            putFloat(KEY_LATITUDE, latitude.toFloat())
            putFloat(KEY_LONGITUDE, longitude.toFloat())
            apply()
        }
    }

    fun saveKodeWilayah(context: Context, kodeWilayah: String) {
        getPrefs(context).edit().apply {
            putString(KEY_KODE_WILAYAH, kodeWilayah)
            apply()
        }
    }

    fun getLocation(context: Context): Pair<Double, Double> {
        val prefs = getPrefs(context)
        val defaultLat = -6.2088
        val defaultLon = 106.8456
        val lat = prefs.getFloat(KEY_LATITUDE, defaultLat.toFloat()).toDouble()
        val lon = prefs.getFloat(KEY_LONGITUDE, defaultLon.toFloat()).toDouble()
        return lat to lon
    }

    fun getKodeWilayah(context: Context): String? {
        val prefs = getPrefs(context)
        val defaultKodeWilayah = "31.71.01.1001"
        return prefs.getString(KEY_KODE_WILAYAH, defaultKodeWilayah)
    }
}
