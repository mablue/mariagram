package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE isContact = 1 ORDER BY COALESCE(name, pubkey) ASC")
    fun observeContacts(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles WHERE pubkey = :pubkey LIMIT 1")
    fun observeByPubkey(pubkey: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE pubkey = :pubkey LIMIT 1")
    suspend fun getByPubkey(pubkey: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(username) = LOWER(:handle) LIMIT 1")
    suspend fun findByUsername(handle: String): ProfileEntity?

    @Query("SELECT * FROM profiles WHERE LOWER(username) = LOWER(:handle) AND pubkey != :excludePubkey ORDER BY updatedAt ASC LIMIT 1")
    suspend fun findConflictingUsername(handle: String, excludePubkey: String): ProfileEntity?

    @Query("SELECT * FROM profiles")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT pubkey FROM profiles")
    suspend fun getAllPubkeys(): List<String>

    @Query("SELECT * FROM profiles WHERE isContact = 1")
    suspend fun getContacts(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Query("UPDATE profiles SET isContact = 0")
    suspend fun clearAllContacts()

    @Query("UPDATE profiles SET isContact = :contact WHERE pubkey = :pubkey")
    suspend fun setContact(pubkey: String, contact: Boolean)

    @Query("UPDATE profiles SET inboxRelaysJson = :relaysJson WHERE pubkey = :pubkey")
    suspend fun setInboxRelays(pubkey: String, relaysJson: String)

    @Query("UPDATE profiles SET geohash = :geohash, latitude = :lat, longitude = :lon, updatedAt = CASE WHEN :updatedAt > updatedAt THEN :updatedAt ELSE updatedAt END WHERE pubkey = :pubkey")
    suspend fun setLocation(pubkey: String, geohash: String, lat: Double, lon: Double, updatedAt: Long = 0L)

    @Query("UPDATE profiles SET tags = :tags WHERE pubkey = :pubkey")
    suspend fun setTags(pubkey: String, tags: String)

    @Query("UPDATE profiles SET likeCount = :likeCount, isLikedByMe = :isLikedByMe WHERE pubkey = :pubkey")
    suspend fun setLikeState(pubkey: String, likeCount: Int, isLikedByMe: Boolean)

    @Query("UPDATE profiles SET isMariagramUser = :isMariagram WHERE pubkey = :pubkey")
    suspend fun setMariagramUser(pubkey: String, isMariagram: Boolean)

    @Query("DELETE FROM profiles WHERE pubkey = :pubkey")
    suspend fun deleteByPubkey(pubkey: String)

    @Query("DELETE FROM profiles WHERE LOWER(TRIM(COALESCE(name, ''))) = 'deleted account'")
    suspend fun deleteTombstoneProfiles()

    @Query("DELETE FROM profiles WHERE pubkey != :selfPub AND isContact = 0 AND isMariagramUser = 0 AND ('dm:' || pubkey) NOT IN (SELECT DISTINCT dialogKey FROM messages) AND pubkey NOT IN (SELECT DISTINCT pubkey FROM group_members)")
    suspend fun deleteNonMariagramStrangers(selfPub: String)

    @Query("DELETE FROM profiles")
    suspend fun deleteAll()
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups_")
    fun observeAll(): Flow<List<GroupEntity>>

    @Query("SELECT * FROM groups_ WHERE chatKey = :chatKey LIMIT 1")
    fun observeGroup(chatKey: String): Flow<GroupEntity?>

    @Query("SELECT * FROM groups_")
    suspend fun getAll(): List<GroupEntity>

    @Query("SELECT * FROM groups_ WHERE isJoined = 1")
    suspend fun getJoined(): List<GroupEntity>

    @Query("SELECT * FROM groups_ WHERE chatKey = :chatKey LIMIT 1")
    suspend fun getByKey(chatKey: String): GroupEntity?

    @Query("SELECT * FROM groups_ WHERE isPrivate = 0 AND LOWER(username) = LOWER(:handle) LIMIT 1")
    suspend fun findByUsername(handle: String): GroupEntity?

    @Query("SELECT * FROM groups_ WHERE isPrivate = 0 AND LOWER(username) = LOWER(:handle) AND chatKey != :excludeChatKey LIMIT 1")
    suspend fun findConflictingUsername(handle: String, excludeChatKey: String): GroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: GroupEntity)

    @Query("UPDATE groups_ SET likeCount = :likeCount, isLikedByMe = :isLikedByMe WHERE chatKey = :chatKey")
    suspend fun setLikeState(chatKey: String, likeCount: Int, isLikedByMe: Boolean)

    @Query("DELETE FROM groups_ WHERE chatKey = :chatKey")
    suspend fun deleteByKey(chatKey: String)

    @Query("SELECT pubkey FROM group_members WHERE chatKey = :chatKey AND role != 'BANNED'")
    fun observeMembers(chatKey: String): Flow<List<String>>

    @Query("SELECT * FROM group_members WHERE chatKey = :chatKey")
    fun observeMemberEntities(chatKey: String): Flow<List<GroupMemberEntity>>

    @Query("SELECT pubkey FROM group_members WHERE chatKey = :chatKey AND role != 'BANNED'")
    suspend fun getMembers(chatKey: String): List<String>

    @Query("SELECT * FROM group_members WHERE chatKey = :chatKey")
    suspend fun getMemberEntities(chatKey: String): List<GroupMemberEntity>

    @Query("SELECT * FROM group_members WHERE chatKey = :chatKey AND pubkey = :pubkey LIMIT 1")
    suspend fun getMember(chatKey: String, pubkey: String): GroupMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: GroupMemberEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMember(member: GroupMemberEntity)

    @Query("DELETE FROM group_members WHERE chatKey = :chatKey AND pubkey = :pubkey")
    suspend fun removeMember(chatKey: String, pubkey: String)

    @Query("DELETE FROM group_members WHERE chatKey = :chatKey")
    suspend fun clearMembers(chatKey: String)

    @Query("UPDATE groups_ SET memberCount = :count WHERE chatKey = :chatKey")
    suspend fun updateMemberCount(chatKey: String, count: Int)

    @Query("DELETE FROM groups_ WHERE isJoined = 0 AND isMariagramGroup = 0")
    suspend fun deleteUnjoinedNonMariagram()

    @Query("DELETE FROM groups_")
    suspend fun deleteAll()

    @Query("DELETE FROM group_members")
    suspend fun deleteAllMembers()
}

@Dao
interface MessageDao {
    @Query(
        """
        SELECT m.dialogKey AS dialogKey,
               m.text AS lastText,
               m.dateSec AS lastDateSec,
               m.isOutgoing AS lastOutgoing,
               m.mediaId AS lastMediaId,
               (SELECT COUNT(*) FROM messages u WHERE u.dialogKey = m.dialogKey AND u.unread = 1 AND u.isOutgoing = 0 AND u.isSpamQuarantined = 0) AS unreadCount
        FROM messages m
        INNER JOIN (
            SELECT dialogKey, MAX(id) AS topId FROM messages WHERE isSpamQuarantined = 0 GROUP BY dialogKey
        ) t ON m.id = t.topId
        ORDER BY m.dateSec DESC, m.id DESC
        """
    )
    fun observeDialogSummaries(): Flow<List<DialogSummaryRow>>

    @Query("SELECT * FROM messages WHERE dialogKey = :dialogKey AND isSpamQuarantined = 0 AND (expiresAtSec = 0 OR expiresAtSec > :nowSec) ORDER BY dateSec ASC, id ASC")
    fun observeMessages(dialogKey: String, nowSec: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isSpamQuarantined = 1 ORDER BY dateSec DESC, id DESC")
    fun observeQuarantinedMessages(): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages WHERE dialogKey = :dialogKey AND isSpamQuarantined = 1")
    fun observeQuarantinedCountForDialog(dialogKey: String): Flow<Int>

    @Query("SELECT * FROM messages WHERE dialogKey LIKE 'group:%' AND isSpamQuarantined = 0 AND messageType = 'TEXT' AND LENGTH(TRIM(text)) > 0 ORDER BY dateSec DESC LIMIT 200")
    fun observeGroupTextMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE eventId = :eventId LIMIT 1")
    suspend fun getByEventId(eventId: String): MessageEntity?

    @Query("SELECT eventId FROM messages WHERE senderPubkey = :selfPubkey LIMIT 200")
    suspend fun getSelfEventIds(selfPubkey: String): List<String>

    @Query("SELECT * FROM messages WHERE scheduledAtSec > 0 AND scheduledAtSec <= :nowSec")
    suspend fun getDueScheduledMessages(nowSec: Long): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE dialogKey = :dialogKey AND senderPubkey = :senderPubkey AND dateSec >= :sinceSec ORDER BY dateSec DESC LIMIT 10")
    suspend fun getRecentBySender(dialogKey: String, senderPubkey: String, sinceSec: Long): List<MessageEntity>

    @Query("SELECT DISTINCT dialogKey FROM messages WHERE isOutgoing = 1")
    fun observeDialogsWithOutgoing(): Flow<List<String>>

    @Query("SELECT DISTINCT dialogKey FROM messages WHERE isOutgoing = 1")
    suspend fun getDialogsWithOutgoing(): List<String>

    @Query("SELECT senderPubkey AS pubkey, COUNT(*) AS cnt, MIN(dateSec) AS firstSec FROM messages WHERE isSpamQuarantined = 0 GROUP BY senderPubkey")
    suspend fun getAuraMessageStats(): List<AuraActivityRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(message: MessageEntity): Long

    @Query("UPDATE messages SET eventId = :newEventId, dateSec = :dateSec, scheduledAtSec = 0 WHERE eventId = :oldEventId")
    suspend fun markScheduledSent(oldEventId: String, newEventId: String, dateSec: Long)

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE eventId = :eventId")
    suspend fun updateReactions(eventId: String, reactionsJson: String?)

    @Query("UPDATE messages SET text = :newText, isEdited = 1 WHERE eventId = :eventId")
    suspend fun updateText(eventId: String, newText: String)

    @Query("UPDATE messages SET extraJson = :extraJson, isEdited = 1 WHERE eventId = :eventId")
    suspend fun updateExtraJson(eventId: String, extraJson: String?)

    @Query("UPDATE messages SET isSpamQuarantined = 0, spamReason = '', spamScore = 0, spamDetectedBy = '' WHERE eventId = :eventId")
    suspend fun restoreFromQuarantine(eventId: String)

    @Query("UPDATE messages SET isSpamQuarantined = 0, spamReason = '', spamScore = 0, spamDetectedBy = '' WHERE isSpamQuarantined = 1 AND spamDetectedBy = 'COLLECTIVE'")
    suspend fun restoreCollectiveQuarantined()

    @Query("UPDATE messages SET isSpamQuarantined = 1, spamReason = :reason, spamScore = :score, spamDetectedBy = :detectedBy, unread = 0 WHERE eventId = :eventId")
    suspend fun moveToQuarantine(eventId: String, reason: String, score: Int, detectedBy: String)

    @Query("UPDATE messages SET unread = 0 WHERE dialogKey = :dialogKey AND isOutgoing = 0 AND isSpamQuarantined = 0")
    suspend fun markRead(dialogKey: String)

    @Query("DELETE FROM messages WHERE expiresAtSec > 0 AND expiresAtSec <= :nowSec")
    suspend fun purgeExpired(nowSec: Long)

    @Query("DELETE FROM messages WHERE isSpamQuarantined = 1 AND spamDetectedBy = 'ENVELOPE_SHIELD'")
    suspend fun deleteUnverifiedEnvelopeQuarantined()

    @Query("DELETE FROM messages WHERE eventId = :eventId")
    suspend fun deleteByEventId(eventId: String)

    @Query("DELETE FROM messages WHERE dialogKey = :dialogKey")
    suspend fun deleteDialog(dialogKey: String)

    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}

@Dao
interface DialogStateDao {
    @Query("SELECT * FROM dialog_states")
    fun observeAll(): Flow<List<DialogStateEntity>>

    @Query("SELECT * FROM dialog_states WHERE dialogKey = :dialogKey LIMIT 1")
    fun observeOne(dialogKey: String): Flow<DialogStateEntity?>

    @Query("SELECT * FROM dialog_states WHERE dialogKey = :dialogKey LIMIT 1")
    suspend fun getOne(dialogKey: String): DialogStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: DialogStateEntity)

    @Query("DELETE FROM dialog_states WHERE dialogKey = :dialogKey")
    suspend fun delete(dialogKey: String)

    @Query("DELETE FROM dialog_states")
    suspend fun deleteAll()
}

@Dao
interface StoryDao {
    @Query("SELECT * FROM stories WHERE createdAt >= :minSec ORDER BY createdAt DESC LIMIT 100")
    fun observeRecent(minSec: Long): Flow<List<StoryEntity>>

    @Query("SELECT * FROM stories WHERE eventId = :eventId LIMIT 1")
    suspend fun getById(eventId: String): StoryEntity?

    @Query("SELECT eventId FROM stories WHERE pubkey = :pubkey LIMIT 50")
    suspend fun getEventIdsByPubkey(pubkey: String): List<String>

    @Query("SELECT pubkey AS pubkey, COUNT(*) AS cnt, COALESCE(SUM(likeCount), 0) AS totalLikes, MIN(createdAt) AS firstSec FROM stories GROUP BY pubkey")
    suspend fun getAuraStoryStats(): List<AuraStoryStatsRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(story: StoryEntity)

    @Query("UPDATE stories SET viewed = 1 WHERE eventId = :eventId")
    suspend fun markViewed(eventId: String)

    @Query("UPDATE stories SET text = :newText, isEdited = 1 WHERE eventId = :eventId")
    suspend fun updateText(eventId: String, newText: String)

    @Query("UPDATE stories SET likeCount = :likeCount, isLikedByMe = :isLikedByMe WHERE eventId = :eventId")
    suspend fun setLikeState(eventId: String, likeCount: Int, isLikedByMe: Boolean)

    @Query("DELETE FROM stories WHERE eventId = :eventId")
    suspend fun deleteById(eventId: String)

    @Query("DELETE FROM stories WHERE pubkey = :pubkey")
    suspend fun deleteByPubkey(pubkey: String)

    @Query("DELETE FROM stories")
    suspend fun deleteAll()
}

@Dao
interface BotAppDao {
    @Query("SELECT * FROM bots_apps ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BotAppEntity>>

    @Query("SELECT * FROM bots_apps ORDER BY createdAt DESC")
    suspend fun getAll(): List<BotAppEntity>

    @Query("SELECT * FROM bots_apps WHERE botId = :botId LIMIT 1")
    suspend fun getById(botId: String): BotAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(bot: BotAppEntity)

    @Query("UPDATE bots_apps SET highScore = :score WHERE botId = :botId")
    suspend fun updateHighScore(botId: String, score: Int)

    @Query("UPDATE bots_apps SET likeCount = :likeCount, isLikedByMe = :isLikedByMe WHERE botId = :botId")
    suspend fun setLikeState(botId: String, likeCount: Int, isLikedByMe: Boolean)

    @Query("DELETE FROM bots_apps WHERE botId = :botId")
    suspend fun deleteById(botId: String)

    @Query("DELETE FROM bots_apps")
    suspend fun deleteAll()
}

@Dao
interface MediaDao {
    @Query("SELECT * FROM media")
    fun observeAll(): Flow<List<MediaEntity>>

    @Query("SELECT * FROM media WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getById(mediaId: String): MediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(media: MediaEntity)

    @Query("UPDATE media SET localPath = :path WHERE mediaId = :mediaId")
    suspend fun setLocalPath(mediaId: String, path: String)

    @Query("DELETE FROM media")
    suspend fun deleteAll()
}

@Dao
interface ModerationDao {
    @Query("SELECT * FROM moderation_flags ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ModerationFlagEntity>>

    @Query("SELECT * FROM moderation_flags WHERE targetKey = :targetKey LIMIT 1")
    suspend fun getByKey(targetKey: String): ModerationFlagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(flag: ModerationFlagEntity)

    @Query("DELETE FROM moderation_flags WHERE targetKey = :targetKey")
    suspend fun deleteByKey(targetKey: String)

    @Query("DELETE FROM moderation_flags WHERE targetType = 'SPAM_AUTO'")
    suspend fun deleteAutoSpamFlags()

    @Query("DELETE FROM moderation_flags WHERE targetType = 'SPAM_AUTO' AND (reportReason LIKE '%Mariagram-Only Mode%' OR reportReason LIKE '%Unverified external%')")
    suspend fun deleteEnvelopeShieldFlags()

    @Query("DELETE FROM moderation_flags")
    suspend fun deleteAll()
}

@Dao
interface NetworkReportDao {
    @Query("SELECT * FROM network_reports ORDER BY createdAt DESC LIMIT 500")
    fun observeAll(): Flow<List<NetworkReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: NetworkReportEntity)

    @Query("DELETE FROM network_reports WHERE targetKey = :targetKey AND reporterPubkey = :reporterPubkey")
    suspend fun deleteByTargetAndReporter(targetKey: String, reporterPubkey: String)

    @Query("DELETE FROM network_reports WHERE isLocal = 0")
    suspend fun deleteRemoteReports()

    @Query("DELETE FROM network_reports")
    suspend fun deleteAll()
}

@Dao
interface CommunityAuditVoteDao {
    @Query("SELECT * FROM community_audit_votes ORDER BY createdAt DESC LIMIT 800")
    fun observeAll(): Flow<List<CommunityAuditVoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vote: CommunityAuditVoteEntity)

    @Query("DELETE FROM community_audit_votes WHERE voterPubkey != :selfPub")
    suspend fun deleteRemoteVotes(selfPub: String)

    @Query("DELETE FROM community_audit_votes")
    suspend fun deleteAll()
}

@Dao
interface MeshCapsuleDao {
    @Query("SELECT COUNT(*) FROM mesh_capsules")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM mesh_capsules WHERE forwardedUpstream = 0")
    fun observePendingUpstreamCount(): Flow<Int>

    @Query("SELECT * FROM mesh_capsules WHERE eventId = :eventId LIMIT 1")
    suspend fun getById(eventId: String): MeshCapsuleEntity?

    @Query("SELECT eventId FROM mesh_capsules WHERE expiresAtSec > :nowSec")
    suspend fun getActiveIds(nowSec: Long): List<String>

    @Query("SELECT * FROM mesh_capsules WHERE expiresAtSec > :nowSec ORDER BY hopCount ASC, powBits DESC, receivedAtSec DESC LIMIT :limit")
    suspend fun getForSync(limit: Int, nowSec: Long): List<MeshCapsuleEntity>

    @Query("SELECT * FROM mesh_capsules WHERE forwardedUpstream = 0 AND expiresAtSec > :nowSec ORDER BY receivedAtSec ASC LIMIT :limit")
    suspend fun getPendingUpstream(limit: Int, nowSec: Long): List<MeshCapsuleEntity>

    @Query("SELECT * FROM mesh_capsules WHERE forwardedUpstream = 0 AND hopCount = 0 AND expiresAtSec > :nowSec ORDER BY receivedAtSec ASC LIMIT :limit")
    suspend fun getOwnPendingUpstream(limit: Int, nowSec: Long): List<MeshCapsuleEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(capsule: MeshCapsuleEntity): Long

    @Query("UPDATE mesh_capsules SET forwardedUpstream = 1 WHERE eventId = :eventId")
    suspend fun markForwardedUpstream(eventId: String)

    @Query("DELETE FROM mesh_capsules WHERE expiresAtSec <= :nowSec")
    suspend fun purgeExpired(nowSec: Long)

    @Query(
        """
        DELETE FROM mesh_capsules WHERE eventId IN (
            SELECT eventId FROM mesh_capsules
            ORDER BY hopCount DESC, powBits ASC, receivedAtSec ASC
            LIMIT MAX(0, (SELECT COUNT(*) FROM mesh_capsules) - :maxRows)
        )
        """
    )
    suspend fun trimToCapacity(maxRows: Int)

    @Query("DELETE FROM mesh_capsules")
    suspend fun deleteAll()
}

@Dao
interface KvDao {
    @Query("SELECT v FROM kv WHERE k = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(kv: KvEntity)

    @Query("DELETE FROM kv")
    suspend fun deleteAll()
}
