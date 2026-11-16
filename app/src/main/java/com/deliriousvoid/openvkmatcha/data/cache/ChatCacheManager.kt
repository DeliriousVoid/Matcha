package com.deliriousvoid.openvkmatcha.data.cache

import android.content.Context
import com.deliriousvoid.openvkmatcha.data.db.AppDatabase
import com.deliriousvoid.openvkmatcha.data.db.entity.AuthorEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.ConversationEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.DraftEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.MessageEntity
import com.deliriousvoid.openvkmatcha.data.model.AuthorInfo
import com.deliriousvoid.openvkmatcha.data.model.ChatMessage
import com.deliriousvoid.openvkmatcha.data.model.ParsedHistory
import com.deliriousvoid.openvkmatcha.data.model.Peer
import com.deliriousvoid.openvkmatcha.data.model.PeerType
import com.deliriousvoid.openvkmatcha.data.parser.JsonParsers
import com.deliriousvoid.openvkmatcha.util.MLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

class ChatCacheManager(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val messagesDao = db.messagesDao()
    private val conversationsDao = db.conversationsDao()
    private val draftsDao = db.draftsDao()
    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val prefs = context.getSharedPreferences("chat_positions", Context.MODE_PRIVATE)

    init {
        cleanupLegacyCache()
    }

    private fun getAccountKey(): String {
        try {
            val app = com.deliriousvoid.openvkmatcha.OpenVKMatchaApp.instance
            val currentAccountId = app.accountManager.getCurrentAccountId()
            if (!currentAccountId.isNullOrBlank()) {
                return currentAccountId
            }
            val currentAccount = app.accountManager.getCurrentAccount()
            if (currentAccount != null) {
                return currentAccount.id
            }
            val token = app.tokenManager.getToken()
            if (!token.isNullOrBlank()) {
                return token.hashCode().toString()
            }
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Error resolving account key", e)
        }
        return "default"
    }

    private fun cleanupLegacyCache() {
        try {
            val dir = File(context.cacheDir, "chat_history")
            if (dir.exists()) {
                val files = dir.listFiles() ?: return
                for (file in files) {
                    val name = file.name
                    if ((name.startsWith("history_") || name.startsWith("peer_")) && name.endsWith(".json")) {
                        file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to cleanup legacy cache", e)
        }
    }

    suspend fun saveRawHistory(peerId: Int, jsonResponse: JSONObject) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val responseObj = if (jsonResponse.has("response")) jsonResponse.optJSONObject("response") else jsonResponse
            val items = responseObj?.optJSONArray("items") ?: return@withContext

            val now = System.currentTimeMillis()
            val authorEntities = mutableListOf<AuthorEntity>()
            val parsedAuthors = JsonParsers.parseProfilesAndGroups(jsonResponse)
            parsedAuthors.forEach { (authorId, info) ->
                authorEntities.add(
                    AuthorEntity(
                        accountKey = accountKey,
                        authorId = authorId,
                        name = info.name,
                        avatar = info.avatar,
                        online = info.online,
                        mobileOnline = info.mobileOnline,
                        verified = info.verified,
                        lastSeenTime = info.lastSeen?.time,
                        lastSeenPlatform = info.lastSeen?.platform,
                        updatedAt = now
                    )
                )
            }
            try {
                val currentAccount = com.deliriousvoid.openvkmatcha.OpenVKMatchaApp.instance.accountManager.getCurrentAccount()
                if (currentAccount != null) {
                    val currentUserId = currentAccount.userId.toIntOrNull()
                    if (currentUserId != null && currentUserId != 0 && !parsedAuthors.containsKey(currentUserId)) {
                        authorEntities.add(
                            AuthorEntity(
                                accountKey = accountKey,
                                authorId = currentUserId,
                                name = currentAccount.fullName,
                                avatar = currentAccount.photoUrl,
                                online = true,
                                mobileOnline = false,
                                verified = currentAccount.isVerified,
                                updatedAt = now
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                MLog.e("ChatCacheManager", "Error resolving current user author", e)
            }
            if (authorEntities.isNotEmpty()) {
                messagesDao.insertAuthors(authorEntities)
            }

            val messageEntities = mutableListOf<MessageEntity>()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val msgId = item.optInt("id")
                if (msgId == 0) continue

                val fromId = item.optInt("from_id").takeIf { it != 0 }
                    ?: item.optInt("user_id").takeIf { it != 0 }
                    ?: item.optInt("author_id", 0)
                val date = item.optLong("date")
                val parsedSingle = JsonParsers.parseSingleMessageItem(item, peerId)
                val text = parsedSingle.text
                val isOutgoing = item.optInt("out", 0) == 1
                val isRead = item.optInt("read_state", 0) == 1
                val isEdited = (item.has("update_time") && !item.isNull("update_time") && item.optLong("update_time", 0L) > 0L) ||
                               (item.has("edit_date") && !item.isNull("edit_date") && item.optLong("edit_date", 0L) > 0L) ||
                               item.optBoolean("is_edited", false) ||
                               item.optInt("is_edited", 0) == 1 ||
                               item.optBoolean("edited", false) ||
                               item.optInt("edited", 0) == 1
                val isDeleted = item.optBoolean("is_deleted", false) || item.optInt("deleted", 0) == 1
                val isPinned = item.optBoolean("is_pinned", false) || item.optInt("is_pinned", 0) == 1

                messageEntities.add(
                    MessageEntity(
                        accountKey = accountKey,
                        peerId = peerId,
                        messageId = msgId,
                        fromId = fromId,
                        date = date,
                        text = text,
                        isOutgoing = isOutgoing,
                        isRead = isRead,
                        isEdited = isEdited,
                        isDeleted = isDeleted,
                        isPinned = isPinned,
                        rawJson = item.toString()
                    )
                )
            }

            if (messageEntities.isNotEmpty()) {
                messagesDao.insertMessages(messageEntities)
            }
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save chat history cache for peer $peerId: ${e.message}", e)
        }
    }

    private suspend fun entitiesToParsedHistory(accountKey: String, peerId: Int, entities: List<MessageEntity>): ParsedHistory {
        if (entities.isEmpty()) return ParsedHistory(emptyList(), emptyMap())

        val authorIds = entities.map { it.fromId }.distinct()
        val authorEntities = if (authorIds.isNotEmpty()) {
            messagesDao.getAuthors(accountKey, authorIds)
        } else emptyList()

        val authorsMap = authorEntities.associate { entity ->
            val lastSeen = if (entity.lastSeenTime != null && entity.lastSeenPlatform != null) {
                com.deliriousvoid.openvkmatcha.data.model.LastSeen(
                    platform = entity.lastSeenPlatform,
                    time = entity.lastSeenTime
                )
            } else null
            entity.authorId to AuthorInfo(
                id = entity.authorId,
                name = entity.name,
                avatar = entity.avatar ?: "",
                online = entity.online,
                mobileOnline = entity.mobileOnline,
                verified = entity.verified,
                lastSeen = lastSeen
            )
        }

        val chatMessages = entities.mapNotNull { entity ->
            try {
                val rawObj = JSONObject(entity.rawJson)
                val base = JsonParsers.parseSingleMessageItem(rawObj, peerId)
                val effectiveText = if (entity.isEdited) entity.text else base.text
                val finalMsg = base.copy(
                    id = entity.messageId,
                    peerId = entity.peerId,
                    fromId = entity.fromId,
                    text = effectiveText,
                    date = entity.date,
                    isOutgoing = entity.isOutgoing,
                    isRead = entity.isRead,
                    isEdited = entity.isEdited,
                    isDeleted = entity.isDeleted,
                    isPinned = entity.isPinned
                )
                if (finalMsg.attachments.any { it is com.deliriousvoid.openvkmatcha.data.model.MessageAttachment.MoneyTransfer } &&
                    (finalMsg.text.contains("голос", ignoreCase = true) || finalMsg.text.contains("перевод", ignoreCase = true))) {
                    finalMsg.copy(text = "")
                } else {
                    finalMsg
                }
            } catch (e: Exception) {
                MLog.e("ChatCacheManager", "Failed to parse message from DB: ${entity.messageId}", e)
                null
            }
        }

        return ParsedHistory(messages = chatMessages, authors = authorsMap)
    }

    suspend fun getCachedHistory(peerId: Int, limit: Int = 100, offset: Int = 0): ParsedHistory? = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val entities = messagesDao.getMessages(accountKey, peerId, limit, offset)
            if (entities.isEmpty()) return@withContext null
            entitiesToParsedHistory(accountKey, peerId, entities)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to read chat history cache for peer $peerId: ${e.message}", e)
            null
        }
    }

    suspend fun getCachedHistoryAround(peerId: Int, targetId: Int, radius: Int = 20): ParsedHistory? = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val target = messagesDao.getMessage(accountKey, peerId, targetId) ?: return@withContext null
            val before = messagesDao.getMessagesBefore(accountKey, peerId, target.date, target.messageId, radius)
            val after = messagesDao.getMessagesAfter(accountKey, peerId, target.date, target.messageId, radius)
            val combined = (before + after).distinctBy { it.messageId }.sortedWith { a, b ->
                when {
                    a.date != b.date -> b.date.compareTo(a.date)
                    else -> b.messageId.compareTo(a.messageId)
                }
            }
            entitiesToParsedHistory(accountKey, peerId, combined)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to get history around $targetId: ${e.message}", e)
            null
        }
    }

    suspend fun updateCachedMessage(peerId: Int, messageId: Int, newText: String) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val existing = messagesDao.getMessage(accountKey, peerId, messageId)
            val updatedJson = if (existing != null && existing.rawJson.isNotBlank()) {
                try {
                    val obj = JSONObject(existing.rawJson)
                    obj.put("text", newText)
                    obj.put("update_time", System.currentTimeMillis() / 1000)
                    obj.put("is_edited", 1)
                    obj.toString()
                } catch (e: Exception) {
                    existing.rawJson
                }
            } else ""

            messagesDao.updateMessageText(accountKey, peerId, messageId, newText, updatedJson)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to update cached message $messageId for peer $peerId: ${e.message}", e)
        }
    }

    suspend fun markCachedMessageDeleted(peerId: Int, messageId: Int) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            messagesDao.markAsDeleted(accountKey, peerId, messageId)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to mark cached message $messageId deleted for peer $peerId: ${e.message}", e)
        }
    }

    suspend fun searchMessagesInChat(peerId: Int, query: String): List<Int> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        try {
            val accountKey = getAccountKey()
            val likeResults = try {
                messagesDao.searchMessagesLike(accountKey, peerId, "%$cleanQuery%")
            } catch (e: Exception) {
                emptyList()
            }

            val words = cleanQuery.split(Regex("\\s+")).map { it.replace(Regex("[^\\p{L}\\p{Nd}]"), "") }.filter { it.isNotBlank() }
            val ftsResults = if (words.isNotEmpty()) {
                try {
                    val ftsQuery = words.joinToString(" ") { "\"$it\"*" }
                    messagesDao.searchMessagesFts(accountKey, peerId, ftsQuery)
                } catch (e: Exception) {
                    emptyList()
                }
            } else emptyList()

            (ftsResults + likeResults).distinct().sortedDescending()
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Error searching messages in chat $peerId: ${e.message}", e)
            emptyList()
        }
    }

    fun saveVisiblePosition(peerId: Int, messageId: Int) {
        if (messageId <= 0) return
        val key = getAccountKey()
        prefs.edit().putInt("pos_${key}_$peerId", messageId).apply()
    }

    fun getVisiblePosition(peerId: Int): Int? {
        val key = getAccountKey()
        val id = prefs.getInt("pos_${key}_$peerId", -1)
        return if (id > 0) id else null
    }

    fun clearPosition(peerId: Int) {
        val key = getAccountKey()
        prefs.edit().remove("pos_${key}_$peerId").apply()
    }

    suspend fun savePeerInfo(peer: Peer) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val existing = conversationsDao.getConversation(accountKey, peer.id)
            val effectiveLastSeen = peer.lastSeen ?: if (existing?.lastSeenTime != null && existing.lastSeenPlatform != null) {
                com.deliriousvoid.openvkmatcha.data.model.LastSeen(
                    platform = existing.lastSeenPlatform,
                    time = existing.lastSeenTime
                )
            } else null

            val entity = ConversationEntity(
                accountKey = accountKey,
                peerId = peer.id,
                type = peer.type.name,
                title = peer.title,
                photo = peer.photo,
                online = peer.online,
                mobileOnline = peer.mobileOnline,
                verified = peer.verified,
                membersCount = peer.membersCount ?: existing?.membersCount,
                lastSeenTime = effectiveLastSeen?.time,
                lastSeenPlatform = effectiveLastSeen?.platform,
                unreadCount = existing?.unreadCount ?: 0,
                isMuted = existing?.isMuted ?: false,
                lastMessageId = existing?.lastMessageId ?: 0,
                lastMessageText = existing?.lastMessageText ?: "",
                lastMessageDate = existing?.lastMessageDate ?: 0L,
                inRead = existing?.inRead ?: 0,
                outRead = existing?.outRead ?: 0,
                isLastMessageOutgoing = existing?.isLastMessageOutgoing ?: false,
                lastMessageMediaUrl = existing?.lastMessageMediaUrl,
                lastMessageMediaType = existing?.lastMessageMediaType,
                lastMessagePrefix = existing?.lastMessagePrefix,
                lastMessageJson = existing?.lastMessageJson,
                sortOrder = existing?.sortOrder ?: 0L
            )
            conversationsDao.insertConversation(entity)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save peer cache for ${peer.id}: ${e.message}", e)
        }
    }

    suspend fun getCachedPeerInfo(peerId: Int): Peer? = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val entity = conversationsDao.getConversation(accountKey, peerId) ?: return@withContext null
            val type = try {
                PeerType.valueOf(entity.type)
            } catch (e: Exception) {
                PeerType.USER
            }
            val lastSeen = if (entity.lastSeenTime != null && entity.lastSeenPlatform != null) {
                com.deliriousvoid.openvkmatcha.data.model.LastSeen(
                    platform = entity.lastSeenPlatform,
                    time = entity.lastSeenTime
                )
            } else null

            Peer(
                id = entity.peerId,
                type = type,
                title = entity.title,
                photo = entity.photo,
                online = entity.online,
                mobileOnline = entity.mobileOnline,
                verified = entity.verified,
                membersCount = entity.membersCount,
                lastSeen = lastSeen
            )
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to get cached peer info for $peerId: ${e.message}", e)
            null
        }
    }

    suspend fun saveConversations(conversations: List<com.deliriousvoid.openvkmatcha.data.model.Conversation>) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val entities = conversations.mapIndexed { index, conv ->
                val sortOrder = if (conv.lastMessageDate > 0) conv.lastMessageDate else (System.currentTimeMillis() - index * 1000)
                ConversationEntity(
                    accountKey = accountKey,
                    peerId = conv.peer.id,
                    type = conv.peer.type.name,
                    title = conv.peer.title,
                    photo = conv.peer.photo,
                    online = conv.peer.online,
                    mobileOnline = conv.peer.mobileOnline,
                    verified = conv.peer.verified,
                    membersCount = conv.peer.membersCount,
                    lastSeenTime = conv.peer.lastSeen?.time,
                    lastSeenPlatform = conv.peer.lastSeen?.platform,
                    unreadCount = conv.unreadCount,
                    isMuted = conv.isMuted,
                    lastMessageId = conv.lastMessageId,
                    lastMessageText = conv.lastMessage,
                    lastMessageDate = conv.lastMessageDate,
                    inRead = conv.inRead,
                    outRead = conv.outRead,
                    isLastMessageOutgoing = conv.isLastMessageOutgoing,
                    lastMessageMediaUrl = conv.lastMessageMediaUrl,
                    lastMessageMediaType = conv.lastMessageMediaType,
                    lastMessagePrefix = conv.lastMessagePrefix,
                    lastMessageJson = null,
                    sortOrder = sortOrder
                )
            }
            conversationsDao.insertConversations(entities)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save conversations to DB: ${e.message}", e)
        }
    }

    suspend fun getCachedConversations(): List<com.deliriousvoid.openvkmatcha.data.model.Conversation> = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            val entities = conversationsDao.getConversations(accountKey)
            entities.map { entity ->
                val type = try {
                    PeerType.valueOf(entity.type)
                } catch (e: Exception) {
                    PeerType.USER
                }
                val lastSeen = if (entity.lastSeenTime != null && entity.lastSeenPlatform != null) {
                    com.deliriousvoid.openvkmatcha.data.model.LastSeen(
                        platform = entity.lastSeenPlatform,
                        time = entity.lastSeenTime
                    )
                } else null

                com.deliriousvoid.openvkmatcha.data.model.Conversation(
                    peer = Peer(
                        id = entity.peerId,
                        type = type,
                        title = entity.title,
                        photo = entity.photo,
                        online = entity.online,
                        mobileOnline = entity.mobileOnline,
                        verified = entity.verified,
                        membersCount = entity.membersCount,
                        lastSeen = lastSeen
                    ),
                    lastMessage = entity.lastMessageText,
                    lastMessageDate = entity.lastMessageDate,
                    unreadCount = entity.unreadCount,
                    lastMessageId = entity.lastMessageId,
                    inRead = entity.inRead,
                    outRead = entity.outRead,
                    isMuted = entity.isMuted,
                    isLastMessageOutgoing = entity.isLastMessageOutgoing,
                    lastMessageMediaUrl = entity.lastMessageMediaUrl,
                    lastMessageMediaType = entity.lastMessageMediaType,
                    lastMessagePrefix = entity.lastMessagePrefix
                )
            }
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to get cached conversations from DB: ${e.message}", e)
            emptyList()
        }
    }

    fun getPinnedPeerIds(): List<Int> {
        return try {
            val key = getAccountKey()
            val pinnedPrefs = context.getSharedPreferences("pinned_chats", Context.MODE_PRIVATE)
            val jsonStr = pinnedPrefs.getString("pinned_list_$key", null)
            if (!jsonStr.isNullOrBlank()) {
                val array = org.json.JSONArray(jsonStr)
                (0 until array.length()).map { array.getInt(it) }
            } else {
                val set = pinnedPrefs.getStringSet("pinned_$key", emptySet()) ?: emptySet()
                set.mapNotNull { it.toIntOrNull() }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePinnedPeerIds(peerIds: List<Int>) {
        try {
            val key = getAccountKey()
            val pinnedPrefs = context.getSharedPreferences("pinned_chats", Context.MODE_PRIVATE)
            val array = org.json.JSONArray()
            peerIds.distinct().forEach { array.put(it) }
            pinnedPrefs.edit().putString("pinned_list_$key", array.toString()).apply()
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save pinned peer IDs: ${e.message}")
        }
    }

    fun getArchivedPeerIds(): List<Int> {
        return try {
            val key = getAccountKey()
            val archivedPrefs = context.getSharedPreferences("archived_chats", Context.MODE_PRIVATE)
            val jsonStr = archivedPrefs.getString("archived_list_$key", null)
            if (!jsonStr.isNullOrBlank()) {
                val array = org.json.JSONArray(jsonStr)
                (0 until array.length()).map { array.getInt(it) }
            } else {
                val set = archivedPrefs.getStringSet("archived_$key", emptySet()) ?: emptySet()
                set.mapNotNull { it.toIntOrNull() }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveArchivedPeerIds(peerIds: List<Int>) {
        try {
            val key = getAccountKey()
            val archivedPrefs = context.getSharedPreferences("archived_chats", Context.MODE_PRIVATE)
            val array = org.json.JSONArray()
            peerIds.distinct().forEach { array.put(it) }
            archivedPrefs.edit().putString("archived_list_$key", array.toString()).apply()
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save archived peer IDs: ${e.message}")
        }
    }

    suspend fun saveDraft(peerId: Int, text: String, replyToMessageId: Int? = null) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            draftsDao.saveDraft(
                DraftEntity(
                    accountKey = accountKey,
                    peerId = peerId,
                    text = text,
                    replyToMessageId = replyToMessageId,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to save draft for peer $peerId: ${e.message}", e)
        }
    }

    fun saveDraftAsync(peerId: Int, text: String, replyToMessageId: Int? = null) {
        cacheScope.launch {
            saveDraft(peerId, text, replyToMessageId)
        }
    }

    suspend fun getDraft(peerId: Int): DraftEntity? = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            draftsDao.getDraft(accountKey, peerId)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to get draft for peer $peerId: ${e.message}", e)
            null
        }
    }

    suspend fun deleteDraft(peerId: Int) = withContext(Dispatchers.IO) {
        try {
            val accountKey = getAccountKey()
            draftsDao.deleteDraft(accountKey, peerId)
        } catch (e: Exception) {
            MLog.e("ChatCacheManager", "Failed to delete draft for peer $peerId: ${e.message}", e)
        }
    }

    fun deleteDraftAsync(peerId: Int) {
        cacheScope.launch {
            deleteDraft(peerId)
        }
    }

    fun observeDrafts(): Flow<List<DraftEntity>> {
        val accountKey = getAccountKey()
        return draftsDao.observeDrafts(accountKey)
    }
}
