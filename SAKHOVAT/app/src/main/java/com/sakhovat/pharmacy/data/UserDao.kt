package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun register(user: User): Long

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): User?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): User?

    @Query("SELECT * FROM users ORDER BY id DESC")
    fun getAll(): Flow<List<User>>

    @Query("SELECT * FROM users ORDER BY id DESC")
    suspend fun getAllOnce(): List<User>

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun updateRole(userId: Int, role: String)

    @Query("UPDATE users SET status = :status WHERE id = :userId")
    suspend fun updateStatus(userId: Int, status: String)

    @Query("UPDATE users SET photoUri = :path WHERE id = :userId")
    suspend fun updatePhoto(userId: Int, path: String?)

    @Update
    suspend fun update(user: User)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteById(userId: Int)
}
