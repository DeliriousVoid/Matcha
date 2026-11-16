package com.deliriousvoid.openvkmatcha.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.deliriousvoid.openvkmatcha.data.db.entity.DraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftsDao {

    @Upsert
    suspend fun saveDraft(draft: DraftEntity)

    @Query("SELECT * FROM drafts WHERE accountKey = :accountKey AND peerId = :peerId LIMIT 1")
    suspend fun getDraft(accountKey: String, peerId: Int): DraftEntity?

    @Query("DELETE FROM drafts WHERE accountKey = :accountKey AND peerId = :peerId")
    suspend fun deleteDraft(accountKey: String, peerId: Int)

    @Query("SELECT * FROM drafts WHERE accountKey = :accountKey")
    fun observeDrafts(accountKey: String): Flow<List<DraftEntity>>
}
