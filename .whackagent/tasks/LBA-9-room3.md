---
issue: LBA-9
phase: validated
type: improvement
wiki: [synchronization, common-libraries, build-and-publishing]
note:
created: 2026-12-18
---

# Migrate to Room 3

## Context / Decisions

The card asks to move the library's Room-based modules and the demo from Room 2 (`androidx.room` 2.8.5) to Room 3
(`androidx.room3`, stable 3.0.3). The card has no other point.

Room 3 facts this spec relies on (release notes https://developer.android.com/jetpack/androidx/releases/room3 and
https://developer.android.com/kotlin/multiplatform/room):

- New package `androidx.room3`, Maven group `androidx.room3`, artifacts `room3-runtime`, `room3-compiler`,
  `room3-paging`, `room3-testing`, Gradle plugin id `androidx.room3`.
- KSP only. A `SQLiteDriver` is required. SupportSQLite APIs are gone, except through `room3-sqlite-wrapper`.
- DAO functions must suspend unless they return a reactive type.
- `@TypeConverter` is renamed `@ColumnTypeConverter` (3.0.0-rc01).
- `PagingSource` return types need `@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)` from
  `room3-paging`.
- Room 2 and Room 3 live in different packages, so both can sit on one classpath.
- The pages do not say whether a database file written by Room 2 opens under Room 3 without a migration. The
  implementer checks the real artifacts, and the exported schema identity hash is the proof (criterion below).
- Where the pages disagree on a name (`room3 { }` vs `room { }` extension, `setQueryCoroutineContext` vs
  `setCoroutineContext`), the jar decides. (autopilot assumption: real API wins over docs)

Scope (from code read: every `androidx.room` import and every `androidxRoom*` catalog use):

- Version catalog: the four `androidx.room` libraries and the plugin move to their `androidx.room3` versions
  (`room3-runtime`, `room3-compiler`, `room3-paging`, `room3-testing`, plugin `androidx.room3`), version 3.0.3. The old
  Room 2 entries are removed. `androidx.sqlite` stays on 2.7.1 unless Room 3.0.3 requires a newer one. (autopilot
  assumption: latest stable, not 3.1.0-alpha)
- `monitoring-room`: database, DAO, entity, converter, platform builders, KSP and schema config.
- `synchronization-core-room`: database, DAO, entity, converter, platform builders, KSP and schema config, plus the
  public contract `LBRoomSyncDao` (`@Upsert`, `@Transaction`).
- `synchronization-parse-room`: only its `api` Room runtime dependency moves. Its Android managers import no Room API.
- `synchronization-parse-ktor-room`: no Room import of its own. It follows `synchronization-core-room` through `api`.
- `test-room`: `GlobalRoomMigrationTestHelper` moves to `room3-testing` (`MigrationTestHelper`, `Migration`). Its
  public functions become `suspend` when the Room 3 helper calls they wrap suspend. (autopilot assumption: follow the
  Room 3 API shape, no blocking bridge)
- `demo-compose`: its fake server database (`FakeRemoteServerDatabase`, `ServerItemDao`, `ServerItemEntity`,
  `SyncDemoModule`) and its KSP and plugin config.
- `ios-demo` exports `monitoring-room` in its framework, so it must still link.
- No `room3-sqlite-wrapper`: no code here uses SupportSQLite. (autopilot assumption: YAGNI)
- No database version bump and no migration: the schemas do not change.

Versions and changelog, per AGENTS.MD *Releases*:

- Consumers of the synchronization Room modules must move their own Room code to Room 3: their DAOs extend
  `LBRoomSyncDao`, whose annotations now come from `androidx.room3`, and `SyncRoomDatabase` is public. That is a
  migration consumers must plan for, so the synchronization family takes a major bump: `SYNCHRONIZATION_CORE_VERSION`
  2.3.0 → 3.0.0. The family moves in lockstep through the shared constant, as in earlier releases. (autopilot
  assumption: family lockstep kept, ground: `AndroidConfig.kt` aliases and the 2026-12-02 changelog)
- `test-room` exposes Room testing types in its public API, so it takes a major bump: 1.0.0 → 2.0.0.
- `monitoring-room` uses Room as an `implementation` dependency. Consumers reach it only through
  `LBRoomMonitoring.get`, so its transitive dependency moves without a public API change: minor bump of the
  monitoring family, `MONITORING_CORE_VERSION` 4.10.0 → 4.11.0. (autopilot assumption: lockstep family constant kept)
- `bom` minor bump 4.23.1 → 4.24.0.
- One `CHANGELOG.MD` block lists these versions. It has a `**break:**` line for the Room 3 move of the
  synchronization modules and of `test-room`, and tells consumers what to change: imports from `androidx.room3`,
  the Room 3 plugin and compiler, and `@ColumnTypeConverter`.

Docs: the `synchronization` wiki page, the `common-libraries` wiki page and the module READMEs name Room 3 where
they name Room versions, artifacts or imports.

## Acceptance criteria

- [ ] No `androidx.room.` import and no `androidx.room:` artifact is left in the repository's Kotlin sources and
  Gradle files. Every Room use goes through `androidx.room3`.
- [ ] `./gradlew assemble` passes, which includes the iOS targets of `monitoring-room` and
  `synchronization-core-room`, `demo-compose` and the `ios-demo` framework.
- [ ] `./gradlew test` passes, including `test-room`'s `GlobalRoomMigrationTestHelperTest` and the
  `synchronization-parse-ktor-room` tests.
- [ ] `./gradlew detekt` passes (catalog changed, so the full detekt with dependency sorting).
- [ ] The exported schema of `RoomMonitoringDatabase`, `SyncRoomDatabase` and the `test-room` test database keeps
  the same `identityHash` after a Room 3 build, so databases already on users' devices open without migration or
  data loss.
- [ ] Monitoring's `PagingSource` query still compiles and returns pages through `room3-paging`.
- [ ] `AndroidConfig.kt` holds the versions above: synchronization family 3.0.0, `test-room` 2.0.0, monitoring
  family 4.11.0, bom 4.24.0. `CHANGELOG.MD` has one new block with these versions and the `**break:**` lines.
- [ ] The `synchronization` and `common-libraries` wiki pages and the synchronization READMEs mention Room 3, not
  Room 2.

## Implementation

Round 1 (autopilot, implementer, 3 bricks in one dispatch).

- Catalog: `androidxRoom3`, `androidxRoom3Compiler`, `androidxRoom3Paging`, `androidxRoom3Runtime`,
  `androidxRoom3Testing` at 3.0.3, plugin `androidx.room3`. Room 2 entries removed. `androidx.sqlite` stays 2.7.1:
  the `room3-runtime-android` 3.0.3 POM depends on sqlite 2.7.1.
- API names checked against the 3.0.3 jars: package `androidx.room3`, extension `room3 { schemaDirectory(...) }`,
  `@ColumnTypeConverter` / `@ColumnTypeConverters`, `setDriver` and `setQueryCoroutineContext` unchanged,
  `@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)` on `RoomRequestDao`.
- `test-room`: `MigrationTestHelper.createDatabase`, `runMigrationsAndValidate` and `Migration.migrate` suspend in
  Room 3, so `emptyDBFirstToLastMigration` and `filledDBAllVersionsMigration` are now `suspend` (KDoc added). The test
  runs under `runTest`. `androidx.sqlite.execSQL` kept: it still exists in sqlite 2.7.1.
- Demo: Room 3 requires a driver, so `SyncDemoModule` sets `AndroidSQLiteDriver()`.
- Versions: synchronization family 3.0.0, `test-room` 2.0.0, monitoring family 4.11.0, bom 4.24.0. New
  `CHANGELOG.MD` block dated 2026-12-18. READMEs: monitoring, synchronization-parse-room,
  synchronization-parse-ktor-room, `common/synchronization/CLAUDE.md`.
- Identity hash unchanged: schema files have no diff, generated `_Impl` files hold the old hashes
  (`468c2e21…` monitoring, `b9ae77da…` sync).

Proof (orchestrator run, worktree): `./gradlew --continue assemble test detekt -x :demo-wasm:assemble -x
:extension:link{Debug,Release}FrameworkIos{Arm64,SimulatorArm64}` → BUILD SUCCESSFUL. The excluded tasks fail for
reasons outside this task (SKIE rejects the framework name `extension`, demo-wasm binaryen repository), logged in
`problems.md`. Tests: `GlobalRoomMigrationTestHelperTest` 4/0, `LBParseRoomPullTest` 4/0, `LBParseRoomSyncTest`
11/0. No new warning in touched files.

## Review

### validation (autopilot) · 2026-12-18

- Tools: detekt green (full run, with dependency sorting). Build and tests green.
- Lenses: style ✓ · elegance ✓ · structure ✓ · correctness ✓ · concurrency ✓.
- Round 1: 3 minor findings, all confirmed and fixed (docs only):
  - `CHANGELOG.MD`, parse-ktor-room `README.md`: the break line claimed every Room database of the app must move. Only
    the database that holds the `LBRoomSyncDao` subclasses must. Fixed.
  - `CHANGELOG.MD`: the consumer steps left out `PagingSource` DAOs, which need `room3-paging` and
    `@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)`. Fixed.
  - monitoring `README.md`: "a independent" → "an independent". Fixed.
- Round 2: clean. Build, tests and detekt re-run green after the fixes.
- Withdrawn: 0. Disputed: 0.

## Verification

`verify.platform: none` (library): build + tests are the proof, no runtime check.

- ✅ No Room 2 reference left (`grep androidx.room[.:"]` over `*.kt`, `*.kts`, `*.toml`: no match).
- ✅ Build, tests and detekt green (command in `## Implementation`).
- ✅ Schema `identityHash` unchanged for every database.
- ✅ Monitoring `PagingSource` compiles through `room3-paging`.
- ✅ Rebased on master after LBA-8 (SKIE removed): `./gradlew --continue assemble test detekt -x :demo-wasm:assemble`
  → BUILD SUCCESSFUL, `:extension` iOS framework links included. `:demo-wasm:kotlinWasmBinaryenSetup` fails the same way
  on master (`--dry-run` on `origin/master` 74abfd9), outside this change.

## Feedback
