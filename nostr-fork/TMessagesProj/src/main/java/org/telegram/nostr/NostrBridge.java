package org.telegram.nostr;

import android.graphics.BitmapFactory;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateTimestamp;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_update;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Translates the Telegram client's TLRPC requests into Nostr operations and turns relay events into TLRPC updates.
 *
 * Mapping:
 *  - account / login        : secp256k1 key pair (nsec), profile = kind 0, inbox relays = kind 10050
 *  - contacts               : kind 3 follow list
 *  - private chats          : NIP-17 (kind 14 text / kind 15 file rumors, NIP-59 gift wrapped, NIP-44 encrypted)
 *  - groups                 : NIP-29 relay-based groups (kind 9 messages, 9007 create, 9002 metadata, 9000/9021 membership)
 *  - files                  : Blossom blobs, AES-GCM encrypted in private chats
 *  - updates / pts          : the local {@link NostrStore} assigns message ids and a pts sequence
 *
 * Anything else returns false from {@link #handle} and reaches native tgnet, which replies NOSTR_METHOD_UNSUPPORTED.
 */
public final class NostrBridge {

    public static final String[] DEFAULT_RELAYS = {"wss://nos.lol", "wss://relay.damus.io", "wss://relay.primal.net"};
    public static final String DEFAULT_BLOSSOM_SERVER = "https://nostr.download";
    public static final String DEFAULT_GROUP_RELAY = "wss://groups.0xchat.com";
    private static final String ANDROID_CA_DIRECTORY = "/system/etc/security/cacerts";
    private static final int GIFT_WRAP_BACKDATE_SECONDS = 3 * 24 * 60 * 60;
    private static final int MAX_PROFILE_AUTHORS = 500;

    private static final NostrBridge[] instances = new NostrBridge[UserConfig.MAX_ACCOUNT_COUNT];

    public static NostrBridge getInstance(int account) {
        NostrBridge local = instances[account];
        if (local == null) {
            synchronized (NostrBridge.class) {
                local = instances[account];
                if (local == null) {
                    instances[account] = local = new NostrBridge(account);
                }
            }
        }
        return local;
    }

    private static final class BridgeError extends Exception {
        final int code;

        BridgeError(int code, String text) {
            super(text);
            this.code = code;
        }
    }

    private final int account;
    private final NostrStore store;
    private final ExecutorService serial;
    private final ExecutorService io;
    private final File cacheDir;
    private volatile String selfPubkey;
    private volatile boolean started;
    private final Set<String> subscribedProfileAuthors = new HashSet<>();

    private NostrBridge(int account) {
        this.account = account;
        this.store = new NostrStore(ApplicationLoader.applicationContext, account);
        this.serial = Executors.newSingleThreadExecutor(r -> new Thread(r, "NostrBridge-" + account));
        this.io = Executors.newFixedThreadPool(3, r -> new Thread(r, "NostrIO-" + account));
        this.cacheDir = new File(ApplicationLoader.applicationContext.getCacheDir(), "nostr_" + account);
        //noinspection ResultOfMethodCallIgnored
        cacheDir.mkdirs();
    }

    // --- lifecycle -----------------------------------------------------------------------------

    public String[] relays() {
        String saved = store.get("relays", null);
        if (saved != null) {
            try {
                JSONArray array = new JSONArray(saved);
                String[] out = new String[array.length()];
                for (int i = 0; i < out.length; i++) {
                    out[i] = array.getString(i);
                }
                if (out.length > 0) {
                    return out;
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return DEFAULT_RELAYS;
    }

    public void setRelays(String[] relays) {
        JSONArray array = new JSONArray();
        for (String relay : relays) {
            array.put(relay);
        }
        store.put("relays", array.toString());
        NostrNative.native_setRelays(account, relays);
        if (isLoggedIn()) {
            serial.execute(this::publishInboxRelays);
        }
    }

    public String blossomServer() {
        return store.get("blossom", DEFAULT_BLOSSOM_SERVER);
    }

    public String groupRelay() {
        return store.get("group_relay", DEFAULT_GROUP_RELAY);
    }

    /** Called once per account when ConnectionsManager initializes. */
    public synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        NostrNative.native_init(account, ANDROID_CA_DIRECTORY, relays());
        String secret = NostrKeyStore.load(account);
        if (secret != null && NostrNative.native_setIdentity(account, secret)) {
            selfPubkey = NostrNative.native_publicKeyOf(secret);
            serial.execute(this::subscribeAll);
        }
    }

    public boolean isLoggedIn() {
        return selfPubkey != null;
    }

    public String selfPubkey() {
        return selfPubkey;
    }

    public long selfUserId() {
        return selfPubkey == null ? 0 : store.userIdFor(selfPubkey);
    }

    /** Imports or creates a key, publishes the profile and signs the Telegram client in. Callback runs on the UI thread. */
    public void login(String secretHex, String displayName, Utilities2Callback onResult) {
        serial.execute(() -> {
            String secret = secretHex != null ? secretHex : NostrNative.native_generateSecretKey();
            if (secret == null || !NostrNative.native_setIdentity(account, secret) || !NostrKeyStore.save(account, secret)) {
                AndroidUtilities.runOnUIThread(() -> onResult.run(false));
                return;
            }
            String pubkey = NostrNative.native_publicKeyOf(secret);
            store.wipe();
            selfPubkey = pubkey;
            if (!TextUtils.isEmpty(displayName)) {
                store.updateProfile(pubkey, displayName.trim(), null, null, null, System.currentTimeMillis() / 1000);
                publishProfile(displayName.trim(), null);
            }
            publishInboxRelays();
            subscribeAll();
            TLRPC.User self = buildUser(store.profileByPubkey(pubkey));
            AndroidUtilities.runOnUIThread(() -> {
                completeClientLogin(self);
                onResult.run(true);
            });
        });
    }

    public interface Utilities2Callback {
        void run(boolean success);
    }

    private void completeClientLogin(TLRPC.User self) {
        MessagesController.getInstance(account).cleanup();
        ConnectionsManager.getInstance(account).setUserId(self.id);
        UserConfig.getInstance(account).clearConfig();
        MessagesController.getInstance(account).cleanup();
        UserConfig.getInstance(account).setCurrentUser(self);
        UserConfig.getInstance(account).saveConfig(true);
        MessagesStorage.getInstance(account).cleanup(true);
        ArrayList<TLRPC.User> users = new ArrayList<>();
        users.add(self);
        MessagesStorage.getInstance(account).putUsersAndChats(users, null, true, true);
        MessagesController.getInstance(account).putUser(self, false);
    }

    private void logout() {
        NostrNative.native_unsubscribe(account, "dm");
        NostrNative.native_unsubscribe(account, "self");
        NostrNative.native_unsubscribe(account, "profiles");
        NostrNative.native_unsubscribe(account, "groups");
        NostrNative.native_clearIdentity(account);
        NostrKeyStore.clear(account);
        store.wipe();
        selfPubkey = null;
        synchronized (subscribedProfileAuthors) {
            subscribedProfileAuthors.clear();
        }
    }

    // --- request routing -----------------------------------------------------------------------

    /** Returns true when the request is served over Nostr; the delegate is then invoked asynchronously. */
    public boolean handle(TLObject request, RequestDelegate onComplete, RequestDelegateTimestamp onCompleteTimestamp) {
        if (!isSupported(request)) {
            return false;
        }
        ExecutorService executor = isBlocking(request) ? io : serial;
        executor.execute(() -> {
            TLObject response = null;
            TLRPC.TL_error error = null;
            try {
                response = process(request);
            } catch (BridgeError e) {
                error = new TLRPC.TL_error();
                error.code = e.code;
                error.text = e.getMessage();
            } catch (Exception e) {
                FileLog.e(e);
                error = new TLRPC.TL_error();
                error.code = 500;
                error.text = "NOSTR_INTERNAL";
            }
            if (onComplete != null) {
                onComplete.run(response, error);
            } else if (onCompleteTimestamp != null) {
                onCompleteTimestamp.run(response, error, System.currentTimeMillis());
            }
        });
        return true;
    }

    private static boolean isBlocking(TLObject request) {
        return request instanceof TLRPC.TL_upload_getFile || request instanceof TLRPC.TL_messages_sendMedia
                || request instanceof TLRPC.TL_contacts_resolveUsername || request instanceof TLRPC.TL_contacts_search;
    }

    private boolean isSupported(TLObject r) {
        if (r instanceof TLRPC.TL_upload_saveFilePart || r instanceof TLRPC.TL_upload_saveBigFilePart || r instanceof TLRPC.TL_upload_getFile) {
            return true;
        }
        if (!isLoggedIn()) {
            return false;
        }
        return r instanceof TLRPC.TL_updates_getState
                || r instanceof TLRPC.TL_updates_getDifference
                || r instanceof TLRPC.TL_users_getUsers
                || r instanceof TLRPC.TL_users_getFullUser
                || r instanceof TLRPC.TL_contacts_getContacts
                || r instanceof TLRPC.TL_contacts_resolveUsername
                || r instanceof TLRPC.TL_contacts_search
                || r instanceof TLRPC.TL_contacts_addContact
                || r instanceof TLRPC.TL_contacts_deleteContacts
                || r instanceof TL_account.updateProfile
                || r instanceof TLRPC.TL_messages_getDialogs
                || r instanceof TLRPC.TL_messages_getHistory
                || r instanceof TLRPC.TL_messages_sendMessage
                || r instanceof TLRPC.TL_messages_sendMedia
                || r instanceof TLRPC.TL_messages_readHistory
                || r instanceof TLRPC.TL_messages_createChat
                || r instanceof TLRPC.TL_messages_getFullChat
                || r instanceof TLRPC.TL_messages_getChats
                || r instanceof TLRPC.TL_auth_logOut;
    }

    private TLObject process(TLObject r) throws Exception {
        if (r instanceof TLRPC.TL_upload_saveFilePart) {
            TLRPC.TL_upload_saveFilePart req = (TLRPC.TL_upload_saveFilePart) r;
            saveUploadPart(req.file_id, req.file_part, req.bytes);
            return new TLRPC.TL_boolTrue();
        }
        if (r instanceof TLRPC.TL_upload_saveBigFilePart) {
            TLRPC.TL_upload_saveBigFilePart req = (TLRPC.TL_upload_saveBigFilePart) r;
            saveUploadPart(req.file_id, req.file_part, req.bytes);
            return new TLRPC.TL_boolTrue();
        }
        if (r instanceof TLRPC.TL_upload_getFile) {
            return getFile((TLRPC.TL_upload_getFile) r);
        }
        if (r instanceof TLRPC.TL_updates_getState) {
            return currentState();
        }
        if (r instanceof TLRPC.TL_updates_getDifference) {
            return difference(((TLRPC.TL_updates_getDifference) r).pts);
        }
        if (r instanceof TLRPC.TL_users_getUsers) {
            Vector<TLRPC.User> vector = new Vector<>(TLRPC.User::TLdeserialize);
            for (TLRPC.InputUser input : ((TLRPC.TL_users_getUsers) r).id) {
                NostrStore.Profile profile = profileForInput(input);
                if (profile != null) {
                    vector.objects.add(buildUser(profile));
                }
            }
            return vector;
        }
        if (r instanceof TLRPC.TL_users_getFullUser) {
            return fullUser(((TLRPC.TL_users_getFullUser) r).id);
        }
        if (r instanceof TLRPC.TL_contacts_getContacts) {
            return contacts();
        }
        if (r instanceof TLRPC.TL_contacts_resolveUsername) {
            return resolve(((TLRPC.TL_contacts_resolveUsername) r).username);
        }
        if (r instanceof TLRPC.TL_contacts_search) {
            TLRPC.TL_contacts_search req = (TLRPC.TL_contacts_search) r;
            return search(req.q, req.limit);
        }
        if (r instanceof TLRPC.TL_contacts_addContact) {
            NostrStore.Profile profile = profileForInput(((TLRPC.TL_contacts_addContact) r).id);
            if (profile == null) {
                throw new BridgeError(400, "USER_ID_INVALID");
            }
            setContact(profile.pubkey, true);
            return updatesWithUsers(profile.userId);
        }
        if (r instanceof TLRPC.TL_contacts_deleteContacts) {
            ArrayList<Long> ids = new ArrayList<>();
            for (TLRPC.InputUser input : ((TLRPC.TL_contacts_deleteContacts) r).id) {
                NostrStore.Profile profile = profileForInput(input);
                if (profile != null) {
                    setContact(profile.pubkey, false);
                    ids.add(profile.userId);
                }
            }
            return updatesWithUsers(ids.toArray(new Long[0]));
        }
        if (r instanceof TL_account.updateProfile) {
            TL_account.updateProfile req = (TL_account.updateProfile) r;
            NostrStore.Profile self = store.profileByPubkey(selfPubkey);
            String name = req.first_name != null ? joinName(req.first_name, req.last_name) : self != null ? self.name : null;
            String about = req.about != null ? req.about : self != null ? self.about : null;
            store.updateProfile(selfPubkey, name, about, self != null ? self.picture : null, self != null ? self.nip05 : null, System.currentTimeMillis() / 1000);
            publishProfile(name, about);
            return buildUser(store.profileByPubkey(selfPubkey));
        }
        if (r instanceof TLRPC.TL_messages_getDialogs) {
            TLRPC.TL_messages_getDialogs req = (TLRPC.TL_messages_getDialogs) r;
            return dialogs(req.offset_date, req.limit);
        }
        if (r instanceof TLRPC.TL_messages_getHistory) {
            TLRPC.TL_messages_getHistory req = (TLRPC.TL_messages_getHistory) r;
            return history(dialogIdFor(req.peer), req.offset_id, req.add_offset, req.limit);
        }
        if (r instanceof TLRPC.TL_messages_sendMessage) {
            TLRPC.TL_messages_sendMessage req = (TLRPC.TL_messages_sendMessage) r;
            return sendText(dialogIdFor(req.peer), req.message);
        }
        if (r instanceof TLRPC.TL_messages_sendMedia) {
            TLRPC.TL_messages_sendMedia req = (TLRPC.TL_messages_sendMedia) r;
            return sendMedia(dialogIdFor(req.peer), req.media, req.message);
        }
        if (r instanceof TLRPC.TL_messages_readHistory) {
            TLRPC.TL_messages_readHistory req = (TLRPC.TL_messages_readHistory) r;
            store.markRead(dialogIdFor(req.peer), req.max_id);
            TLRPC.TL_messages_affectedMessages res = new TLRPC.TL_messages_affectedMessages();
            res.pts = store.currentPts();
            res.pts_count = 0;
            return res;
        }
        if (r instanceof TLRPC.TL_messages_createChat) {
            TLRPC.TL_messages_createChat req = (TLRPC.TL_messages_createChat) r;
            return createGroup(req.title, req.users);
        }
        if (r instanceof TLRPC.TL_messages_getFullChat) {
            return fullChat(((TLRPC.TL_messages_getFullChat) r).chat_id);
        }
        if (r instanceof TLRPC.TL_messages_getChats) {
            TLRPC.TL_messages_chats res = new TLRPC.TL_messages_chats();
            for (Long id : ((TLRPC.TL_messages_getChats) r).id) {
                NostrStore.Group group = store.group(id);
                if (group != null) {
                    res.chats.add(buildChat(group));
                }
            }
            return res;
        }
        if (r instanceof TLRPC.TL_auth_logOut) {
            logout();
            return new TLRPC.TL_auth_loggedOut();
        }
        throw new BridgeError(400, "NOSTR_METHOD_UNSUPPORTED");
    }

    // --- TL object builders --------------------------------------------------------------------

    private static String joinName(String first, String last) {
        return TextUtils.isEmpty(last) ? first : first + " " + last;
    }

    private static String shortNpub(String pubkey) {
        String npub = Bech32.npub(pubkey);
        return npub == null ? pubkey.substring(0, 8) : npub.substring(0, 12) + "\u2026" + npub.substring(npub.length() - 4);
    }

    TLRPC.User buildUser(NostrStore.Profile profile) {
        TLRPC.TL_user user = new TLRPC.TL_user();
        user.id = profile.userId;
        user.access_hash = 0;
        user.flags |= 1;
        user.first_name = !TextUtils.isEmpty(profile.name) ? profile.name : shortNpub(profile.pubkey);
        user.flags |= 2;
        user.status = new TLRPC.TL_userStatusRecently();
        user.flags |= 64;
        if (!TextUtils.isEmpty(profile.picture) && profile.picture.startsWith("https://")) {
            TLRPC.TL_userProfilePhoto photo = new TLRPC.TL_userProfilePhoto();
            photo.photo_id = store.avatarMediaId(profile.picture);
            photo.dc_id = 1;
            user.photo = photo;
        } else {
            user.photo = new TLRPC.TL_userProfilePhotoEmpty();
        }
        user.flags |= 32;
        user.self = profile.pubkey.equals(selfPubkey);
        user.contact = profile.contact;
        return user;
    }

    private TLRPC.Chat buildChat(NostrStore.Group group) {
        TLRPC.TL_chat chat = new TLRPC.TL_chat();
        chat.id = group.chatId;
        chat.title = !TextUtils.isEmpty(group.name) ? group.name : group.groupId;
        chat.photo = new TLRPC.TL_chatPhotoEmpty();
        chat.participants_count = Math.max(1, store.groupMembers(group.chatId).size());
        chat.date = (int) (System.currentTimeMillis() / 1000);
        chat.version = 1;
        return chat;
    }

    private TLRPC.Peer peerFor(long dialogId) {
        if (dialogId < 0) {
            TLRPC.TL_peerChat peer = new TLRPC.TL_peerChat();
            peer.chat_id = -dialogId;
            return peer;
        }
        TLRPC.TL_peerUser peer = new TLRPC.TL_peerUser();
        peer.user_id = dialogId;
        return peer;
    }

    private TLRPC.Message buildMessage(NostrStore.StoredMessage stored) {
        TLRPC.TL_message message = new TLRPC.TL_message();
        message.id = stored.id;
        message.date = stored.date;
        message.message = stored.text == null ? "" : stored.text;
        message.out = stored.out;
        message.unread = stored.unread;
        TLRPC.TL_peerUser from = new TLRPC.TL_peerUser();
        from.user_id = stored.fromUserId;
        message.from_id = from;
        message.flags |= 256;
        message.peer_id = peerFor(stored.dialogId);
        message.dialog_id = stored.dialogId;
        TLRPC.MessageMedia media = stored.mediaId != 0 ? buildMedia(store.media(stored.mediaId), stored.date) : null;
        if (media != null) {
            message.media = media;
            message.flags |= 512;
        } else {
            message.media = new TLRPC.TL_messageMediaEmpty();
        }
        return message;
    }

    private TLRPC.MessageMedia buildMedia(NostrStore.Media media, int date) {
        if (media == null) {
            return null;
        }
        if (media.mime != null && media.mime.startsWith("image/") && media.width > 0) {
            TLRPC.TL_photo photo = new TLRPC.TL_photo();
            photo.id = media.id;
            photo.access_hash = 0;
            photo.file_reference = new byte[0];
            photo.date = date;
            photo.dc_id = 1;
            TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
            size.type = "x";
            size.w = media.width;
            size.h = media.height;
            size.size = (int) media.size;
            TLRPC.TL_fileLocationToBeDeprecated location = new TLRPC.TL_fileLocationToBeDeprecated();
            location.volume_id = media.id;
            location.local_id = 1;
            size.location = location;
            photo.sizes.add(size);
            TLRPC.TL_messageMediaPhoto result = new TLRPC.TL_messageMediaPhoto();
            result.photo = photo;
            result.flags |= 1;
            return result;
        }
        TLRPC.TL_document document = new TLRPC.TL_document();
        document.id = media.id;
        document.access_hash = 0;
        document.file_reference = new byte[0];
        document.date = date;
        document.mime_type = media.mime != null ? media.mime : "application/octet-stream";
        document.size = media.size;
        document.dc_id = 1;
        TLRPC.TL_documentAttributeFilename fileName = new TLRPC.TL_documentAttributeFilename();
        fileName.file_name = !TextUtils.isEmpty(media.name) ? media.name : "file";
        document.attributes.add(fileName);
        TLRPC.TL_messageMediaDocument result = new TLRPC.TL_messageMediaDocument();
        result.document = document;
        result.flags |= 1;
        return result;
    }

    private void collectPeers(NostrStore.StoredMessage message, LinkedHashSet<Long> userIds, LinkedHashSet<Long> chatIds) {
        userIds.add(message.fromUserId);
        if (message.dialogId > 0) {
            userIds.add(message.dialogId);
        } else {
            chatIds.add(-message.dialogId);
        }
    }

    private void addPeers(LinkedHashSet<Long> userIds, LinkedHashSet<Long> chatIds, ArrayList<TLRPC.User> users, ArrayList<TLRPC.Chat> chats) {
        for (long id : userIds) {
            NostrStore.Profile profile = store.profileById(id);
            if (profile != null) {
                users.add(buildUser(profile));
            }
        }
        for (long id : chatIds) {
            NostrStore.Group group = store.group(id);
            if (group != null) {
                chats.add(buildChat(group));
            }
        }
    }

    private TLRPC.Updates updatesWithUsers(Long... userIds) {
        TLRPC.TL_updates updates = new TLRPC.TL_updates();
        for (Long id : userIds) {
            NostrStore.Profile profile = store.profileById(id);
            if (profile != null) {
                updates.users.add(buildUser(profile));
            }
        }
        updates.date = (int) (System.currentTimeMillis() / 1000);
        return updates;
    }

    // --- state and history ---------------------------------------------------------------------

    private TLRPC.TL_updates_state currentState() {
        TLRPC.TL_updates_state state = new TLRPC.TL_updates_state();
        state.pts = store.currentPts();
        state.qts = 0;
        state.seq = 0;
        state.date = (int) (System.currentTimeMillis() / 1000);
        state.unread_count = 0;
        return state;
    }

    private TLRPC.updates_Difference difference(int fromPts) {
        List<NostrStore.StoredMessage> messages = store.messagesAfterPts(fromPts, 500);
        if (messages.isEmpty()) {
            TLRPC.TL_updates_differenceEmpty empty = new TLRPC.TL_updates_differenceEmpty();
            empty.date = (int) (System.currentTimeMillis() / 1000);
            empty.seq = 0;
            return empty;
        }
        TLRPC.TL_updates_difference diff = new TLRPC.TL_updates_difference();
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        LinkedHashSet<Long> chatIds = new LinkedHashSet<>();
        for (NostrStore.StoredMessage message : messages) {
            diff.new_messages.add(buildMessage(message));
            collectPeers(message, userIds, chatIds);
        }
        addPeers(userIds, chatIds, diff.users, diff.chats);
        diff.state = currentState();
        diff.state.pts = messages.get(messages.size() - 1).pts;
        return diff;
    }

    private TLRPC.TL_messages_dialogs dialogs(int offsetDate, int limit) {
        TLRPC.TL_messages_dialogs res = new TLRPC.TL_messages_dialogs();
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        LinkedHashSet<Long> chatIds = new LinkedHashSet<>();
        for (NostrStore.StoredMessage top : store.dialogTops(offsetDate, Math.max(1, limit))) {
            TLRPC.TL_dialog dialog = new TLRPC.TL_dialog();
            dialog.peer = peerFor(top.dialogId);
            dialog.id = top.dialogId;
            dialog.top_message = top.id;
            dialog.unread_count = store.unreadCount(top.dialogId);
            dialog.read_inbox_max_id = dialog.unread_count > 0 ? Math.max(0, top.id - dialog.unread_count) : top.id;
            dialog.read_outbox_max_id = top.id;
            dialog.notify_settings = new TLRPC.TL_peerNotifySettings();
            res.dialogs.add(dialog);
            res.messages.add(buildMessage(top));
            collectPeers(top, userIds, chatIds);
        }
        addPeers(userIds, chatIds, res.users, res.chats);
        return res;
    }

    private TLRPC.messages_Messages history(long dialogId, int offsetId, int addOffset, int limit) {
        TLRPC.TL_messages_messages res = new TLRPC.TL_messages_messages();
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        LinkedHashSet<Long> chatIds = new LinkedHashSet<>();
        for (NostrStore.StoredMessage message : store.history(dialogId, offsetId, addOffset, limit)) {
            res.messages.add(buildMessage(message));
            collectPeers(message, userIds, chatIds);
        }
        addPeers(userIds, chatIds, res.users, res.chats);
        return res;
    }

    // --- users, contacts, discovery ------------------------------------------------------------

    private NostrStore.Profile profileForInput(TLRPC.InputUser input) {
        if (input instanceof TLRPC.TL_inputUserSelf) {
            return store.profileByPubkey(selfPubkey);
        }
        if (input instanceof TLRPC.TL_inputUser) {
            return store.profileById(((TLRPC.TL_inputUser) input).user_id);
        }
        return null;
    }

    private long dialogIdFor(TLRPC.InputPeer peer) throws BridgeError {
        if (peer instanceof TLRPC.TL_inputPeerSelf) {
            return selfUserId();
        }
        if (peer instanceof TLRPC.TL_inputPeerUser) {
            return ((TLRPC.TL_inputPeerUser) peer).user_id;
        }
        if (peer instanceof TLRPC.TL_inputPeerChat) {
            return -((TLRPC.TL_inputPeerChat) peer).chat_id;
        }
        throw new BridgeError(400, "PEER_ID_INVALID");
    }

    private TLRPC.TL_users_userFull fullUser(TLRPC.InputUser input) throws BridgeError {
        NostrStore.Profile profile = profileForInput(input);
        if (profile == null) {
            throw new BridgeError(400, "USER_ID_INVALID");
        }
        TLRPC.TL_userFull full = new TLRPC.TL_userFull();
        full.id = profile.userId;
        StringBuilder about = new StringBuilder();
        if (!TextUtils.isEmpty(profile.about)) {
            about.append(profile.about).append("\n\n");
        }
        about.append(Bech32.npub(profile.pubkey));
        if (!TextUtils.isEmpty(profile.nip05)) {
            about.append("\n").append(profile.nip05);
        }
        full.about = about.toString();
        full.flags |= 2;
        full.settings = new TLRPC.TL_peerSettings();
        full.notify_settings = new TLRPC.TL_peerNotifySettings();
        TLRPC.TL_users_userFull res = new TLRPC.TL_users_userFull();
        res.full_user = full;
        res.users.add(buildUser(profile));
        requestProfiles(java.util.Collections.singletonList(profile.pubkey));
        return res;
    }

    private TLRPC.TL_contacts_contacts contacts() {
        TLRPC.TL_contacts_contacts res = new TLRPC.TL_contacts_contacts();
        for (NostrStore.Profile profile : store.contacts()) {
            TLRPC.TL_contact contact = new TLRPC.TL_contact();
            contact.user_id = profile.userId;
            res.contacts.add(contact);
            res.users.add(buildUser(profile));
        }
        res.saved_count = res.contacts.size();
        return res;
    }

    private void setContact(String pubkey, boolean add) {
        ArrayList<String> follows = new ArrayList<>();
        for (NostrStore.Profile profile : store.contacts()) {
            if (!profile.pubkey.equals(pubkey)) {
                follows.add(profile.pubkey);
            }
        }
        if (add) {
            follows.add(pubkey);
        }
        store.setContacts(follows);
        JSONArray tags = new JSONArray();
        for (String follow : follows) {
            tags.put(new JSONArray().put("p").put(follow));
        }
        NostrNative.native_publish(account, 3, NostrNative.utf8(tags.toString()), new byte[0], 0, null);
        requestProfiles(follows);
    }

    /** Resolves npub, hex keys, NIP-05 identifiers and NIP-29 "host'group" addresses. */
    private TLRPC.TL_contacts_resolvedPeer resolve(String query) throws Exception {
        TLRPC.TL_contacts_resolvedPeer res = new TLRPC.TL_contacts_resolvedPeer();
        String groupAddress = parseGroupAddress(query);
        if (groupAddress != null) {
            NostrStore.Group group = joinGroup(groupAddress);
            res.peer = peerFor(-group.chatId);
            res.chats.add(buildChat(group));
            return res;
        }
        String pubkey = resolvePubkey(query);
        if (pubkey == null) {
            throw new BridgeError(400, "USERNAME_NOT_OCCUPIED");
        }
        long userId = store.userIdFor(pubkey);
        requestProfiles(java.util.Collections.singletonList(pubkey));
        res.peer = peerFor(userId);
        res.users.add(buildUser(store.profileById(userId)));
        return res;
    }

    private TLRPC.TL_contacts_found search(String query, int limit) {
        TLRPC.TL_contacts_found res = new TLRPC.TL_contacts_found();
        try {
            String pubkey = resolvePubkey(query);
            if (pubkey != null) {
                long userId = store.userIdFor(pubkey);
                requestProfiles(java.util.Collections.singletonList(pubkey));
                res.results.add(peerFor(userId));
                res.users.add(buildUser(store.profileById(userId)));
                return res;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        for (NostrStore.Profile profile : store.searchProfiles(query, Math.max(1, limit))) {
            (profile.contact ? res.my_results : res.results).add(peerFor(profile.userId));
            res.users.add(buildUser(profile));
        }
        return res;
    }

    private String resolvePubkey(String query) throws Exception {
        if (query == null) {
            return null;
        }
        String trimmed = query.trim();
        String hex = Bech32.parsePublicKey(trimmed);
        if (hex != null) {
            return NostrNative.native_isValidPublicKey(hex) ? hex : null;
        }
        if (trimmed.matches("(?i)([a-z0-9._-]+@)?[a-z0-9-]+(\\.[a-z0-9-]+)+")) {
            return resolveNip05(trimmed.toLowerCase(Locale.US));
        }
        return null;
    }

    private String resolveNip05(String identifier) throws Exception {
        String local = "_";
        String domain = identifier;
        int at = identifier.indexOf('@');
        if (at >= 0) {
            local = identifier.substring(0, at);
            domain = identifier.substring(at + 1);
        }
        URL url = new URL("https://" + domain + "/.well-known/nostr.json?name=" + java.net.URLEncoder.encode(local, "UTF-8"));
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(8000);
        connection.setInstanceFollowRedirects(false);
        try {
            if (connection.getResponseCode() != 200) {
                return null;
            }
            String body = readLimited(connection.getInputStream(), 256 * 1024);
            JSONObject names = new JSONObject(body).optJSONObject("names");
            String pubkey = names != null ? names.optString(local, null) : null;
            if (pubkey == null || !pubkey.matches("[0-9a-f]{64}") || !NostrNative.native_isValidPublicKey(pubkey)) {
                return null;
            }
            store.updateProfile(pubkey, null, null, null, identifier, 0);
            return pubkey;
        } finally {
            connection.disconnect();
        }
    }

    private static String readLimited(InputStream stream, int maxBytes) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = stream.read(buffer)) > 0) {
            out.write(buffer, 0, n);
            if (out.size() > maxBytes) {
                throw new BridgeError(400, "RESPONSE_TOO_LARGE");
            }
        }
        return out.toString("UTF-8");
    }

    // --- publishing ----------------------------------------------------------------------------

    private void publishProfile(String name, String about) {
        try {
            JSONObject metadata = new JSONObject();
            NostrStore.Profile current = store.profileByPubkey(selfPubkey);
            if (name != null) {
                metadata.put("name", name);
                metadata.put("display_name", name);
            }
            if (about != null) {
                metadata.put("about", about);
            }
            if (current != null && current.picture != null) {
                metadata.put("picture", current.picture);
            }
            NostrNative.native_publish(account, 0, NostrNative.utf8("[]"), NostrNative.utf8(metadata.toString()), 0, null);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private void publishInboxRelays() {
        JSONArray tags = new JSONArray();
        for (String relay : relays()) {
            tags.put(new JSONArray().put("relay").put(relay));
        }
        NostrNative.native_publish(account, 10050, NostrNative.utf8(tags.toString()), new byte[0], 0, null);
    }

    private JSONArray recipientRelays(String pubkey) {
        JSONArray relays = new JSONArray();
        String saved = store.inboxRelays(pubkey);
        if (saved != null) {
            try {
                relays = new JSONArray(saved);
            } catch (Exception ignore) {
            }
        }
        if (relays.length() == 0) {
            for (String relay : relays()) {
                relays.put(relay);
            }
        }
        return relays;
    }

    private TLRPC.TL_updateShortSentMessage sentResult(NostrStore.StoredMessage stored) {
        TLRPC.TL_updateShortSentMessage res = new TLRPC.TL_updateShortSentMessage();
        res.id = stored.id;
        res.pts = stored.pts;
        res.pts_count = 1;
        res.date = stored.date;
        res.out = true;
        if (stored.mediaId != 0) {
            res.media = buildMedia(store.media(stored.mediaId), stored.date);
            if (res.media != null) {
                res.flags |= 512;
            }
        }
        return res;
    }

    private TLObject sendText(long dialogId, String text) throws Exception {
        if (TextUtils.isEmpty(text)) {
            throw new BridgeError(400, "MESSAGE_EMPTY");
        }
        int now = (int) (System.currentTimeMillis() / 1000);
        String eventId;
        if (dialogId > 0) {
            NostrStore.Profile peer = store.profileById(dialogId);
            if (peer == null) {
                throw new BridgeError(400, "PEER_ID_INVALID");
            }
            JSONArray tags = new JSONArray().put(new JSONArray().put("p").put(peer.pubkey));
            JSONArray recipients = new JSONArray().put(new JSONObject().put("pubkey", peer.pubkey).put("relays", recipientRelays(peer.pubkey)));
            byte[] rumor = NostrNative.native_sendPrivate(account, NostrNative.utf8(recipients.toString()), 14, NostrNative.utf8(tags.toString()), NostrNative.utf8(text), now);
            if (rumor == null) {
                throw new BridgeError(500, "NOSTR_SIGN_FAILED");
            }
            eventId = new JSONObject(NostrNative.string(rumor)).getString("id");
        } else {
            NostrStore.Group group = store.group(-dialogId);
            if (group == null) {
                throw new BridgeError(400, "CHAT_ID_INVALID");
            }
            JSONArray tags = new JSONArray().put(new JSONArray().put("h").put(group.groupId));
            byte[] event = NostrNative.native_publish(account, 9, NostrNative.utf8(tags.toString()), NostrNative.utf8(text), now, new String[]{group.relay});
            if (event == null) {
                throw new BridgeError(500, "NOSTR_SIGN_FAILED");
            }
            eventId = new JSONObject(NostrNative.string(event)).getString("id");
        }
        NostrStore.StoredMessage stored = store.insertMessage(eventId, dialogId, selfUserId(), true, now, text, 0, false);
        if (stored == null) {
            throw new BridgeError(500, "NOSTR_DUPLICATE");
        }
        return sentResult(stored);
    }

    private TLObject sendMedia(long dialogId, TLRPC.InputMedia media, String caption) throws Exception {
        if (!(media instanceof TLRPC.TL_inputMediaUploadedPhoto) && !(media instanceof TLRPC.TL_inputMediaUploadedDocument)) {
            throw new BridgeError(400, "NOSTR_MEDIA_UNSUPPORTED");
        }
        boolean isPhoto = media instanceof TLRPC.TL_inputMediaUploadedPhoto;
        TLRPC.InputFile file = media.file;
        File assembled = assembleUpload(file.id, file.parts);
        try {
            String mime = isPhoto ? "image/jpeg" : (TextUtils.isEmpty(media.mime_type) ? "application/octet-stream" : media.mime_type);
            String name = !TextUtils.isEmpty(file.name) ? file.name : (isPhoto ? "photo.jpg" : "file");
            if (!isPhoto && media.attributes != null) {
                for (TLRPC.DocumentAttribute attribute : media.attributes) {
                    if (attribute instanceof TLRPC.TL_documentAttributeFilename) {
                        name = ((TLRPC.TL_documentAttributeFilename) attribute).file_name;
                    }
                }
            }
            int width = 0;
            int height = 0;
            if (isPhoto) {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(assembled.getAbsolutePath(), options);
                width = options.outWidth;
                height = options.outHeight;
            }
            boolean privateChat = dialogId > 0;
            byte[] uploaded = NostrNative.native_blossomUpload(account, blossomServer(), assembled.getAbsolutePath(), mime, privateChat);
            if (uploaded == null) {
                throw new BridgeError(500, "BLOSSOM_UPLOAD_FAILED");
            }
            JSONObject blob = new JSONObject(NostrNative.string(uploaded));
            NostrStore.Media stored = new NostrStore.Media();
            stored.url = blob.getString("url");
            stored.sha256 = blob.getString("x");
            stored.keyHex = blob.optString("key", null);
            stored.nonceHex = blob.optString("nonce", null);
            stored.mime = mime;
            stored.size = assembled.length();
            stored.name = name;
            stored.width = width;
            stored.height = height;
            long mediaId = store.insertMedia(stored);

            int now = (int) (System.currentTimeMillis() / 1000);
            String eventId;
            String text = caption == null ? "" : caption;
            if (privateChat) {
                NostrStore.Profile peer = store.profileById(dialogId);
                if (peer == null) {
                    throw new BridgeError(400, "PEER_ID_INVALID");
                }
                JSONArray tags = new JSONArray()
                        .put(new JSONArray().put("p").put(peer.pubkey))
                        .put(new JSONArray().put("file-type").put(mime))
                        .put(new JSONArray().put("encryption-algorithm").put("aes-gcm"))
                        .put(new JSONArray().put("decryption-key").put(stored.keyHex))
                        .put(new JSONArray().put("decryption-nonce").put(stored.nonceHex))
                        .put(new JSONArray().put("x").put(stored.sha256))
                        .put(new JSONArray().put("ox").put(blob.optString("ox")))
                        .put(new JSONArray().put("size").put(String.valueOf(stored.size)))
                        .put(new JSONArray().put("name").put(name));
                if (width > 0) {
                    tags.put(new JSONArray().put("dim").put(width + "x" + height));
                }
                if (!text.isEmpty()) {
                    tags.put(new JSONArray().put("alt").put(text));
                }
                JSONArray recipients = new JSONArray().put(new JSONObject().put("pubkey", peer.pubkey).put("relays", recipientRelays(peer.pubkey)));
                byte[] rumor = NostrNative.native_sendPrivate(account, NostrNative.utf8(recipients.toString()), 15, NostrNative.utf8(tags.toString()), NostrNative.utf8(stored.url), now);
                if (rumor == null) {
                    throw new BridgeError(500, "NOSTR_SIGN_FAILED");
                }
                eventId = new JSONObject(NostrNative.string(rumor)).getString("id");
            } else {
                NostrStore.Group group = store.group(-dialogId);
                if (group == null) {
                    throw new BridgeError(400, "CHAT_ID_INVALID");
                }
                JSONArray imeta = new JSONArray().put("imeta").put("url " + stored.url).put("m " + mime).put("x " + stored.sha256);
                if (width > 0) {
                    imeta.put("dim " + width + "x" + height);
                }
                JSONArray tags = new JSONArray().put(new JSONArray().put("h").put(group.groupId)).put(imeta);
                String content = text.isEmpty() ? stored.url : text + "\n" + stored.url;
                byte[] event = NostrNative.native_publish(account, 9, NostrNative.utf8(tags.toString()), NostrNative.utf8(content), now, new String[]{group.relay});
                if (event == null) {
                    throw new BridgeError(500, "NOSTR_SIGN_FAILED");
                }
                eventId = new JSONObject(NostrNative.string(event)).getString("id");
            }
            NostrStore.StoredMessage message = store.insertMessage(eventId, dialogId, selfUserId(), true, now, text, mediaId, false);
            if (message == null) {
                throw new BridgeError(500, "NOSTR_DUPLICATE");
            }
            cacheFile(mediaId, assembled);
            return sentResult(message);
        } finally {
            //noinspection ResultOfMethodCallIgnored
            assembled.delete();
        }
    }

    // --- uploads and downloads -----------------------------------------------------------------

    private File partFile(long fileId, int part) {
        return new File(cacheDir, "upload_" + fileId + "_" + part);
    }

    private void saveUploadPart(long fileId, int part, NativeByteBuffer bytes) throws Exception {
        if (part < 0 || part > 8000 || bytes == null) {
            throw new BridgeError(400, "FILE_PART_INVALID");
        }
        bytes.position(0);
        byte[] data = new byte[bytes.limit()];
        bytes.readBytes(data, true);
        try (FileOutputStream out = new FileOutputStream(partFile(fileId, part))) {
            out.write(data);
        }
    }

    private File assembleUpload(long fileId, int parts) throws Exception {
        File assembled = new File(cacheDir, "assembled_" + fileId);
        try (FileOutputStream out = new FileOutputStream(assembled)) {
            byte[] buffer = new byte[64 * 1024];
            for (int i = 0; i < parts; i++) {
                File part = partFile(fileId, i);
                if (!part.exists()) {
                    throw new BridgeError(400, "FILE_PARTS_MISSING");
                }
                try (FileInputStream in = new FileInputStream(part)) {
                    int n;
                    while ((n = in.read(buffer)) > 0) {
                        out.write(buffer, 0, n);
                    }
                }
                //noinspection ResultOfMethodCallIgnored
                part.delete();
            }
        }
        return assembled;
    }

    private File mediaCacheFile(long mediaId) {
        return new File(cacheDir, "media_" + mediaId);
    }

    private void cacheFile(long mediaId, File source) {
        File target = mediaCacheFile(mediaId);
        if (!source.renameTo(target)) {
            FileLog.e("nostr: could not cache sent media " + mediaId);
        }
    }

    private File ensureMediaFile(long mediaId) throws BridgeError {
        File target = mediaCacheFile(mediaId);
        if (target.exists()) {
            return target;
        }
        NostrStore.Media media = store.media(mediaId);
        if (media == null) {
            throw new BridgeError(400, "FILE_REFERENCE_INVALID");
        }
        String error = NostrNative.native_blossomDownload(media.url, media.sha256 == null ? "" : media.sha256,
                media.keyHex == null ? "" : media.keyHex, media.nonceHex == null ? "" : media.nonceHex, target.getAbsolutePath());
        if (error != null) {
            FileLog.e("nostr: media download failed: " + error);
            throw new BridgeError(400, "FILE_DOWNLOAD_FAILED");
        }
        return target;
    }

    private TLRPC.TL_upload_file getFile(TLRPC.TL_upload_getFile request) throws Exception {
        long mediaId;
        TLRPC.InputFileLocation location = request.location;
        if (location instanceof TLRPC.TL_inputPhotoFileLocation) {
            mediaId = ((TLRPC.TL_inputPhotoFileLocation) location).id;
        } else if (location instanceof TLRPC.TL_inputDocumentFileLocation) {
            mediaId = ((TLRPC.TL_inputDocumentFileLocation) location).id;
        } else if (location instanceof TLRPC.TL_inputPeerPhotoFileLocation) {
            mediaId = ((TLRPC.TL_inputPeerPhotoFileLocation) location).photo_id;
        } else {
            throw new BridgeError(400, "LOCATION_INVALID");
        }
        File file = ensureMediaFile(mediaId);
        long offset = Math.max(0, request.offset);
        int limit = Math.max(0, Math.min(request.limit, 1024 * 1024));
        int length = (int) Math.max(0, Math.min(limit, file.length() - offset));
        byte[] data = new byte[length];
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(offset);
            raf.readFully(data);
        }
        TLRPC.TL_upload_file res = new TLRPC.TL_upload_file();
        res.type = new TLRPC.TL_storage_fileUnknown();
        res.mtime = (int) (file.lastModified() / 1000);
        res.bytes = new NativeByteBuffer(Math.max(length, 1));
        res.bytes.writeBytes(data);
        res.bytes.position(0);
        res.bytes.limit(length);
        return res;
    }

    // --- NIP-29 groups -------------------------------------------------------------------------

    private static String parseGroupAddress(String query) {
        if (query == null) {
            return null;
        }
        String trimmed = query.trim();
        int quote = trimmed.indexOf('\'');
        if (quote <= 0 || quote == trimmed.length() - 1) {
            return null;
        }
        String host = trimmed.substring(0, quote).replaceFirst("^wss?://", "");
        String id = trimmed.substring(quote + 1);
        if (!host.matches("(?i)[a-z0-9.-]+(:[0-9]+)?") || !id.matches("[a-zA-Z0-9_-]{1,64}")) {
            return null;
        }
        return "wss://" + host.toLowerCase(Locale.US) + "'" + id;
    }

    private NostrStore.Group joinGroup(String address) {
        int quote = address.indexOf('\'');
        String relay = address.substring(0, quote);
        String groupId = address.substring(quote + 1);
        long chatId = store.chatIdFor(relay, groupId);
        JSONArray tags = new JSONArray().put(new JSONArray().put("h").put(groupId));
        NostrNative.native_publish(account, 9021, NostrNative.utf8(tags.toString()), new byte[0], 0, new String[]{relay});
        subscribeGroups();
        return store.group(chatId);
    }

    private TLRPC.TL_messages_invitedUsers createGroup(String title, ArrayList<TLRPC.InputUser> members) throws Exception {
        byte[] random = new byte[8];
        new SecureRandom().nextBytes(random);
        String groupId = Bech32.toHex(random);
        String relay = groupRelay();
        String[] target = {relay};
        JSONArray createTags = new JSONArray().put(new JSONArray().put("h").put(groupId));
        if (NostrNative.native_publish(account, 9007, NostrNative.utf8(createTags.toString()), new byte[0], 0, target) == null) {
            throw new BridgeError(500, "NOSTR_SIGN_FAILED");
        }
        JSONArray metadataTags = new JSONArray().put(new JSONArray().put("h").put(groupId)).put(new JSONArray().put("name").put(title));
        NostrNative.native_publish(account, 9002, NostrNative.utf8(metadataTags.toString()), new byte[0], 0, target);

        long chatId = store.chatIdFor(relay, groupId);
        store.updateGroupMetadata(chatId, title, null, null);
        ArrayList<Long> memberIds = new ArrayList<>();
        memberIds.add(selfUserId());
        for (TLRPC.InputUser input : members) {
            NostrStore.Profile profile = profileForInput(input);
            if (profile == null) {
                continue;
            }
            memberIds.add(profile.userId);
            JSONArray putTags = new JSONArray().put(new JSONArray().put("h").put(groupId)).put(new JSONArray().put("p").put(profile.pubkey));
            NostrNative.native_publish(account, 9000, NostrNative.utf8(putTags.toString()), new byte[0], 0, target);
        }
        store.setGroupMembers(chatId, memberIds);
        subscribeGroups();

        TLRPC.TL_updates updates = new TLRPC.TL_updates();
        updates.chats.add(buildChat(store.group(chatId)));
        for (long id : memberIds) {
            NostrStore.Profile profile = store.profileById(id);
            if (profile != null) {
                updates.users.add(buildUser(profile));
            }
        }
        updates.date = (int) (System.currentTimeMillis() / 1000);
        TLRPC.TL_messages_invitedUsers res = new TLRPC.TL_messages_invitedUsers();
        res.updates = updates;
        return res;
    }

    private TLRPC.TL_messages_chatFull fullChat(long chatId) throws BridgeError {
        NostrStore.Group group = store.group(chatId);
        if (group == null) {
            throw new BridgeError(400, "CHAT_ID_INVALID");
        }
        TLRPC.TL_chatFull full = new TLRPC.TL_chatFull();
        full.id = chatId;
        full.about = (group.about != null ? group.about + "\n\n" : "") + group.relay.replaceFirst("^wss://", "") + "'" + group.groupId;
        full.notify_settings = new TLRPC.TL_peerNotifySettings();
        full.chat_photo = new TLRPC.TL_photoEmpty();
        TLRPC.TL_chatParticipants participants = new TLRPC.TL_chatParticipants();
        participants.chat_id = chatId;
        participants.version = 1;
        TLRPC.TL_messages_chatFull res = new TLRPC.TL_messages_chatFull();
        int now = (int) (System.currentTimeMillis() / 1000);
        for (long userId : store.groupMembers(chatId)) {
            TLRPC.TL_chatParticipant participant = new TLRPC.TL_chatParticipant();
            participant.user_id = userId;
            participant.inviter_id = userId;
            participant.date = now;
            participants.participants.add(participant);
            NostrStore.Profile profile = store.profileById(userId);
            if (profile != null) {
                res.users.add(buildUser(profile));
            }
        }
        full.participants = participants;
        res.full_chat = full;
        res.chats.add(buildChat(group));
        return res;
    }

    // --- subscriptions and inbound events ------------------------------------------------------

    private static byte[] filters(JSONObject... filters) {
        JSONArray array = new JSONArray();
        for (JSONObject filter : filters) {
            array.put(filter);
        }
        return NostrNative.utf8(array.toString());
    }

    private void subscribeAll() {
        try {
            long since = Long.parseLong(store.get("dm_since", "0"));
            JSONObject dm = new JSONObject().put("kinds", new JSONArray().put(1059)).put("#p", new JSONArray().put(selfPubkey));
            if (since > 0) {
                dm.put("since", Math.max(0, since - GIFT_WRAP_BACKDATE_SECONDS));
            }
            NostrNative.native_subscribe(account, "dm", filters(dm), null);
            JSONObject self = new JSONObject().put("kinds", new JSONArray().put(0).put(3).put(10050)).put("authors", new JSONArray().put(selfPubkey));
            NostrNative.native_subscribe(account, "self", filters(self), null);
            requestProfiles(store.knownPubkeys());
            subscribeGroups();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private void requestProfiles(List<String> pubkeys) {
        boolean changed = false;
        synchronized (subscribedProfileAuthors) {
            for (String pubkey : pubkeys) {
                if (subscribedProfileAuthors.size() >= MAX_PROFILE_AUTHORS) {
                    break;
                }
                changed |= subscribedProfileAuthors.add(pubkey);
            }
            if (!changed) {
                return;
            }
            try {
                JSONArray authors = new JSONArray();
                for (String pubkey : subscribedProfileAuthors) {
                    authors.put(pubkey);
                }
                JSONObject filter = new JSONObject().put("kinds", new JSONArray().put(0).put(10050)).put("authors", authors);
                NostrNative.native_subscribe(account, "profiles", filters(filter), null);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
    }

    private void subscribeGroups() {
        try {
            java.util.HashMap<String, JSONArray> byRelay = new java.util.HashMap<>();
            for (NostrStore.Group group : store.groups()) {
                JSONArray ids = byRelay.get(group.relay);
                if (ids == null) {
                    byRelay.put(group.relay, ids = new JSONArray());
                }
                ids.put(group.groupId);
            }
            for (java.util.Map.Entry<String, JSONArray> entry : byRelay.entrySet()) {
                JSONObject messages = new JSONObject().put("kinds", new JSONArray().put(9)).put("#h", entry.getValue()).put("limit", 200);
                JSONObject metadata = new JSONObject().put("kinds", new JSONArray().put(39000).put(39002)).put("#d", entry.getValue());
                NostrNative.native_subscribe(account, "groups:" + entry.getKey(), filters(messages, metadata), new String[]{entry.getKey()});
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    void onRelayEvent(String subscriptionId, String eventJson, String relay) {
        serial.execute(() -> {
            try {
                JSONObject event = new JSONObject(eventJson);
                int kind = event.getInt("kind");
                String pubkey = event.getString("pubkey");
                if (kind == 0) {
                    applyProfile(pubkey, event);
                } else if (kind == 3 && pubkey.equals(selfPubkey)) {
                    applyFollowList(event);
                } else if (kind == 10050) {
                    applyInboxRelays(pubkey, event);
                } else if (kind == 9 && subscriptionId != null && subscriptionId.startsWith("groups:")) {
                    applyGroupMessage(subscriptionId.substring(7), event);
                } else if ((kind == 39000 || kind == 39002) && subscriptionId != null && subscriptionId.startsWith("groups:")) {
                    applyGroupState(subscriptionId.substring(7), kind, event);
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    void onPrivateRumor(String rumorJson, String wrapId) {
        serial.execute(() -> {
            try {
                JSONObject rumor = new JSONObject(rumorJson);
                int kind = rumor.getInt("kind");
                if (kind != 14 && kind != 15) {
                    return;
                }
                String sender = rumor.getString("pubkey");
                JSONArray tags = rumor.getJSONArray("tags");
                String peerPubkey = null;
                for (int i = 0; i < tags.length(); i++) {
                    JSONArray tag = tags.optJSONArray(i);
                    if (tag != null && tag.length() >= 2 && "p".equals(tag.optString(0)) && !tag.optString(1).equals(selfPubkey)) {
                        peerPubkey = tag.optString(1);
                        break;
                    }
                }
                boolean out = sender.equals(selfPubkey);
                String dialogPubkey = out ? (peerPubkey != null ? peerPubkey : selfPubkey) : sender;
                if (!dialogPubkey.matches("[0-9a-f]{64}")) {
                    return;
                }
                long dialogId = store.userIdFor(dialogPubkey);
                long fromId = store.userIdFor(sender);
                int date = (int) Math.min(rumor.optLong("created_at"), System.currentTimeMillis() / 1000 + 60);
                String text = rumor.optString("content");
                long mediaId = 0;
                if (kind == 15) {
                    mediaId = storeIncomingFile(text, tags);
                    text = tagValue(tags, "alt");
                }
                NostrStore.StoredMessage stored = store.insertMessage(rumor.getString("id"), dialogId, fromId, out, date, text, mediaId, !out);
                store.put("dm_since", String.valueOf(System.currentTimeMillis() / 1000));
                if (stored == null) {
                    return;
                }
                requestProfiles(java.util.Collections.singletonList(dialogPubkey));
                pushNewMessage(stored);
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private static String tagValue(JSONArray tags, String name) {
        for (int i = 0; i < tags.length(); i++) {
            JSONArray tag = tags.optJSONArray(i);
            if (tag != null && tag.length() >= 2 && name.equals(tag.optString(0))) {
                return tag.optString(1);
            }
        }
        return null;
    }

    private long storeIncomingFile(String url, JSONArray tags) {
        if (url == null || !url.startsWith("https://")) {
            return 0;
        }
        NostrStore.Media media = new NostrStore.Media();
        media.url = url.trim();
        media.sha256 = tagValue(tags, "x");
        if ("aes-gcm".equals(tagValue(tags, "encryption-algorithm"))) {
            media.keyHex = tagValue(tags, "decryption-key");
            media.nonceHex = tagValue(tags, "decryption-nonce");
        }
        media.mime = tagValue(tags, "file-type");
        String size = tagValue(tags, "size");
        media.size = size != null && size.matches("[0-9]{1,12}") ? Long.parseLong(size) : 0;
        media.name = tagValue(tags, "name");
        String dim = tagValue(tags, "dim");
        if (dim != null && dim.matches("[0-9]{1,5}x[0-9]{1,5}")) {
            String[] parts = dim.split("x");
            media.width = Integer.parseInt(parts[0]);
            media.height = Integer.parseInt(parts[1]);
        }
        return store.insertMedia(media);
    }

    private void applyProfile(String pubkey, JSONObject event) throws Exception {
        JSONObject metadata;
        try {
            metadata = new JSONObject(event.optString("content", "{}"));
        } catch (Exception e) {
            return;
        }
        String name = metadata.optString("display_name", "");
        if (name.isEmpty()) {
            name = metadata.optString("name", "");
        }
        if (store.updateProfile(pubkey, name.isEmpty() ? null : truncate(name, 64), truncate(metadata.optString("about", null), 1024),
                metadata.optString("picture", null), metadata.optString("nip05", null), event.getLong("created_at"))) {
            pushUser(store.userIdFor(pubkey));
        }
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private void applyFollowList(JSONObject event) throws Exception {
        long createdAt = event.getLong("created_at");
        if (createdAt <= Long.parseLong(store.get("contacts_at", "0"))) {
            return;
        }
        store.put("contacts_at", String.valueOf(createdAt));
        ArrayList<String> follows = new ArrayList<>();
        JSONArray tags = event.getJSONArray("tags");
        for (int i = 0; i < tags.length(); i++) {
            JSONArray tag = tags.optJSONArray(i);
            if (tag != null && tag.length() >= 2 && "p".equals(tag.optString(0)) && tag.optString(1).matches("[0-9a-f]{64}")) {
                follows.add(tag.optString(1));
            }
        }
        store.setContacts(follows);
        requestProfiles(follows);
        AndroidUtilities.runOnUIThread(() -> org.telegram.messenger.ContactsController.getInstance(account).loadContacts(false, 0));
    }

    private void applyInboxRelays(String pubkey, JSONObject event) throws Exception {
        JSONArray relays = new JSONArray();
        JSONArray tags = event.getJSONArray("tags");
        for (int i = 0; i < tags.length() && relays.length() < 8; i++) {
            JSONArray tag = tags.optJSONArray(i);
            if (tag != null && tag.length() >= 2 && "relay".equals(tag.optString(0)) && tag.optString(1).startsWith("wss://")) {
                relays.put(tag.optString(1));
            }
        }
        store.setInboxRelays(pubkey, relays.toString());
    }

    private void applyGroupMessage(String relay, JSONObject event) throws Exception {
        String groupId = tagValue(event.getJSONArray("tags"), "h");
        if (groupId == null) {
            return;
        }
        long chatId = store.chatIdFor(relay, groupId);
        String pubkey = event.getString("pubkey");
        long fromId = store.userIdFor(pubkey);
        List<Long> members = store.groupMembers(chatId);
        if (!members.contains(fromId)) {
            ArrayList<Long> updated = new ArrayList<>(members);
            updated.add(fromId);
            store.setGroupMembers(chatId, updated);
        }
        boolean out = pubkey.equals(selfPubkey);
        int date = (int) Math.min(event.getLong("created_at"), System.currentTimeMillis() / 1000 + 60);
        String content = event.optString("content");
        long mediaId = 0;
        JSONArray tags = event.getJSONArray("tags");
        for (int i = 0; i < tags.length(); i++) {
            JSONArray tag = tags.optJSONArray(i);
            if (tag == null || !"imeta".equals(tag.optString(0))) {
                continue;
            }
            NostrStore.Media media = new NostrStore.Media();
            for (int j = 1; j < tag.length(); j++) {
                String entry = tag.optString(j);
                if (entry.startsWith("url ")) media.url = entry.substring(4).trim();
                else if (entry.startsWith("m ")) media.mime = entry.substring(2).trim();
                else if (entry.startsWith("x ")) media.sha256 = entry.substring(2).trim();
                else if (entry.startsWith("dim ") && entry.substring(4).matches("[0-9]{1,5}x[0-9]{1,5}")) {
                    String[] parts = entry.substring(4).split("x");
                    media.width = Integer.parseInt(parts[0]);
                    media.height = Integer.parseInt(parts[1]);
                }
            }
            if (media.url != null && media.url.startsWith("https://")) {
                mediaId = store.insertMedia(media);
                content = content.replace(media.url, "").trim();
                break;
            }
        }
        NostrStore.StoredMessage stored = store.insertMessage(event.getString("id"), -chatId, fromId, out, date, content, mediaId, !out);
        if (stored != null) {
            requestProfiles(java.util.Collections.singletonList(pubkey));
            pushNewMessage(stored);
        }
    }

    private void applyGroupState(String relay, int kind, JSONObject event) throws Exception {
        JSONArray tags = event.getJSONArray("tags");
        String groupId = tagValue(tags, "d");
        if (groupId == null) {
            return;
        }
        long chatId = store.chatIdFor(relay, groupId);
        if (kind == 39000) {
            store.updateGroupMetadata(chatId, truncate(tagValue(tags, "name"), 128), truncate(tagValue(tags, "about"), 1024), tagValue(tags, "picture"));
        } else {
            ArrayList<Long> members = new ArrayList<>();
            ArrayList<String> pubkeys = new ArrayList<>();
            for (int i = 0; i < tags.length(); i++) {
                JSONArray tag = tags.optJSONArray(i);
                if (tag != null && tag.length() >= 2 && "p".equals(tag.optString(0)) && tag.optString(1).matches("[0-9a-f]{64}")) {
                    members.add(store.userIdFor(tag.optString(1)));
                    pubkeys.add(tag.optString(1));
                }
            }
            store.setGroupMembers(chatId, members);
            requestProfiles(pubkeys);
        }
        TLRPC.TL_updates updates = new TLRPC.TL_updates();
        updates.chats.add(buildChat(store.group(chatId)));
        updates.date = (int) (System.currentTimeMillis() / 1000);
        MessagesController.getInstance(account).processUpdates(updates, false);
    }

    void onEndOfStoredEvents(String subscriptionId) {
    }

    void onPublishResult(String eventId, boolean accepted, String message, String relay) {
        if (!accepted) {
            FileLog.e("nostr: relay " + relay + " rejected " + eventId + ": " + message);
        }
    }

    private void pushNewMessage(NostrStore.StoredMessage stored) {
        TLRPC.TL_updates updates = new TLRPC.TL_updates();
        TL_update.TL_updateNewMessage update = new TL_update.TL_updateNewMessage();
        update.message = buildMessage(stored);
        update.pts = stored.pts;
        update.pts_count = 1;
        updates.updates.add(update);
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        LinkedHashSet<Long> chatIds = new LinkedHashSet<>();
        collectPeers(stored, userIds, chatIds);
        addPeers(userIds, chatIds, updates.users, updates.chats);
        updates.date = (int) (System.currentTimeMillis() / 1000);
        updates.seq = 0;
        MessagesController.getInstance(account).processUpdates(updates, false);
    }

    private void pushUser(long userId) {
        NostrStore.Profile profile = store.profileById(userId);
        if (profile == null) {
            return;
        }
        TLRPC.User user = buildUser(profile);
        AndroidUtilities.runOnUIThread(() -> {
            MessagesController.getInstance(account).putUser(user, false, true);
            ArrayList<TLRPC.User> users = new ArrayList<>();
            users.add(user);
            MessagesStorage.getInstance(account).putUsersAndChats(users, null, false, true);
            if (user.self) {
                UserConfig.getInstance(account).setCurrentUser(user);
                UserConfig.getInstance(account).saveConfig(true);
            }
            org.telegram.messenger.NotificationCenter.getInstance(account).postNotificationName(
                    org.telegram.messenger.NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME | MessagesController.UPDATE_MASK_AVATAR);
        });
    }
}
