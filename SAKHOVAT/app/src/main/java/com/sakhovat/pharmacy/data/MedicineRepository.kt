package com.sakhovat.pharmacy.data

class MedicineRepository(private val dao: MedicineDao) {
    fun getAll() = dao.getAll()
    fun getPopular() = dao.getPopular()
    fun search(query: String) = dao.search(query)
    suspend fun insert(medicine: Medicine) = dao.insert(medicine)
    suspend fun update(medicine: Medicine) = dao.update(medicine)
    suspend fun delete(medicine: Medicine) = dao.delete(medicine)
}
