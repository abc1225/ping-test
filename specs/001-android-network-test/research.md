# Research: Android Network Testing Tool

## Decision: Network Execution Method

**Rationale**: Android does not provide native Java/Kotlin APIs for ICMP ping or traceroute. The standard approach is to invoke system commands via `Runtime.exec()`. The `ping` command is available on all Android devices. The `traceroute` command may not be present on all devices (some custom ROMs strip it). As a fallback, we implement a traceroute using incremental TTL-based ping: execute `ping -t <TTL> <target>` for TTL=1,2,3... up to 30 hops, parsing the ICMP "Time Exceeded" responses to identify intermediate routers.

**Alternatives considered**:
1. **Runtime.exec with system ping/traceroute commands** (Selected) - No root required, works on most devices, simple implementation
2. **Root-level raw socket access** - Full ICMP control but requires rooted device, unacceptable for general users
3. **Third-party native library (libpcap)** - Overly complex, increases APK size, requires NDK integration
4. **UDP-based traceroute (standard Linux traceroute method)** - More reliable than ICMP on some networks but requires root for raw socket on Android

## Decision: Traceroute Implementation Strategy

**Rationale**: Since `traceroute` binary may not exist on all Android devices, the implementation attempts to use the system `traceroute` command first. If not available, it falls back to the TTL-based ping approach (`ping -t TTL target`). Each TTL value is attempted once (3 probes per hop is standard but would be slower; single probe per hop is acceptable for a mobile tool). Timeout per hop is set to 3 seconds.

**Alternatives considered**:
1. **System traceroute command** (Primary) - Fastest, most accurate when available
2. **TTL-based ping fallback** (Secondary) - Slower but more compatible
3. **UDP port-based traceroute** - Requires root, rejected

## Decision: Output Parsing Strategy

**Rationale**: Ping command output format is relatively consistent across Android versions. We parse the summary statistics line for min/avg/max/mdev. Individual ping lines are parsed to detect timeouts ("Request timed out", "100% packet loss") vs successful replies. Traceroute output varies more between implementations, so the parser handles both GNU traceroute format (hop_num host1 time1 host2 time2) and ping -t format (Reply from X: bytes time=Yms TTL=Z).

## Decision: Local Storage for Test History

**Rationale**: Room (Android's SQLite abstraction) provides type-safe database access with compile-time SQL validation. For a maximum of 50 records, SQLite is lightweight and well-suited. DataStore or SharedPreferences would be awkward for structured record storage. Room also provides LiveData/Flow integration for reactive UI updates.

**Alternatives considered**:
1. **Room (SQLite)** (Selected) - Standard Android pattern, reactive, type-safe
2. **DataStore (Proto)** - Better for settings, awkward for record collections
3. **SharedPreferences** - Not suitable for structured data with queries

## Decision: Asynchronous Execution Model

**Rationale**: Kotlin Coroutines with Flow provide the cleanest async model for long-running network tests. Coroutines handle cancellation naturally (important for stopping infinite ping tests). Flow enables real-time emission of hop results during traceroute and live ping results. ViewModel scope ensures tests survive configuration changes (screen rotation).

**Alternatives considered**:
1. **Coroutines + Flow** (Selected) - Modern Kotlin standard, lifecycle-aware, cancellable
2. **RxJava** - Powerful but adds significant dependency weight
3. **AsyncTask / Handlers** - Deprecated or low-level, more boilerplate

## Decision: UI Architecture Pattern

**Rationale**: MVVM with Fragments + ViewModel is the recommended Android architecture. It separates UI logic from business logic, enables easy unit testing, and handles lifecycle events correctly. Jetpack Navigation component handles fragment transitions with type-safe arguments.

**Alternatives considered**:
1. **MVVM + Fragments** (Selected) - Android standard, well-documented, tooling support
2. **Compose (declarative UI)** - Modern but raises minimum API requirements and learning curve; Fragment approach targets API 21 reliably
3. **MVI** - Overly complex for this app's scope
