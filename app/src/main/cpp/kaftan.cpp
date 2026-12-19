// Kaftan: qaybta C++ (JNI). Xisaabta ciyaarta iyo cabbirka kaararka.
#include <jni.h>
#include <cstdint>

static const int POINTS_PER_CORRECT = 10;

// Random go'an ah (splitmix64): labada telefoon waxay helaan isla natiijo.
static uint64_t nextRand(uint64_t &x) {
    x += 0x9E3779B97F4A7C15ULL;
    uint64_t z = x;
    z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9ULL;
    z = (z ^ (z >> 27)) * 0x94D049BB133111EBULL;
    return z ^ (z >> 31);
}

// Isku-xigxiga afarta doorasho ee su'aal kasta (labada ciyaaryahan isku mid).
extern "C" JNIEXPORT jintArray JNICALL
Java_com_kaftan_game_Native_nOrderFor(JNIEnv *env, jobject, jlong seed, jint number) {
    uint64_t x = static_cast<uint64_t>(seed) * 31ULL + static_cast<uint64_t>(number);
    jint a[4] = {0, 1, 2, 3};
    for (int i = 3; i >= 1; i--) {
        int j = static_cast<int>(nextRand(x) % static_cast<uint64_t>(i + 1));
        jint t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
    jintArray out = env->NewIntArray(4);
    if (out != nullptr) {
        env->SetIntArrayRegion(out, 0, 4, a);
    }
    return out;
}

// Dhibcaha jawaab sax ah.
extern "C" JNIEXPORT jint JNICALL
Java_com_kaftan_game_Native_nPointsFor(JNIEnv *, jobject, jboolean correct) {
    return correct ? POINTS_PER_CORRECT : 0;
}

// Cabbirka kaarka afar-geesoodka isle'eg (2 x 2) ee lobby-ga.
extern "C" JNIEXPORT jfloat JNICALL
Java_com_kaftan_game_Native_nSquareCard(JNIEnv *, jobject, jfloat w, jfloat h, jfloat gap) {
    float a = (w - gap) / 2.0f;
    float b = (h - gap) / 2.0f;
    float s = a < b ? a : b;
    return s > 0.0f ? s : 0.0f;
}

// Naqshadda kaarka: [emoji, cinwaan, hoosaad, geesaha, gudaha].
extern "C" JNIEXPORT jfloatArray JNICALL
Java_com_kaftan_game_Native_nCardMetrics(JNIEnv *env, jobject, jfloat size) {
    float emoji = size * 0.36f;
    float title = size * 0.135f;
    if (title < 14.0f) title = 14.0f;
    float sub = size * 0.08f;
    if (sub < 11.0f) sub = 11.0f;
    float corner = size * 0.16f;
    float pad = size * 0.07f;
    jfloat v[5] = {emoji, title, sub, corner, pad};
    jfloatArray out = env->NewFloatArray(5);
    if (out != nullptr) {
        env->SetFloatArrayRegion(out, 0, 5, v);
    }
    return out;
}
