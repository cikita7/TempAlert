package edu.project.tempalert.utils

import android.content.Context
import android.content.SharedPreferences

object SharedPreferencesUtils {
    private const val PREFS_NAME = "temp_alert_prefs"

    private const val KEY_KODE_WILAYAH_ADM4 = "kode_wilayah_adm4"
    private const val KEY_KODE_WILAYAH_ADM3 = "kode_wilayah_adm3"
    private const val KEY_LOKASI_NAMA = "lokasi_nama"

    private fun getSharedPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveLocationData(context: Context, lokasiNama: String, kodeAdm4: String, kodeAdm3: String) {
        with(getSharedPreferences(context).edit()) {
            putString(KEY_LOKASI_NAMA, lokasiNama)
            putString(KEY_KODE_WILAYAH_ADM4, kodeAdm4)
            putString(KEY_KODE_WILAYAH_ADM3, kodeAdm3)
            apply()
        }
    }

    fun getKodeWilayahAdm4(context: Context): String? {
        return getSharedPreferences(context).getString(KEY_KODE_WILAYAH_ADM4, null)
    }

    fun getKodeWilayahAdm3(context: Context): String? {
        return getSharedPreferences(context).getString(KEY_KODE_WILAYAH_ADM3, null)
    }

    fun getLokasiNama(context: Context): String? {
        return getSharedPreferences(context).getString(KEY_LOKASI_NAMA, null)
    }
}