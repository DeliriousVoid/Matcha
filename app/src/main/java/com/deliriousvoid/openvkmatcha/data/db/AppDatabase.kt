package com.deliriousvoid.openvkmatcha.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.deliriousvoid.openvkmatcha.data.db.dao.ConversationsDao
import com.deliriousvoid.openvkmatcha.data.db.dao.DraftsDao
import com.deliriousvoid.openvkmatcha.data.db.dao.MessagesDao
import com.deliriousvoid.openvkmatcha.data.db.entity.AuthorEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.ConversationEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.DraftEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.MessageEntity
import com.deliriousvoid.openvkmatcha.data.db.entity.MessageFtsEntity

@Database(
    entities = [
        MessageEntity::class,
        AuthorEntity::class,
        ConversationEntity::class,
        MessageFtsEntity::class,
        DraftEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun messagesDao(): MessagesDao
    abstract fun conversationsDao(): ConversationsDao
    abstract fun draftsDao(): DraftsDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "matcha.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
