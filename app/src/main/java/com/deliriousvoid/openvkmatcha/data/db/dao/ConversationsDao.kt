package com.deliriousvoid.openvkmatcha.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.deliriousvoid.openvkmatcha.data.db.entity.ConversationEntity

@Dao
interface ConversationsDao {

    @Upsert
    suspend fun insertConversations(conversations: List<ConversationEntity>)

    @Upsert
    suspend fun insertConversation(conversation: ConversationEntity)

    @Query("SELECT * FROM conversations WHERE accountKey = :accountKey ORDER BY sortOrder DESC")
    suspend fun getConversations(accountKey: String): List<ConversationEntity>

    @Query("SELECT * FROM conversations WHERE accountKey = :accountKey AND peerId = :peerId LIMIT 1")
    suspend fun getConversation(accountKey: String, peerId: Int): ConversationEntity?

    @Query("DELETE FROM conversations WHERE accountKey = :accountKey AND peerId = :peerId")
    suspend fun deleteConversation(accountKey: String, peerId: Int)
}
