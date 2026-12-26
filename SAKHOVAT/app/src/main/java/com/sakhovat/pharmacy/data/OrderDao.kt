package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC")
    fun getByUserId(userId: Int): Flow<List<Order>>

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): Order?

    @Query("SELECT * FROM orders WHERE pharmacyName = :pharmacyName ORDER BY createdAt DESC")
    fun getByPharmacyName(pharmacyName: String): Flow<List<Order>>

    @Query("UPDATE orders SET status = :status WHERE id = :orderId")
    suspend fun updateStatus(orderId: Int, status: String)

    @Query("UPDATE orders SET serverId = :serverId WHERE id = :orderId")
    suspend fun setServerId(orderId: Int, serverId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: Order): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(orders: List<Order>)

    @Update
    suspend fun update(order: Order)

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun count(): Int

    @Query("DELETE FROM orders WHERE userId = :userId")
    suspend fun deleteByUserId(userId: Int)

    @Query("DELETE FROM orders WHERE id < 0")
    suspend fun deleteServerOrders()
}
