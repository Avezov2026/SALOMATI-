package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HospitalDao {

    @Query("SELECT * FROM hospitals ORDER BY name")
    fun getAll(): Flow<List<Hospital>>

    @Query("SELECT * FROM hospitals WHERE city = :city ORDER BY name")
    fun getByCity(city: String): Flow<List<Hospital>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(hospitals: List<Hospital>)

    @Query("SELECT COUNT(*) FROM hospitals")
    suspend fun count(): Int
}
