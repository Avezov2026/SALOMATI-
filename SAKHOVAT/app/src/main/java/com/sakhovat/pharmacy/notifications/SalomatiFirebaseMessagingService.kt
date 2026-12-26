package com.sakhovat.pharmacy.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.sakhovat.pharmacy.MainActivity
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.network.SalomatiApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Приём push-уведомлений SALOMATI.
 *
 * Поддерживаемые типы (data.type):
 *  - order        — заказы (клиент, аптека, администратор)
 *  - consultation — записи к врачу (пациент, врач, администратор)
 *  - message      — сообщения (заготовка для чата)
 *  - admin        — прочие события администратора
 */
class SalomatiFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val type = data["type"] ?: "general"

        val title = message.notification?.title
            ?: data["title"]
            ?: "SALOMATI"

        val body = message.notification?.body
            ?: data["body"]
            ?: "У вас новое уведомление"

        showNotification(type, title, body, data)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)

        val prefs = getSharedPreferences("salomati_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("fcm_token", token).apply()

        val authToken = prefs.getString("auth_token", "") ?: ""
        if (authToken.isBlank()) return

        val baseUrl = prefs.getString(
            "api_base_url",
            "https://salomati-backend.onrender.com"
        ) ?: "https://salomati-backend.onrender.com"

        // Токен обновился — отправляем его на сервер, чтобы push не терялись
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SalomatiApiClient.registerDeviceToken(baseUrl, token, authToken)
            } catch (_: Exception) {
                // Повторная регистрация произойдёт при следующем запуске
            }
        }
    }

    private fun showNotification(
        type: String,
        title: String,
        body: String,
        data: Map<String, String>
    ) {
        val (channelId, _) = channelFor(type)

        ensureChannels(this)

        val rawScreen = data["screen"] ?: defaultScreenFor(type)
        val consultationId = data["consultationId"].orEmpty()
        val screen = if (rawScreen == "chat" && consultationId.isNotBlank()) {
            "chat:$consultationId"
        } else {
            rawScreen
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("screen", screen)
            putExtra("notification_type", type)
        }

        val notificationId = data["notificationId"]?.toIntOrNull()
            ?: System.currentTimeMillis().toInt()

        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_salomati)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setColor(0xFF16A34A.toInt())
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Пользователь запретил уведомления — молча пропускаем
        }
    }

    private fun channelFor(type: String): Pair<String, String> = when (type) {
        "order" -> "salomati_orders" to "Заказы"
        "consultation" -> "salomati_appointments" to "Записи к врачу"
        "message" -> "salomati_messages" to "Сообщения"
        else -> "salomati_notifications" to "Уведомления SALOMATI"
    }

    private fun defaultScreenFor(type: String): String = when (type) {
        "order" -> "orders"
        "consultation" -> "consultations"
        "message" -> "chat"
        else -> "home"
    }

    companion object {
        /** Создаёт каналы уведомлений (вызывается при старте приложения). */
        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

            val channels = listOf(
                Triple("salomati_orders", "Заказы", "Статусы ваших заказов"),
                Triple(
                    "salomati_appointments",
                    "Записи к врачу",
                    "Подтверждение и отмена приёмов"
                ),
                Triple("salomati_messages", "Сообщения", "Новые сообщения"),
                Triple(
                    "salomati_notifications",
                    "Уведомления SALOMATI",
                    "Прочие уведомления"
                )
            )

            channels.forEach { (id, name, description) ->
                manager.createNotificationChannel(
                    NotificationChannel(
                        id,
                        name,
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        this.description = description
                        enableVibration(true)
                        enableLights(true)
                    }
                )
            }
        }
    }
}
