package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        GroupEntity::class,
        GroupMemberEntity::class,
        MediaEntity::class,
        MessageEntity::class,
        DialogStateEntity::class,
        StoryEntity::class,
        BotAppEntity::class,
        ModerationFlagEntity::class,
        NetworkReportEntity::class,
        CommunityAuditVoteEntity::class,
        KvEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class MariagramDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun groupDao(): GroupDao
    abstract fun messageDao(): MessageDao
    abstract fun dialogStateDao(): DialogStateDao
    abstract fun storyDao(): StoryDao
    abstract fun botAppDao(): BotAppDao
    abstract fun moderationDao(): ModerationDao
    abstract fun networkReportDao(): NetworkReportDao
    abstract fun communityAuditVoteDao(): CommunityAuditVoteDao
    abstract fun mediaDao(): MediaDao
    abstract fun kvDao(): KvDao

    companion object {
        @Volatile
        private var instance: MariagramDatabase? = null

        fun getInstance(context: Context): MariagramDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MariagramDatabase::class.java,
                    "mariagram_nostr.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
