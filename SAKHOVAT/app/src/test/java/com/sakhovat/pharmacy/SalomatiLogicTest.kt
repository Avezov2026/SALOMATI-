package com.sakhovat.pharmacy

import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.network.SalomatiApiClient
import com.sakhovat.pharmacy.ui.SalomatiLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SalomatiLogicTest {

    private val sampleMedicines = listOf(
        Medicine(
            id = 1,
            nameRu = "Парацетамол",
            nameTj = "Паратсетамол",
            descriptionRu = "Жаропонижающее",
            descriptionTj = "Пасткунандаи ҳарорат",
            category = "Лекарства",
            price = 12.0
        ),
        Medicine(
            id = 2,
            nameRu = "Витамин C",
            nameTj = "Витамини C",
            descriptionRu = "Иммунитет",
            descriptionTj = "Масуният",
            category = "Витамины",
            price = 35.5
        ),
        Medicine(
            id = 3,
            nameRu = "Амоксициллин",
            nameTj = "Амокситсиллин",
            descriptionRu = "Антибиотик",
            descriptionTj = "Антибиотик",
            category = "Лекарства",
            price = 24.0
        )
    )

    // ── 1. Нормализация телефона ──────────────────────────────────

    @Test
    fun normalizePhone_formats9DigitsWith992Prefix() {
        assertEquals("+992900123456", SalomatiLogic.normalizePhone("900123456"))
    }

    @Test
    fun normalizePhone_stripsSpacesAndDashes() {
        assertEquals("+992900123456", SalomatiLogic.normalizePhone("+992 (900) 12-34-56"))
    }

    @Test
    fun normalizePhone_keepsExisting992Prefix() {
        assertEquals("+992918776655", SalomatiLogic.normalizePhone("992918776655"))
    }

    // ── 2. Поиск и фильтрация лекарств ────────────────────────────

    @Test
    fun filterMedicines_byCategory() {
        val vitamins = SalomatiLogic.filterMedicines(sampleMedicines, category = "Витамины")
        assertEquals(1, vitamins.size)
        assertEquals("Витамин C", vitamins.first().nameRu)
    }

    @Test
    fun filterMedicines_byRussianAndTajikQueryCaseInsensitive() {
        val resRu = SalomatiLogic.filterMedicines(sampleMedicines, query = "парацет")
        assertEquals(listOf(1), resRu.map { it.id })

        val resTj = SalomatiLogic.filterMedicines(sampleMedicines, query = "паратсет")
        assertEquals(listOf(1), resTj.map { it.id })
    }

    @Test
    fun filterMedicines_blankQueryReturnsAllInCategory() {
        val meds = SalomatiLogic.filterMedicines(sampleMedicines, category = "Лекарства", query = "   ")
        assertEquals(2, meds.size)
    }

    // ── 3. Сортировка ─────────────────────────────────────────────

    @Test
    fun sortMedicines_priceAscAndDesc() {
        val asc = SalomatiLogic.sortMedicines(sampleMedicines, "price_asc")
        assertEquals(listOf(12.0, 24.0, 35.5), asc.map { it.price })

        val desc = SalomatiLogic.sortMedicines(sampleMedicines, "price_desc")
        assertEquals(listOf(35.5, 24.0, 12.0), desc.map { it.price })
    }

    @Test
    fun sortMedicines_byNameAndDefault() {
        val byName = SalomatiLogic.sortMedicines(sampleMedicines, "name")
        assertEquals(listOf("Амоксициллин", "Витамин C", "Парацетамол"), byName.map { it.nameRu })

        val defaultOrder = SalomatiLogic.sortMedicines(sampleMedicines, "default")
        assertEquals(listOf(1, 2, 3), defaultOrder.map { it.id })
    }

    // ── 4. Корзина ────────────────────────────────────────────────

    @Test
    fun cart_addRemoveAndTotalCalculation() {
        var cart = emptyMap<Int, Int>()
        cart = SalomatiLogic.addToCartMap(cart, 1)
        cart = SalomatiLogic.addToCartMap(cart, 1)
        cart = SalomatiLogic.addToCartMap(cart, 2)

        assertEquals(2, cart[1])
        assertEquals(1, cart[2])
        assertEquals(12.0 * 2 + 35.5, SalomatiLogic.calculateCartTotal(cart, sampleMedicines), 0.001)

        cart = SalomatiLogic.removeFromCartMap(cart, 1)
        assertEquals(1, cart[1])

        cart = SalomatiLogic.removeFromCartMap(cart, 1)
        assertTrue(1 !in cart)
        assertEquals(35.5, SalomatiLogic.calculateCartTotal(cart, sampleMedicines), 0.001)
    }

    // ── 5. Форматирование уведомлений для Telegram-бота ──────────

    @Test
    fun telegramFormatter_formatsOrderAndConsultation() {
        val order = Order(
            id = 42,
            userId = 1,
            itemsSummary = "Парацетамол x2",
            totalAmount = 24.0,
            deliveryAddress = "Душанбе, ул. Рудаки 10",
            deliveryType = "delivery",
            pharmacyName = "Аптека №1"
        )
        val orderMsg = SalomatiApiClient.formatOrderTelegramText(order)
        assertTrue(orderMsg.contains("#42"))
        assertTrue(orderMsg.contains("Парацетамол x2"))
        assertTrue(orderMsg.contains("24.0"))

        val consult = Consultation(
            id = 7,
            userId = 1,
            doctorId = 3,
            doctorName = "Др. Каримов",
            specialty = "Терапевт",
            date = "30.11.2026",
            time = "10:00",
            notes = "Головная боль"
        )
        val consultMsg = SalomatiApiClient.formatConsultationTelegramText(consult)
        assertTrue(consultMsg.contains("Др. Каримов"))
        assertTrue(consultMsg.contains("30.11.2026"))
        assertTrue(consultMsg.contains("Головная боль"))
    }
}
