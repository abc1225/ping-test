## 1. Build Setup

- [x] 1.1 Add `implementation(project(":library"))` to `app/build.gradle.kts` dependencies block
- [x] 1.2 Sync Gradle and verify the project builds successfully with the library dependency

## 2. Rewrite TracerouteExecutor

- [x] 2.1 Update `TracerouteExecutor.executeTraceroute()` to use `callbackFlow` instead of `channelFlow` with `TracerouteNative`
- [x] 2.2 Set up `TraceRoute.setCallback()` with `SimpleTraceRouteCallback` inside the flow, wiring `.update {}` to parse each text line via `OutputParser.parseTracerouteLine()` and `trySend` the resulting `TracerouteEvent`
- [x] 2.3 Wire `.success {}` callback to collect all hops and `trySend(TracerouteEvent.Complete(result))` with `reachedDestination = true`
- [x] 2.4 Wire `.failed {}` callback to `trySend(TracerouteEvent.Complete(result))` with `reachedDestination = false`
- [x] 2.5 Launch `TraceRoute.traceRoute(hostname)` synchronously inside `awaitClose` on a background thread so the callback flow blocks until completion
- [x] 2.6 Handle exceptions in the traceroute execution and emit a `Complete` event with `reachedDestination = false`
- [x] 2.7 Verify `TracerouteExecutor` imports are updated: replace `TracerouteNative` with `com.wandroid.traceroute.TraceRoute` and `SimpleTraceRouteCallback`

## 3. Remove Broken JNI Wrapper

- [x] 3.1 Delete `app/src/main/java/com/sloth/ping/network/TracerouteNative.kt`
- [x] 3.2 Verify no other files reference `TracerouteNative` and remove any remaining imports

## 4. Integration Verification

- [x] 4.1 Verify the project compiles without errors (run Gradle build)
- [x] 4.2 Verify `TracerouteTestViewModel` still compiles and references `TracerouteExecutor` correctly
- [x] 4.3 Verify `TracerouteTestFragment` still compiles with no changes needed
