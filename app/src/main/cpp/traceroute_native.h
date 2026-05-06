#ifndef TRACEROUTE_NATIVE_H
#define TRACEROUTE_NATIVE_H

#include <jni.h>
#include <string>
#include <vector>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT jobject JNICALL
Java_com_sloth_ping_network_TracerouteNative_performTraceroute(
        JNIEnv *env,
        jobject thiz,
        jstring target,
        jint maxHops,
        jint timeout);

#ifdef __cplusplus
}
#endif

#endif // TRACEROUTE_NATIVE_H
