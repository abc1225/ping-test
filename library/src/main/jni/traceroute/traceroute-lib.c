#include <jni.h>
#include <android/log.h>
#include <string.h>
#include <malloc.h>
#include "traceroute.h"
#include <pthread.h>

#define OUTPUT_LENGTH  10000

#define TAG "traceroute-jni"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG,TAG ,__VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,TAG ,__VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN,TAG ,__VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR,TAG ,__VA_ARGS__)
#define LOGF(...) __android_log_print(ANDROID_LOG_FATAL,TAG ,__VA_ARGS__)

JavaVM *g_jvm;
static jobject j_java_cls;
static jobjectArray j_argvs;
int exec_status = -3;
pthread_t trace_thread;

jint JNI_OnLoad(JavaVM *vm, void *reserved) {
    g_jvm = vm;
    JNIEnv *env;
    if ((*vm)->GetEnv(vm, (void **) &env, JNI_VERSION_1_6)) {
        LOGE("Could not get JNIEnv*");
        return JNI_ERR;
    }
    return JNI_VERSION_1_6;
}

JNIEnv *JNU_GetEnv() {
    JNIEnv *env;
    (*g_jvm)->GetEnv(g_jvm, (void **) &env, JNI_VERSION_1_6);
    return env;
}

void JNU_ThrowByName(JNIEnv *env, const char *name, const char *msg) {
    jclass cls = (*env)->FindClass(env, name);
    if (cls != NULL) {
        (*env)->ThrowNew(env, cls, msg);
    }
    (*env)->DeleteLocalRef(env, cls);
}

void call_java_clear_result() {
    JNIEnv *env = JNU_GetEnv();
    jclass j_cls = (*env)->GetObjectClass(env, j_java_cls);
    jmethodID j_clear_result = (*env)->GetMethodID(env,
                                                   j_cls,
                                                   "clearResult",
                                                   "()V");
    if (j_clear_result == NULL) {
        LOGE("can't find clearResult() method.");
        return;
    }
    (*env)->CallVoidMethod(env, j_java_cls, j_clear_result);
}

void call_java_append_result(const char *text) {
    JNIEnv *jniEnv = JNU_GetEnv();
    jclass j_cls = (*jniEnv)->GetObjectClass(jniEnv, j_java_cls);
    jmethodID j_append_result = (*jniEnv)->GetMethodID(jniEnv,
                                                       j_cls,
                                                       "appendResult",
                                                       "(Ljava/lang/String;)V");
    if (j_append_result == NULL) {
        LOGE("can't find appendResult() method.");
        return;
    }
    jstring message = (*jniEnv)->NewStringUTF(jniEnv, text);
    (*jniEnv)->CallVoidMethod(jniEnv, j_java_cls, j_append_result, message);
    (*jniEnv)->DeleteLocalRef(jniEnv, message);
}

int printf(const char *fmt, ...) {
    va_list argptr;
    int cnt;
    va_start(argptr, fmt);
    char *buffer = (char *) malloc(OUTPUT_LENGTH);
    memset(buffer, 0, OUTPUT_LENGTH);
    cnt = vsnprintf(buffer, OUTPUT_LENGTH, fmt, argptr);
    buffer[cnt] = '\0';
    call_java_append_result(buffer);
    free(buffer);
    va_end(argptr);
    return 1;
}

int fprintf(FILE *fp, const char *fmt, ...) {
    va_list argptr;
    int cnt;
    va_start(argptr, fmt);
    char *buffer = (char *) malloc(OUTPUT_LENGTH);
    memset(buffer, 0, OUTPUT_LENGTH);
    cnt = vsnprintf(buffer, OUTPUT_LENGTH, fmt, argptr);
    buffer[cnt] = '\0';
    LOGE("traceroute error message(fprintf): %s", buffer);
    free(buffer);
    va_end(argptr);
    return 1;
}

int vfprintf(FILE *fp, const char *fmt, va_list args) {
    int cnt;
    char *buffer = (char *) malloc(OUTPUT_LENGTH);
    memset(buffer, 0, OUTPUT_LENGTH);
    cnt = vsnprintf(buffer, OUTPUT_LENGTH, fmt, args);
    buffer[cnt] = '\0';
    LOGE("traceroute error message(vfprintf): %s", buffer);
    free(buffer);
    return 1;
}

void perror(const char *msg) {
    LOGE("traceroute error message(perror): %s", msg);
}

void exit(int status) {
    (*g_jvm)->DetachCurrentThread(g_jvm);
    exec_status = -3;
    LOGE("traceroute error to exit program, status:%d", status);
    pthread_exit(0);
}

void *do_execute(void *args) {
    JNIEnv *jniEnv;
    jint status = (*g_jvm)->AttachCurrentThread(g_jvm, (void **) &jniEnv, NULL);
    if (status != 0) {
        LOGE("AttachCurrentThread failed");
        return NULL;
    }

    jint size = (*jniEnv)->GetArrayLength(jniEnv, j_argvs);
    LOGD("command size:%d", size);

    char *argv[size];
    int i;
    for (i = 0; i < size; i++) {
        jstring command = (jstring) ((*jniEnv)->GetObjectArrayElement(jniEnv, j_argvs, i));
        argv[i] = (char *) ((*jniEnv)->GetStringUTFChars(jniEnv, command, 0));
        LOGD("command %d = %s", i, argv[i]);
    }
    call_java_clear_result();

    exec_status = exec(size, argv);
    LOGD("execute command result:%d", exec_status);
    (*g_jvm)->DetachCurrentThread(g_jvm);
    return NULL;
}

JNIEXPORT jint JNICALL Java_com_wandroid_traceroute_TraceRoute_execute
        (JNIEnv *env, jobject jthis, jobjectArray jarray) {
    LOGD("start traceroute");
    j_java_cls = (*env)->NewGlobalRef(env, jthis);
    j_argvs = (*env)->NewGlobalRef(env, jarray);

    pthread_create(&trace_thread, NULL, do_execute, NULL);
    pthread_join(trace_thread, NULL);

    (*env)->DeleteGlobalRef(env, j_java_cls);
    (*env)->DeleteGlobalRef(env, j_argvs);

    LOGD("finish traceroute, status:%d", exec_status);
    return exec_status;
}
