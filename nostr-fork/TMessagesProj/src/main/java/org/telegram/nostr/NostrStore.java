package org.telegram.nostr;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-account source of truth for what the Telegram client treats as "the server":
 * pubkey/group to numeric id mapping, profiles, the follow list, messages with their pts, and media descriptors.
 */
final class NostrStore extends SQLiteOpenHelper {

    private static final int VERSION = 1;
    // Telegram reserves small user ids for service accounts; Nostr ids live in [2^40, 2^41).
    private static final long USER_ID_BASE = 1L << 40;
    private static final long USER_ID_MASK = (1L << 40) - 1;
    private static final long CHAT_ID_BASE = 1L << 32;
    private static final long CHAT_ID_MASK = (1L << 31) - 1;

    static final class Profile {
        long userId;
        String pubkey;
        String name;
        String about;
        String picture;
        String nip05;
        long updatedAt;
        boolean contact;
    }

    static final class StoredMessage {
        int id;
        String eventId;
        long dialogId;
        long fromUserId;
        boolean out;
        int date;
        String text;
        long mediaId;
        int pts;
        boolean unread;
    }

    static final class Group {
        long chatId;
        String relay;
        String groupId;
        String name;
        String about;
        String picture;
    }

    static final class Media {
        long id;
        String url;
        String sha256;
        String keyHex;
        String nonceHex;
        String mime;
        long size;
        String name;
        int width;
        int height;
    }

    NostrStore(Context context, int account) {
        super(context, "nostr_account_" + account + ".db", null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (user_id INTEGER PRIMARY KEY, pubkey TEXT UNIQUE NOT NULL, name TEXT, about TEXT, picture TEXT, nip05 TEXT, updated_at INTEGER DEFAULT 0, is_contact INTEGER DEFAULT 0, inbox_relays TEXT)");
        db.execSQL("CREATE TABLE messages (id INTEGER PRIMARY KEY AUTOINCREMENT, event_id TEXT UNIQUE, dialog_id INTEGER NOT NULL, from_id INTEGER NOT NULL, out INTEGER NOT NULL, date INTEGER NOT NULL, text TEXT, media_id INTEGER DEFAULT 0, pts INTEGER NOT NULL, unread INTEGER DEFAULT 0)");
        db.execSQL("CREATE INDEX messages_dialog ON messages(dialog_id, id)");
        db.execSQL("CREATE INDEX messages_pts ON messages(pts)");
        db.execSQL("CREATE TABLE groups_ (chat_id INTEGER PRIMARY KEY, relay TEXT NOT NULL, group_id TEXT NOT NULL, name TEXT, about TEXT, picture TEXT, UNIQUE(relay, group_id))");
        db.execSQL("CREATE TABLE group_members (chat_id INTEGER NOT NULL, user_id INTEGER NOT NULL, PRIMARY KEY(chat_id, user_id))");
        db.execSQL("CREATE TABLE media (id INTEGER PRIMARY KEY, url TEXT NOT NULL, sha256 TEXT, key_hex TEXT, nonce_hex TEXT, mime TEXT, size INTEGER, name TEXT, width INTEGER DEFAULT 0, height INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    private static long hash64(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes("UTF-8"));
            long out = 0;
            for (int i = 0; i < 8; i++) {
                out = (out << 8) | (digest[i] & 0xff);
            }
            return out;
        } catch (Exception e) {
            return value.hashCode();
        }
    }

    // --- key/value -----------------------------------------------------------------------------

    synchronized String get(String key, String fallback) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM kv WHERE k = ?", new String[]{key})) {
            return c.moveToFirst() ? c.getString(0) : fallback;
        }
    }

    synchronized void put(String key, String value) {
        ContentValues values = new ContentValues();
        values.put("k", key);
        values.put("v", value);
        getWritableDatabase().insertWithOnConflict("kv", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }

    synchronized int currentPts() {
        return Integer.parseInt(get("pts", "1"));
    }

    synchronized int nextPts() {
        int pts = currentPts() + 1;
        put("pts", String.valueOf(pts));
        return pts;
    }

    // --- users ---------------------------------------------------------------------------------

    synchronized long userIdFor(String pubkey) {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT user_id FROM users WHERE pubkey = ?", new String[]{pubkey})) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        long candidate = USER_ID_BASE + (hash64(pubkey) & USER_ID_MASK);
        while (true) {
            try (Cursor c = db.rawQuery("SELECT 1 FROM users WHERE user_id = ?", new String[]{String.valueOf(candidate)})) {
                if (!c.moveToFirst()) {
                    break;
                }
            }
            candidate = USER_ID_BASE + ((candidate + 1) & USER_ID_MASK);
        }
        ContentValues values = new ContentValues();
        values.put("user_id", candidate);
        values.put("pubkey", pubkey);
        db.insert("users", null, values);
        return candidate;
    }

    private static Profile readProfile(Cursor c) {
        Profile p = new Profile();
        p.userId = c.getLong(0);
        p.pubkey = c.getString(1);
        p.name = c.getString(2);
        p.about = c.getString(3);
        p.picture = c.getString(4);
        p.nip05 = c.getString(5);
        p.updatedAt = c.getLong(6);
        p.contact = c.getInt(7) != 0;
        return p;
    }

    private static final String PROFILE_COLUMNS = "user_id, pubkey, name, about, picture, nip05, updated_at, is_contact";

    synchronized Profile profileById(long userId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + PROFILE_COLUMNS + " FROM users WHERE user_id = ?", new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? readProfile(c) : null;
        }
    }

    synchronized Profile profileByPubkey(String pubkey) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + PROFILE_COLUMNS + " FROM users WHERE pubkey = ?", new String[]{pubkey})) {
            return c.moveToFirst() ? readProfile(c) : null;
        }
    }

    /** Applies a kind 0 profile only when newer than what is stored; returns true if it changed. */
    synchronized boolean updateProfile(String pubkey, String name, String about, String picture, String nip05, long createdAt) {
        long userId = userIdFor(pubkey);
        Profile existing = profileById(userId);
        if (existing != null && existing.updatedAt >= createdAt) {
            return false;
        }
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("about", about);
        values.put("picture", picture);
        values.put("nip05", nip05);
        values.put("updated_at", createdAt);
        getWritableDatabase().update("users", values, "user_id = ?", new String[]{String.valueOf(userId)});
        return true;
    }

    synchronized void setContacts(List<String> pubkeys) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("UPDATE users SET is_contact = 0");
            for (String pubkey : pubkeys) {
                long userId = userIdFor(pubkey);
                db.execSQL("UPDATE users SET is_contact = 1 WHERE user_id = ?", new Object[]{userId});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    synchronized List<Profile> contacts() {
        ArrayList<Profile> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + PROFILE_COLUMNS + " FROM users WHERE is_contact = 1", null)) {
            while (c.moveToNext()) {
                out.add(readProfile(c));
            }
        }
        return out;
    }

    synchronized List<Profile> searchProfiles(String query, int limit) {
        ArrayList<Profile> out = new ArrayList<>();
        String like = "%" + query.replace("%", "").replace("_", "") + "%";
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + PROFILE_COLUMNS + " FROM users WHERE name LIKE ? OR nip05 LIKE ? LIMIT ?",
                new String[]{like, like, String.valueOf(limit)})) {
            while (c.moveToNext()) {
                out.add(readProfile(c));
            }
        }
        return out;
    }

    synchronized List<String> knownPubkeys() {
        ArrayList<String> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT pubkey FROM users", null)) {
            while (c.moveToNext()) {
                out.add(c.getString(0));
            }
        }
        return out;
    }

    synchronized void setInboxRelays(String pubkey, String relaysJson) {
        userIdFor(pubkey);
        ContentValues values = new ContentValues();
        values.put("inbox_relays", relaysJson);
        getWritableDatabase().update("users", values, "pubkey = ?", new String[]{pubkey});
    }

    synchronized String inboxRelays(String pubkey) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT inbox_relays FROM users WHERE pubkey = ?", new String[]{pubkey})) {
            return c.moveToFirst() ? c.getString(0) : null;
        }
    }

    // --- groups --------------------------------------------------------------------------------

    synchronized long chatIdFor(String relay, String groupId) {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT chat_id FROM groups_ WHERE relay = ? AND group_id = ?", new String[]{relay, groupId})) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        long candidate = CHAT_ID_BASE + (hash64(relay + "'" + groupId) & CHAT_ID_MASK);
        while (true) {
            try (Cursor c = db.rawQuery("SELECT 1 FROM groups_ WHERE chat_id = ?", new String[]{String.valueOf(candidate)})) {
                if (!c.moveToFirst()) {
                    break;
                }
            }
            candidate = CHAT_ID_BASE + ((candidate + 1) & CHAT_ID_MASK);
        }
        ContentValues values = new ContentValues();
        values.put("chat_id", candidate);
        values.put("relay", relay);
        values.put("group_id", groupId);
        db.insert("groups_", null, values);
        return candidate;
    }

    private static Group readGroup(Cursor c) {
        Group g = new Group();
        g.chatId = c.getLong(0);
        g.relay = c.getString(1);
        g.groupId = c.getString(2);
        g.name = c.getString(3);
        g.about = c.getString(4);
        g.picture = c.getString(5);
        return g;
    }

    synchronized Group group(long chatId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT chat_id, relay, group_id, name, about, picture FROM groups_ WHERE chat_id = ?", new String[]{String.valueOf(chatId)})) {
            return c.moveToFirst() ? readGroup(c) : null;
        }
    }

    synchronized List<Group> groups() {
        ArrayList<Group> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT chat_id, relay, group_id, name, about, picture FROM groups_", null)) {
            while (c.moveToNext()) {
                out.add(readGroup(c));
            }
        }
        return out;
    }

    synchronized void updateGroupMetadata(long chatId, String name, String about, String picture) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("about", about);
        values.put("picture", picture);
        getWritableDatabase().update("groups_", values, "chat_id = ?", new String[]{String.valueOf(chatId)});
    }

    synchronized void setGroupMembers(long chatId, List<Long> userIds) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("group_members", "chat_id = ?", new String[]{String.valueOf(chatId)});
            for (long userId : userIds) {
                ContentValues values = new ContentValues();
                values.put("chat_id", chatId);
                values.put("user_id", userId);
                db.insertWithOnConflict("group_members", null, values, SQLiteDatabase.CONFLICT_IGNORE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    synchronized List<Long> groupMembers(long chatId) {
        ArrayList<Long> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT user_id FROM group_members WHERE chat_id = ?", new String[]{String.valueOf(chatId)})) {
            while (c.moveToNext()) {
                out.add(c.getLong(0));
            }
        }
        return out;
    }

    // --- messages ------------------------------------------------------------------------------

    /** Inserts a message keyed by its Nostr event id; returns null when the event was already stored. */
    synchronized StoredMessage insertMessage(String eventId, long dialogId, long fromUserId, boolean out, int date, String text, long mediaId, boolean unread) {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT 1 FROM messages WHERE event_id = ?", new String[]{eventId})) {
            if (c.moveToFirst()) {
                return null;
            }
        }
        StoredMessage m = new StoredMessage();
        m.eventId = eventId;
        m.dialogId = dialogId;
        m.fromUserId = fromUserId;
        m.out = out;
        m.date = date;
        m.text = text;
        m.mediaId = mediaId;
        m.unread = unread;
        m.pts = nextPts();
        ContentValues values = new ContentValues();
        values.put("event_id", eventId);
        values.put("dialog_id", dialogId);
        values.put("from_id", fromUserId);
        values.put("out", out ? 1 : 0);
        values.put("date", date);
        values.put("text", text);
        values.put("media_id", mediaId);
        values.put("pts", m.pts);
        values.put("unread", unread ? 1 : 0);
        m.id = (int) db.insert("messages", null, values);
        return m;
    }

    private static final String MESSAGE_COLUMNS = "id, event_id, dialog_id, from_id, out, date, text, media_id, pts, unread";

    private static StoredMessage readMessage(Cursor c) {
        StoredMessage m = new StoredMessage();
        m.id = c.getInt(0);
        m.eventId = c.getString(1);
        m.dialogId = c.getLong(2);
        m.fromUserId = c.getLong(3);
        m.out = c.getInt(4) != 0;
        m.date = c.getInt(5);
        m.text = c.getString(6);
        m.mediaId = c.getLong(7);
        m.pts = c.getInt(8);
        m.unread = c.getInt(9) != 0;
        return m;
    }

    synchronized List<StoredMessage> history(long dialogId, int offsetId, int addOffset, int limit) {
        ArrayList<StoredMessage> out = new ArrayList<>();
        int effectiveOffset = offsetId <= 0 ? Integer.MAX_VALUE : offsetId;
        String sql;
        String[] args;
        if (addOffset < 0) {
            sql = "SELECT * FROM (SELECT " + MESSAGE_COLUMNS + " FROM messages WHERE dialog_id = ? AND id >= ? ORDER BY id ASC LIMIT ?) ORDER BY id DESC";
            args = new String[]{String.valueOf(dialogId), String.valueOf(offsetId), String.valueOf(Math.max(1, limit))};
        } else {
            sql = "SELECT " + MESSAGE_COLUMNS + " FROM messages WHERE dialog_id = ? AND id < ? ORDER BY id DESC LIMIT ? OFFSET ?";
            args = new String[]{String.valueOf(dialogId), String.valueOf(effectiveOffset), String.valueOf(Math.max(1, limit)), String.valueOf(addOffset)};
        }
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                out.add(readMessage(c));
            }
        }
        return out;
    }

    synchronized int messageCount(long dialogId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM messages WHERE dialog_id = ?", new String[]{String.valueOf(dialogId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    synchronized List<StoredMessage> messagesAfterPts(int pts, int limit) {
        ArrayList<StoredMessage> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT " + MESSAGE_COLUMNS + " FROM messages WHERE pts > ? ORDER BY pts ASC LIMIT ?",
                new String[]{String.valueOf(pts), String.valueOf(limit)})) {
            while (c.moveToNext()) {
                out.add(readMessage(c));
            }
        }
        return out;
    }

    /** Latest message of every dialog, newest first, as the dialog list's top messages. */
    synchronized List<StoredMessage> dialogTops(int offsetDate, int limit) {
        ArrayList<StoredMessage> out = new ArrayList<>();
        int maxDate = offsetDate <= 0 ? Integer.MAX_VALUE : offsetDate;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT m.id, m.event_id, m.dialog_id, m.from_id, m.out, m.date, m.text, m.media_id, m.pts, m.unread FROM messages m " +
                        "JOIN (SELECT dialog_id, MAX(id) AS top FROM messages GROUP BY dialog_id) t ON m.id = t.top " +
                        "WHERE m.date < ? ORDER BY m.date DESC LIMIT ?", new String[]{String.valueOf(maxDate), String.valueOf(limit)})) {
            while (c.moveToNext()) {
                out.add(readMessage(c));
            }
        }
        return out;
    }

    synchronized int unreadCount(long dialogId) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM messages WHERE dialog_id = ? AND unread = 1 AND out = 0", new String[]{String.valueOf(dialogId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    synchronized void markRead(long dialogId, int maxId) {
        getWritableDatabase().execSQL("UPDATE messages SET unread = 0 WHERE dialog_id = ? AND id <= ? AND out = 0", new Object[]{dialogId, maxId});
    }

    synchronized void deleteDialog(long dialogId) {
        getWritableDatabase().delete("messages", "dialog_id = ?", new String[]{String.valueOf(dialogId)});
    }

    // --- media ---------------------------------------------------------------------------------

    synchronized long insertMedia(Media media) {
        long id = USER_ID_BASE + (hash64(media.url + media.sha256) & USER_ID_MASK);
        ContentValues values = new ContentValues();
        values.put("id", id);
        values.put("url", media.url);
        values.put("sha256", media.sha256);
        values.put("key_hex", media.keyHex);
        values.put("nonce_hex", media.nonceHex);
        values.put("mime", media.mime);
        values.put("size", media.size);
        values.put("name", media.name);
        values.put("width", media.width);
        values.put("height", media.height);
        getWritableDatabase().insertWithOnConflict("media", null, values, SQLiteDatabase.CONFLICT_REPLACE);
        media.id = id;
        return id;
    }

    synchronized Media media(long id) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT id, url, sha256, key_hex, nonce_hex, mime, size, name, width, height FROM media WHERE id = ?", new String[]{String.valueOf(id)})) {
            if (!c.moveToFirst()) {
                return null;
            }
            Media m = new Media();
            m.id = c.getLong(0);
            m.url = c.getString(1);
            m.sha256 = c.getString(2);
            m.keyHex = c.getString(3);
            m.nonceHex = c.getString(4);
            m.mime = c.getString(5);
            m.size = c.getLong(6);
            m.name = c.getString(7);
            m.width = c.getInt(8);
            m.height = c.getInt(9);
            return m;
        }
    }

    /** Avatar URLs reuse the media table without encryption metadata. */
    synchronized long avatarMediaId(String url) {
        Media media = new Media();
        media.url = url;
        media.sha256 = "";
        media.mime = "image/jpeg";
        return insertMedia(media);
    }

    synchronized void wipe() {
        SQLiteDatabase db = getWritableDatabase();
        for (String table : new String[]{"users", "messages", "groups_", "group_members", "media", "kv"}) {
            db.delete(table, null, null);
        }
    }
}
