package org.telegram.nostr;

import java.nio.charset.StandardCharsets;

/**
 * JNI surface of the native Nostr engine (jni/nostr). Event payloads are standard UTF-8 byte arrays.
 * Callbacks arrive on relay worker threads and are forwarded to the account's {@link NostrBridge}.
 */
public final class NostrNative {

    private NostrNative() {
    }

    public static native void native_init(int account, String caDirectory, String[] relays);
    public static native boolean native_setIdentity(int account, String secretHex);
    public static native void native_clearIdentity(int account);
    public static native String native_generateSecretKey();
    public static native String native_publicKeyOf(String secretHex);
    public static native boolean native_isValidPublicKey(String publicHex);
    public static native void native_setRelays(int account, String[] relays);
    public static native void native_subscribe(int account, String subscriptionId, byte[] filtersJson, String[] relays);
    public static native void native_unsubscribe(int account, String subscriptionId);
    public static native byte[] native_publish(int account, int kind, byte[] tagsJson, byte[] content, long createdAt, String[] relays);
    public static native byte[] native_sendPrivate(int account, byte[] recipientsJson, int kind, byte[] tagsJson, byte[] content, long createdAt);
    public static native byte[] native_blossomUpload(int account, String server, String path, String mimeType, boolean encrypt);
    public static native String native_blossomDownload(String url, String sha256Hex, String keyHex, String nonceHex, String outputPath);
    public static native void native_pause(int account);
    public static native void native_resume(int account);
    public static native int native_connectedRelayCount(int account);

    static byte[] utf8(String value) {
        return value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
    }

    static String string(byte[] value) {
        return value == null ? null : new String(value, StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unused")
    static void onEvent(int account, byte[] subscriptionId, byte[] eventJson, byte[] relay) {
        NostrBridge.getInstance(account).onRelayEvent(string(subscriptionId), string(eventJson), string(relay));
    }

    @SuppressWarnings("unused")
    static void onPrivateMessage(int account, byte[] subscriptionId, byte[] rumorJson, byte[] wrapId, byte[] relay) {
        NostrBridge.getInstance(account).onPrivateRumor(string(rumorJson), string(wrapId));
    }

    @SuppressWarnings("unused")
    static void onEose(int account, byte[] subscriptionId, byte[] relay) {
        NostrBridge.getInstance(account).onEndOfStoredEvents(string(subscriptionId));
    }

    @SuppressWarnings("unused")
    static void onOk(int account, byte[] eventId, boolean accepted, byte[] message, byte[] relay) {
        NostrBridge.getInstance(account).onPublishResult(string(eventId), accepted, string(message), string(relay));
    }
}
