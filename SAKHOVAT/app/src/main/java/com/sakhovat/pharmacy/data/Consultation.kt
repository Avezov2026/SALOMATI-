package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "consultations")
data class Consultation(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int,
    val doctorId: Int,
    val doctorName: String,
    val specialty: String,
    val date: String,
    val time: String,
    val status: String = "pending", // "pending", "confirmed", "completed", "cancelled"
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** ФИО и телефон пациента — заполняются при записи и приходят с сервера для врача. */
    val patientName: String = "",
    val patientPhone: String = "",
    /** ID записи на сервере (0 — запись ещё не синхронизирована). */
    val serverId: Int = 0
)
