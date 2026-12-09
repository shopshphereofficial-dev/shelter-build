#pragma once
#include <android/log.h>
#define LOG_TAG_DEBUG "PocketAI-MNN"
#define LOG_TAG_ERROR "PocketAI-MNN-ERROR"
#define MNN_DEBUG(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG_DEBUG, __VA_ARGS__)
#define MNN_ERROR(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG_ERROR, __VA_ARGS__)
