## Why

The app's traceroute feature is currently broken. `TracerouteExecutor` depends on `TracerouteNative`, which loads a non-existent native library `libtraceroute_native.so`, causing a runtime `UnsatisfiedLinkError`. Meanwhile, the `:library` module already contains a complete, working JNI-based traceroute implementation (`libtraceroute.so`) that is included in the project but not wired into the app. This change integrates the existing library to make traceroute functional.

## What Changes

- Add `:library` module as a dependency in the app's `build.gradle.kts`
- Rewrite `TracerouteExecutor` to use `TraceRoute` from the library module instead of the broken `TracerouteNative`
- Add a text output parser that converts the library's line-by-line traceroute text output into structured `TracerouteHop` objects
- Remove `TracerouteNative.kt` (the broken JNI wrapper with no corresponding native code)
- Keep the existing UI layer (`TracerouteTestFragment`, `TracerouteTestViewModel`) and data models (`TracerouteHop`, `TracerouteResult`, `TracerouteEvent`) unchanged

## Capabilities

### New Capabilities
- `traceroute-execution`: Execute traceroute against a target host using the library's JNI-based implementation, with real-time hop discovery via `Flow<TracerouteEvent>`

### Modified Capabilities
<!-- No existing spec-level capabilities are changing -->

## Impact

- **app/build.gradle.kts**: New dependency on `:library` module
- **app/.../network/TracerouteExecutor.kt**: Complete rewrite to use `TraceRoute` with callback-based output parsing
- **app/.../network/TracerouteNative.kt**: File deleted (broken JNI wrapper)
- **app/.../network/OutputParser.kt**: New `parseTracerouteLine()` logic added or enhanced for hop parsing
- No changes to UI fragments, ViewModels, data models, or database layer
