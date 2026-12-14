#include <jni.h>
#include <string>
#include <vector>
#include <android/log.h>

#ifdef HAVE_WHISPER_CPP
#include "whisper.cpp/include/whisper.h"
#endif

#define LOG_TAG "LiveSubWhisper"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_livesub_feature_stt_WhisperCppBridge_initContext(JNIEnv *env, jobject, jstring modelPath) {
    const char *path = env->GetStringUTFChars(modelPath, nullptr);
    jlong handle = 0;
#ifdef HAVE_WHISPER_CPP
    struct whisper_context_params cparams = whisper_context_default_params();
    cparams.use_gpu = false;
    whisper_context *ctx = whisper_init_from_file_with_params(path, cparams);
    handle = reinterpret_cast<jlong>(ctx);
    LOGI("Initialized whisper.cpp model at %s", path);
#else
    LOGI("Built without whisper.cpp submodule; stub handle returned for %s", path);
#endif
    env->ReleaseStringUTFChars(modelPath, path);
    return handle;
}

JNIEXPORT jstring JNICALL
Java_com_livesub_feature_stt_WhisperCppBridge_transcribe(
    JNIEnv *env, jobject, jlong ctxPtr, jfloatArray audioData, jstring langCode, jint threads
) {
    std::string result;
#ifdef HAVE_WHISPER_CPP
    auto *ctx = reinterpret_cast<whisper_context *>(ctxPtr);
    if (ctx != nullptr) {
        jsize len = env->GetArrayLength(audioData);
        jfloat *samples = env->GetFloatArrayElements(audioData, nullptr);
        const char *lang = env->GetStringUTFChars(langCode, nullptr);

        whisper_full_params params = whisper_full_default_params(WHISPER_SAMPLING_GREEDY);
        params.n_threads = threads;
        params.print_progress = false;
        params.print_realtime = false;
        params.print_timestamps = false;
        params.single_segment = true;
        params.no_context = true;
        params.language = (std::string(lang) == "auto") ? nullptr : lang;

        if (whisper_full(ctx, params, samples, len) == 0) {
            int nSegments = whisper_full_n_segments(ctx);
            for (int i = 0; i < nSegments; ++i) {
                result += whisper_full_get_segment_text(ctx, i);
            }
        }
        env->ReleaseStringUTFChars(langCode, lang);
        env->ReleaseFloatArrayElements(audioData, samples, JNI_ABORT);
    }
#endif
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_livesub_feature_stt_WhisperCppBridge_freeContext(JNIEnv *, jobject, jlong ctxPtr) {
#ifdef HAVE_WHISPER_CPP
    auto *ctx = reinterpret_cast<whisper_context *>(ctxPtr);
    if (ctx != nullptr) whisper_free(ctx);
#endif
}

}
