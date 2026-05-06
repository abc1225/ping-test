## ADDED Requirements

### Requirement: Library module dependency
The app module SHALL declare a dependency on the `:library` module in `app/build.gradle.kts` using `implementation(project(":library"))`.

#### Scenario: Build succeeds with library dependency
- **WHEN** the project is built via Gradle
- **THEN** the `:library` module is compiled and its `libtraceroute.so` native library is included in the app APK

#### Scenario: Library classes are accessible from app code
- **WHEN** app code imports `com.wandroid.traceroute.TraceRoute`
- **THEN** the import resolves without errors and the class is usable

### Requirement: TracerouteExecutor uses TraceRoute library API
`TracerouteExecutor.executeTraceroute()` SHALL execute traceroute via `TraceRoute.traceRoute(hostname, async=true)` with a `TraceRouteCallback` set on the library singleton, bridging the callback API to a `Flow<TracerouteEvent>`.

#### Scenario: Successful traceroute emits HopDiscovered events
- **WHEN** `executeTraceroute(target)` is called with a valid target
- **THEN** the Flow emits `TracerouteEvent.HopDiscovered` for each hop line parsed from the library's text output

#### Scenario: Completion event is emitted when traceroute finishes
- **WHEN** the library's `onSuccess` callback fires (exit code 0)
- **THEN** the Flow emits `TracerouteEvent.Complete` with a `TracerouteResult` containing all collected hops

#### Scenario: Failure event handling
- **WHEN** the library's `onFailed` callback fires (non-zero exit code)
- **THEN** the Flow emits `TracerouteEvent.Complete` with `reachedDestination = false`

#### Scenario: Error handling for exceptions
- **WHEN** an exception occurs during traceroute setup or execution
- **THEN** the Flow emits `TracerouteEvent.Complete` with `reachedDestination = false` and the existing hops collected so far

### Requirement: Text output parsing into TracerouteHop
Each line received via `TraceRouteCallback.onUpdate(text)` SHALL be passed through `OutputParser.parseTracerouteLine(line, target)` to convert traceroute text output into structured `TracerouteHop` events. The parser SHALL handle standard traceroute hop lines, timeout markers (`*`), and ignore non-hop output lines.

#### Scenario: Hop line with IP and RTT is parsed
- **WHEN** a line like ` 1  192.168.1.1 (192.168.1.1)  1.234 ms` is passed to the parser
- **THEN** it returns `HopDiscovered` with hopNumber=1, ipAddress="192.168.1.1", and rttMs=1.234

#### Scenario: Timeout hop line is parsed
- **WHEN** a line like ` 2  * * *` is passed to the parser
- **THEN** it returns `HopDiscovered` with hopNumber=2, isTimeout=true, and null IP/RTT

#### Scenario: Non-hop output lines are ignored
- **WHEN** a header line like `traceroute to google.com (142.250.80.46)` is passed to the parser
- **THEN** it returns `null` and no event is emitted

### Requirement: Flow completion bridges callback and coroutine APIs
The `Flow<TracerouteEvent>` SHALL complete (close) after the library's `onSuccess` or `onFailed` callback fires, ensuring the consumer receives a terminal signal. The executor SHALL use `callbackFlow` with `awaitClose` to bridge the callback-based library API to Kotlin coroutine Flow.

#### Scenario: Flow closes after successful completion
- **WHEN** the traceroute completes with exit code 0
- **THEN** the `Complete` event is emitted and the Flow closes

#### Scenario: Flow closes after failure
- **WHEN** the traceroute fails with non-zero exit code
- **THEN** the `Complete` event is emitted and the Flow closes

#### Scenario: Flow closes on collector cancellation
- **WHEN** the Flow collector cancels before traceroute finishes
- **THEN** the executor cleans up the callback and the Flow closes gracefully
