package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "orders")
data class Order(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val itemsSummary: String,
    val totalAmount: Double,
    val deliveryAddress: String,
    val deliveryType: String = "delivery",
    val status: String = "new",
    val createdAt: Long = System.currentTimeMillis(),
    val pharmacyName: String = "Аптека SAKHOVAT №1",
    /** ID заказа на сервере (0 — заказ ещё не синхронизирован). */
    val serverId: Int = 0
)
