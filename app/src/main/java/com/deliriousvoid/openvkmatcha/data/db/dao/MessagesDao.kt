package com.deliriousvoid.openvkmatcha.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.deliriousvoid.openvkmatcha.data.db.entity.AuthorEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.MessageEntity

@Dao
interface MessagesDao {

    @Upsert
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Upsert
    suspend fun insertAuthors(authors: List<AuthorEntity>)

    @Query("SELECT * FROM messages WHERE accountKey = :accountKey AND peerId = :peerId AND isDeleted = 0 ORDER BY messageId DESC LIMIT :limit OFFSET :offset")
    suspend fun getMessages(accountKey: String, peerId: Int, limit: Int, offset: Int): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE accountKey = :accountKey AND peerId = :peerId AND isDeleted = 0 ORDER BY messageId DESC")
    suspend fun getAllMessagesForPeer(accountKey: String, peerId: Int): List<MessageEntity>

    @Query("SELECT * FROM authors WHERE accountKey = :accountKey AND authorId IN (:authorIds)")
    suspend fun getAuthors(accountKey: String, authorIds: List<Int>): List<AuthorEntity>

    @Query("SELECT * FROM messages WHERE accountKey = :accountKey AND peerId = :peerId AND messageId = :messageId LIMIT 1")
    suspend fun getMessage(accountKey: String, peerId: Int, messageId: Int): MessageEntity?

    @Query("""
        SELECT * FROM messages 
        WHERE accountKey = :accountKey AND peerId = :peerId AND isDeleted = 0 
          AND (date < :date OR (date = :date AND messageId <= :messageId))
        ORDER BY date DESC, messageId DESC 
        LIMIT :limit
    """)
    suspend fun getMessagesBefore(accountKey: String, peerId: Int, date: Long, messageId: Int, limit: Int): List<MessageEntity>

    @Query("""
        SELECT * FROM messages 
        WHERE accountKey = :accountKey AND peerId = :peerId AND isDeleted = 0 
          AND (date > :date OR (date = :date AND messageId >= :messageId))
        ORDER BY date ASC, messageId ASC 
        LIMIT :limit
    """)
    suspend fun getMessagesAfter(accountKey: String, peerId: Int, date: Long, messageId: Int, limit: Int): List<MessageEntity>

    @Query("UPDATE messages SET text = :newText, isEdited = 1, rawJson = :updatedRawJson WHERE accountKey = :accountKey AND peerId = :peerId AND messageId = :messageId")
    suspend fun updateMessageText(accountKey: String, peerId: Int, messageId: Int, newText: String, updatedRawJson: String)

    @Query("UPDATE messages SET isDeleted = 1 WHERE accountKey = :accountKey AND peerId = :peerId AND messageId = :messageId")
    suspend fun markAsDeleted(accountKey: String, peerId: Int, messageId: Int)

    @Query("DELETE FROM messages WHERE accountKey = :accountKey AND peerId = :peerId")
    suspend fun clearPeerHistory(accountKey: String, peerId: Int)

    @Query("""
        SELECT messages.messageId FROM messages
        JOIN messages_fts ON messages.rowid = messages_fts.rowid
        WHERE messages.accountKey = :accountKey 
          AND messages.peerId = :peerId 
          AND messages.isDeleted = 0 
          AND messages_fts MATCH :ftsQuery
        ORDER BY messages.date DESC, messages.messageId DESC
    """)
    suspend fun searchMessagesFts(accountKey: String, peerId: Int, ftsQuery: String): List<Int>

    @Query("""
        SELECT messageId FROM messages
        WHERE accountKey = :accountKey 
          AND peerId = :peerId 
          AND isDeleted = 0 
          AND text LIKE :likeQuery
        ORDER BY date DESC, messageId DESC
    """)
    suspend fun searchMessagesLike(accountKey: String, peerId: Int, likeQuery: String): List<Int>
}
