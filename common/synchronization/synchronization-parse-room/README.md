# :synchronization-parse-room

> Superseded by `synchronization-parse-ktor-room`; removed in a future major once consumers moved.
> `LBRoomSyncModel` and `LBRoomSyncDao` now live in `synchronization-core-room` (FQNs unchanged, and this module
> exposes it as `api`).

A generic Parse↔Room synchronization framework built on top of the `:synchronization-core` library. KMP
`androidLibrary`, android namespace `studio.lunabee.synchronization.parseroom`. Classes live under
`studio.lunabee.synchronization.{roomsyncmanager,parseroomsyncmanager}`.

## Why this module exists

It provides a Room-backed implementation of the Parse sync framework. The sync managers extend the
`:synchronization-core` library (`LBSyncManager`, `LBConnectivityManager`), so Room managers are
orchestrated by the same `LBSyncOperator` groups/triggers.

This module is **storage-agnostic for sync cursors**: its managers use the no-store
`LBSyncManager(logging)` constructor (no `Context`), so the consumer picks the cursor backend by
installing one at startup — `LBSyncStorage.install(context.dataStoreSyncTimestampLocalDataSource())` (add
`:synchronization-core-datastore`) or `…roomSyncTimestampLocalDataSource()` (add `:synchronization-core-room`).
This is unrelated to the module's own synced-entity Room `@Database`.

## Source-set split

- **commonMain — the persistence contract** (plain Kotlin + multiplatform Room 3 only). This lets a
  consumer keep its synced `@Entity` classes **and** the `@Database` in commonMain.
- **androidMain — the Parse-backed sync managers** (`Context` / Parse / coroutines / `:synchronization-core`).
  Parse queries use the Parse community **coroutines** extension artifact
  (`com.github.parse-community.Parse-SDK-Android:coroutines`); there is no Bolts dependency here anymore
  (Bolts survives only transitively inside the Parse SDK).

## Contents — `src/{commonMain,androidMain}/kotlin/studio/lunabee/synchronization/`

### commonMain (contract)

`LBRoomSyncModel` (interface synced Room entities implement) and `LBRoomSyncDao<T>` (generic persistence base with the
abstract `@Upsert`) are now defined in `synchronization-core-room`, same package and FQN.

- `parseroomsyncmanager/LBParseRoomModel : LBRoomSyncModel` — marker for the Parse layer (no Parse
  import, so it stays commonMain).

### androidMain (Parse-backed managers)

- `roomsyncmanager/LBRoomSyncManager<S, R, P>` / `LBDefaultRoomSyncManager` — Room-backed
  `LBSyncManager`: persist (`upsert`), clear (`deleteAll`), upload (`notInSync` → `push` →
  `markInSync`). `createObjectFrom` must return pulled rows with `lbInSync = true`. The DAO is
  **constructor-injected** so managers are unit-testable with a fake DAO.
- `parseroomsyncmanager/LBParseRoomSyncManager<R>` — bidirectional Parse↔Room: paged suspend
  `fetchRequest` (returns a `FetchPage`), incremental `updatedAt` cursoring (`kotlin.time.Instant`),
  suspend/throw-based `push`, suspend LiveQuery listener. Abstract surface: `tableParseName()`,
  `update(parseObject, from)` (+ `createObjectFrom` from the base). `objectToBeUploaded()` returns
  full immutable entities so `push` never re-queries by primary key.
- `parseroomsyncmanager/LBParseLiveQueryManager` — singleton Parse LiveQuery client with reconnect.
  Persistence-agnostic, so this module is self-contained.

## Boundaries

- Parse / coroutine / `:synchronization-core` types leak into the public manager signatures (androidMain
  `api`); Room-runtime leaks into the contract (commonMain `api`). The Parse coroutines extension
  artifact is `implementation` (its extensions are called internally and never appear in a
  subclass-visible signature).
- **No KSP/Room 3 compiler here**: only the abstract `@Upsert` base lives here (needs the Room 3
  annotations, `androidx.room3`, on the classpath). The concrete `@Dao` subclasses + `@Database` live in the consumer
  module and are processed by its own `kspAndroid`.
- Distinct android namespace (`…synchronization.parseroom`) from the `:synchronization-core` artifact so
  generated `R`/`BuildConfig` don't collide.
