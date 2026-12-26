package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsultationDao {

    @Query("SELECT * FROM consultations WHERE userId = :userId ORDER BY createdAt DESC")
    fun getByUserId(userId: Int): Flow<List<Consultation>>

    @Query("SELECT * FROM consultations WHERE doctorId = :doctorId ORDER BY createdAt DESC")
    fun getByDoctorId(doctorId: Int): Flow<List<Consultation>>

    @Query("SELECT * FROM consultations ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Consultation>>

    @Query("SELECT * FROM consultations WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Consultation?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(consultation: Consultation): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(consultations: List<Consultation>)

    @Query("UPDATE consultations SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Int, status: String)

    @Query("UPDATE consultations SET serverId = :serverId WHERE id = :id")
    suspend fun setServerId(id: Int, serverId: Int)

    @Update
    suspend fun update(consultation: Consultation)

    @Query("SELECT COUNT(*) FROM consultations")
    suspend fun count(): Int

    @Query("DELETE FROM consultations WHERE userId = :userId")
    suspend fun deleteByUserId(userId: Int)

    @Query("DELETE FROM consultations WHERE id < 0")
    suspend fun deleteServerConsultations()
}
