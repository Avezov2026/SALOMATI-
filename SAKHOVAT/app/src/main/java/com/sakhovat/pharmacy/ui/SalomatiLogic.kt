package com.sakhovat.pharmacy.ui

import com.sakhovat.pharmacy.data.Medicine

/**
 * Чистая бизнес-логика SALOMATI: нормализация телефона, поиск/фильтрация,
 * сортировка лекарств и операции с корзиной.
 */
object SalomatiLogic {

    /** Приводит номер телефона к формату +992XXXXXXXXX (если 9 цифр или начинается с 992). */
    fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("992") -> "+$digits"
            digits.length == 9       -> "+992$digits"
            else                     -> "+$digits"
        }
    }

    /** Фильтрует список лекарств по категории и поисковому запросу (RU / TJ / описание). */
    fun filterMedicines(
        medicines: List<Medicine>,
        category: String = "all",
        query: String = ""
    ): List<Medicine> {
        var list = medicines
        if (category != "all") {
            list = list.filter { it.category.equals(category, ignoreCase = true) }
        }
        if (query.isNotBlank()) {
            list = list.filter {
                it.nameRu.contains(query, ignoreCase = true) ||
                    it.nameTj.contains(query, ignoreCase = true) ||
                    it.descriptionRu.contains(query, ignoreCase = true) ||
                    it.descriptionTj.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true)
            }
        }
        return list
    }

    /** Сортирует лекарства по цене (price_asc / price_desc), названию (name) или по умолчанию. */
    fun sortMedicines(medicines: List<Medicine>, sortBy: String): List<Medicine> =
        when (sortBy) {
            "price_asc"  -> medicines.sortedBy { it.price }
            "price_desc" -> medicines.sortedByDescending { it.price }
            "name"       -> medicines.sortedBy { it.nameRu }
            else         -> medicines
        }

    /** Увеличивает количество товара в корзине на 1. */
    fun addToCartMap(cart: Map<Int, Int>, medicineId: Int): Map<Int, Int> =
        cart.toMutableMap().apply {
            this[medicineId] = (this[medicineId] ?: 0) + 1
        }

    /** Уменьшает количество товара в корзине на 1 или удаляет позицию, если осталось <= 1. */
    fun removeFromCartMap(cart: Map<Int, Int>, medicineId: Int): Map<Int, Int> =
        cart.toMutableMap().apply {
            val count = this[medicineId] ?: return@apply
            if (count <= 1) remove(medicineId) else this[medicineId] = count - 1
        }

    /** Вычисляет общую стоимость товаров в корзине. */
    fun calculateCartTotal(cart: Map<Int, Int>, medicines: List<Medicine>): Double {
        val byId = medicines.associateBy { it.id }
        return cart.entries.sumOf { (id, qty) ->
            val price = byId[id]?.price ?: 0.0
            price * qty
        }
    }
}
