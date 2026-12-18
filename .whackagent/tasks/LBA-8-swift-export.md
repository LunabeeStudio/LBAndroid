---
issue: LBA-8
phase: validated
type: chore
wiki: [build-and-publishing, common-libraries]
note: Kotlin 2.5.0 already landed on master in #416 (Renovate). This ticket only drops SKIE and moves the iOS demo to Swift export.
created: 2026-12-18
---

# Swift export, drop SKIE

## Context / Decisions

**Spec**: autopilot request "Migrate to Kotlin 2.5.0 + swift export (drop SKIE)", 2026-12-18. The card LBA-8 was
created from that request and has no other description.

State on master when grilled:

- Kotlin is 2.5.0 (`gradle/libs.versions.toml`), Gradle 9.9.4, AGP 9.5.3, Xcode 27.3 on the dev machine.
- SKIE 0.10.17 is applied in two places: the `lunabee.kmp-library-conventions` convention plugin (every KMP library)
  and `ios-demo/build.gradle.kts`. `buildSrc` pulls it with `implementation(libs.touchlabSkie)`.
- No Kotlin source uses a SKIE annotation or SKIE configuration. No Swift file uses a SKIE helper (`onEnum`,
  `Observing`, SKIE flows).
- The published iOS klibs only carry an empty `default/skie/swift/` folder from SKIE. Their API and their
  `.module` metadata do not mention SKIE.
- The only Swift consumer in the repo is the `libsIosDemo` Xcode app. Its Run Script calls
  `./gradlew :iosDemo:embedAndSignAppleFrameworkForXcode`. It imports `iosDemo` and uses `DemoRemoteDatasource`
  (ios-demo), `LBMonitoring` (monitoring-core), `LBRoomMonitoring` (monitoring-room) and `LBMonitoringMainController`
  (monitoring-ui, returns a `UIViewController`). It calls two `suspend` functions with `try await`.
- The app target deploys to iOS 18.2 and already sets `ENABLE_USER_SCRIPT_SANDBOXING = NO`. No CocoaPods, no
  KMP-NativeCoroutines, no XCFramework or KMMBridge packaging.

Decisions:

- **Remove SKIE everywhere.** Drop the plugin from the KMP convention plugin and from ios-demo, drop
  `libs.touchlabSkie` from `buildSrc` and the `touchlabSkie` entries from the version catalog. Swift export replaces it
  for the demo app.
- **Library frameworks stay.** The convention plugin keeps its `iosArm64` and `iosSimulatorArm64` static
  `binaries.framework` blocks. Libraries publish klibs, and consumers pick their own export mode, so the libraries get
  no `export { swift { } }` block. (autopilot assumption · most reversible option, nothing published changes)
- **No version bump, no changelog entry for the libraries.** Removing SKIE only drops an empty folder from the iOS
  klibs. No API, dependency or metadata changes for consumers. (autopilot assumption · AGENTS.MD bumps a module on a
  user-visible change or a moved transitive dependency, neither applies)
- **iOS demo on Swift export.** The demo moves from the ObjC framework (`embedAndSignAppleFrameworkForXcode`) to
  Swift export (`export { swift { } }` with `xcodeIntegration()`, Run Script `embedSwiftExportForXcode`). The
  implementer follows the `kotlin-native-swift-export-migration` skill, phases 1 to 6. The skill decides between a
  direct export from ios-demo and a thin umbrella module, by its own rule (`gradle-and-xcode.md` §1). The Swift module
  name stays `iosDemo` so `import iosDemo` keeps working.
- **Compose resources.** monitoring-ui ships Compose resources. The module that runs `embedSwiftExportForXcode`
  applies the Compose plugin and the Compose compiler plugin, so the `.app` keeps its `compose-resources/` folder.
- **API fixes stay iOS-only.** A Swift export failure is fixed in ios-demo or in the Swift files first. A fix in the
  `iosMain` of a published module is allowed with a minor bump of that module and a changelog line. A fix in
  `commonMain` of a published module changes Android and JVM consumers: the implementer stops and reports it
  instead. (autopilot assumption · skill rule "Fixes outside iOS are a decision")
- **Swift call sites follow the generated Swift.** `export(...)` lines and `ObjC` names (`.shared`, completion
  handlers) are rewritten to what the generated Swift file shows.
- **Wiki.** `build-and-publishing.md` and `common-libraries.md` stop saying the KMP libraries use SKIE, and say the
  iOS demo uses Swift export.

## Acceptance criteria

- [x] No Gradle file, version catalog entry or `buildSrc` dependency references SKIE (`co.touchlab.skie`,
  `touchlabSkie`).
- [x] `./gradlew assemble` and `./gradlew test` pass on the branch.
- [x] `./gradlew detekt` passes (full run, without `skipDependencySorting`, since Gradle and TOML files change).
- [x] The KMP libraries still compile their iOS targets: `compileKotlinIosSimulatorArm64` passes for every module that
  applies `lunabee.kmp-library-conventions`.
- [x] The `libsIosDemo` Xcode project builds for an iOS simulator with `xcodebuild`, and its Run Script calls
  `embedSwiftExportForXcode` instead of `embedAndSignAppleFrameworkForXcode`.
- [x] The built demo app contains `compose-resources/`.
- [x] The demo app launches on a simulator, the "Get dog fact!" button shows a fact, and "Consult logs (CMP)" opens
  the monitoring screen without a crash.
- [x] The wiki pages no longer describe SKIE as part of the build.

## Implementation

modules: 7 loaded · skills: kotlin-agent-skills:kotlin-native-swift-export-migration, lunabee-ios:ios-development

### Brick 1: drop SKIE

- Removed the SKIE plugin from `lunabee.kmp-library-conventions` and ios-demo, `libs.touchlabSkie` from `buildSrc`, and both `touchlabSkie` catalog entries. The library `binaries.framework` blocks stay.
- `AGENTS.MD` no longer says the KMP modules use SKIE.

### Brick 2: iOS demo on Swift export

- `ios-demo/build.gradle.kts`: `export { swift { moduleName = "iosDemo"; rootPackage = "com.lunabee.demo"; xcodeIntegration() } }` replaces the ObjC framework. Direct export, no umbrella module: the `api` dependencies are project modules only.
- `monitoring-room` moved from `api` to `implementation`. Exported in full, its `object LBRoomMonitoring { fun get() }` breaks the generated bridge: the no-arg member `get()` gets the same bridge name as the object accessor, and Xcode fails with `MonitoringRoom.swift:168: error: missing argument for parameter #1 in call`. New `DemoMonitoring` object in ios-demo `iosMain` wraps the call. Candidate Swift export bug, minimal case `object Foo { fun get(): Any = TODO() }`.
- `libsIosDemo` Run Script calls `:iosDemo:embedSwiftExportForXcode`. Deployment target 18.2 and script sandboxing `NO` were already set.
- `LBMonitoringView.swift` imports `MonitoringCore` and `MonitoringUi`, adds typealiases for `LBMonitoring` and `LBMonitoringMainController`, and calls `LBMonitoringMainController.shared.get(...)` and `DemoMonitoring.shared.monitoring`. `KtorMonitoringDemo.swift` needed no change.
- No published module changes, so no version bump and no changelog line.

## Review

### validation (autopilot)

LENSES: style ✓ · elegance ✓ · structure ✓ · correctness ✓ · topics: none matched

- 🟡 elegance `DemoMonitoring.kt:26`: `by lazy` redundant, a Kotlin/Native object already initializes on first access. Fixed (c1fc293).

Round 2: clean. Tools: `./gradlew detekt` (full) green before and after the fix.

## Verification

- `./gradlew assemble test -x :demo-wasm:assemble` green after the last fix. `:demo-wasm:kotlinWasmBinaryenSetup` fails on master too (binaryen repository added by unknown code), so it is excluded.
- `compileKotlinIosSimulatorArm64` green on the 29 KMP modules.
- `xcodebuild` Debug simulator build of `libsIosDemo` green through the skill's `verify.sh`, every check PASS, `compose-resources/` in the `.app`. Built with `ARCHS=arm64 ONLY_ACTIVE_ARCH=YES`: the generic simulator destination fails in the Compose plugin with `Unknown iOS simulator arch: 'x86_64'`.
- Runtime check on an iPhone 18 Pro simulator, iOS 27.3, Debug build of d1f8138 (Maestro): the home list shows "Ktor & Monitoring demo". "Get dog fact!" shows a fact. "Get a 404" shows "An expected error occurred". "Consult logs (CMP)" opens the monitoring screen with `Requests (2)`: `GET 200 api/v2/facts` and `GET 404 api/fa`. The app output has no Kotlin exception and no crash.
