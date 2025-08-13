package edu.project.tempalert.model

import com.google.gson.annotations.SerializedName

data class CuacaResponse(
    @SerializedName("data")
    val data: List<DataWrapper>? = null
)

data class DataWrapper(
    @SerializedName("lokasi")
    val lokasi: Lokasi? = null,

    @SerializedName("cuaca")
    val cuaca: List<List<CuacaDetail>>? = null
)

data class Lokasi(
    @SerializedName("provinsi")
    val provinsi: String? = null,
    @SerializedName("kotkab")
    val kotkab: String? = null,
    @SerializedName("kecamatan")
    val kecamatan: String? = null,
    @SerializedName("desa")
    val desa: String? = null
)

data class CuacaDetail(
    @SerializedName("datetime")
    val datetime: String? = null,
    @SerializedName("local_datetime")
    val localDatetime: String? = null,
    @SerializedName("t")
    val suhu: Double? = null,
    @SerializedName("hu")
    val kelembaban: Int? = null,
    @SerializedName("weather_desc")
    val deskripsiCuaca: String? = null,
    @SerializedName("weather_desc_en")
    val deskripsiCuacaEn: String? = null,
    @SerializedName("ws")
    val kecepatanAngin: Double? = null,
    @SerializedName("wd")
    val arahAngin: String? = null,
    @SerializedName("tcc")
    val tutupanAwan: Int? = null,
    @SerializedName("vs_text")
    val jarakPandang: String? = null
) {

    val jamCuaca: String?
        get() = localDatetime
}
