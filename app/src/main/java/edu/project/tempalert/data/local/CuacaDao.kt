package edu.project.tempalert.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CuacaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCuaca(cuaca: CuacaEntity)

    @Query("SELECT * FROM cuaca ORDER BY id DESC LIMIT 1")
    fun getCuaca(): Flow<CuacaEntity?>

    @Query("DELETE FROM cuaca")
    suspend fun deleteAll()
}