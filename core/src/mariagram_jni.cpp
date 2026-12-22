#ifdef __ANDROID__

#include <jni.h>
#include <string>
#include <vector>
#include "mariagram_core.h"

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_example_core_NativeCoreBridge_nativeVersion(JNIEnv* env, jobject) {
    return env->NewStringUTF(mg_core_version());
}

JNIEXPORT jboolean JNICALL
Java_com_example_core_NativeCoreBridge_nativeIsValidHexPubkey(
    JNIEnv* env,
    jobject,
    jstring hex_str
) {
    if (!hex_str) return JNI_FALSE;
    const char* c = env->GetStringUTFChars(hex_str, nullptr);
    if (!c) return JNI_FALSE;
    const int ok = mg_is_valid_hex_pubkey(c);
    env->ReleaseStringUTFChars(hex_str, c);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL
Java_com_example_core_NativeCoreBridge_nativeFastHash(
    JNIEnv* env,
    jobject,
    jstring text
) {
    if (!text) return 0L;
    const char* c = env->GetStringUTFChars(text, nullptr);
    if (!c) return 0L;
    const jsize len = env->GetStringUTFLength(text);
    const size_t safe_len = len > 0 ? static_cast<size_t>(len) : 0u;
    const uint64_t h = mg_fast_fnv1a64(reinterpret_cast<const uint8_t*>(c), safe_len);
    env->ReleaseStringUTFChars(text, c);
    return static_cast<jlong>(h);
}

JNIEXPORT jstring JNICALL
Java_com_example_core_NativeCoreBridge_nativeSha256Hex(
    JNIEnv* env,
    jobject,
    jbyteArray data
) {
    char hex[65];
    if (!data) {
        mg_sha256_hex(nullptr, 0, hex);
        return env->NewStringUTF(hex);
    }
    const jsize len = env->GetArrayLength(data);
    if (len <= 0) {
        mg_sha256_hex(nullptr, 0, hex);
        return env->NewStringUTF(hex);
    }
    jbyte* ptr = env->GetByteArrayElements(data, nullptr);
    if (!ptr) {
        mg_sha256_hex(nullptr, 0, hex);
        return env->NewStringUTF(hex);
    }
    mg_sha256_hex(reinterpret_cast<const uint8_t*>(ptr), static_cast<size_t>(len), hex);
    env->ReleaseByteArrayElements(data, ptr, JNI_ABORT);
    return env->NewStringUTF(hex);
}

JNIEXPORT jint JNICALL
Java_com_example_core_NativeCoreBridge_nativeComputeRelayScore(
    JNIEnv*,
    jobject,
    jint latency_ms,
    jint success_count,
    jint failure_count,
    jboolean is_pinned
) {
    return static_cast<jint>(
        mg_compute_relay_score(latency_ms, success_count, failure_count, is_pinned ? 1 : 0)
    );
}

JNIEXPORT jint JNICALL
Java_com_example_core_NativeCoreBridge_nativeComputeCallQuality(
    JNIEnv*,
    jobject,
    jint rtt_ms,
    jdouble packet_loss_pct
) {
    return static_cast<jint>(mg_compute_call_quality(rtt_ms, packet_loss_pct));
}

JNIEXPORT jboolean JNICALL
Java_com_example_core_NativeCoreBridge_nativeValidateIceUrl(
    JNIEnv* env,
    jobject,
    jstring url
) {
    if (!url) return JNI_FALSE;
    const char* c = env->GetStringUTFChars(url, nullptr);
    if (!c) return JNI_FALSE;
    const int ok = mg_validate_ice_url(c);
    env->ReleaseStringUTFChars(url, c);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_example_core_NativeCoreBridge_nativeNormalizeText(
    JNIEnv* env,
    jobject,
    jstring input
) {
    if (!input) return env->NewStringUTF("");
    const char* c = env->GetStringUTFChars(input, nullptr);
    if (!c) return env->NewStringUTF("");
    const jsize utf_len = env->GetStringUTFLength(input);
    const size_t cap = (utf_len > 0 ? static_cast<size_t>(utf_len) : 0u) + 16u;
    std::vector<char> out(cap, '\0');
    mg_normalize_persian_arabic_utf8(c, out.data(), out.size());
    env->ReleaseStringUTFChars(input, c);
    return env->NewStringUTF(out.data());
}

} // extern "C"

#endif /* __ANDROID__ */
