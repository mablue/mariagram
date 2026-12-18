package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
        MeshCapsuleEntity::class,
        KvEntity::class
    ],
    version = 10,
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
    abstract fun meshCapsuleDao(): MeshCapsuleDao
    abstract fun mediaDao(): MediaDao
    abstract fun kvDao(): KvDao

    companion object {
        @Volatile
        private var instance: MariagramDatabase? = null

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN isMariagramUser INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE profiles SET isMariagramUser = 1 WHERE avatarJson IS NOT NULL AND avatarJson != ''")
                db.execSQL("ALTER TABLE groups_ ADD COLUMN isMariagramGroup INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profiles ADD COLUMN username TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_profiles_username ON profiles(username)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mesh_capsules (
                        eventId TEXT NOT NULL PRIMARY KEY,
                        kind INTEGER NOT NULL,
                        recipientPubkey TEXT NOT NULL DEFAULT '',
                        eventJson TEXT NOT NULL,
                        hopCount INTEGER NOT NULL DEFAULT 0,
                        maxHops INTEGER NOT NULL DEFAULT 8,
                        powBits INTEGER NOT NULL DEFAULT 0,
                        receivedAtSec INTEGER NOT NULL,
                        expiresAtSec INTEGER NOT NULL,
                        forwardedUpstream INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mesh_capsules_expiresAtSec ON mesh_capsules(expiresAtSec)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_mesh_capsules_hopCount_receivedAtSec ON mesh_capsules(hopCount, receivedAtSec)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE groups_ ADD COLUMN username TEXT")
                db.execSQL("ALTER TABLE groups_ ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_groups_username ON groups_(username)")
            }
        }

        fun getInstance(context: Context): MariagramDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MariagramDatabase::class.java,
                    "mariagram_nostr.db"
                ).addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
