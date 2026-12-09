#include <jni.h>
#include <string>
#include <chrono>
#include <stdexcept>
#include "diffusion_session.h"
#include "nlohmann/json.hpp"
#include "mls_log.h"

using namespace mls;
using nlohmann::json;

extern "C" JNIEXPORT jlong JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_initNative(JNIEnv* env, jobject, jstring configPath, jstring extraConfig) {
    const char* path = env->GetStringUTFChars(configPath, nullptr);
    const char* config = env->GetStringUTFChars(extraConfig, nullptr);
    try {
        json parsed = json::parse(config);
        int memoryMode = std::stoi(parsed.value("diffusion_memory_mode", std::string("0")));
        auto* session = new DiffusionSession(path, memoryMode);
        env->ReleaseStringUTFChars(extraConfig, config);
        env->ReleaseStringUTFChars(configPath, path);
        return reinterpret_cast<jlong>(session);
    } catch (const std::exception& e) {
        MNN_ERROR("Diffusion init failed: %s", e.what());
        env->ReleaseStringUTFChars(extraConfig, config);
        env->ReleaseStringUTFChars(configPath, path);
        return 0;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_releaseNative(JNIEnv*, jobject, jlong instanceId) {
    delete reinterpret_cast<DiffusionSession*>(instanceId);
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_submitDiffusionNative(
    JNIEnv* env, jobject, jlong instanceId, jstring input, jstring outputPath,
    jint iterNum, jint randomSeed, jobject listener) {
    auto* diffusion = reinterpret_cast<DiffusionSession*>(instanceId);
    if (!diffusion) return nullptr;
    const char* promptChars = env->GetStringUTFChars(input, nullptr);
    const char* outputChars = env->GetStringUTFChars(outputPath, nullptr);
    std::string prompt(promptChars);
    std::string output(outputChars);
    env->ReleaseStringUTFChars(input, promptChars);
    env->ReleaseStringUTFChars(outputPath, outputChars);

    jclass listenerClass = env->GetObjectClass(listener);
    jmethodID onProgress = env->GetMethodID(listenerClass, "onProgress", "(Ljava/lang/String;)Z");
    auto start = std::chrono::steady_clock::now();
    diffusion->Run(prompt, output, iterNum, randomSeed, [env, listener, onProgress](int progress) {
        if (!listener || !onProgress) return;
        jstring value = env->NewStringUTF(std::to_string(progress).c_str());
        env->CallBooleanMethod(listener, onProgress, value);
        env->DeleteLocalRef(value);
    });
    auto elapsed = std::chrono::duration_cast<std::chrono::microseconds>(
        std::chrono::steady_clock::now() - start).count();

    jclass mapClass = env->FindClass("java/util/HashMap");
    jmethodID mapInit = env->GetMethodID(mapClass, "<init>", "()V");
    jmethodID put = env->GetMethodID(mapClass, "put",
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
    jobject result = env->NewObject(mapClass, mapInit);
    jclass longClass = env->FindClass("java/lang/Long");
    jmethodID longInit = env->GetMethodID(longClass, "<init>", "(J)V");
    jobject duration = env->NewObject(longClass, longInit, static_cast<jlong>(elapsed));
    jstring key = env->NewStringUTF("total_timeus");
    env->CallObjectMethod(result, put, key, duration);
    env->DeleteLocalRef(key);
    env->DeleteLocalRef(duration);
    return result;
}
