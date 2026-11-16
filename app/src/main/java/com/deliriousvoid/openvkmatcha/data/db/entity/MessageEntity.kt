package com.deliriousvoid.openvkmatcha.data.db.entity

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "messages",
    primaryKeys = ["accountKey", "peerId", "messageId"],
    indices = [
        Index(value = ["accountKey", "peerId", "date"]),
        Index(value = ["accountKey", "peerId", "messageId"])
    ]
)
data class MessageEntity(
    val accountKey: String,
    val peerId: Int,
    val messageId: Int,
    val fromId: Int,
    val date: Long,
    val text: String,
    val isOutgoing: Boolean,
    val isRead: Boolean,
    val isEdited: Boolean,
    val isDeleted: Boolean,
    val isPinned: Boolean,
    val rawJson: String
)
