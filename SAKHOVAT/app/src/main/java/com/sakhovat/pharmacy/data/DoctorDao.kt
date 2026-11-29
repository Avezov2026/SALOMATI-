package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DoctorDao {

    @Query("SELECT * FROM doctors WHERE status = 'approved' ORDER BY fullName")
    fun getAllApproved(): Flow<List<Doctor>>

    @Query("SELECT * FROM doctors WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Doctor?

    @Query("SELECT * FROM doctors WHERE userId = :userId LIMIT 1")
    suspend fun getByUserId(userId: Int): Doctor?

    @Query("SELECT * FROM doctors WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): Doctor?

    @Query("SELECT * FROM doctors ORDER BY id DESC")
    fun getAll(): Flow<List<Doctor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(doctors: List<Doctor>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doctor: Doctor): Long

    @Update
    suspend fun update(doctor: Doctor)

    @Query("UPDATE doctors SET status = :status WHERE id = :doctorId")
    suspend fun updateStatus(doctorId: Int, status: String)

    @Query("SELECT COUNT(*) FROM doctors")
    suspend fun count(): Int
}
