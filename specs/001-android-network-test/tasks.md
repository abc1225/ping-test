# Tasks: Android Network Testing Tool

**Input**: Design documents from `/specs/001-android-network-test/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Unit tests included as specified in plan.md (JUnit 4, MockK). Instrumented UI tests (Espresso) included for critical flows.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- Mobile app: `app/src/main/`, `app/src/test/`, `app/src/androidTest/`

---

## Phase 1: Setup (Project Initialization)

**Purpose**: Android project structure, Gradle configuration, dependencies

- [ ] T001 Create Android project structure per plan.md with app module and source directories
- [ ] T002 [P] Configure `build.gradle.kts` with Kotlin 1.9+, Android SDK 34, minSdk 21
- [ ] T003 [P] Add dependencies in `build.gradle.kts`: AndroidX Core, Navigation, Room, Coroutines, Coroutines-Android
- [ ] T004 [P] Add test dependencies in `build.gradle.kts`: JUnit 4, Espresso, MockK
- [ ] T005 Configure `AndroidManifest.xml` with INTERNET and ACCESS_NETWORK_STATE permissions

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**CRITICAL**: No user story work can begin until this phase is complete

- [ ] T006 [P] Create constants in `app/src/main/java/com/networktest/util/Constants.kt` (DEFAULT_PING_COUNT=20, MAX_HOPS=30, MAX_HISTORY=50, HOP_TIMEOUT_MS=3000)
- [ ] T007 [P] Create data model classes: `PingResult.kt`, `TracerouteHop.kt`, `TracerouteResult.kt` in `app/src/main/java/com/networktest/data/model/`
- [ ] T008 Implement Room database: `AppDatabase.kt`, `TestRecordDao.kt` in `app/src/main/java/com/networktest/data/database/`
- [ ] T009 Create `TestRecord.kt` Room entity in `app/src/main/java/com/networktest/data/model/TestRecord.kt`
- [ ] T010 Create `TestHistoryRepository.kt` in `app/src/main/java/com/networktest/data/repository/` with insert, getAll, deleteOldest operations
- [ ] T011 Implement `NetworkUtils.kt` in `app/src/main/java/com/networktest/util/` with connectivity check, IPv4 validation, domain validation
- [ ] T012 [P] Create navigation graph `res/navigation/nav_graph.xml` with destinations for Home, PingTest, TracerouteTest, History fragments
- [ ] T013 Create `MainActivity.kt` in `app/src/main/java/com/networktest/MainActivity.kt` as host activity with NavHostFragment
- [ ] T014 Create `HomeFragment.kt` + `HomeViewModel.kt` in `app/src/main/java/com/networktest/ui/home/` with navigation buttons to Ping, Traceroute, History
- [ ] T015 Create layout `res/layout/fragment_home.xml` with navigation buttons

**Checkpoint**: Foundation ready - app launches to home screen with navigation to all test pages. User story implementation can now begin.

---

## Phase 3: User Story 1 - Run Ping Test (Priority: P1) MVP

**Goal**: User can perform a ping test against an IPv4 address or domain, with configurable count (default 20) or infinite mode, and view latency/packet loss statistics.

**Independent Test**: Can be fully tested by entering a valid target address from the home screen, running the ping test, and verifying latency and packet loss statistics are displayed correctly.

### Unit Tests for User Story 1

- [ ] T016 [P] [US1] Create `PingExecutorTest.kt` in `app/src/test/java/com/networktest/network/PingExecutorTest.kt` with mock Runtime.exec tests
- [ ] T017 [P] [US1] Create `OutputParserTest.kt` in `app/src/test/java/com/networktest/network/OutputParserTest.kt` for ping output parsing (valid output, timeout, summary stats)
- [ ] T018 [P] [US1] Create `NetworkUtilsTest.kt` in `app/src/test/java/com/networktest/util/NetworkUtilsTest.kt` for IPv4/domain validation

### Implementation for User Story 1

- [ ] T019 [US1] Implement `OutputParser.kt` in `app/src/main/java/com/networktest/network/OutputParser.kt` with ping output parsing (individual replies, summary statistics line)
- [ ] T020 [US1] Implement `PingExecutor.kt` in `app/src/main/java/com/networktest/network/PingExecutor.kt` using Runtime.exec, emitting Flow<PingEvent> (InFlight, Success, Timeout, Complete with PingResult)
- [ ] T021 [US1] Implement `PingTestViewModel.kt` in `app/src/main/java/com/networktest/ui/ping/PingTestViewModel.kt` with state management (target input, count/infinite mode, running state, result emission)
- [ ] T022 [US1] Create layout `res/layout/fragment_ping_test.xml` with target input, count selector, infinite toggle, start/stop button, results list view
- [ ] T023 [US1] Implement `PingTestFragment.kt` in `app/src/main/java/com/networktest/ui/ping/PingTestFragment.kt` with input validation, test execution, results display in list format
- [ ] T024 [US1] Save PingResult to TestHistoryRepository on test completion in `PingTestViewModel.kt`
- [ ] T025 [US1] Implement manual stop for infinite mode: cancel coroutine and display partial results

**Checkpoint**: User Story 1 is fully functional - ping test runs from home screen with results displayed independently.

---

## Phase 4: User Story 2 - Run Traceroute Test (Priority: P2)

**Goal**: User can perform a traceroute test against an IPv4 address or domain, with dynamic hop-by-hop display, auto-termination on destination reached or 30 hop limit.

**Independent Test**: Can be fully tested by entering a valid target address from the home screen, running the traceroute test, and verifying each hop's IP and latency are displayed dynamically as results arrive.

### Unit Tests for User Story 2

- [ ] T026 [P] [US2] Add traceroute tests to `app/src/test/java/com/networktest/network/TracerouteExecutorTest.kt` with mock command output for hop discovery and timeout scenarios

### Implementation for User Story 2

- [ ] T027 [US2] Extend `OutputParser.kt` in `app/src/main/java/com/networktest/network/OutputParser.kt` with traceroute output parsing (GNU traceroute format and TTL-based ping fallback format)
- [ ] T028 [US2] Implement `TracerouteExecutor.kt` in `app/src/main/java/com/networktest/network/TracerouteExecutor.kt` using Runtime.exec with system traceroute command, TTL-based ping fallback, emitting Flow<TracerouteEvent> (HopDiscovered, Complete, Timeout)
- [ ] T029 [US2] Implement `TracerouteTestViewModel.kt` in `app/src/main/java/com/networktest/ui/traceroute/TracerouteTestViewModel.kt` with state management (target input, hop list, completion state)
- [ ] T030 [US2] Create layout `res/layout/fragment_traceroute_test.xml` with target input, start button, live hop list view, completion status
- [ ] T031 [US2] Implement `TracerouteTestFragment.kt` in `app/src/main/java/com/networktest/ui/traceroute/TracerouteTestFragment.kt` with input validation, dynamic hop display, auto-termination handling
- [ ] T032 [US2] Save TracerouteResult to TestHistoryRepository on test completion in `TracerouteTestViewModel.kt`

**Checkpoint**: User Stories 1 AND 2 both work independently from the home screen.

---

## Phase 5: User Story 3 & 4 - Navigation Polish + Test History (Priority: P3)

**Goal**: Smooth navigation between all test pages and persistent test history viewing (up to 50 records with automatic oldest-record removal).

### Independent Test for US3 (Navigation)
Can be fully tested by opening the app's main page and verifying that both ping test and traceroute test pages are accessible via distinct navigation buttons.

### Independent Test for US4 (Test History)
Can be fully tested by running a test, verifying it appears in the history, and confirming that the oldest result is removed when 51 tests have been performed.

### Implementation for User Story 3 (Navigation Polish)

- [ ] T033 [US3] Add error handling and loading states to `HomeFragment.kt` for navigation failures
- [ ] T034 [US3] Implement back navigation handling in `MainActivity.kt` for proper fragment stack management

### Implementation for User Story 4 (Test History)

- [ ] T035 [P] [US4] Create layout `res/layout/fragment_history.xml` with RecyclerView for test history list
- [ ] T036 [P] [US4] Create layout `res/layout/item_test_record.xml` for individual history row display
- [ ] T037 [US4] Implement `HistoryViewModel.kt` in `app/src/main/java/com/networktest/ui/history/HistoryViewModel.kt` with Flow<List<TestRecord>> from TestHistoryRepository
- [ ] T038 [US4] Implement `HistoryFragment.kt` in `app/src/main/java/com/networktest/ui/history/HistoryFragment.kt` with RecyclerView adapter displaying test type, target, timestamp, summary
- [ ] T039 [US4] Implement automatic oldest-record removal in `TestHistoryRepository.kt` when inserting the 51st record

### Instrumented Tests

- [ ] T040 [US1] Create `PingTestFragmentTest.kt` in `app/src/androidTest/java/com/networktest/ui/PingTestFragmentTest.kt` for UI flow validation
- [ ] T041 [US2] Create `TracerouteTestFragmentTest.kt` in `app/src/androidTest/java/com/networktest/ui/TracerouteTestFragmentTest.kt` for UI flow validation

**Checkpoint**: All user stories are now independently functional.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] T042 [P] Add string resources for all UI text in `res/values/strings.xml`
- [ ] T043 [P] Add color theme resources in `res/values/colors.xml` and `res/values/themes.xml`
- [ ] T044 Implement error dialogs for unreachable targets, invalid input, and no-network scenarios across all test fragments
- [ ] T045 Add progress indicators (loading spinners) during active ping and traceroute tests
- [ ] T046 Validate quickstart.md workflow by building and running the app
- [ ] T047 Run `./gradlew testDebugUnitTest` and fix any failing tests
- [ ] T048 Run `./gradlew connectedAndroidTest` (requires device/emulator) and fix any failing UI tests

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Story 1 (Phase 3)**: Depends on Foundational phase - No dependencies on other stories
- **User Story 2 (Phase 4)**: Depends on Foundational phase - No dependencies on US1
- **User Story 3/4 (Phase 5)**: Depends on Foundational phase - Depends on US1/US2 for history data
- **Polish (Phase 6)**: Depends on all desired user stories being complete

### User Story Dependencies

- **US1 (P1)**: Can start after Phase 2 - No story dependencies
- **US2 (P2)**: Can start after Phase 2 - No story dependencies (shares OutputParser.kt with US1)
- **US3 (P3)**: Can start after Phase 2 - Navigation is foundational, polish is post-US1/US2
- **US4 (P3)**: Can start after Phase 2 - Needs US1/US2 to produce test data for history

### Within Each User Story

- Tests MUST be written and fail before implementation
- Models before services
- Services (executors) before ViewModels
- ViewModels before Fragments/UI
- Core implementation before integration

### Parallel Opportunities

- T002, T003, T004 (Phase 1) can run in parallel
- T006, T007 (Phase 2) can run in parallel
- T016, T017, T018 (US1 tests) can run in parallel
- T035, T036 (US4 layouts) can run in parallel
- T042, T043 (Polish resources) can run in parallel
- Once Phase 2 completes, US1 and US2 can start in parallel (different files)

---

## Parallel Example: User Story 1

```bash
# Launch all unit tests for US1 together:
Task: "Create PingExecutorTest.kt"
Task: "Create OutputParserTest.kt"
Task: "Create NetworkUtilsTest.kt"

# After tests, launch parallel model/service work:
Task: "Implement OutputParser.kt"
Task: "Implement PingExecutor.kt"

# Then UI (depends on executor):
Task: "Implement PingTestViewModel.kt"
Task: "Create fragment_ping_test.xml" (parallel with ViewModel)

# Finally integrate:
Task: "Implement PingTestFragment.kt"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1 (Ping Test)
4. **STOP and VALIDATE**: Test ping test end-to-end from home screen
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational -> App launches to home with navigation
2. Add User Story 1 -> Ping test works independently -> Demo
3. Add User Story 2 -> Traceroute works independently -> Demo
4. Add User Story 3/4 -> History view works -> Demo
5. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1 (Ping Test)
   - Developer B: User Story 2 (Traceroute Test) - note: shares OutputParser.kt, coordinate
   - Developer C: User Story 3/4 (Navigation polish + History) - wait for US1/US2 data
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify tests fail before implementing
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- US1 and US2 share `OutputParser.kt` - coordinate if working in parallel (US1 implements ping parsing first, US2 extends with traceroute parsing)
