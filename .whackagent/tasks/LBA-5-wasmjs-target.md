---
issue: LBA-5
phase:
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

## Review

## Verification

## Feedback
