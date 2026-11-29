package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["phone"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val firstName: String,
    val lastName: String,
    val phone: String,
    val birthDate: String = "",
    val email: String = "",
    val passwordHash: String,
    val photoUri: String? = null,
    val role: String = "client", // "client", "doctor", "pharmacy", "admin"
    val status: String = "approved" // "approved", "pending", "rejected"
)
