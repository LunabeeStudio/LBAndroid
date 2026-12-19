# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres    
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## BOM 4.25.1 (2026-12-19)

```
studio.lunabee.synchronization:synchronization-core-room:3.0.1
studio.lunabee:bom:4.25.1
```

- `synchronization-core-room` no longer crashes when its database file is corrupt or not a database (SQLite error 11
  or 26): it logs the error, deletes the file and creates it again empty. It only holds sync dates, so every manager
  reads as never synced and its next sync downloads everything again

## BOM 4.25.0 (2026-12-18)

```
studio.lunabee:bom:4.25.0
```

- The BOM now pins the 23 `compose` modules (`studio.lunabee.compose`, `studio.lunabee.compose.presenter`,
  `studio.lunabee.compose.test` and `studio.lunabee.compose.uifield` groups). Import the BOM and drop their versions
- Each release is now one tag, `bom/<version>`, and one GitHub release, `LBAndroid BOM <version>`. Modules are no
  longer tagged one by one
- Every release bumps the BOM. Each changelog entry is titled with the BOM version and lists the released modules as
  Maven coordinates, so Renovate shows these notes in its pull requests

## 2026-12-18

```
Monitoring Core 4.11.0
Monitoring Ktor 4.11.0
Monitoring Okhttp 4.11.0
Monitoring Room 4.11.0
Synchronization Core 3.0.0
Synchronization Events 3.0.0
Synchronization Core-Datastore 3.0.0
Synchronization Core-Room 3.0.0
Synchronization Parse-Ktor-Room 3.0.0
Synchronization Parse-Room 3.0.0
Synchronization Remote 3.0.0
Test Room 2.0.0
bom 4.24.0
```

- Move the Room modules from Room 2 (`androidx.room` 2.8.5) to Room 3 (`androidx.room3` 3.0.3)
- `monitoring-room` uses Room 3 internally. `LBRoomMonitoring.get` does not change, and the stored database opens as
  before, with no migration
- The other monitoring modules, and `synchronization-events`, `synchronization-core-datastore` and
  `synchronization-remote`, only move to the new version
- `synchronization-core-room` uses Room 3 internally. Its database file opens as before, with no migration
- **break:** `LBRoomSyncDao` and `SyncRoomDatabase` come from Room 3, so the database that holds your `LBRoomSyncDao`
  subclasses, with its entities, DAOs and converters, must move to Room 3 as well. Other Room 2 databases of your app
  can stay on Room 2. This applies to `synchronization-core-room`, `synchronization-parse-room` and
  `synchronization-parse-ktor-room`
- **break:** in your DAOs, entities and databases, change the imports from `androidx.room` to `androidx.room3`, and
  rename `@TypeConverter` to `@ColumnTypeConverter` and `@TypeConverters` to `@ColumnTypeConverters`
- **break:** apply the `androidx.room3` Gradle plugin (its extension is `room3 { schemaDirectory(...) }`) and use
  `androidx.room3:room3-compiler` through KSP, instead of the `androidx.room` plugin and `room-compiler`. Room 3 needs
  a `SQLiteDriver` on your database builder, and every DAO function must be `suspend` or return a `Flow`. A DAO that
  returns a `PagingSource` needs `androidx.room3:room3-paging` and
  `@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)` on the DAO
- **break:** `GlobalRoomMigrationTestHelper.emptyDBFirstToLastMigration` and `filledDBAllVersionsMigration` are now
  `suspend` functions: call them from `runTest`. `test-room` exposes `androidx.room3:room3-testing`, so build your
  `MigrationTestHelper` and your `Migration` classes from `androidx.room3` too. `Migration.migrate` is a `suspend`
  function in Room 3
- Demo: the fake server database of the synchronization demo uses Room 3

## 2026-12-14

```
Feedback Core 1.0.1
Feedback Plane 1.0.1
Feedback UI 1.1.1
bom 4.23.1
```

- Fix the Android screen capture on screens that draw a hardware bitmap (`Bitmap.Config.HARDWARE`, the default of Coil
  and Glide on API 26 and above). `LBFeedback.open`, the notification and `LBFeedbackScreenCapture.capture()` now copy
  the window with `PixelCopy` on API 26 and above, and fall back to `View.drawToBitmap` when the copy fails or below
  API 26. Before, the form opened without a screenshot
- A failed capture is logged to Logcat with the tag `LBFeedback`, with the reason and the exception, instead of being
  dropped silently
- `LBFeedbackScreenCapture.snapshot()` keeps drawing in software and still returns `null` on a screen with a hardware
  bitmap. Use `capture()` instead
- `feedback-plane` only moves to the new version
- Demo: new "Open hardware bitmap screen" entry in the feedback demo

## 2026-12-02

```
Logger Kermit 4.11.0
Core 4.12.0
Ktor 4.11.0
Synchronization Core 2.3.0
Synchronization Events 2.3.0
Synchronization Core-Datastore 2.3.0
Synchronization Core-Room 2.3.0
Synchronization Parse-Ktor-Room 2.3.0
Synchronization Parse-Room 2.3.0
Synchronization Remote 2.3.0
Lbcandroidtest 1.16.0
bom 4.23.0
```

- Add a `wasmJs` target (browser and Node.js) to `logger-kermit`, `core`, `ktor-core`, `ktor-json`, `ktor-kermit`,
  `synchronization-core` and `synchronization-remote`, so they can be used from Kotlin/Wasm apps such as Compose for Web
- `synchronization-core`: the default sync scope runs on `Dispatchers.Default` on Wasm, which has no `Dispatchers.IO`. It
  still runs on `Dispatchers.IO` on JVM and iOS
- `ktor-core`: `LBKtorExceptionHandler` maps the Kotlin/Wasm fetch error `Fail to fetch` (offline, DNS, CORS) to
  `LBKtorException.IO`, like an `IOException` on other platforms
- The other synchronization modules only move to the new version, they have no `wasmJs` target
- New `demo-wasm` app showing logging, an HTTP request and a synchronization run in the browser
- **break:** `LbcComposeTest.onFailure` is removed, together with the `try/catch` in both `invoke` overloads. The failure
  screenshot and the semantics tree log are replaced by the native Compose UI test failure captures
- **break:** `LbcAndroidTestConstants.FailureSuffix` is removed, nothing uses it anymore
- **break:** both `LbcComposeTest.invoke` overloads take `config: ComposeUiTestConfig` instead of
  `effectContext: CoroutineContext`, and run through the `androidx.compose.ui.test.v2` API (`StandardTestDispatcher`
  instead of `UnconfinedTestDispatcher`). A coroutine launched from the test body, for example on a captured
  `rememberCoroutineScope`, is now queued until the next synchronization (`waitForIdle()`, a finder, an assertion):
  call `waitForIdle()` before checking its side effects, or pass
  `config = ComposeUiTestConfig(effectContext = UnconfinedTestDispatcher(), failurePolicy = failurePolicy)` to keep the
  eager dispatch
- Capture the screenshot and the UI hierarchy of a failing test with the native Compose UI test failure policy, stored
  in the AndroidX test output folder. `LbcComposeTest.failurePolicy` and `LbcComposeTest.failureHandlers` can be
  overridden to turn a capture off or to run custom logic when a test fails

## 2026-12-02

```
Feedback UI 1.1.0
Monitoring UI 4.11.0
bom 4.22.0
```

- **break:** `feedback-ui` and `monitoring-ui` now declare `minSdk 24` (was 23), as required by Compose Multiplatform
  1.13. Consumers on `minSdk 23` must raise it or override the library's `minSdk` in their manifest merger
- Update Compose Multiplatform to 1.13.0 and JetBrains Material3 to 1.13.0 (based on Material3 1.5.0)

## 2026-12-01

```
Synchronization Core 2.2.1
Synchronization Events 2.2.1
Synchronization Core-Datastore 2.2.1
Synchronization Core-Room 2.2.1
Synchronization Parse-Ktor-Room 2.2.1
Synchronization Parse-Room 2.2.1
Synchronization Remote 2.2.1
bom 4.21.1
```

- Fix a crash on Android 11, where a framework bug (b/155549446, fixed in Android 12) can build the process-wide
  `ConnectivityManager` from the system context, so every call sending the package name throws
  `SecurityException: Package android does not belong to <uid>` until the process dies. `LBConnectivityManager` now
  catches that exact exception on Android 11 and older only: `getNetworkState` falls back to `activeNetwork` (no
  connection type), and `observeNetworkStates` polls it every 10 seconds when the network callback is refused. This
  killed the app from `LBNetworkEventListener` and from the `LBParseLiveQueryManager` reconnection, whose scopes have
  no exception handler

## 2026-11-25

```
monitoring 4.10.0
bom 4.21.0
```

- `monitoring-ui`: share button on the network request detail screen. It opens the native share sheet (Android chooser,
  iOS `UIActivityViewController`) with the request and its response as Markdown-friendly text (method, URL, query,
  status, duration, date, headers and bodies in code blocks), ready to paste in Slack. The whole text is capped at
  50 000 characters, and each body at 20 000, to stay under the platform share limits

## 2026-11-19

```
Feedback Core 1.0.0
Feedback Plane 1.0.0
Feedback UI 1.0.0
bom 4.20.0
```

- New `feedback-core` (Android + iOS): models (`LBFeedbackDraft`, `LBFeedbackItem`, `LBFeedbackStatus`,
  `LBFeedbackMetadata`), `LBFeedbackConfig`, the `LBFeedbackTransport` contract with `LBFeedbackError`, and
  `LBFeedbackStore`, a DataStore memory of the sent items and of the reporter name (`Context.lbFeedbackStore()` on Android,
  `lbFeedbackStore()` on iOS). `LBFeedbackMetadataProvider` collects device, OS, locale, app and library info
  - `LBFeedbackClient`: headless API for apps with their own UI (send with attachments, retry failed attachments, sent
    items with live status, edit, delete, reporter name). `LBFeedbackDraft.attachments` takes any files, each under 5 MB.
    Editing or deleting a triaged item fails with `LBFeedbackError.NotEditable`
  - `LBFeedbackScreenCapture.capture()` returns a capture of the screen as a JPEG attachment (Android and iOS), without
    Compose. `LBFeedbackMetadataProvider` is a `fun interface`, `LBFeedbackDefaultMetadataProvider` the standard one.
    `LBFeedbackStore.update` takes a transform applied atomically. The iOS store lives in the application support directory
- New `feedback-plane` (Android + iOS): `LBPlaneFeedbackTransport` sends feedback to the Intake queue of a Plane project
  (create, status, edit, delete, 3-step screenshot upload), maps HTTP and network failures to `LBFeedbackError`, and builds
  the escaped `description_html`. Each attachment is one Plane upload, a refused file type gives
  `LBFeedbackError.AttachmentRejected`. No HTTP engine is bundled
- New `feedback-ui` (Android + iOS, Compose Multiplatform): `LBFeedback.install`, form, "My feedback" list and screenshot
  redact screens (EN and FR). Android: `LBFeedbackActivity` (`FLAG_SECURE`), `LBFeedback.open`, screen capture, photo
  picker, opt-in `LBFeedbackNotification` and `LBFeedbackShakeTrigger`. iOS: `LBFeedbackController`. Screens hosted by the
  library follow the system dark mode with `LBFeedbackTheme`, unless the app passes its own `themeWrapper`
  - `LBFeedback.addAttachment` / `removeAttachment` / `clearAttachments` attach any file, listed in the form with a remove
    action. `LBFeedback.client` exposes the headless API. Image decoding, encoding and redaction run off the main thread
    (`setScreenshot` is `suspend`)
- `bom`: constraints for `feedback-core`, `feedback-plane` and `feedback-ui`

## 2026-11-13

```
Parse Ktor 1.1.0
Parse Ktor-Test 1.1.0
Synchronization Core 2.2.0
Synchronization Events 2.2.0
Synchronization Core-Datastore 2.2.0
Synchronization Core-Room 2.2.0
Synchronization Parse-Ktor-Room 2.2.0
Synchronization Parse-Room 2.2.0
Synchronization Remote 2.2.0
bom 4.19.0
```

- `parse-ktor` `query` / `pull`: `keys` / `include` parameters and `KSerializer` overloads for types known only as a type
  parameter
- **break:** `parse-ktor` internal `ParseQueryPage` and `PullCursor` are no longer `@PublishedApi`: a library compiled
  against 1.0.0's inline `query` / `pull` must be recompiled against 1.1.0
- New `synchronization-parse-ktor-room` (Android + iOS): Parse to Room synchronization in common code on `parse-ktor` and
  `synchronization-remote`, succeeding `synchronization-parse-room`
  - `LBParseRoomClass<D, R>` declares a Parse class (`tableParseName`, `keysToSelect`, `keysToInclude`,
    `createObjectFrom`, `localIdKey`, `update`) and builds `pullManager` and `syncManager`
  - Keyset pull, a lookup by `localIdKey` before pushing a row without server id, soft delete only (no `DELETE` is
    ever sent), a pulled row is skipped while its local edit is not pushed
- `LBRoomSyncModel` and `LBRoomSyncDao` moved from `synchronization-parse-room` to `synchronization-core-room`, same
  package and FQN. `synchronization-parse-room` now exposes `synchronization-core-room` as `api`
- `synchronization-core-room` exposes the Room runtime as `api`
- `bom`: constraint for `synchronization-parse-ktor-room`
- **break:** `synchronization-remote`: `LBSyncRemoteDataSource.create` returns the backend id (`String?`) and
  `LBSyncLocalDataSource.markPushed` takes it as `serverId: String?`, so a push can store it and skip the lookup on the
  next one. Implementers must adapt
- `LBRoomSyncDao`: `upsertExceptPending` (pull write in one transaction, so a local edit made meanwhile is not lost) and
  an open `markInSync(localId, serverId)` that DAOs override to store the backend id

## 2026-10-26

```
Synchronization Core 2.1.1
Synchronization Events 2.1.1
Synchronization Core-Datastore 2.1.1
Synchronization Core-Room 2.1.1
Synchronization Parse-Room 2.1.1
Synchronization Remote 2.1.1
bom 4.18.1
```

- Fix `synchronization-core` in R8-minified apps: sync managers could share one incremental-sync cursor and skip records.
  `syncKey` defaults to the class simple name, and R8 merged look-alike managers into one class (they then shared one
  key) and renamed them between releases. The jar now ships a consumer rule
  (`META-INF/com.android.tools/r8/synchronization-core.pro`) that keeps the names of `LBSyncManager` subclasses.
  Upgrading changes the persisted keys of minified apps once, so their managers run one full download, which also
  restores the records that were skipped

## 2026-10-23

```
Parse Ktor 1.0.0
Parse Ktor-Test 1.0.0
bom 4.18.0
```

- New `parse-ktor`: Parse Server REST client for Kotlin Multiplatform (JVM and iOS) built on `ktor-core`, `ktor-json` and
  `ktor-kermit`. No HTTP engine is bundled: pass an `HttpClientEngine` to `LBParseClient`
  - `LBParseClient` / `LBParseConfig`: Parse application id and client key headers, session token and installation id
    providers, `withoutSessionToken()`, `configure` hook and `httpClient` escape hatch
  - `LBParseException` (`Network`, `Parse`, `Http`, `Decoding`, `Unexpected`) with `ParseErrorCode` constants, converted
    to the app error type through `LBParseConfig.mapErr`
  - One retry by default on `IOException` for every HTTP method (`maxRetries`, 1 s delay), never on a response
  - `model`: `ParseObjectId` value class typing every public object id (`ParsePointer`, `ParseUser`, `ParseObject`,
    `createInstallation`, `updateInstallation`), `ParseDateSerializer`, `ParseFile`, `ParseAccess` / `ParseACL`
  - `query`: `query`, `pull` with the keyset `PullCursor`, `pullWhere`
  - `function`, `file`, `user`, `installation`: `callFunction`, `uploadFile`, `signUp`, `logIn`, `logInAnonymously`,
    `logOut`, `me`, `requestPasswordReset`, `createInstallation`, `updateInstallation`
- New `parse-ktor-test`: `FakeParseServer` (real `LBParseClient` on a Ktor `MockEngine`, per-request handler) and
  `ParseRequestAssertions`, exposing `ktor-client-mock` as `api`
- `bom`: constraints for `parse-ktor` and `parse-ktor-test`

## 2026-10-23

```
logger-kermit 4.10.1
monitoring 4.9.2
bom 4.17.1
```

- Fix `logger-kermit` `v`/`d`/`i`/`w`/`e(t, message, args)`: the message was formatted again with the throwable as
  argument, so any `%` left in it (e.g. a logged payload) threw `UnknownFormatConversionException` or
  `IllegalFormatConversionException`.
- Fix `OkHttpMonitoringInterceptor` failing the call it intercepts on any non-JSON body containing a `%` (e.g. every
  image upload), through the logger bug above. It now records only textual bodies (`text/*`, JSON, XML, form), capped at
  100 kB and read with `peekBody` instead of buffering the whole response; other bodies are stored as a
  `<body not recorded: content/type>` placeholder. Recording errors are logged, never thrown into the call. The cap also
  keeps rows under the Android CursorWindow limit, which made the monitoring list empty after one multi-MB response.

## 2026-10-16

```
Migration Core 1.0.0
Migration Datastore 1.0.0
bom 4.17.0
```

- New `migration-core` module (KMP: JVM, iOS, macOS, Linux, Windows): a versioned, step-by-step app data migration
  engine. `LBMigrationRunner` runs the `LBMigration` steps from the version held by an `LBMigrationVersionStore` up to
  `lastVersion`, saves the version after each step, stops at the first failing step and returns an `LBResult`. A step
  gap fails with `LBMissingMigrationException`.
- New `migration-datastore` module (KMP: JVM, iOS, macOS, Linux): `DataStoreMigrationVersionStore`, an
  `LBMigrationVersionStore` backed by a `DataStore<Preferences>` the app provides.
- bom: adds `migration-core` and `migration-datastore`.

## 2026-10-15

```
Lbcpresenter 2.1.0
LbcpresenterHilt 2.1.0
LbcpresenterKoin 2.1.0
LbcpresenterHiltKsp 2.1.0
LbcpresenterKsp 2.1.0
LbcpresenterKoinKsp 2.1.0
Synchronization Core 2.1.0
Synchronization Events 2.1.0
Synchronization Core-Datastore 2.1.0
Synchronization Core-Room 2.1.0
Synchronization Parse-Room 2.1.0
Synchronization Remote 2.1.0
bom 4.16.0
```

Stable release of 2.1.0-rc01 / 2.1.0-rc02 (presenter), 2.1.0-alpha04 (synchronization) and 4.16.0-alpha04 (bom), with no
change since. Recap since the previous stable releases (details in the pre-release entries below):

**Presenter (since 2.0.0)**

- First stable `lbcpresenter-ksp` and `lbcpresenter-koin-ksp` (previously 2.0.0-rc04), `lbcpresenter-hilt` and
  `lbcpresenter-hilt-ksp`
- **break:** `lbcpresenter` no longer depends on `lbccore` / `lbcimage`: add them explicitly if your screens used them transitively
- New `lbcpresenter-hilt`: Hilt flavour of `PresentScreen` (`hiltViewModel()`, explicit `ViewModelStoreOwner` + factory +
  `CreationExtras`, and `@HiltViewModel(assistedFactory = …)` overloads). Every overload renders nothing once the
  `LocalLifecycleOwner` is destroyed, avoiding the NavHost `IllegalStateException`
- New `lbcpresenter-hilt-ksp`: generated reducer factories get an `@Inject` constructor, so a Hilt project only needs
  `ksp(lbcpresenter-hilt-ksp)`. Constructor qualifiers are propagated (`@Named` keeps its `jakarta`/`javax` flavour)
- `lbcpresenter-ksp`: factory generation ownership resolved through `FactoryOwningProcessorProvider` (KSP service registrations),
  with a compile error instead of duplicate or missing factories; `GeneratedFactoryDecorator.constructorAnnotations` exposed
- `lbcpresenter-hilt` / `lbcpresenter-koin` expose the view model libraries the inline `PresentScreen` calls as `api`

**Synchronization (since 2.0.0)**

- **break:** `LBSyncManager.synchronize()` and `LBSyncGroup.syncManagers()` are `internal`: every sync goes through
  `LBSyncOperator` (`sync(manager)`, `sync(group)`, `syncGroup(name)`, `sync<T>()`), which serializes requests. See
  [MIGRATION-SYNCHRONIZATION-2.1.0.MD](common/synchronization/MIGRATION-SYNCHRONIZATION-2.1.0.MD)
- **break:** a cancelled sync caller returns only once the targeted runs have ended (the operator lock is held until then)
- Added `syncOrJoin(group)` / `syncOrJoin(manager)` / `syncOrJoin<T>()` to coalesce bursts of requests, and `withSyncLock(block)`
  to run work (e.g. logout cleanup) between syncs
- A sync request from an engine callback (`@SyncEngineCallback`) fails with `LBSyncReentrantCallException` instead of
  deadlocking, and the `SyncOperatorReentrantCall` lint rule (shipped with the Datastore and Room backends) reports it at build time
- `LBSyncGroup` `executionMode` (`Parallel` / `Sequential`), `LBSyncManager.uploadBeforeDownload()`, `FetchPage.maxUpdatedAt`
- Sync requests mark their managers `PendingSync` while queued; new `isActive()` / `statusByKey(groupNames)` /
  `isSyncing(groupNames)` / `lastSuccessfulSyncDate()` observers
- New module `synchronization-remote` (JVM + iOS): backend-agnostic remote pull and two-way sync managers
- `synchronization-core-datastore` has a JVM target
- **Fixed:** cold-start `AppForeground` re-synchronizing every group regardless of its delay; LiveQuery bursts running one full
  sync per event; combined status flows completing on an empty registry

**bom (since 4.15.0)**

- Pins the `studio.lunabee.synchronization` artifacts, so a project can drop its per-artifact synchronization versions
- Also pins `synchronization-core-datastore-jvm`, published since the module gained its JVM target

## 2026-10-06

```
Synchronization Core 2.1.0-alpha04
Synchronization Events 2.1.0-alpha04
Synchronization Core-Datastore 2.1.0-alpha04
Synchronization Core-Room 2.1.0-alpha04
Synchronization Parse-Room 2.1.0-alpha04
Synchronization Remote 2.1.0-alpha04
bom 4.16.0-alpha04
```

- Added `LBSyncOperator.syncOrJoin(manager)` and `syncOrJoin<T>()`: synchronizes one manager, or joins the
  `syncOrJoin` request of that manager still waiting for the lock, so a burst of requests costs at most one run behind
  the one in progress.
- **break:** `syncOrJoin(group)` no longer joins a run that has started: a request arriving during the run queues one
  follow-up that the rest of the burst joins, so a change made before the call is always read by the run the caller
  awaits.
- **Fixed:** the default `LBParseRoomSyncManager.onLiveQueryCreateOrUpdate` goes through `syncOrJoin(manager)`: since
  2.1.0-alpha01 a burst of LiveQuery events (the echo of an upload) ran one full sync per event.
- The `SyncOperatorReentrantCall` lint rule also reports `syncOrJoin` and `withSyncLock` calls from an engine callback.

## 2026-09-25

```
Synchronization Core 2.1.0-alpha03
Synchronization Events 2.1.0-alpha03
Synchronization Core-Datastore 2.1.0-alpha03
Synchronization Core-Room 2.1.0-alpha03
Synchronization Parse-Room 2.1.0-alpha03
Synchronization Remote 2.1.0-alpha03
bom 4.16.0-alpha03
```

- Added `FetchPage.maxUpdatedAt`: a page-level `updatedAt` folded into the incremental cursor together with the
  per-object dates, for pages holding records left out of `objects` that must still move the cursor.
- Added `LBSyncManager.uploadBeforeDownload()`: `true` runs upload → download, so an upload failure fails the run
  before anything is downloaded. Defaults to `false` (download → upload → re-download, unchanged).
- Added `LBSyncOperator.syncOrJoin(group)`: synchronizes a group, or joins the `syncOrJoin` request already in flight
  for that group and receives its result, instead of queueing another run. When the caller that started the request
  is cancelled, one of its joiners runs the group itself.
- Added `LBSyncOperator.withSyncLock(block)`: runs a block under the operator sync lock, after the sync in progress
  and before any sync requested meanwhile (e.g. to clear the synchronized data at logout). A sync requested from
  inside the block fails with `LBSyncReentrantCallException` instead of deadlocking.
- **break:** a sync caller cancelled mid-run no longer releases the operator lock while its detached pipeline keeps
  running: the lock is held, `NonCancellable`, until the targeted managers' runs have ended, so a `withSyncLock` block
  never overlaps them. A cancelled `syncAllManagers()`, `sync(group)` or `sync(manager)` caller therefore returns only
  once the targeted runs have ended: `withTimeout { LBSyncOperator.sync(…) }` or a cancelled scope no longer returns
  at the deadline.
- **Fixed:** a sync request or `withSyncLock` made from an `LBSyncGroup.isEnabled` gate fails with
  `LBSyncReentrantCallException` instead of deadlocking the operator.
- `synchronization-core-datastore` now has a JVM target: JVM consumers build `DataStoreSyncTimestampLocalDataSource`
  over their own `DataStore<Preferences>`.
- New module `synchronization-remote` (JVM + iOS): backend-agnostic, final `LBRemotePullSyncManager` and
  `LBRemoteSyncManager` over a remote data source (keyset-paged pull since a cursor, `fetchPage(cursor, updatedAfter)`
  → `LBRemotePage` with its `nextCursor`; find by id then create or update) and a local data source (whole-download
  write, conditional mark-pushed), with no Ktor, Parse or Room dependency.

## 2026-09-24

```
LbcpresenterHilt 2.1.0-rc02
```

- **Fixed:** every `PresentScreen` overload renders nothing once the composition's `LocalLifecycleOwner` is destroyed. A
  navigation-compose `NavHost` can still recompose a `NavBackStackEntry` that has just been destroyed while it leaves the
  composition, and resolving the presenter then threw `IllegalStateException: You cannot access the NavBackStackEntry's
  ViewModels after the NavBackStackEntry is destroyed.`
- `lbcpresenter-hilt` now exposes `lifecycle-runtime-compose` as an `api` dependency, since the inlined `PresentScreen`
  reads `LocalLifecycleOwner` in the consumer's code

## 2026-09-21

```
Synchronization Core 2.1.0-alpha02
Synchronization Events 2.1.0-alpha02
Synchronization Core-Datastore 2.1.0-alpha02
Synchronization Core-Room 2.1.0-alpha02
Synchronization Parse-Room 2.1.0-alpha02
bom 4.16.0-alpha02
```

- Added `LBSyncProcessStatus.isActive()`: `PendingSync` on top of what `isProcessing()` covers, i.e. a run
  queued behind the one the operator is currently running.
- **Changed:** every `LBSyncOperator` sync request (`syncAllManagers`, `sync(group)`, `sync(manager)`,
  `syncGroup(name)`) now marks its target managers `PendingSync` before queueing on the operator lock,
  as the event-triggered path already did. A consumer observing statuses therefore sees
  "Waiting for synchronization" during the queueing window instead of the previous terminal status. A
  manager the run in progress is already processing keeps its status, and a cancelled caller (a
  `withTimeout`, a cancelled scope) restores the status it published instead of leaving the manager
  pending forever.
- **Fixed:** the per-event refresh debounce (`LBSyncRefreshEvent.minimumDelay`) reads the persisted sync
  cursor instead of the status-derived date. That date fell back to epoch 0 until
  `LBSyncOperator.loadAllStatuses()` had run, so on every cold start the first `AppForeground` event
  re-synchronized every group regardless of its configured delay. The internal
  `LBSyncGroup.lastSuccessfulSync` is gone, replaced by `LBSyncGroup.lastSuccessfulSyncDate()`.
- Added `LBSyncGroup.isActive()` and `LBSyncOperator.isActive()`, the `isActive()` counterparts of
  `isSyncing()`. Await those to cover a sync request from the moment it is enqueued, since the operator
  serializes requests and a queued group only leaves `PendingSync` when its turn comes.
- Added `LBSyncOperator.statusByKey(groupNames)`, `LBSyncOperator.isSyncing(groupNames)` and
  `LBSyncOperator.isActive(groupNames)`, which observe the groups registered under the given names
  instead of the whole registry. Duplicate members are observed once; an unresolved name is logged and
  skipped.
- **Fixed:** the combined status flows of `LBSyncGroup` / `LBSyncOperator` no longer complete when the
  registry snapshot is empty — they emit `emptyMap()` (`false` for the derived flows) once and then
  suspend, so a `first { … }` on an empty registry waits instead of throwing `NoSuchElementException`.
- Added `LBSyncGroup.lastSuccessfulSyncDate()`: the oldest member date read from the store and coerced to
  now, or `null` when the group is empty or a member has never synchronized successfully.

## 2026-09-16

```
Lbcpresenter 2.1.0-rc01
LbcpresenterHilt 2.1.0-rc01
LbcpresenterKoin 2.1.0-rc01
LbcpresenterHiltKsp 2.1.0-rc01
LbcpresenterKsp 2.1.0-rc01
LbcpresenterKoinKsp 2.1.0-rc01
```

- Add `lbcpresenter-hilt` with the Hilt flavour of `PresentScreen`, resolving the presenter through `hiltViewModel()`, plus an
  overload taking an explicit `ViewModelStoreOwner` and `ViewModelProvider.Factory` for hosts that are not a Hilt view model
  store owner, such as an input method service, and an overload taking a `@HiltViewModel(assistedFactory = …)` creation callback for
  presenters needing a runtime value only the composition has
- Add `lbcpresenter-hilt-ksp`, generating reducer factories with a `@javax.inject.Inject` primary constructor so Hilt binds them without
  any hand-written module. Qualifiers declared on injected reducer constructor parameters are propagated onto the generated factory, and
  `@FactoryArg` parameters keep living in the generated `FactoryArgs` data class
- **break:** `lbcpresenter` no longer depends on `lbccore` / `lbcimage`: neither was used by the presenter runtime, and shipping them
  forced every consumer to resolve the `studio.lunabee.compose:core` coordinates (duplicate classes for projects still on
  `studio.lunabee.compose:lbccore`). Add the dependency explicitly if your screens needed it transitively
- `lbcpresenter-ksp` now exposes `GeneratedFactoryDecorator.constructorAnnotations` and stands down from factory generation when
  `lbcpresenter-hilt-ksp` is on the KSP classpath, so a Hilt project only needs `ksp(lbcpresenter-hilt-ksp)` with no extra KSP option
- `lbcpresenter-ksp` now exposes `FactoryOwningProcessorProvider`, the contract a DI specific processor provider implements to take
  factory generation over. Ownership is resolved once through the KSP service registrations instead of a hard-coded class name, and
  every processor of the compilation generates the factories only when it owns them. `lbcpresenter-hilt-ksp` warns when another DI
  processor is on the KSP classpath (its factories then carry `@Inject` only) or when `studio.lunabee.presenter.annotateFactory` is
  disabled (its factories then carry no `@Inject` constructor at all)
- `lbcpresenter-ksp` fails the compilation, instead of generating a factory twice or none, when two DI specific processors take factory
  generation over for the same configuration, when the KSP services of the processor classpath cannot be read, or when
  `studio.lunabee.presenter.annotateFactory` is set to a value which is neither `true` nor `false`
- `@Named` qualifiers propagated onto a generated factory keep the `jakarta.inject` flavour when the reducer declared it, instead of
  always falling back to `javax.inject.Named`
- `lbcpresenter-hilt` and `lbcpresenter-koin` expose `hilt-lifecycle-viewmodel-compose` + `lifecycle-viewmodel-compose` /
  `koin-compose-viewmodel` as `api`: all of them are called from the inline `PresentScreen`, so a consumer could not compile it without
  declaring them again
- The `lbcpresenter-hilt` `PresentScreen` overload taking a `ViewModelStoreOwner` also takes the `CreationExtras` the presenter is built
  with, so a presenter reading its route arguments from a `SavedStateHandle` works on a host with no default extras

## 2026-09-08

```
Synchronization Core 2.1.0-alpha01
Synchronization Events 2.1.0-alpha01
Synchronization Core-Datastore 2.1.0-alpha01
Synchronization Core-Room 2.1.0-alpha01
Synchronization Parse-Room 2.1.0-alpha01
bom 4.16.0-alpha01
```

- **break:** `LBSyncManager.synchronize()` and `LBSyncGroup.syncManagers()` are now `internal`. Every sync
  request goes through `LBSyncOperator`, which is therefore the only place ordering is decided. Replace
  `myManager.synchronize()` with `LBSyncOperator.sync(manager = myManager)` and `myGroup.syncManagers()`
  with `LBSyncOperator.sync(group = myGroup)`.
- Added `LBSyncOperator.sync(manager)`, `LBSyncOperator.sync(group)`, `LBSyncOperator.syncGroup(name)` and the reified
  `LBSyncOperator.sync<MyManager>()`, which synchronizes the first registered manager of that type. The two lookup variants return a
  `Failure` carrying an `IllegalArgumentException` when nothing matches, instead of silently skipping the sync.
- Sync requests are now serialized by the operator: a manager or group synchronized on its own waits for
  the run already in progress instead of overlapping it, so group registration order also holds for
  direct requests. The automatic retry of a failed run stays detached (set `retryTempo = null` on a
  manager whose retry must not run out of order).
- Calling an `LBSyncOperator` sync API from inside a manager's own SPI (`fetchRequest`,
  `pushObjectsToServer`, …) no longer deadlocks the operator: the request is refused with a `Failure`
  carrying the new `LBSyncReentrantCallException`, and the run in progress is left alone. A request
  launched on a scope of your own from a callback is unaffected and still queues normally.
- Added the `@SyncEngineCallback` marker annotation on every SPI member the pipeline calls while holding
  the lock (`fetchRequest`, `updateData`, `updatedAt`, `objectToBeUploaded`, `pushObjectsToServer`,
  `queryPageSize`, `supportIncrementalSync`, `supportChangeNotificationFromServer`, `hasNextPage`, and the
  `parse-room` hooks `createObjectFrom`, `push`, `parseQuery`, `tableParseName`, `update`). Members reached
  outside a run — `startServerNotificationListener`, `hasSomethingToUpload`, the LiveQuery hooks — are
  deliberately left unmarked, since a sync request from there is legitimate.
- `LBSyncGroup` takes an `executionMode` (`LBSyncExecutionMode.Parallel` by default, so existing groups
  are unchanged): `Sequential` runs the group's managers one at a time, in `syncManagers` order, for a
  group whose managers must not hit the server concurrently. The `isEnabled` gate, the "every manager
  attempts" rule and the failure aggregation are identical in both modes — only the concurrency changes.
  A real dependency between managers still belongs in two groups, which the operator runs in
  registration order.
- New Android Lint rule `SyncOperatorReentrantCall` (severity error) reports a sync request written inside
  a `@SyncEngineCallback` member, so the deadlock is diagnosed at compile time instead of at runtime. It
  ships inside `synchronization-core-datastore` and `synchronization-core-room` (`lintPublish`), so an
  Android consumer of either storage backend gets it without wiring anything. A request handed to
  `launch`/`async` is not reported (that is the documented fire-and-forget escape), and neither is one
  hidden behind a helper function — the runtime refusal covers what static analysis cannot see.
- Enqueueing a sync request pre-empts the pending automatic retry of the managers it targets immediately,
  before it waits for its turn: `SyncRunner`'s pre-emption only applies once a request reaches `run()`, so
  without this a retry could fire in front of a request already queued behind the operator. Added
  `SyncRunner.cancelPendingRetry()`, which cancels a parked retry without touching the in-flight run.
- `LBParseRoomSyncManager` LiveQuery notifications now trigger their sync through `LBSyncOperator`.
- Add [MIGRATION-SYNCHRONIZATION-2.1.0.MD](common/synchronization/MIGRATION-SYNCHRONIZATION-2.1.0.MD) to help client projects move their
  sync call sites onto the operator.
- Bump `bom` to 4.16.0-alpha01: it now pins the five `studio.lunabee.synchronization` artifacts, so a project can drop its per-artifact
  synchronization versions.

## 2026-08-31

```
Lbcpresenter 2.0.0
LbcpresenterAnnotations 2.0.0
LbcpresenterKoin 2.0.0
```

- Introduce presenter v2 generated reducer factories with the new `lbcpresenter-annotations` and `lbcpresenter-ksp` modules, plus optional
  generated Koin reducer modules
- **break:** Replace `LBSinglePresenter.initReducer()` with `createReducer(context)` and add `LBFactorySinglePresenter` for reducer
  factories injected by DI
- Add [MIGRATION_V2.MD](compose/presenter/MIGRATION_V2.MD) to help client projects migrate and keep generated factories and Koin bindings
  aligned with reducer visibility, qualifiers, and multiplatform / incremental KSP builds

_Changes from presenter 2.0.0-rc01_

- `LBPresenter` now rejects navigation requests coming from a screen that already navigated and is no longer resumed, and
  requests emitted while another navigation is still pending. This blocks the duplicated navigations caused by button flooding
  (double tap or several clickable elements triggering navigation within the same frame).

## 2026-08-24

```
LbcImage 1.9.2
```

- Fixed `LbcImage` rendering nothing for `LbcImageSpec.ImageDrawable` in Compose previews: Coil skips
  its request in inspection mode, so the drawable is now passed as the request placeholder there.
- Fixed `LbcImageSpec.ImageDrawable.uiMode` overriding the whole `Configuration.uiMode` field: the device ui mode type
  (car, television, watch…) is now preserved and only the masks set by the caller are overridden.

## 2026-08-20

```
Synchronization Core 2.0.0-rc03
Synchronization Events 2.0.0-rc03
Synchronization Core-Datastore 2.0.0-rc03
Synchronization Core-Room 2.0.0-rc03
Synchronization Parse-Room 2.0.0-rc03
```

- Fixed a race in `SyncRunner` where a run whose block completed without suspending — or whose body was
  dispatched eagerly by a multi-threaded dispatcher — could observe its own `lateinit` run handle before
  it was assigned, throwing `UninitializedPropertyAccessException` out of the runner's scope and leaving
  `run(...)` awaiters hanging. The run coroutine is now started lazily, after the handle is published.
- Bumped the modules depending on `synchronization-core` so consumers pinning every synchronization
  artifact to a single version can resolve the fix.

## 2026-07-28

```
Synchronization Core 2.0.0-rc02
Synchronization Events 2.0.0-rc02
Synchronization Core-Datastore 2.0.0-rc02
Synchronization Core-Room 2.0.0-rc02
Synchronization Parse-Room 2.0.0-rc02
```

- Made `synchronization-core` platform-neutral: removed its Android target, moved the synchronization
  engine and operator APIs to `commonMain`, added a JVM publication, and migrated its tests to
  `commonTest`.
- Added `synchronization-events`, a KMP module containing the platform lifecycle and connectivity
  integrations previously shipped by `synchronization-core`.
- Added Android foreground and network listeners backed by `ProcessLifecycleOwner` and
  `ConnectivityManager`; the `ACCESS_NETWORK_STATE` manifest declaration now belongs to
  `synchronization-events`.
- Added iOS foreground and network listeners backed by `NSNotificationCenter` and Network.framework's
  path monitor.
- Added the platform-neutral `LBSyncEventListener` API and
  `LBSyncOperator.registerEventListeners(...)`, replacing the Android-only
  `initAppLifecycleListener()` and `initNetworkListener(Context)` entry points.
- Updated `synchronization-parse-room` to use the connectivity implementation from
  `synchronization-events` when waiting for Parse LiveQuery reconnection.

## 2026-07-17

```
Synchronization Core 2.0.0-rc01
Synchronization Core-Datastore 2.0.0-rc01
Synchronization Core-Room 2.0.0-rc01
Synchronization Parse-Room 2.0.0-rc01
```

First release candidate for the synchronization 2.0.0 line

- Moved the sync modules out of `Libraries_Android` into `LBAndroid`, repackaged under
  `studio.lunabee.synchronization` and aligned to the repository conventions.
- Rewrote the async engine on Kotlin coroutines/Flow: one `suspend` entry point per level returning
  `LBResult<Unit>`, status exposed as `StateFlow`, single-flight collapse-and-join + auto-retry extracted
  into the `SyncRunner` deep module. The Facebook Bolts `Task`, `GlobalScope` and the callback/observer
  surface are gone.
- Made cursor storage framework-agnostic: `SyncTimestampLocalDataSource` interface installed once at startup
  via `LBSyncStorage.install(...)`. Split the module into `synchronization-core` + pluggable backends
  `synchronization-core-datastore` (legacy on-disk cursor) and `synchronization-core-room` (standalone Room DB).
- Strongly-typed API: cursor keys use the `SyncKey` value class, dates use `kotlin.time.Instant` and the retry
  tempo `kotlin.time.Duration?`, replacing epoch-millis `Long` / `java.util.Date`.
- Added `synchronization-parse-room`: a generic Parse↔Room sync layer built on `synchronization-core`.
- Raised the sync modules to `minSdk 24` and shipped `ACCESS_NETWORK_STATE` in the `synchronization-core` manifest.
- Incremental paging checkpoints only the *closed* cursor prefix mid-paging (the highest `updatedAt`
  strictly below the running max) and persists the running max only on terminal success, so a mid-paging
  failure cannot skip records sharing the max timestamp under the strict `>` resume filter.
- The local "last successful sync" date is stamped only on terminal download success (not on per-page
  checkpoints), so a partial or failed download is never reported as `SyncSuccessfully`.
- Added the terminal status `LBSyncProcessStatus.Cancelled`, surfaced by `cancelAllRequests()` and by any
  pipeline cancellation (including an external scope cancellation); `isProcessing()` / `isSyncing()` are
  `false` after a cancel instead of staying stuck on a mid-pipeline step.
- Failures raised while gathering the upload batch (`objectToBeUploaded()`) now map to
  `UploadFinishWithError`, matching `pushObjectsToServer()` failures.

## 2026-07-17

```
Synchronization Core 2.0.0-beta04
Synchronization Core-Datastore 2.0.0-beta04
Synchronization Core-Room 2.0.0-beta04
Synchronization Parse-Room 2.0.0-beta04
```

- Make `parseQuery()` suspend so caller can compute the query using asynchronous data

## 2026-07-15

```
Synchronization Core 2.0.0-beta03
Synchronization Core-Datastore 2.0.0-beta03
Synchronization Core-Room 2.0.0-beta03
Synchronization Parse-Room 2.0.0-beta03
```

- The synchronization modules now declare `minSdk 24` (the connectivity engine relies on API 24
  `registerDefaultNetworkCallback`); the rest of the repository stays at `minSdk 23`.
- `synchronization-core` now declares the `ACCESS_NETWORK_STATE` permission in its manifest, so consumer
  apps no longer have to add it themselves.
- Backend factories (`dataStoreSyncTimestampLocalDataSource()`, `roomSyncTimestampLocalDataSource()`) now return a
  process-wide single instance — safe to call repeatedly. The Room factories' `dispatcher` parameter
  defaults to Room's own query context instead of `Dispatchers.IO`.
- Renamed module `synchronization` to `synchronization-core`.
- Made cursor storage framework-agnostic: `SyncTimestampLocalDataSource` is now an interface in `synchronization-core`;
  install a backend once at startup via `LBSyncStorage.install(...)`.
- Strongly-typed store API: cursor keys use the `SyncKey` value class (`LBSyncManager.syncKey: SyncKey`,
  `statusByKey()` keyed by `SyncKey`) and dates use `kotlin.time.Instant` instead of epoch-millis `Long`.
- Extracted the DataStore implementation into the new `synchronization-core-datastore` module
  (`Context.dataStoreSyncTimestampLocalDataSource()`).
- Added a Room implementation in the new `synchronization-core-room` module (`Context.roomSyncTimestampLocalDataSource()`).
- Breaking: removed the `Context` constructor from `LBSyncManager` (use the no-arg constructor after installing a
  backend); `LBSyncOperator.resetAllTimestamps()` no longer takes a `Context`.
- `synchronization-parse-room`: retargeted onto `synchronization-core`; its `LBRoomSyncManager` /
  `LBParseRoomSyncManager` constructors no longer take a `Context`.

## 2026-07-09

```
test-core 4.9.0
test-room 1.0.0
bom 4.15.0
```

- **break:** Rename the `test` module to `test-core` (moved to `common/test/test-core`); the Maven coordinate changes from
  `studio.lunabee.test:test` to `studio.lunabee.test:test-core`.
- Add `test-room` module: `GlobalRoomMigrationTestHelper` to test Room database migrations. It runs the empty-DB
  first-to-last-version migration and, for every start version, a filled-DB migration that auto-inserts a sample row into every
  table (introspecting columns via `PRAGMA table_info` and skipping columns that are nullable or have a default).
- Bump `bom` to 4.15.0: it now pins `test-core` and `test-room` in place of the removed `test` module.

## 2026-07-06

```
Synchronization 2.0.0-beta02
Synchronization Parse-Room 2.0.0-beta02
```

- Fix `LBSyncManager`: on a successful download the server `updatedAt` cursor is now persisted on terminal
  success for **every** manager, not only when `supportIncrementalSync()` is enabled. This restores the legacy
  `lbsynchronization` behaviour, where `supportIncrementalSync()` gates only per-page checkpointing (so a
  mid-paging failure can resume), not whether the following run filters by the cursor. Without the fix a
  non-incremental manager re-downloaded its full data set on every sync instead of only the records changed
  since the last run.

## 2026-07-03

```
Lbloading 4.10.1
bom 4.14.1
```

- Add a `modifier` parameter to `DefaultBlockingContent` so callers can customize the blocking view.

## 2026-06-26

```
Lbextensions 4.11.0
bom 4.14.0
```

- Add `enumValueOfOrElse` to the `extension` module: resolves an enum entry by name and returns a caller-provided
  `fallback` instead of `null` when the name is missing or unknown.

## 2026-06-16

```
LbcImage 1.9.1
```

Load `LbcImageSpec.ImageDrawable` through Coil so the drawable is downsampled to the layout size instead of decoding
the full bitmap into memory, fixing high memory usage on heavy drawables.

## 2026-06-12

```
Synchronization 2.0.0-beta01
```

Move the `synchronization` module from the `Libraries_Android` repository into `LBAndroid`. The package is renamed from
`com.lunabee.lbsynchronization` to `studio.lunabee.synchronization`, and subpackages are aligned to the repository
convention (`lbConnectivityManager` → `connectivity`, `lbSyncManager` → `syncmanager`, `lbLifeCycle` → `lifecycle`).

The deprecated `LBApplication` and the local deprecated `LBLifecycleListener` are removed; use
`studio.lunabee.core.lifecycle.LBLifecycleApplication` and `studio.lunabee.core.lifecycle.LBLifecycleListener` instead.

Sync-cursor persistence is now backed by AndroidX DataStore Preferences through a new multiplatform
`commonMain` store, `SyncTimestampLocalDataSource`, instead of SharedPreferences. The timestamp read/reset API is now
`suspend`: `LBSyncManager.lastSuccessfulSyncDate()`, `LBSyncManager.resetTimeStamp()`,
`LBSyncOperator.resetAllTimestamps()` and `LBSyncGroup.resetAllTimestamps()`. The status is no longer seeded in the
manager constructor; seed it via the new `suspend LBSyncManager.load()` (or `LBSyncOperator.loadAllStatuses()` to seed
every managed manager at once). A new per-manager `open val syncKey` replaces the class-name-derived preference keys —
its default preserves the legacy scheme, and overriding it makes a manager rename-safe. SharedPreferences (and the old
default-prefs migration) are removed, so an app upgrading from the `Libraries_Android` `lb-synchronization` will re-sync
once.

The async engine is rewritten on Kotlin coroutines/Flow — the Facebook Bolts `Task` dependency, `GlobalScope`, and the
callback/observer surface are all gone (`LBSyncToken`, `LBSyncChangeStatusClosure`, the `Task<Boolean>`/callback
`synchronize` overloads, `synchronizeWait`, and `LBSyncManagerFetchCompletion` are deleted):

- One suspend entry point per level returning `LBResult<Unit>`: `LBSyncManager.synchronize()`,
  `LBSyncGroup.syncManagers()` (now actually suspends instead of blocking a thread), `LBSyncOperator.syncAllManagers()`.
- Status is exposed as `LBSyncManager.status: StateFlow<LBSyncProcessStatus>` (`currentSyncStatus` stays as a read-only
  alias); `LBSyncGroup` and `LBSyncOperator` add a combined `statusByKey(): Flow<Map<String, LBSyncProcessStatus>>` and
  `isSyncing(): Flow<Boolean>`.
- The subclass SPI becomes suspend and throw-based: `fetchRequest(...)` returns a `FetchPage`, `pushObjectsToServer(...)`,
  `startServerNotificationListener()`/`stopServerNotificationListener()` return `Boolean`.
- `java.util.Date` is replaced by `kotlin.time.Instant` across statuses, SPI parameters and refresh events; the retry
  tempo becomes `kotlin.time.Duration?` (`retryTempo`, default 30 s) instead of `retryTempoInMs`.
- Concurrent `synchronize()` calls now collapse into a single follow-up run whose real result every caller receives
  (single-flight logic extracted into a new `SyncRunner` deep module in `commonMain`), and the group gate collapses into a
  single `var isEnabled: suspend () -> Boolean`.
- Failure aggregation is fixed: a multi-failure group/operator run surfaces every underlying error through the new
  `LBSyncAggregateException` — `LBSyncOperator.syncAllManagers()` no longer silently drops all but the last group's error.
- `kotlin-reflect` is dropped from the module (only stdlib `KClass`/`::class` are used).

```
SynchronizationParseRoom 2.0.0-beta01
```

Add the `synchronization-parse-room` module: a generic Parse↔Room synchronization framework built on
top of `:synchronization`. KMP `androidLibrary` (`commonMain` persistence contract +
`androidMain` Parse-backed managers), package `studio.lunabee.synchronization.{roomsyncmanager,parseroomsyncmanager}`,
android namespace `studio.lunabee.synchronization.parseroom`. Parse SDK / ParseLiveQuery are resolved
from JitPack (repository added to `settings.gradle.kts`).

The Parse-backed managers are adapted to the coroutines rewrite of `:synchronization`: the subclass surface
(`LBRoomSyncManager.push(obj)`, `LBParseRoomSyncManager.fetchRequest`/`push`/listeners) becomes suspend and throw-based,
and `updatedAt` returns `kotlin.time.Instant?`. The Parse query call sites use the Parse community coroutines extension
artifact (`com.github.parse-community.Parse-SDK-Android:coroutines`) instead of callback/blocking calls, and the explicit
`com.parse.bolts:bolts-tasks` dependency is removed from the build script and the version catalog — Bolts now survives
only transitively inside the Parse SDK. LiveQuery subscription, reconnect and the synchronize-on-create/update trigger are
behaviorally unchanged.

## 2026-06-12

```
LbcpresenterKsp 2.0.0-rc04
LbcpresenterKoinKsp 2.0.0-rc04
```

- Forward `@org.koin.core.annotation.Provided` from a `@GenerateReducerFactory` reducer constructor parameter onto the
  generated reducer factory constructor parameter. Previously only Koin qualifiers (`@Named` / custom `@Qualifier`) were
  propagated, so a `@Provided` reducer dependency was silently dropped and the `@Factory`-annotated generated factory still
  required it in the compile-verified Koin graph. Reducer dependencies provided outside the module's compile-safety scope
  (DSL definitions, cross-module types) can now be marked `@Provided` instead of having to be annotated.

## 2026-0610

```
LbcNavigation 1.1.0
```

Add a `Root` option to the `popupTo` to argument allowing to clear the backstack up until the first destination.

Expose `transitionSpec`, `popTransitionSpec` and `predictivePopTransitionSpec` parameters on `LbcNavHost` so callers can
override the navigation animations, keeping the existing ones as defaults.

## 2026-06-05

```
LbcpresenterKsp 2.0.0-rc03
LbcpresenterKoinKsp 2.0.0-rc03
```

- Add optional `studio.lunabee.presenter.annotateFactory` KSP option to annotate generated reducer factories with
  `org.koin.core.annotation.Factory` so they can be picked up by a Koin `@ComponentScan`
- **break:** Split Koin generation out of `lbcpresenter-ksp` into the new `lbcpresenter-koin-ksp` module. `lbcpresenter-ksp` now only
  generates Koin-free reducer factories; Koin projects must apply `ksp(lbcpresenter-koin-ksp)` instead (it pulls `lbcpresenter-ksp`
  transitively) to keep the `generatedReducerFactoryModule` generation driven by the unchanged
  `studio.lunabee.presenter.generateKoinModule` / `studio.lunabee.presenter.koinModulePackage` KSP options

## 2026-05-13

```
core 4.11.0
logger-kermit 4.10.0
Lbextensions 4.10.0
Lbktor 4.10.0
Lbloading 4.10.0
```

- Add Kotlin/Native desktop targets (`macosArm64`, `linuxX64`, `mingwX64`) to `core`, `logger-kermit`, `extension`, `ktor`, and `loading` so
  they can be consumed from native CLI binaries.
- Add `demo-cli` module: a minimal Kotlin/Native CLI chronometer that demonstrates `LBFlowResult` + coroutines on native targets, with
  optional `--verbose` Kermit logging.

## 2026-04-17

```
LbcpresenterKsp 2.0.0-rc02
```

- Add debug logs to `ReducerFactoryProcessor`

## 2026-04-16

```
core 4.10.0
monitoring 4.9.1
```

- Add `firstFailure` extension on `LBResult` collection to extract the first failure
- Fix `monitoring-ui` missing dependency to lifecycle lib

## 2026-03-31

```
LbcNavigation 1.0.0
```

- Introduce LbcNavigation using Nav3.

## 2026-03-31

```
Lbcpresenter 2.0.0-rc01
LbcpresenterAnnotations 2.0.0-rc01
LbcpresenterKoin 2.0.0-rc01
LbcpresenterKsp 2.0.0-rc01
```

- Introduce presenter v2 generated reducer factories with the new `lbcpresenter-annotations` and `lbcpresenter-ksp` modules, plus optional
  generated Koin reducer modules
- **break:** Replace `LBSinglePresenter.initReducer()` with `createReducer(context)` and add `LBFactorySinglePresenter` for reducer
  factories injected by DI
- Add [MIGRATION_V2.MD](compose/presenter/MIGRATION_V2.MD) to help client projects migrate and keep generated factories and Koin bindings
  aligned with reducer visibility, qualifiers, and multiplatform / incremental KSP builds

## 2026-03-27

```
LbcpresenterKsp 2.0.0-beta04
```

- Fix incremental KSP reruns dropping the generated reducer Koin module after unrelated source changes by treating the
  shared module as a full-source aggregating output

## 2026-03-26

```
Lbcuifield 2.0.1
LbcpresenterKsp 2.0.0-beta02
LbcpresenterKsp 2.0.0-beta03
```

- Fix `CountryCodeFieldData` `fullNumber` function using raw `TextFieldValue` in string phone number result
- Fix generated presenter reducer Koin module duplication on multiplatform builds by skipping common metadata compilation output and letting
  platform compilations aggregate all factories into a single module
- Generate the presenter reducer Koin module in the Gradle module root package instead of the common package of annotated reducers
- Add optional `studio.lunabee.presenter.koinModulePackage` KSP option to pin the generated reducer Koin module package and warn when the
  processor has to fall back to source-package inference
- Fix incremental KSP regeneration of the presenter reducer Koin module so new presenters update the existing root module instead of
  generating a second module in the presenter package
- Make generated reducer factory `create` overloads return the concrete reducer class instead of the generic `LBSingleReducer` type

- Match generated reducer factory visibility to the stricter reducer and constructor visibility so generated APIs do not expose hidden
  constructors
- Preserve constructor qualifier metadata in generated reducer Koin modules, including typed `@Named` qualifiers, so qualified dependencies
  resolve with the expected binding
- Defer generated reducer Koin module aggregation to the final KSP round so factories discovered from later generated sources are included

## 2026-03-25

```
Lbcpresenter 2.0.0-beta01
LbcpresenterAnnotations 2.0.0-beta01
LbcpresenterKoin 2.0.0-beta01
LbcpresenterKsp 2.0.0-beta01
```

- Use [MIGRATION_V2.MD](compose/presenter/MIGRATION_V2.MD) to let AI migrate client project
- Add new `lbcpresenter-annotations` module to share reducer factory annotations between runtime and KSP processor
- Add new `lbcpresenter-ksp` module to with KSP processor for presenter
    - Add optional `studio.lunabee.presenter.generateKoinModule=true` KSP flag to generate a per-module Koin reducer factory module
- Add `@GenerateReducerFactory` and `@FactoryArg` to generate single reducer factories from reducer constructor signatures
- Add reducer factory injection for `LBSinglePresenter` so reducers can be created by DI without manual instantiation in presenters
- **break:** Replace `LBSinglePresenter.initReducer()` with `createReducer(context)` and add `LBFactorySinglePresenter` for
  constructor-injected `LBSingleReducerFactory`

## 2026-03-23

```
bom 4.11.0
```

- Change BoM artifact id and module name `studio.lunabee:lunabee-bom` -> `studio.lunabee:bom`. No version changes

## 2026-03-17

```
Lbccore 1.14.0
```

- Add `LbcTextSpec` subclass `LbcTextSpec.AnnotatedBuilder` to build annotated string on the fly
- Add `inlineContent` property to Annotated based text spec so it can be used to render text with composable inlined

## 2026-03-13

```
Lbccore 1.13.0
Lbcimage 1.9.0
```

- Add `allowCaching` in `LbcImageSpec.Url` and `LbcImageSpec.Uri` to toggle image caching (default enabled)
- Add `fallback` in `LbcImageSpec.Url` and `LbcImageSpec.Uri` to fallback on another `LbcImage` in case of network failure

## 2026-02-25

```
Lbccore 1.12.1
```

- Fix `LbcTextSpec.Raw` equals & hashcode does not take args in account

## 2026-02-13

```
Lbcuifield 2.0.0
LbcuifieldForm 0.9.0
```

- **break:** Make `UiField` more generic to be used without text field
    - Move related text stuff to `TextUiField`
    - Move default text Composable implementation to `NormalUiTextField`
    - Use `TexFieldValue` instead of `String` for textfield based fields
    - Change savedStateHandle related functions to allow any type of data instead of forcing `String`
- **new:** `uifield-form` library to create simple form from uifields

## 2026-02-11

```
monitoring 4.9.0
```

- Add `monitoring` library to track remote calls. Provide implementations for Ktor, OkHttp, Room and Compose UI

## 2026-01-21

```
Lbccore 1.12.0
Lbcfoundation 1.12.0
Lbcandroidtest 1.15.0
Lbcaccessibility 1.14.0
Lbctheme 1.10.0
MaterialColorUtilities 1.10.0
Lbchaptic 1.8.0
LbcuifieldCore 1.13.0
LbcuifieldPhonepicker 1.8.0
LbcuifieldCountrypicker 1.7.0
Lbcimage 1.8.0
Lbcglance 1.6.0
Lbcpresenter 1.10.0
Lbcrobolectrictest 1.1.0
LbloggerKermit 4.9.0
Lbcore 4.9.0
Lbextensions 4.9.0
LbextensionsAndroid 4.9.0
Lbtest 4.9.0
Lbktor 4.9.0
Lbloading 4.9.0
Lbplatform 4.9.0
```

- Add some Lunabee internal libraries. Split modules in `compose` and `common` directories
    - `compose` -> contains current compose libraries
    - `common` -> various internal libraries, now open-source
- Rework maven publish stuff to publish every libraries on maven central
- Deps update
- **break:**
    - Remove `lb` prefix from module name & package
    - Change package `com.lunabee` to `studio.lunabee`

## 2025-12-22

**LbcPresenter 1.9.1**

- Fix `useActivity` lambda never called when chained with another Action calling `useActivity`

**LbcRobolectricTest 1.0.0**

- Add junit rule to inject `ComponentActivity` in Robolectric tests when using release target

## 2025-12-05

**LbcCore 1.11.0**

- Deprecates `LbcTextSpec` functions using `Context` in favor of using `Resources` to be aligned with Compose lint rule
  https://googlesamples.github.io/android-custom-lint-rules/checks/LocalContextResourcesRead.md.html

```
LbcUifieldCore 1.12.0
LbcUifieldPhonepicker 1.7.0
LbcUifieldCountrypicker 1.6.0
LbcImage 1.7.0
LbcPresenter 1.9.0
```

- Use LbcCore 1.11.0

## 2025-10-30

```
LbcpresenterVersion 1.8.0
```

- Add `useActivity` in presenter and reducer. Use [presenter_migration_1.8.0.py](tools/presenter_migration_1.8.0.py) for migration.

## 2025-09-17

```
LbccoreVersion 1.10.0
LbcfoundationVersion 1.11.0
LbcandroidtestVersion 1.14.0
LbcaccessibilityVersion 1.13.0
LbcthemeVersion 1.9.0
MaterialColorUtilitiesVersion 1.9.0
LbchapticVersion 1.7.0
LbcuifieldCoreVersion 1.10.0
LbcuifieldPhonepickerVersion 1.4.0
LbcuifieldCountrypickerVersion 1.3.0
LbcimageVersion 1.6.0
LbcglanceVersion 1.5.0
LbcpresenterVersion 1.7.0
```

### All

- Update Android SDK to 36
- Update min SDK to 23

### LbcPresenter

- Fix presenter calls `getInitialState` twice

## 2025-09-08

- Update detekt to 2.0

## 2025-08-20

### LbcPresenter

- Fix single reducer if sealed interface uiState.

## 2025-08-01

### All

- Update all dependencies.

### LbcUiField

- Fix date formatting to String.

## 2025-07-03

### All

```
LbcAndroidTest 1.12.0
LbcUiFieldCore 1.8.0
LbcUiFieldPhonePicker 1.2.0
LbcUiFieldCountryPicker 1.1.0
LbcPresenter 1.5.0
```

- **Breaking:** Migrate from context receiver to context parameters

## 2025-05-15

### All

- Move to jReleaser to manage releases & snapshots deployment to maven central

### LbcAndroidTest : 1.11.1

- Fix 1.11.0 empty pom deployed

## 2025-05-13

### LbcAndroidTest : 1.11.0

- Add `getScreenshotDir` fun on `LbcPrintRule` to give a direct access to the screenshot directory

## 2025-05-07

### LbcUiField-PhonePicker : 1.1.0

- **Breaking:** Move the code related to the country picker to separate module (more info & documentation
  here : https://www.notion.so/lunabeestudio/Lunabee-Compose-library-42f4d91d463a4e8492a1a4d3d32a243f?pvs=4#1e3770e99af7805c878becb4d1ebfac7)

### LbcUiField-CountryPicker : 1.0.0

- Add new `CountryPickerUiField`

## 2025-04-28

### LbcUiField : 1.7.0

- **Breaking:** Move all module code into a `core` module. Clients should now import  `studio.lunabee.compose:lbcuifield-core`
- **Breaking:** Make the `placeholder` and `label` fields nullable for `UiField`

### LbcUiField-PhonePicker : 1.0.0

- Add new `PhonePickerUiField`

## 2025-03-19

### All

- Add `setRequired` block on signing to disable signing for maven local publishing

### LbcPresenter 1.4.0

- Add specific module `lbcpresenter-koin` to use LbcPresenter with Koin. Provides `PresentScreen` fun to inject presenter as viewmodel
- **Breaking:** Remove `foundation` middle package

## 2025-03-14

### LbcPresenter 1.3.0

- Add verbose param to reducer and presenter to get some logs on presenter states

## LbcUiField 1.6.1

- Make `trailingIcon` nullable
- **Breaking:**
    - `PasswordUiTextField` now use `CorePasswordStyleData` and `PasswordVisibilityOptionData`
    - `KeyboardActions` has been replaced by `KeyboardActionHandler` (due to the usage of the `BasicSecureTextField`)
    - Exposition of  `readOnly` and `enabled`

## 2025-02-12

### All

- Update Compose & navigation

## 2025-02-05

### LbcCore

- Add `uiMode` param to `LbcImageSpec.ImageDrawable` to allow day/night force

### LbcImage

- Handle `uiMode` param to allow day/night force

### LbcPresenter

- New module containing LbcPresenter && LbcReducer

### LbcUiField

- **Breaking**: Add an `interactionSource` param to `ComposeTextField` to fix a focus issue when using a time field as first field
  depending    
  on Android API version (reproducible on API 27)

### LbcAccessibility

- Add currency check and tests to ensure that `cleanForAccessibility` function works properly

### All

- Update dependencies (including compose 1.7 and Android SDK 35)
- Add branch name in version for snapshots

### LbcGlance

- Add new `LbcGlance` module.

### LbcAndroidTest

- Use `takeScreenshotNoSync` instead of `takeScreenshot` in case of test failure
- Add `verbose` param to `LbcPrintRule` to enable verbose logging

## 2024-06-27

``` 
lbcCore = "1.4.0"    
lbcFoundation = "1.3.0"    
lbcAndroidTest = "1.2.0"    
lbcAccessibility = "1.7.0"    
lbcTheme = "1.3.0"    
matieralColorUtilities = "1.2.0"    
lbcHaptic = "1.1.0"    
lbcUiField = "1.0.1"    
lbcImage = "1.0.1"    
```   

### LbcImage

- Fallback to `LocalContentColor.current` if no tint provided on `LbcImage`

### LbcUiField

- Add `onValueChange` callback on UiTextField

## 2024-06-14

- Migrate to K2 🏔️
- Update dependencies
- Fix Kotlin sources not published anymore on Maven
- Add `publishList` Gradle task to get all module to publish from CI
- Rename source dirs from `java` to `kotlin`
- Use precompiled plugin for publishing
- `LbcUiField`: New module for displaying fom easily
- `LbcImage`: New module to display image data from `LbcImageSpec`
- `LbcHapticFeedback`: New module to perform haptics feedback from compose
- `LbcAndroidTest`: Catch root print error more precisely, and don't rethrow when the screenshot failed
- `LbcCore`: Add `fun annotated(context: Context): AnnotatedString` in `LbcTextSpec` to retrieve `AnnotatedString` directly
- `LbcCore`: Add `LbcImageSpec`

``` lbcCore = "1.4.0"    
lbcFoundation = "1.3.0"    
lbcAndroidTest = "1.2.0"    
lbcAccessibility = "1.7.0"    
lbcTheme = "1.3.0"    
matieralColorUtilities = "1.2.0"    
lbcHaptic = "1.1.0"    
lbcUiField = "1.0.0"    
lbcImage = "1.0.0"    
```   

## 2024-03-28

``` lbcCore 1.3.0    
lbcFoundation 1.2.0    
lbcAndroidTest 1.3.0    
lbcAccessibility 1.6.0    
lbcTheme 1.2.0    
materialColorUtilities 1.2.0    
lbcHaptic 1.0.0    
lbcImage 1.0.0    
lbcUiField 1.0.0    
```   

## 1.2.0

### LbcAndroidTest

- Add params `deleteOnSuccess` and `appendTimestamp` to `LbcPrintRule`
- Allow client to choose between internal or public storage for `LbcPrintRule`
- Rework `LbcPrintRule` constructor with `internalStorage` and `publicStorage` factories
- Catch `AssertionError` in print helper in case of error due to multiple root. Fallback to print whole screen
- Add a whole screen screenshot in `LbcComposeTest::invoke` on failure to get the last state of the app
- Use context receiver for `ComposeUiTest` on matcher extension
- Log the unmerged tree on test failed

## 1.1.0

### All

- Update to last stable version of Jetpack Compose.
- Update Gradle Plugin to `7.3.1`.
- **Breaking**: remove `LbcTopAppBar` and `LbcGraph`.
- **Breaking**: remove `lbc` prefix from all packages.
- **Breaking**: rename `LbcMaterial` to `LbcFoundation`.
- **Breaking**: delete accessibility `Modifier` extensions, update `AccessibilityState` class.

### LbcAndroidTest

- New module for Android Compose testing.

### LbcCore

- Add a method to get string with context in `LbcTextSpec`
- Add a sealed class of `LbcTextSpec` to find string in resource by name

## 1.0.0

### LbcCore

- New module `LbcCore`
- Add `LbcTextSpec` to factorize merge text sources

## 1.4.0

### LbcAccessibility

- Add `cleanForAccessibility` to remove unexpected character for Talkback.

## 1.0.0

### LbcTheme

- New module `LbcTheme` to build custom theme with Material3 algorithms.

## 1.0.0

### LbcMaterial

- Update Jetpack Compose compiler to `1.3.0`
- Update Kotlin to `1.7.10`
- Update Jetpack Compose to stable version `1.2.1`
- Add new module `lbcmaterial` for Material Composable that can be reuse.
- Add `StyledTextItem` Composable to make highlighted clickable text.

## 1.3.0

### LbcAccessibility

- Update Jetpack Compose compiler to `1.3.0`
- Update Kotlin to `1.7.10`
- Update Jetpack Compose to stable version `1.2.1`
- **Breaking**: remove `AccessibilityDescription` object
- **Breaking**: remove some `Modifier` extension
- **Breaking**: change name and signature for `addSemantics` method to `setAccessibilityDetails`
- Add some new parameters like `LiveRegion` and `ToggleableDescription`
- See documentation for more details

## 1.4.0

### LbcTopAppBar

- Update Jetpack Compose compiler to `1.3.0`
- Update Kotlin to `1.7.10`
- Update Jetpack Compose to stable version `1.2.1`
- **Breaking**: remove `LbcNavigationTopAppBar` and `LbcLoadingNavigationTopAppBar` (see documentation for replacement).
- **Breaking**: Change parameters for `LbcTopAppBar` and `LbcLoadingTopAppBar` (see documentation for replacement).
- Distinct `TopAppBar` background color and status bar color in parameters.
- Add `LbcSurfaceTopAppBar` to wrap your custom `TopAppBar` if needed.
- Add `LbcMenuIconButton` to create menu icon for your `TopAppBar`.
- Add `LbcTopAppBarAction` to describe the content of your `LbcMenuIconButton`.
- New `LbcSearchTopAppBar` with a search text field.
- New default implementation of `LbcSearchTextField` that can be provided to your `LbcSearchTopAppBar` for standard needs.
- `LbcSearchTopAppBarState` that handles `LbcSearchTextField` states and `LbcSearchTopAppBar` expansion.

## 1.3.0

### LbcTopAppBar

- Update Jetpack Compose to `1.2.0` and Kotlin to `1.7.0`

## 1.2.0

### LbcAccessibility

#### Added

- Update Jetpack Compose to `1.2.0` and Kotlin to `1.7.0`

## 1.2.0

### LbcTopAppBar

- Update Jetpack Compose to `1.2.0-rc02`

## 1.1.0

### LbcAccessibility

#### Added

- `OnClickDescription` for `Composable` without `Modifier.clickable` access.
- Update Jetpack Compose to `1.2.0-rc02`

## 1.1.0

### LbcTopAppBar

- Update Jetpack Compose to `1.2.0-beta01`
- Update Kotlin to `1.6.21`

### 1.0.0

### LbcAccessibility

#### Added

- `Modifier` extensions for accessibility
- `AccessibilityCheckBoxRow` and the stateless version of this `Composable`
- `AccessibilityState` to handle `Talkback` activation

## 1.0.0

### LbcTopAppBar

#### Added

- `LbcTopAppBar` as a simple default `TopAppBar`
- `LbcNavigationTopAppBar` as a `TopAppBar` with a navigation icon
- `LbcLoadingTopAppBar` and `LbcLoadingNavigationTopAppBar` as above equivalent with a `LinearProgressIndicator` that can be shown/hidden.
