# Data Model: Android Network Testing Tool

## Entities

### PingResult

Represents the outcome of a single ping test session.

| Field | Type | Description |
|-------|------|-------------|
| target | String | IPv4 address or domain name that was tested |
| totalAttempts | Int | Total number of ping attempts (user-configured or 20 default) |
| successfulReplies | Int | Number of successful responses received |
| minLatencyMs | Double? | Minimum round-trip time in milliseconds (null if no replies) |
| maxLatencyMs | Double? | Maximum round-trip time in milliseconds (null if no replies) |
| avgLatencyMs | Double? | Average round-trip time in milliseconds (null if no replies) |
| packetLossPercent | Double | Percentage of lost packets (0.0 to 100.0) |
| isComplete | Boolean | True if test completed normally; False if manually stopped |
| timestamp | Long | Epoch milliseconds when test started |
| isCompleted | Boolean | True if test ran to completion; False if manually stopped |

**Validation rules**:
- target must be a valid IPv4 address or resolvable domain name
- totalAttempts must be >= 1
- successfulReplies <= totalAttempts
- packetLossPercent = (totalAttempts - successfulReplies) / totalAttempts * 100

### TracerouteHop

Represents a single hop in a traceroute test.

| Field | Type | Description |
|-------|------|-------------|
| hopNumber | Int | Sequence number (1-based, max 30) |
| ipAddress | String? | IP address of the responding router (null if timeout) |
| hostname | String? | Reverse DNS hostname (null if unavailable) |
| rttMs | Double? | Round-trip time in milliseconds (null if timeout) |
| isTimeout | Boolean | True if no response received for this hop |

**Validation rules**:
- hopNumber must be between 1 and 30
- If isTimeout is true, ipAddress, hostname, and rttMs should all be null

### TracerouteResult

Represents the complete outcome of a traceroute test session.

| Field | Type | Description |
|-------|------|-------------|
| target | String | IPv4 address or domain name that was tested |
| hops | List<TracerouteHop> | Ordered list of hops discovered |
| reachedDestination | Boolean | True if target was reached within 30 hops |
| timestamp | Long | Epoch milliseconds when test started |

**Validation rules**:
- target must be a valid IPv4 address or resolvable domain name
- hops list must be non-empty if test produced any output
- reachedDestination is true only if the final hop's ipAddress matches target

### TestRecord (Room Entity)

Represents a stored test history record. Maximum 50 records.

| Field | Type | Description |
|-------|------|-------------|
| id | Long (PK, AutoGenerate) | Unique identifier |
| testType | Enum (PING, TRACEROUTE) | Type of test performed |
| target | String | Target address tested |
| timestamp | Long | Epoch milliseconds when test started |
| summary | String | Human-readable summary (e.g., "avg=45ms, loss=0%" for ping; "12 hops, reached" for traceroute) |
| minLatencyMs | Double? | Minimum latency (ping only) |
| maxLatencyMs | Double? | Maximum latency (ping only) |
| avgLatencyMs | Double? | Average latency (ping only) |
| packetLossPercent | Double? | Packet loss percentage (ping only) |
| hopCount | Int? | Number of hops discovered (traceroute only) |
| reachedDestination | Boolean? | Whether destination was reached (traceroute only) |

**Validation rules**:
- summary must not be empty
- timestamp must be positive

### State Transitions

**Ping Test Lifecycle**:
```
IDLE → RUNNING → COMPLETED (normal completion)
IDLE → RUNNING → STOPPED (manual stop in infinite mode)
IDLE → RUNNING → ERROR (invalid target, no network)
```

**Traceroute Test Lifecycle**:
```
IDLE → RUNNING → COMPLETED (destination reached or timeout)
IDLE → RUNNING → ERROR (invalid target, no network)
```

### Relationships

- TestRecord is a flattened summary derived from PingResult or TracerouteResult
- TracerouteResult contains an ordered list of TracerouteHop (composition)
- No persistent foreign key relationships; all entities are independent
