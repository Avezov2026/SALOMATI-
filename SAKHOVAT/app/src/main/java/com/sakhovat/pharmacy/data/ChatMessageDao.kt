package com.sakhovat.pharmacy.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {

    @Query("SELECT * FROM chat_messages WHERE consultationKey = :key ORDER BY createdAt ASC, id ASC")
    fun getByKey(key: String): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages WHERE consultationKey = :key ORDER BY createdAt ASC, id ASC")
    suspend fun getByKeyOnce(key: String): List<ChatMessage>

    @Query("SELECT * FROM chat_messages WHERE consultationKey = :key AND serverId = :serverId LIMIT 1")
    suspend fun findByServerId(key: String, serverId: Int): ChatMessage?

    @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): ChatMessage?

    @Query("SELECT * FROM chat_messages WHERE consultationKey = :key AND serverId > 0 AND attachmentLocalPath = '' AND messageType IN ('image', 'document')")
    suspend fun getMissingAttachments(key: String): List<ChatMessage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessage): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<ChatMessage>)

    @Query("UPDATE chat_messages SET serverId = :serverId WHERE id = :localId")
    suspend fun setServerId(localId: Int, serverId: Int)

    @Query("UPDATE chat_messages SET attachmentLocalPath = :path WHERE id = :id")
    suspend fun setAttachmentPath(id: Int, path: String)

    @Query("UPDATE chat_messages SET recommendationJson = :json WHERE id = :id")
    suspend fun setRecommendationJson(id: Int, json: String)

    @Query("UPDATE chat_messages SET consultationKey = :newKey WHERE consultationKey = :oldKey")
    suspend fun moveToKey(oldKey: String, newKey: String)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAll()
}
