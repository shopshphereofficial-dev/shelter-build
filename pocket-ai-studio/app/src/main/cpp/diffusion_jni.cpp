#include <jni.h>
#include <string>
#include <chrono>
#include <stdexcept>
#include "diffusion_session.h"
#include "mls_log.h"

using namespace mls;

static jobject makeResult(JNIEnv* env, bool error, const std::string& message, jlong elapsedUs = 0) {
    jclass mapClass = env->FindClass("java/util/HashMap");
    if (!mapClass) return nullptr;
    jmethodID mapInit = env->GetMethodID(mapClass, "<init>", "()V");
    jmethodID put = env->GetMethodID(mapClass, "put",
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");
    jobject result = env->NewObject(mapClass, mapInit);
    jclass boolClass = env->FindClass("java/lang/Boolean");
    jfieldID trueField = env->GetStaticFieldID(boolClass, error ? "TRUE" : "FALSE", "Ljava/lang/Boolean;");
    jobject errorValue = env->GetStaticObjectField(boolClass, trueField);
    jstring errorKey = env->NewStringUTF("error");
    env->CallObjectMethod(result, put, errorKey, errorValue);
    env->DeleteLocalRef(errorKey);
    env->DeleteLocalRef(errorValue);

    if (error) {
        jstring key = env->NewStringUTF("message");
        jstring value = env->NewStringUTF(message.c_str());
        env->CallObjectMethod(result, put, key, value);
        env->DeleteLocalRef(key);
        env->DeleteLocalRef(value);
    } else {
        jclass longClass = env->FindClass("java/lang/Long");
        jmethodID longInit = env->GetMethodID(longClass, "<init>", "(J)V");
        jobject duration = env->NewObject(longClass, longInit, elapsedUs);
        jstring key = env->NewStringUTF("total_timeus");
        env->CallObjectMethod(result, put, key, duration);
        env->DeleteLocalRef(key);
        env->DeleteLocalRef(duration);
    }
    return result;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_initNative(JNIEnv* env, jobject, jstring configPath, jstring) {
    const char* pathChars = env->GetStringUTFChars(configPath, nullptr);
    if (!pathChars) return 0;
    const std::string path(pathChars);
    env->ReleaseStringUTFChars(configPath, pathChars);
    try {
        auto* session = new DiffusionSession(path, 0);
        return reinterpret_cast<jlong>(session);
    } catch (const std::exception& e) {
        MNN_ERROR("Diffusion init failed: %s", e.what());
        return 0;
    } catch (...) {
        MNN_ERROR("Diffusion init failed: unknown native exception");
        return 0;
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_releaseNative(JNIEnv*, jobject, jlong instanceId) {
    try {
        delete reinterpret_cast<DiffusionSession*>(instanceId);
    } catch (...) {
        MNN_ERROR("Exception while releasing diffusion session");
    }
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_utilitynest_pocketai_DiffusionEngine_submitDiffusionNative(
    JNIEnv* env, jobject, jlong instanceId, jstring input, jstring outputPath,
    jint iterNum, jint randomSeed, jobject listener) {
    auto* diffusion = reinterpret_cast<DiffusionSession*>(instanceId);
    if (!diffusion) return makeResult(env, true, "Native diffusion session is not initialized.");

    const char* promptChars = env->GetStringUTFChars(input, nullptr);
    const char* outputChars = env->GetStringUTFChars(outputPath, nullptr);
    if (!promptChars || !outputChars) {
        if (promptChars) env->ReleaseStringUTFChars(input, promptChars);
        if (outputChars) env->ReleaseStringUTFChars(outputPath, outputChars);
        return makeResult(env, true, "Could not read prompt or output path.");
    }
    const std::string prompt(promptChars);
    const std::string output(outputChars);
    env->ReleaseStringUTFChars(input, promptChars);
    env->ReleaseStringUTFChars(outputPath, outputChars);

    jclass listenerClass = env->GetObjectClass(listener);
    jmethodID onProgress = listenerClass
        ? env->GetMethodID(listenerClass, "onProgress", "(Ljava/lang/String;)Z") : nullptr;
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        return makeResult(env, true, "Progress callback could not be initialized.");
    }

    const auto start = std::chrono::steady_clock::now();
    try {
        diffusion->Run(prompt, output, iterNum, randomSeed, [env, listener, onProgress](int progress) {
            if (!listener || !onProgress) return;
            jstring value = env->NewStringUTF(std::to_string(progress).c_str());
            if (value) {
                env->CallBooleanMethod(listener, onProgress, value);
                env->DeleteLocalRef(value);
            }
            if (env->ExceptionCheck()) env->ExceptionClear();
        });
        const auto elapsed = std::chrono::duration_cast<std::chrono::microseconds>(
            std::chrono::steady_clock::now() - start).count();
        return makeResult(env, false, "", static_cast<jlong>(elapsed));
    } catch (const std::exception& e) {
        MNN_ERROR("Diffusion generation failed: %s", e.what());
        return makeResult(env, true, e.what());
    } catch (...) {
        MNN_ERROR("Diffusion generation failed: unknown native exception");
        return makeResult(env, true, "Unknown native diffusion error.");
    }
}
