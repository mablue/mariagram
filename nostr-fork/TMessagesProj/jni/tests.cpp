#include <jni.h>

// The MTProto fake-TLS ClientHello no longer exists: relays are reached over standard TLS WebSockets.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_org_telegram_tgnet_ConnectionsManager_nativeTestGenerateClientHello(JNIEnv *env, jclass, jstring domain) {
    return nullptr;
}
