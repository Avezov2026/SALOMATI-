package com.sakhovat.pharmacy.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Модель рекомендации лекарств от врача.
 * Хранится в чате как JSON и отображается у клиента карточкой
 * с кнопкой «Купить в аптеке».
 */
data class RecommendedMedicine(
    val medicineId: Int,
    val nameRu: String,
    val nameTj: String = "",
    val price: Double = 0.0,
    val imageName: String = "",
    val quantity: Int = 1,
    val usage: String = "",
    val duration: String = "",
    val comment: String = "",
    val isPrescription: Boolean = false
)

data class PrescriptionInfo(
    val number: String = "",
    val diagnosis: String = "",
    val validityDays: Int = 30,
    val doctorName: String = "",
    val issuedAt: Long = System.currentTimeMillis()
)

data class MedicationRecommendation(
    val items: List<RecommendedMedicine> = emptyList(),
    val comment: String = "",
    val doctorName: String = "",
    val prescription: PrescriptionInfo? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): String = JSONObject().apply {
        put("comment", comment)
        put("doctorName", doctorName)
        put("createdAt", createdAt)
        put("items", JSONArray().apply {
            items.forEach { item ->
                put(JSONObject().apply {
                    put("medicineId", item.medicineId)
                    put("nameRu", item.nameRu)
                    put("nameTj", item.nameTj)
                    put("price", item.price)
                    put("imageName", item.imageName)
                    put("quantity", item.quantity)
                    put("usage", item.usage)
                    put("duration", item.duration)
                    put("comment", item.comment)
                    put("isPrescription", item.isPrescription)
                })
            }
        })
        prescription?.let { p ->
            put("prescription", JSONObject().apply {
                put("number", p.number)
                put("diagnosis", p.diagnosis)
                put("validityDays", p.validityDays)
                put("doctorName", p.doctorName)
                put("issuedAt", p.issuedAt)
            })
        }
    }.toString()

    companion object {
        fun fromJson(raw: String): MedicationRecommendation? {
            if (raw.isBlank()) return null
            return try {
                val root = JSONObject(raw)
                val itemsArray = root.optJSONArray("items") ?: JSONArray()
                val items = mutableListOf<RecommendedMedicine>()
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.optJSONObject(i) ?: continue
                    items.add(
                        RecommendedMedicine(
                            medicineId = obj.optInt("medicineId", 0),
                            nameRu = obj.optString("nameRu"),
                            nameTj = obj.optString("nameTj"),
                            price = obj.optDouble("price", 0.0),
                            imageName = obj.optString("imageName"),
                            quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                            usage = obj.optString("usage"),
                            duration = obj.optString("duration"),
                            comment = obj.optString("comment"),
                            isPrescription = obj.optBoolean("isPrescription", false)
                        )
                    )
                }
                val prescription = root.optJSONObject("prescription")?.let { p ->
                    PrescriptionInfo(
                        number = p.optString("number"),
                        diagnosis = p.optString("diagnosis"),
                        validityDays = p.optInt("validityDays", 30),
                        doctorName = p.optString("doctorName"),
                        issuedAt = p.optLong("issuedAt", System.currentTimeMillis())
                    )
                }
                MedicationRecommendation(
                    items = items,
                    comment = root.optString("comment"),
                    doctorName = root.optString("doctorName"),
                    prescription = prescription,
                    createdAt = root.optLong("createdAt", System.currentTimeMillis())
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}
