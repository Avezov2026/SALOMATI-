package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicines")
data class Medicine(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nameRu: String,
    val nameTj: String,
    val descriptionRu: String,
    val descriptionTj: String,
    val category: String,
    val price: Double,
    val imageName: String = "",
    val isPopular: Boolean = false
)
