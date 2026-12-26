package com.sakhovat.pharmacy.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сообщение защищённого чата между клиентом и врачом.
 *
 * Черновик сообщения сначала сохраняется локально (serverId = 0), затем
 * синхронизируется с сервером. Вложения хранятся в приватной папке приложения.
 */
@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    /** Ключ чата: "srv_<serverId>" для синхронизированной консультации, "loc_<id>" — локально. */
    val consultationKey: String,
    /** Роль отправителя: "client" или "doctor". */
    val senderRole: String,
    /** text | image | document | recommendation */
    val messageType: String = "text",
    val text: String = "",
    val attachmentName: String = "",
    val attachmentType: String = "",
    /** Путь к локальной копии вложения (фото или документа). */
    val attachmentLocalPath: String = "",
    /** JSON рекомендации лекарств (для messageType = "recommendation"). */
    val recommendationJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** ID сообщения на сервере (0 — ещё не отправлено). */
    val serverId: Int = 0,
    val isRead: Boolean = false
)
