package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pharmacies")
data class Pharmacy(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val ownerName: String = "",
    val phone: String,
    val email: String = "",
    val city: String = "Душанбе",
    val address: String,
    val workingHours: String = "08:00 - 22:00",
    val licenseNumber: String = "",
    val photoName: String = "",
    val status: String = "approved", // "pending", "approved", "rejected"
    val userId: Int = 0
)
