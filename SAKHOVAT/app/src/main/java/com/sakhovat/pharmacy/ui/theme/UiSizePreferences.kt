package com.sakhovat.pharmacy.ui.theme

import android.content.Context

/**
 * Размер интерфейса: стандартный, удобный (крупнее) и крупный.
 * Хранится в тех же SharedPreferences, что и тема/язык.
 */
enum class UiSize(val scale: Float) {
    STANDARD(1.0f),
    COMFORTABLE(1.12f),
    LARGE(1.24f)
}

object UiSizePreferences {

    private const val PREFS_NAME = "salomati_prefs"
    private const val KEY_UI_SIZE = "ui_size"

    fun load(context: Context): UiSize {
        val raw = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_UI_SIZE, null)

        return when (raw) {
            "comfortable" -> UiSize.COMFORTABLE
            "large" -> UiSize.LARGE
            else -> UiSize.STANDARD
        }
    }

    fun save(context: Context, size: UiSize) {
        val value = when (size) {
            UiSize.STANDARD -> "standard"
            UiSize.COMFORTABLE -> "comfortable"
            UiSize.LARGE -> "large"
        }

        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UI_SIZE, value)
            .apply()
    }
}
