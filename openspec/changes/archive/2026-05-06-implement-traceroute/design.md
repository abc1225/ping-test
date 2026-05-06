## Context

The app is an Android network testing tool with ping and traceroute features. The `:library` module contains a complete C-based traceroute implementation compiled as `libtraceroute.so`, exposed via the `TraceRoute` Kotlin singleton. The library supports ICMP, TCP, UDP, and raw socket modes, with real-time output streaming through callback interfaces.

The app's current traceroute is broken: `TracerouteExecutor` calls `TracerouteNative`, which loads a non-existent `libtraceroute_native.so`. The `:library` module is already included in `settings.gradle.kts` but not declared as a dependency in `app/build.gradle.kts`.

The app's data model (`TracerouteHop`, `TracerouteResult`, `TracerouteEvent`) and UI layer (`TracerouteTestFragment`, `TracerouteTestViewModel`) are structurally sound but cannot function with the broken executor.

**Constraints:**
- minSdk 21 for the app, minSdk 24 for the library (NDK requirement)
- Library only builds for `arm64-v8a` ABI
- Library's `TraceRoute` outputs raw text lines via callback, not structured hop data
- The app uses Kotlin Coroutines Flow for reactive event delivery
- No changes to UI or data model classes

## Goals / Non-Goals

**Goals:**
- Wire `:library` as a dependency so the app can use `TraceRoute`
- Implement a `TracerouteExecutor` adapter that converts text output into `Flow<TracerouteEvent>` with `HopDiscovered` and `Complete` events
- Parse traceroute text lines into structured `TracerouteHop` objects with hop number, IP, hostname, and RTT
- Remove the broken `TracerouteNative.kt`
- Preserve the existing `TracerouteState` sealed class, UI display logic, and history saving

**Non-Goals:**
- No changes to the native C traceroute code in the library
- No changes to the library module itself
- No changes to UI fragments, layouts, or ViewModels
- No changes to database schema or history records
- No support for x86 or armeabi-v7a ABIs (library only builds arm64-v8a)
- No new configurable traceroute options (flags, port, protocol selection)

## Decisions

### 1. Use `TraceRoute.traceRoute(args)` with callback instead of `Runtime.exec()`

**Decision:** The library's `TraceRoute.traceRoute(hostname, async=true)` with a callback set via `setCallback()` will be used for execution, with `onUpdate(text)` streaming text output line-by-line.

**Rationale:** This is the library's designed API. It handles JNI threading, output interception, and main-thread dispatch internally. Using it directly avoids duplicating the native execution logic.

**Alternatives considered:**
- `Runtime.exec("traceroute ...")` -- discarded because it requires root on most Android devices and defeats the purpose of having the JNI library
- Calling `TraceRoute.traceRoute(args)` synchronously -- discarded because the UI needs real-time hop updates, not batched output

### 2. Parse text output line-by-line in `onUpdate` callback, emit via `ChannelFlow`

**Decision:** The executor will set up a `TraceRouteCallback` that parses each incoming text line in `onUpdate`, converts it to a `TracerouteHop`, and sends it through a `channelFlow`. A `CompletableDeferred` will bridge the callback-based library API to the coroutine Flow API.

**Rationale:** The library's `TraceRoute` uses callback-based streaming. The app's existing contract is `Flow<TracerouteEvent>`. A `channelFlow` with a `CompletableDeferred` for completion signaling cleanly bridges these two patterns without blocking threads.

**Alternatives considered:**
- Run `TraceRoute.traceRoute()` synchronously, then parse the full output after completion -- discarded because the UI would show no progress until the entire traceroute finishes, which can take 30+ seconds
- Use `callbackFlow` -- essentially the same as `channelFlow` for this use case; `channelFlow` chosen for consistency with the existing `PingExecutor`

### 3. Regex-based line parsing in `OutputParser`

**Decision:** Add a `parseTracerouteLine(line: String): TracerouteHop?` method to the existing `OutputParser` class. It will use regex to extract hop number, hostname/IP, and RTT values from standard traceroute output format.

**Rationale:** The library outputs standard Linux traceroute text format (e.g., ` 1  192.168.1.1  1.234 ms`). Regex parsing is sufficient for this well-defined format. The `OutputParser` already exists and handles similar parsing for ping output.

**Alternatives considered:**
- Write a new dedicated `TracerouteOutputParser` class -- unnecessary indirection when `OutputParser` already exists
- Structured output from native code -- would require modifying the library's C code, which is out of scope

### 4. Remove `TracerouteNative.kt`

**Decision:** Delete `TracerouteNative.kt` entirely since its native library does not exist in the project.

**Rationale:** The file is dead code that causes `UnsatisfiedLinkError` at runtime. Keeping it would be misleading.

## Risks / Trade-offs

### [Risk] Text parsing may fail on non-standard traceroute output
**Mitigation:** The regex parser will handle the common Linux traceroute format. If a hop line doesn't match, return `null` and skip it -- the UI will still display matched hops. Add defensive logging for unparsable lines.

### [Risk] Library only supports `arm64-v8a` ABI
**Mitigation:** The app's minSdk is 21, but the library requires minSdk 24. Devices with non-arm64 CPUs (x86 emulators, older armeabi devices) will not have traceroute functionality. This is acceptable for the current scope; multi-ABI support can be added later by extending the library's NDK build.

### [Risk] Callback threading: library posts to main thread, but parsing runs on main thread
**Mitigation:** The library's `appendResult` already posts to the main thread via `Handler`. Line parsing is lightweight (regex match), so main-thread execution is acceptable. If parsing becomes a bottleneck, offload to `Dispatchers.Default` within the callback.

### [Risk] No cancellation mechanism for in-flight traceroute
**Mitigation:** The library's C implementation runs to completion once started. The executor can track an `isCancelled` flag and stop emitting events, but the native code will continue running. This is a known limitation; adding native cancellation would require library modifications.
