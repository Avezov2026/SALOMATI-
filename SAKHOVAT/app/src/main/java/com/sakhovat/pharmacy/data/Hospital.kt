package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "hospitals")
data class Hospital(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val typeRu: String,
    val typeTj: String,
    val typeEn: String = "",
    val address: String,
    val phone: String,
    val city: String = "Душанбе",
    val workingHours: String = "24/7"
)
