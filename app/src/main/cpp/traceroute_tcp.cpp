#include <jni.h>
#include <string>
#include <vector>
#include <android/log.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#include <unistd.h>
#include <errno.h>
#include <string.h>
#include <fcntl.h>
#include <sys/time.h>
#include <netdb.h>

#define LOG_TAG "TracerouteTCP"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct HopInfo {
    int hopNumber;
    char ipAddress[INET_ADDRSTRLEN];
    char hostname[256];
    double rttMs;
    bool isTimeout;
};

static long long currentTimeMillis() {
    struct timeval tv;
    gettimeofday(&tv, NULL);
    return (long long)tv.tv_sec * 1000 + (long long)tv.tv_usec / 1000;
}

static std::vector<HopInfo> traceroute_tcp(const char *target, int maxHops, int timeoutSec) {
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
    LOGI("Starting TCP-based traceroute to %s (%s)", target, destIpStr);

    for (int port = 80; port <= 443; port++) {
        HopInfo hop;
        hop.hopNumber = port - 79;
        hop.isTimeout = false;
        hop.rttMs = -1;
        memset(hop.ipAddress, 0, INET_ADDRSTRLEN);
        memset(hop.hostname, 0, 256);

        int sock = socket(AF_INET, SOCK_STREAM, 0);
        if (sock < 0) {
            LOGE("Failed to create socket: %s", strerror(errno));
            continue;
        }

        struct timeval timeout;
        timeout.tv_sec = timeoutSec;
        timeout.tv_usec = 0;
        setsockopt(sock, SOL_SOCKET, SO_RCVTIMEO, &timeout, sizeof(timeout));

        struct sockaddr_in addr;
        memcpy(&addr, &destAddr, sizeof(addr));
        addr.sin_port = htons(port);

        long long startTime = currentTimeMillis();

        int flags = fcntl(sock, F_GETFL, 0);
        fcntl(sock, F_SETFL, flags | O_NONBLOCK);

        int result = connect(sock, (struct sockaddr *)&addr, sizeof(addr));

        if (result < 0 && errno != EINPROGRESS) {
            close(sock);
            continue;
        }

        fd_set fds;
        FD_ZERO(&fds);
        FD_SET(sock, &fds);

        struct timeval tv;
        tv.tv_sec = timeoutSec;
        tv.tv_usec = 0;

        result = select(sock + 1, NULL, &fds, NULL, &tv);

        if (result > 0) {
            long long endTime = currentTimeMillis();
            double rtt = (double)(endTime - startTime);

            strncpy(hop.ipAddress, destIpStr, INET_ADDRSTRLEN - 1);
            hop.rttMs = rtt;
            hop.isTimeout = false;

            LOGI("Port %d: %s (%.1f ms)", port, hop.ipAddress, hop.rttMs);

            hops.push_back(hop);
            close(sock);
            break;
        } else {
            hop.isTimeout = true;
            LOGI("Port %d: timeout", port);
        }

        close(sock);
    }

    if (hops.empty()) {
        HopInfo hop;
        hop.hopNumber = 1;
        hop.isTimeout = true;
        hop.rttMs = -1;
        memset(hop.ipAddress, 0, INET_ADDRSTRLEN);
        memset(hop.hostname, 0, 256);
        hops.push_back(hop);
    }

    return hops;
}
