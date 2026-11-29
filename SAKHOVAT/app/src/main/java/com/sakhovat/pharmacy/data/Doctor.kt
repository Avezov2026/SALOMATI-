package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "doctors")
data class Doctor(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val fullName: String,
    val phone: String,
    val email: String = "",
    val specialtyRu: String,
    val specialtyTj: String = "",
    val specialtyEn: String = "",
    val education: String,
    val experienceYears: Int,
    val workplace: String,
    val documents: String = "",
    val photoName: String = "",
    val status: String = "approved", // "pending", "approved", "rejected"
    val city: String = "Душанбе",
    val userId: Int = 0
)
