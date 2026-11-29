package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmacyDao {

    @Query("SELECT * FROM pharmacies WHERE status = 'approved' ORDER BY name")
    fun getAllApproved(): Flow<List<Pharmacy>>

    @Query("SELECT * FROM pharmacies WHERE city = :city AND status = 'approved' ORDER BY name")
    fun getByCity(city: String): Flow<List<Pharmacy>>

    @Query("SELECT * FROM pharmacies WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Pharmacy?

    @Query("SELECT * FROM pharmacies WHERE userId = :userId LIMIT 1")
    suspend fun getByUserId(userId: Int): Pharmacy?

    @Query("SELECT * FROM pharmacies WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): Pharmacy?

    @Query("SELECT * FROM pharmacies ORDER BY id DESC")
    fun getAll(): Flow<List<Pharmacy>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(pharmacies: List<Pharmacy>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pharmacy: Pharmacy): Long

    @Update
    suspend fun update(pharmacy: Pharmacy)

    @Query("UPDATE pharmacies SET status = :status WHERE id = :pharmacyId")
    suspend fun updateStatus(pharmacyId: Int, status: String)

    @Query("SELECT COUNT(*) FROM pharmacies")
    suspend fun count(): Int
}
