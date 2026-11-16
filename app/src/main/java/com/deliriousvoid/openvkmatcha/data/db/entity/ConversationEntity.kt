package com.deliriousvoid.openvkmatcha.data.db.entity

import androidx.room.Entity

@Entity(
    tableName = "conversations",
    primaryKeys = ["accountKey", "peerId"]
)
data class ConversationEntity(
    val accountKey: String,
    val peerId: Int,
    val type: String,
    val title: String,
    val photo: String,
    val online: Boolean,
    val mobileOnline: Boolean,
    val verified: Boolean,
    val membersCount: Int?,
    val lastSeenTime: Long?,
    val lastSeenPlatform: Int?,
    val unreadCount: Int,
    val isMuted: Boolean,
    val lastMessageId: Int,
    val lastMessageText: String,
    val lastMessageDate: Long,
    val inRead: Int,
    val outRead: Int,
    val isLastMessageOutgoing: Boolean,
    val lastMessageMediaUrl: String?,
    val lastMessageMediaType: String?,
    val lastMessagePrefix: String?,
    val lastMessageJson: String?,
    val sortOrder: Long
)
