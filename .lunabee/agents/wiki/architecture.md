# Architecture

Overall shape of LBAndroid: 62 Gradle projects (23 `compose`, 36 `common` incl. 2 lint-check projects and unpublished `feedback-test`, 3 demos) — layout, wiring, Maven coordinate grouping, demo apps.

Related: [[build-and-publishing]] · [[presenter]] · [[synchronization]] · [[common-libraries]] · [[compose-ui]] · [[feedback]]

## Top-level layout

| Path | Role |
|---|---|
| `compose/` | Android Compose libs (+ presenter stack). Published under `studio.lunabee.compose[.<sub>]`. |
| `common/<group>/<name>` | Cross-platform / Android / Kotlin libs, one folder per family. Published under `studio.lunabee.<group>`. |
| `common/bom` | Java-platform BOM, `studio.lunabee:bom`. |
| `demo-compose/` | Android demo app consuming most modules. |
| `demo-cli/` | Kotlin/Native CLI chronometer demo (macosArm64, linuxX64, mingwX64) using `:core`. |
| `demo-wasm/` | Compose Multiplatform for Web demo (`wasmJs` browser executable): Log, HTTP, Sync buttons over `logger-kermit`, `ktor-*`, `synchronization-remote`. Unpublished. Run `./gradlew :demo-wasm:wasmJsBrowserDevelopmentRun`. |
| `ios-demo/` + `libsIosDemo/` | KMP target exporting Swift module `iosDemo` (Swift export), consumed by `libsIosDemo` Xcode project. |
| `buildSrc/`, `build-logic/` | Convention plugins — see [[build-and-publishing]]. |
| `tools/` | `cli/` = `./dev`, dev CLI (Python, uv, private `devkit`): demo apps, tests, detekt, publish to Maven local. Plus one-off scripts (e.g. `presenter_migration_1.8.0.py`). |

## How modules are included

`settings.gradle.kts` no list projects by path; uses helpers:

- `addComposeModule("presenter/presenter", …)` → project `:compose:<last segment>`, `projectDir = compose/<path>`.
- `addCommonModule("core/core-android", …)` → **flat** project `:<last segment>`, `projectDir = common/<path>`.
- `addModule(...)` direct for lint-check projects (not published alone, shipped via `lintPublish`):
  - `:loading-checks` at `common/loading/loading-compose/checks` → inside `loading-compose`.
  - `:synchronization-checks` at `common/synchronization/checks` → inside `synchronization-core-datastore` + `synchronization-core-room`.
- Demos plain `include("demo-compose", "demo-cli", "demo-wasm", "ios-demo")`; `build-logic` is `includeBuild`.

Consequences:
- Type-safe accessors (`TYPESAFE_PROJECT_ACCESSORS`) read `projects.compose.uifieldCore` vs `projects.coreAndroid` — never string paths.
- `compose/core` and `common/core/core` both named `core`; only paths differ (`:compose:core` vs `:core`).
- Repositories centralised (`FAIL_ON_PROJECT_REPOS`); JitPack allowed only for `com.github.parse-community` (Parse SDK, used by `synchronization-parse-room`).

## Path → Maven group ID

Root `build.gradle.kts` (`project.allprojects { … }`) derives `group` from project dir: split relative path, drop leading `common`, drop last segment (project name), prefix `studio.lunabee`. artifactId = project name.

| Directory | Coordinate |
|---|---|
| `compose/core` | `studio.lunabee.compose:core` |
| `compose/presenter/presenter-ksp` | `studio.lunabee.compose.presenter:presenter-ksp` |
| `compose/test/androidtest` | `studio.lunabee.compose.test:androidtest` |
| `common/core/core-android` | `studio.lunabee.core:core-android` |
| `common/bom` | `studio.lunabee:bom` |

Move folder → published coordinate changes.

## Module groups

| Group | Kind | One line |
|---|---|---|
| `compose/{core,foundation,accessibility,haptic,image,crop,glance,theme,navigation}` | Android Compose | Reusable Compose building blocks; `theme` builds on `material-color-utilities`. See [[compose-ui]]. |
| `compose/material-color-utilities` | JVM | M3 color algorithms used by `theme`. |
| `compose/uifield/*` | Android (Compose; `uifield-form` plain Android) | Form fields, country/phone pickers, form layer. See [[compose-ui]]. |
| `compose/presenter/*` | Android Compose + JVM (annotations, KSP processors) | MVI presenter stack, generated reducer factories, Hilt + Koin integrations. See [[presenter]]. |
| `compose/test/{androidtest,robolectrictest}` | Android Compose | Test helpers for instrumented / Robolectric tests. |
| `common/logger` | KMP | Kermit-based logger (+ Crashlytics writer, KMP android+iOS). Root of most dependency chains. |
| `common/core` | KMP + Android + Compose | `core` (KMP), `core-android`, `core-compose`. See [[common-libraries]]. |
| `common/extension` | KMP + Android | Kotlin / Android extension functions. |
| `common/feedback` | KMP Android + iOS (`feedback-ui` Compose Multiplatform) | In-app feedback to Plane Intake: core contract + headless client, Plane transport, screens; `feedback-test` unpublished fakes. See [[feedback]]. |
| `common/ktor` | KMP | Ktor client setup, JSON negotiation, Kermit logging. |
| `common/loading` | KMP core + Android Compose | Global blocking loading manager, Hilt + Koin bindings. |
| `common/migration` | KMP | Versioned app data migration engine + DataStore version store. See [[common-libraries]]. |
| `common/monitoring` | KMP (+ Android OkHttp) | Network-call monitoring: core, Ktor/OkHttp interceptors, Room store, Compose UI. |
| `common/synchronization` | KMP (JVM core + remote; Android+iOS adapters) + JVM lint checks | Storage-agnostic sync engine + DataStore/Room/Parse adapters, backend-agnostic remote managers, events, lint rule. See [[synchronization]]. |
| `common/parse` | KMP | Parse REST client on `ktor-*` + published test harness. See [[parse]]. |
| `common/test` | KMP + Android | `test-core` (kotlin-test helpers), `test-room`. |
| `common/bom` | java-platform | Version alignment for every published module (`compose/*` and `common/*`). |

## Platform split (by convention plugin applied)

- **KMP iOS + JVM + macOS/Linux/mingw + wasmJs**: `core`, `logger-kermit`, `ktor-*`.
- **KMP iOS + JVM + macOS/Linux/mingw**: `extension`, `loading-core`, `migration-core`.
- **KMP iOS + JVM + macOS/Linux**: `migration-datastore`.
- **KMP iOS + JVM + wasmJs**: `synchronization-core`, `synchronization-remote`.
- **KMP iOS + JVM**: `monitoring-core`, `monitoring-ktor`, `test-core`, `parse-ktor`, `parse-ktor-test`.
- **KMP iOS + Android + JVM**: `synchronization-core-datastore`.
- **KMP iOS + Android**: `logger-kermit-crashlytics`, `monitoring-room`, `monitoring-ui`, `synchronization-{core-room,parse-room,parse-ktor-room,events}`, `feedback-{core,plane,ui,test}`.
- **Android library**: `core-android`, `extension-android`, `monitoring-okhttp`, `test-room`, `uifield-form`, every Compose module (`compose/*`, `core-compose`, `loading-{compose,hilt,koin}`).
- **JVM (`java-library`)**: `material-color-utilities`, `presenter-annotations`, `presenter-ksp`, `presenter-hilt-ksp`, `presenter-koin-ksp`, `loading-checks`, `synchronization-checks`.

Every KMP lib also gets `iosArm64` + `iosSimulatorArm64` static frameworks via `lunabee.kmp-library-conventions`.

## Dependency shape

Layered, leaf-to-root:

- `logger-kermit` ← `core`, `extension`, `ktor-kermit`, `compose:core`, `synchronization-events`, …
- `core` ← `core-android` ← `core-compose` ← `loading-compose` ← `loading-{hilt,koin}`; `core` ← `loading-core`, `synchronization-core`.
- `ktor-core` ← `ktor-json`, `monitoring-ktor`; `monitoring-core` ← every other `monitoring-*`.
- `synchronization-core` ← all `synchronization-*` adapters + `synchronization-remote`; `parse-ktor` + `synchronization-remote` + `synchronization-core-room` ← `synchronization-parse-ktor-room`; `synchronization-core-room` ← `synchronization-parse-room` (Room sync contract); `synchronization-checks` → `lintPublish` of both cursor backends.
- `feedback-core` ← `feedback-plane` (+ `ktor-client-core`), `feedback-ui`, `feedback-test`; `feedback-ui` never depends on `feedback-plane` (app picks transport).
- `compose:core` ← `image` ← `uifield-*`.
- `presenter-annotations` ← `presenter`, `presenter-ksp` ← `presenter-{hilt,koin}-ksp`; `presenter` ← `presenter-{hilt,koin}`. `presenter` depends on no Lunabee module beyond `presenter-annotations` (no `compose:core` / `image`).

Compose modules depend on `common/*`, never reverse.

## BOM

`common/bom/build.gradle.kts` = `java-platform` declaring `constraints` on the 23 published `compose/*` modules (since BOM 4.25.0, KSP processors and test helpers included, all plain `addModule`) and on `core`, `extension`, `ktor`, `loading`, `logger`, `test`, `monitoring`, `synchronization`, `feedback` families (not `synchronization-checks`, not unpublished `feedback-test`). `feedback-*` have no JVM target → plain `addModule`. KMP modules with JVM target also pin `<name>-jvm` artifact (`addJvmModule`) — but `synchronization-core-datastore` (has `jvm()`) added via plain `addModule`, so its `-jvm` artifact unpinned. Gotcha: also lists lint-check `loading-checks` (never published). Every published module in BOM → every release bumps BOM. Versioning: [[build-and-publishing]].

## Demo apps

- `demo-compose` — `com.android.application` with Hilt, Koin, Room, KSP (`presenter-hilt-ksp` + `presenter-koin-ksp`); one package per feature under `demo-compose/src/main/kotlin/studio/lunabee/compose/demo/` (core, presenter, monitoring, synchronization, feedback, uifield, …). Instrumented tests use `compose:androidtest`.
- `demo-cli` — proves KMP `core` on desktop native targets; pass args with `-Pargs="…"`.
- `ios-demo` — Swift export (`export { swift { } }`, `moduleName = "iosDemo"`, `rootPackage = com.lunabee.demo`, `xcodeIntegration()`); `libsIosDemo` (SwiftUI, iOS 18.2) Run Script calls `embedSwiftExportForXcode`. `monitoring-core` + `monitoring-ui` `api` → own Swift modules `MonitoringCore`, `MonitoringUi` (Swift imports them, `ExportedKotlinPackages.studio.lunabee.…` names, typealiases in `LBMonitoringView.swift`). `monitoring-room` kept `implementation`: `LBRoomMonitoring.get()` (object + no-arg `get()`) breaks generated bridge (`missing argument for parameter #1`) → reached via ios-demo `DemoMonitoring.monitoring`. Note: Xcode script calls `:iosDemo:`, Gradle project is `:ios-demo`. xcodebuild with generic simulator destination fails (Compose: `Unknown iOS simulator arch: 'x86_64'`) → `ARCHS=arm64`.

Demos not published (no `lunabee.library-publish-conventions`); same for test-fakes module `feedback-test`.