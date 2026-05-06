#include <jni.h>
#include <string>
#include <vector>
#include <android/log.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <netinet/ip.h>
#include <netinet/ip_icmp.h>
#include <arpa/inet.h>
#include <unistd.h>
#include <errno.h>
#include <string.h>
#include <sys/time.h>
#include <netdb.h>

#define LOG_TAG "TracerouteNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

#define ICMP_HEADER_SIZE 8
#define PACKET_SIZE 64

struct HopInfo {
    int hopNumber;
    char ipAddress[INET_ADDRSTRLEN];
    char hostname[256];
    double rttMs;
    bool isTimeout;
};

static unsigned short checksum(void *b, int len) {
    unsigned short *buf = (unsigned short *)b;
    unsigned int sum = 0;
    unsigned short result;

    for (sum = 0; len > 1; len -= 2) {
        sum += *buf++;
    }

    if (len == 1) {
        sum += *(unsigned char *)buf;
    }

    sum = (sum >> 16) + (sum & 0xFFFF);
    sum += (sum >> 16);
    result = ~sum;
    return result;
}

static long long currentTimeMillis() {
    struct timeval tv;
    gettimeofday(&tv, NULL);
    return (long long)tv.tv_sec * 1000 + (long long)tv.tv_usec / 1000;
}

static std::vector<HopInfo> traceroute(const char *target, int maxHops, int timeoutSec) {
    std::vector<HopInfo> hops;

    struct sockaddr_in destAddr;
    memset(&destAddr, 0, sizeof(destAddr));
    destAddr.sin_family = AF_INET;

    if (inet_pton(AF_INET, target, &destAddr.sin_addr) != 1) {
        struct hostent *host = gethostbyname(target);
        if (host == NULL) {
            LOGE("Failed to resolve host: %s", target);
            return hops;
        }
        memcpy(&destAddr.sin_addr, host->h_addr_list[0], host->h_length);
    }

    char destIpStr[INET_ADDRSTRLEN];
    inet_ntop(AF_INET, &destAddr.sin_addr, destIpStr, INET_ADDRSTRLEN);
    LOGI("Starting traceroute to %s (%s)", target, destIpStr);

    for (int ttl = 1; ttl <= maxHops; ttl++) {
        HopInfo hop;
        hop.hopNumber = ttl;
        hop.isTimeout = true;
        hop.rttMs = -1;
        memset(hop.ipAddress, 0, INET_ADDRSTRLEN);
        memset(hop.hostname, 0, 256);

        int recvSock = socket(AF_INET, SOCK_RAW, IPPROTO_ICMP);
        if (recvSock < 0) {
            LOGE("Failed to create receive socket (need root): %s", strerror(errno));

            if (ttl == 1) {
                hop.isTimeout = true;
                strncpy(hop.hostname, "Root permission required for raw socket", 255);
                hops.push_back(hop);
            }
            break;
        }

        struct timeval timeout;
        timeout.tv_sec = timeoutSec;
        timeout.tv_usec = 0;
        setsockopt(recvSock, SOL_SOCKET, SO_RCVTIMEO, &timeout, sizeof(timeout));

        int sendSock = socket(AF_INET, SOCK_DGRAM, 0);
        if (sendSock < 0) {
            LOGE("Failed to create send socket: %s", strerror(errno));
            close(recvSock);
            break;
        }

        if (setsockopt(sendSock, IPPROTO_IP, IP_TTL, &ttl, sizeof(ttl)) < 0) {
            LOGE("Failed to set TTL %d: %s", ttl, strerror(errno));
            close(sendSock);
            close(recvSock);
            break;
        }

        struct sockaddr_in udpAddr;
        memset(&udpAddr, 0, sizeof(udpAddr));
        udpAddr.sin_family = AF_INET;
        udpAddr.sin_addr = destAddr.sin_addr;
        udpAddr.sin_port = htons(33434 + ttl);

        char packet[PACKET_SIZE];
        memset(packet, 0, PACKET_SIZE);

        long long startTime = currentTimeMillis();

        if (sendto(sendSock, packet, PACKET_SIZE, 0,
                   (struct sockaddr *)&udpAddr, sizeof(udpAddr)) >= 0) {

            char recvBuf[1024];
            struct sockaddr_in fromAddr;
            socklen_t fromLen = sizeof(fromAddr);

            ssize_t received = recvfrom(recvSock, recvBuf, sizeof(recvBuf), 0,
                                        (struct sockaddr *)&fromAddr, &fromLen);

            if (received > 0) {
                long long endTime = currentTimeMillis();
                double rtt = (double)(endTime - startTime);

                char fromIp[INET_ADDRSTRLEN];
                inet_ntop(AF_INET, &fromAddr.sin_addr, fromIp, INET_ADDRSTRLEN);

                strncpy(hop.ipAddress, fromIp, INET_ADDRSTRLEN - 1);
                hop.rttMs = rtt;
                hop.isTimeout = false;

                struct hostent *host = gethostbyaddr(&fromAddr.sin_addr,
                                                     sizeof(fromAddr.sin_addr),
                                                     AF_INET);
                if (host != NULL) {
                    strncpy(hop.hostname, host->h_name, 255);
                }

                LOGI("Hop %d: %s (%.1f ms)", ttl, hop.ipAddress, hop.rttMs);

                if (strcmp(hop.ipAddress, destIpStr) == 0) {
                    hops.push_back(hop);
                    LOGI("Reached destination!");
                    close(sendSock);
                    close(recvSock);
                    return hops;
                }
            } else {
                LOGI("Hop %d: timeout", ttl);
            }
        } else {
            LOGE("Failed to send packet: %s", strerror(errno));
        }

        close(sendSock);
        close(recvSock);
        hops.push_back(hop);

        usleep(100000);
    }

    return hops;
}

extern "C" {

JNIEXPORT jobject JNICALL
Java_com_sloth_ping_network_TracerouteNative_performTraceroute(
        JNIEnv *env,
        jobject thiz,
        jstring target,
        jint maxHops,
        jint timeout) {

    const char *targetStr = env->GetStringUTFChars(target, NULL);

    std::vector<HopInfo> results = traceroute(targetStr, maxHops, timeout);

    env->ReleaseStringUTFChars(target, targetStr);

    jclass arrayListClass = env->FindClass("java/util/ArrayList");
    jmethodID arrayListInit = env->GetMethodID(arrayListClass, "<init>", "()V");
    jmethodID arrayListAdd = env->GetMethodID(arrayListClass, "add", "(Ljava/lang/Object;)Z");

    jobject resultList = env->NewObject(arrayListClass, arrayListInit);

    jclass hopDataClass = env->FindClass("com/sloth/ping/network/TracerouteNative$HopData");
    jmethodID hopDataInit = env->GetMethodID(hopDataClass, "<init>", "(ILjava/lang/String;Ljava/lang/String;DZ)V");

    for (const auto &hop : results) {
        jstring ipStr = hop.ipAddress[0] != '\0' ? env->NewStringUTF(hop.ipAddress) : NULL;
        jstring hostStr = hop.hostname[0] != '\0' ? env->NewStringUTF(hop.hostname) : NULL;

        jobject hopObj = env->NewObject(
                hopDataClass,
                hopDataInit,
                hop.hopNumber,
                ipStr,
                hostStr,
                hop.rttMs,
                hop.isTimeout
        );

        env->CallBooleanMethod(resultList, arrayListAdd, hopObj);

        if (ipStr) env->DeleteLocalRef(ipStr);
        if (hostStr) env->DeleteLocalRef(hostStr);
        env->DeleteLocalRef(hopObj);
    }

    env->DeleteLocalRef(resultList);
    env->DeleteLocalRef(arrayListClass);
    env->DeleteLocalRef(hopDataClass);

    return resultList;
}

} // extern "C"
