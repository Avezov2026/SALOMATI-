package com.sakhovat.pharmacy.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Экстренный вызов скорой помощи в Таджикистане.
 *
 * Используем ACTION_DIAL, а не ACTION_CALL: открывается номеронабиратель
 * с уже введённым номером. Разрешение CALL_PHONE при этом не требуется.
 */
object EmergencyDialer {

    const val AMBULANCE_NUMBER = "103"

    fun dialIntent(): Intent =
        Intent(
            Intent.ACTION_DIAL,
            Uri.parse("tel:$AMBULANCE_NUMBER")
        )

    fun call(context: Context) {
        val intent = dialIntent().apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        runCatching { context.startActivity(intent) }
    }
}
