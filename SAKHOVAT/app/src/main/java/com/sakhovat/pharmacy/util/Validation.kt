package com.sakhovat.pharmacy.util

/**
 * Общие правила проверки пользовательского ввода при регистрации
 * для всех ролей: клиент, врач, аптека.
 */
object SalomatiValidation {

    private val personNameRegex =
        Regex("^[\\p{L}]+(?:[\\s'’-]+[\\p{L}]+)*$")

    private val placeRegex =
        Regex("^[\\p{L}][\\p{L}\\s.'’-]*$")

    private val emailRegex =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private const val VOWELS = "аеёиоуыэюяәӣӯaeiouy"

    /**
     * Имя/фамилия/ФИО: только буквы (кириллица, латиница, таджикские буквы),
     * пробелы, дефис и апостроф. Цифры, знаки и наборы без гласных запрещены.
     */
    fun isValidPersonName(value: String): Boolean {
        val text = value.trim()
        if (text.length !in 2..80) return false
        if (!personNameRegex.matches(text)) return false

        val letters = text.filter { it.isLetter() }
        if (letters.length < 2) return false

        return letters.any { it.lowercaseChar() in VOWELS }
    }

    /**
     * Название аптеки/организации: минимум 3 буквы и хотя бы одна гласная.
     * Нельзя смешивать буквы и цифры внутри одного слова («н43щрпи»),
     * но можно «Аптека №1», «SALOMATI 24».
     */
    fun isValidEntityName(value: String): Boolean {
        val text = value.trim()
        if (text.length !in 3..100) return false

        val tokens = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.any { token ->
                token.any { it.isLetter() } && token.any { it.isDigit() }
            }
        ) {
            return false
        }

        val letters = text.filter { it.isLetter() }
        if (letters.length < 3) return false
        return letters.any { it.lowercaseChar() in VOWELS }
    }

    /** Город/населённый пункт: только буквы, пробелы, точки, дефисы, апостроф. */
    fun isValidPlaceName(value: String): Boolean {
        val text = value.trim()
        if (text.length !in 2..80) return false
        if (!placeRegex.matches(text)) return false
        return text.any { it.isLetter() }
    }

    /** Текст (специальность, место работы, образование): минимум 2 буквы. */
    fun hasMeaningfulLetters(value: String, minLetters: Int = 2): Boolean {
        val text = value.trim()
        return text.length >= minLetters && text.count { it.isLetter() } >= minLetters
    }

    fun isValidEmail(value: String): Boolean {
        val text = value.trim()
        if (text.isEmpty()) return true
        if (text.length > 120) return false
        return emailRegex.matches(text)
    }
}
