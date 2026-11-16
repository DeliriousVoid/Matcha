package com.deliriousvoid.openvkmatcha.data.db.entity

import androidx.room.Entity

@Entity(
    tableName = "authors",
    primaryKeys = ["accountKey", "authorId"]
)
data class AuthorEntity(
    val accountKey: String,
    val authorId: Int,
    val name: String,
    val avatar: String?,
    val online: Boolean,
    val mobileOnline: Boolean = false,
    val verified: Boolean = false,
    val lastSeenTime: Long? = null,
    val lastSeenPlatform: Int? = null,
    val updatedAt: Long
)
