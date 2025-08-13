package edu.project.tempalert.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import edu.project.tempalert.model.CuacaDetail

@Entity(tableName = "cuaca")
data class CuacaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val namaLokasi: String,
    val suhu: Double?,
    val deskripsiCuaca: String?,
    val kelembaban: Int?,
    val kecepatanAngin: Double?,
    val arahAngin: String?,
    val jamUpdate: String
)

fun CuacaDetail.toCuacaEntity(namaLokasi: String): CuacaEntity {
    return CuacaEntity(
        namaLokasi = namaLokasi,
        suhu = this.suhu,
        deskripsiCuaca = this.deskripsiCuaca,
        kelembaban = this.kelembaban,
        kecepatanAngin = this.kecepatanAngin,
        arahAngin = this.arahAngin,
        jamUpdate = this.jamCuaca ?: ""
    )
}