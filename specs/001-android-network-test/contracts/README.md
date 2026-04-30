# Contracts: Android Network Testing Tool

This project is a standalone Android application with no external API contracts. All interfaces are internal UI-ViewModel-Service boundaries.

## Internal Interface Contracts

### PingExecutor Contract

**Input**: target (String), count (Int), timeout (Long)
**Output**: Flow<PingEvent> (InFlight, Success, Timeout, Complete)
**Error**: NetworkException, InvalidTargetException

### TracerouteExecutor Contract

**Input**: target (String), maxHops (Int = 30), timeout (Long)
**Output**: Flow<TracerouteEvent> (HopDiscovered, Complete, Timeout, Error)
**Error**: NetworkException, InvalidTargetException

### TestHistoryRepository Contract

**Input**: TestRecord entity
**Output**: Flow<List<TestRecord>> (reactive history stream)
**Operations**: insert(record), getAll(), deleteAll(), getMaxCount() = 50
