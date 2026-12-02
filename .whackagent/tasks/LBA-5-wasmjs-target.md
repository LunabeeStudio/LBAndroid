---
issue: LBA-5
phase: validated
type: feature
wiki: [common-libraries, synchronization, architecture, build-and-publishing]
note:
created: 2026-12-02
---

# wasmJs target for ktor, logger, core, sync

## Context / Decisions

Lunabee libraries should be usable from Kotlin/Wasm apps (Compose for Web).

Scope:

- Seven modules get a `wasmJs` target: `logger-kermit`, `core`, `ktor-core`, `ktor-json`, `ktor-kermit`,
  `synchronization-core`, `synchronization-remote`.
- `synchronization-remote` is included because a wasm app has no Room or DataStore. Its backend-agnostic managers
  are the realistic sync entry point there.
- Only `wasmJs`. No `js(IR)` target: no consumer asks for it, and it can come later as a minor bump.
- Out of scope: `extension`, `loading-core`, `migration-*`, `parse-ktor`, `monitoring-*`, the DataStore and Room
  cursor stores. A wasm app brings its own `SyncTimestampLocalDataSource`.
- Dependencies already ship wasm-js artifacts: Kermit 2.2.0, Ktor 3.6.2, kotlinx-coroutines 1.11.0.

Build setup:

- A buildSrc extension `KotlinMultiplatformExtension.lunabeeWasmJs()` holds the wasm config. Each module calls it
  next to its `jvm()` / `macosArm64()` lines, so targets stay explicit per module.
- The helper declares `browser()` and `nodejs()`. Tests run on Node only (`wasmJsNodeTest`), and the browser test
  task is turned off: TeamCity agents have no headless Chrome. Kotlin downloads Node itself.
- `lunabee.library-publish-conventions` gets one more JReleaser `artifactOverride` for `<name>-wasm-js` with
  `jar = false`, like the existing iOS, macOS, Linux and mingw klib overrides (jreleaser/jreleaser#1746).
- The BOM keeps its root-module constraints. No `-wasm-js` constraint is added: Gradle module metadata picks the
  variant from the root module.

Code changes:

- `synchronization-core` uses `Dispatchers.IO` in `commonMain` (`syncmanager/SyncScope.kt`). The coroutines wasm-js
  klib has no `Dispatchers.IO`. The default sync dispatcher becomes an expect/actual: `Dispatchers.IO` on JVM and
  native, `Dispatchers.Default` on wasm.
- Ktor's wasm fetch engine reports a network failure (offline, DNS, CORS) as `kotlin.Error("Fail to fetch")`
  (Ktor 3.6, `engine/js/compatibility/Utils.kt`), not as `IOException`. `LBKtorExceptionHandler` would map it to
  `LBKtorException.Unexpected`. `ktor-core` gets an internal expect/actual that recognizes this error: it returns
  `false` on JVM and native, and matches Ktor's `"Fail to fetch"` error on wasm. Both places where the handler maps
  `IOException` to `LBKtorException.IO` also map this error to `IO`.

Demo:

- New unpublished top-level module `demo-wasm`, next to `demo-cli`, included in `settings.gradle.kts`.
- It is a Compose Multiplatform for Web app (`wasmJs { browser() }` executable), using the catalog's
  JetBrains Compose and Material3 1.13.0.
- One screen with three actions, and the output shown on screen:
  - **Log**: one `LBLogger` message at each level.
  - **HTTP**: `GET https://dogapi.dog/api/v2/breeds` through an `HttpClient` with `LBKtorJson`, `LBKtorKermit` and
    `LBKtorExceptionHandler`, like `KtorDemoScreen` in `demo-compose`. dogapi.dog sends
    `Access-Control-Allow-Origin: *`, checked on 2026-12-02.
  - **Sync**: one `LBSyncOperator` run of an `LBRemotePullSyncManager` over an in-memory fake remote data source and
    an in-memory cursor store. No network.
- Run with `./gradlew :demo-wasm:wasmJsBrowserDevelopmentRun`.

Versions and changelog (minor bumps, new target, nothing breaks):

- `LOGGER_KERMIT_VERSION` 4.10.1 → 4.11.0.
- `CORE_VERSION` 4.11.0 → 4.12.0.
- `KTOR_VERSION` 4.10.0 → 4.11.0.
- `SYNCHRONIZATION_CORE_VERSION` 2.2.1 → 2.3.0. Every synchronization module aliases it, so all of them move.
- BOM minor bump, and one `CHANGELOG.MD` block listing these modules.
- If `master` already holds an unreleased bump of one of these modules when coding starts, fold into it instead.

## Acceptance criteria

- [ ] `./gradlew :logger-kermit:compileKotlinWasmJs :core:compileKotlinWasmJs :ktor-core:compileKotlinWasmJs :ktor-json:compileKotlinWasmJs :ktor-kermit:compileKotlinWasmJs :synchronization-core:compileKotlinWasmJs :synchronization-remote:compileKotlinWasmJs` succeeds.
- [ ] `wasmJsNodeTest` passes for `core`, `synchronization-core` and `synchronization-remote`, running their existing
      `commonTest` suites.
- [ ] A `ktor-core` test shows that a request failing with Ktor's wasm `"Fail to fetch"` error throws
      `LBKtorException.IO`, and that the same handler on JVM still maps `IOException` to `IO`.
- [ ] JVM and iOS builds and tests of the seven modules still pass. `synchronization-core` still uses
      `Dispatchers.IO` on JVM.
- [ ] `./gradlew publishToMavenLocal` writes a `<name>-wasm-js` artifact (klib and module metadata) for each of the
      seven modules. The root module metadata of each lists a `wasmJs` variant.
- [ ] `./gradlew :demo-wasm:wasmJsBrowserDevelopmentRun` opens the demo in a browser. The Log button shows one line
      per level. The HTTP button shows the dog breeds response. With the network off, it shows
      `LBKtorException.IO`. The Sync button shows the sync finishing successfully with the fake data count.
- [ ] `CHANGELOG.MD` has one block with the four bumped groups and the BOM, and the module versions in
      `AndroidConfig.kt` match it.
- [ ] `./gradlew detekt` passes (`*.gradle*` files change).

## Implementation

### Brick 1: wasmJs build setup

- `buildSrc/src/main/kotlin/LunabeeWasmJs.kt`: `KotlinMultiplatformExtension.lunabeeWasmJs()` declares `wasmJs { browser { testTask { enabled = false } }; nodejs() }`.
- `lunabee.library-publish-conventions`: JReleaser override `<name>-wasm-js`, `jar = false`.
- `lunabeeWasmJs()` called in `logger-kermit`, `core`, `ktor-core`, `ktor-json`, `ktor-kermit`.
- `settings.gradle.kts`: `exclusiveContent` ivy repos for the Node and Yarn distributions. The root build sets `downloadBaseUrl = null` on the wasm Node and Yarn specs of every project. Kotlin adds these repos at project level otherwise, which `FAIL_ON_PROJECT_REPOS` refuses.
- `kotlin-js-store/wasm/yarn.lock` generated at the root, to commit.
- Proof: the five `compileKotlinWasmJs` tasks pass, `:core:wasmJsNodeTest` runs 5 tests green, `core` and `logger-kermit` `jvmTest` green, `./gradlew detekt` green. No new warning.

### Brick 2: synchronization on wasm

- `syncmanager/DefaultSyncDispatcher.kt`: `internal expect val defaultSyncDispatcher`. It is `Dispatchers.IO` in `jvmMain` and `nativeMain`, and `Dispatchers.Default` in `wasmJsMain`. `SyncScope.kt` uses it.
- `lunabeeWasmJs()` called in `synchronization-core` and `synchronization-remote`. No other wasm-incompatible API in their `commonMain`.
- `RefreshEventTest.trigger_refresh_marks_matched_group_managers_pending_sync`: the detached refresh run kept `LBSyncOperator`'s lock after the test on wasm, where `Dispatchers.Default` is the single-threaded event loop, and hung about 18 later tests. The same race existed on JVM. The internal `LBSyncOperator.triggerRefresh` now takes a `scope` that defaults to `defaultSyncScope`, and the test passes its `backgroundScope` (validation autofix).
- Proof: `synchronization-core` runs 136 tests on `jvmTest` and on `wasmJsNodeTest`, `synchronization-remote` 19 on both, all green. iOS simulator compile green, detekt green. No new warning.

### Brick 3: Ktor fetch error on wasm

- `ThrowableExt.kt`: `internal expect fun Throwable.isFetchNetworkError()`. On wasm it matches an exact `kotlin.Error` with the message `"Fail to fetch"`. Ktor 3.6.2 throws that error in `engine/js/compatibility/Utils.kt:57`, with a `JsError` cause. JVM and native return `false`.
- `LBKtorExceptionHandler`: the `HttpSend` intercept also catches `Error`. It maps the fetch error to `IO` and rethrows any other `Error` untouched. The response exception handler maps the fetch error to `IO` instead of `Unexpected`.
- Tests: `LBKtorExceptionHandlerTest` (commonTest) maps a `kotlinx.io.IOException` from a `MockEngine` to `IO` on every target. `LBKtorFetchErrorTest` (wasmJsTest) maps `Error("Fail to fetch")` to `IO` and another `Error` to `Unexpected`.
- Proof: `ktor-core` `jvmTest` 1 test, `wasmJsNodeTest` 3 tests, green. `ktor-json` and `ktor-kermit` wasm compile green, iOS simulator compile green, detekt green. No new warning.

### Brick 4: demo-wasm

- New unpublished module `demo-wasm`, included in `settings.gradle.kts`. New catalog entry `ktorClientJs`.
- `studio.lunabee.demowasm`: `Main.kt` (`ComposeViewport`), `DemoScreen.kt` (Log, HTTP and Sync buttons over a scrollable output list), `LogDemo.kt`, `HttpDemo.kt`, `SyncDemo.kt`, `SyncFakes.kt`. `resources/index.html` loads `demo-wasm.js`.
- Log adds a Kermit `LogWriter` that shows each line, then logs one message per level. HTTP shows the body length and its first 300 characters, or the exception class and message. Sync pulls 2 pages of 3 fake items and shows the count.
- Proof: `:demo-wasm:compileKotlinWasmJs` and `:demo-wasm:wasmJsBrowserDevelopmentWebpack` green, detekt green. No new warning.
- Headless Chrome loaded the module and ran `main()`, but without WebGL2 Compose shows its fallback text. The buttons were not exercised: manual check with `./gradlew :demo-wasm:wasmJsBrowserDevelopmentRun`.
- `wasmJsBrowserDistribution` (production, needs binaryen) not run.

### Brick 5: versions and changelog

- `LOGGER_KERMIT_VERSION` 4.11.0, `CORE_VERSION` 4.12.0, `KTOR_VERSION` 4.11.0, `SYNCHRONIZATION_CORE_VERSION` 2.3.0, BOM 4.23.0. All previous versions were released, so nothing was folded.
- `CHANGELOG.MD`: one new block with these modules, the seven synchronization modules and the BOM.
- Modules that only depend on the bumped ones (`extension`, `loading`, `monitoring-ktor`, `parse-ktor`, `test-core`) are not bumped. The spec lists the bumps, and their API and dependencies are unchanged.

## Review

### validation (autopilot)

- Lenses: style ✓, elegance ✓, structure ✓, correctness ✓, concurrency ✓, recomposition ✓.
- Tools: `./gradlew detekt` green.
- Round 1, 7 minor findings, all fixed by autofix:
  - `LBKtorException.kt`: the response handler missed Ktor's fetch error, whose cause is a `JsError`. It now checks the exception and its cause. The wasm test builds the error with a cause.
  - `RefreshEventTest`: the cleanup raced the detached run on JVM and native. Fixed by the `triggerRefresh` scope parameter.
  - `demo-wasm`: `LBSyncStorage.install` moved to `main()`, the fakes split into one file each, `InMemoryLocalDataSource.items` read-only, test tags on the buttons and the output list.
  - `buildSrc`: `LunabeeWasmJs.kt` renamed `KotlinMultiplatformExtensionExt.kt`.
- Round 2: clean. No finding withdrawn or disputed.
- The fetch error on the response handler path has no test: the real `JsError` cause cannot be built in a test.

## Verification

- manual validation of the demo in a browser: not run by agent (headless Chrome has no WebGL2).
- `compileKotlinWasmJs` of the seven modules: green.
- `wasmJsNodeTest`: `core` 5, `synchronization-core` 136, `synchronization-remote` 19, `ktor-core` 3 tests, all green.
- `jvmTest`: `logger-kermit` 6, `core` 5, `ktor-core` 1, `synchronization-core` 136, `synchronization-remote` 19, all green.
- `compileKotlinIosSimulatorArm64` of the seven modules and `iosSimulatorArm64Test` of `core`, `synchronization-core`, `synchronization-remote` and `ktor-core`: green.
- `publishToMavenLocal` of the seven modules: each writes `<name>-wasm-js-<version>.klib` and `.module`, and each root module metadata lists `wasm` variants.
- `:demo-wasm:wasmJsBrowserDevelopmentWebpack` green. `./gradlew detekt` green.

## Feedback
