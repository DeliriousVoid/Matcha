package com.deliriousvoid.openvkmatcha.data.db.entity

import androidx.room.Entity

@Entity(
    tableName = "drafts",
    primaryKeys = ["accountKey", "peerId"]
)
data class DraftEntity(
    val accountKey: String,
    val peerId: Int,
    val text: String,
    val replyToMessageId: Int? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
