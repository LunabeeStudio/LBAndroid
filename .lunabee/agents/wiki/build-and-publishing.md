# Build and Publishing

How modules built (convention plugins, per-module versions, KMP), checked (detekt), shipped to Maven Central via JReleaser.

Related: [[architecture]] · [[common-libraries]] · [[presenter]] · [[synchronization]] · [[compose-ui]] · [[feedback]]

## Toolchain

| Item | Value | Where |
|---|---|---|
| JDK / JVM target | 21 | `AndroidConfig.JDK_VERSION`, `JVM_TARGET` |
| compileSdk / targetSdk / minSdk | 37 / 37 / 23 (`SynchronizationMinSdk = 24`) | `buildSrc/src/main/kotlin/BuildConfigs.kt`, `AndroidConfig.kt` |
| Kotlin, AGP, KSP, JReleaser | catalog-managed | `gradle/libs.versions.toml` (Renovate updates, `renovate.json5`) |

## Two convention-plugin containers

| Container | Plugins | Classpath |
|---|---|---|
| `buildSrc/` | `lunabee.android-library-conventions`, `lunabee.android-compose-library-conventions`, `lunabee.kmp-library-conventions`, `lunabee.kmp-android-library-conventions`, `lunabee.kmp-jvm-library-conventions`, `lunabee.java-library-conventions`; plus `AndroidConfig`, `BuildConfigs`, `EnvConfig`, `SetAllSnapshotVersionTask`, `KotlinMultiplatformExtension.lunabeeWasmJs()` | AGP, Kotlin, Compose compiler plugin |
| `build-logic/` (`includeBuild`) | `lunabee.library-publish-conventions` | Dokka, JReleaser; reuses `../gradle/libs.versions.toml` |

- Why two: publishing moved out of `buildSrc` into `build-logic` during AGP 9 migration (#234). Build-time plugins (`buildSrc`) and publication plugins (`build-logic`) keep separate classpaths. Don't merge.
- Every library applies one platform convention **plus** `lunabee.library-publish-conventions`.
- `buildSrc` objects (`AndroidConfig`) visible in all module scripts, incl. `common/bom`.

### What each platform convention adds

- **android-library**: `compileSdk`/`minSdk`, JDK 21 toolchain, single `release` variant w/ sources jar, `kotlin-test-junit`, `allTests` (aggregated `TestReport`) / `cleanAllTests` tasks.
- **android-compose-library**: android-library + Kotlin Compose compiler plugin.
- **kmp-library**: Kotlin Multiplatform (no SKIE since LBA-8: consumers choose ObjC or Swift export); JDK 21 Kotlin toolchain (`jvmToolchain`) → `jvm` + KMP `android` bytecode = Java 21 whatever JDK runs Gradle (before #371 followed Gradle JDK: class file 70 on JDK 27); `iosArm64` + `iosSimulatorArm64` **static** frameworks named after project; JUnit platform; opt-ins `-Xexpect-actual-classes`, `ExperimentalTime`, `ExperimentalAtomicApi`. Extra targets (`jvm`, `macosArm64`, `linuxX64`, `mingwX64`, `lunabeeWasmJs()`) declared per module.
- **kmp-android-library**: kmp-library + `com.android.kotlin.multiplatform.library` (`android { }` target).
- **kmp-jvm-library**: kmp-library + `jvm()`.
- **`lunabeeWasmJs()`** (`buildSrc/src/main/kotlin/KotlinMultiplatformExtensionExt.kt`): `wasmJs { browser(); nodejs() }`, browser test task disabled (no headless Chrome on TeamCity) → tests run via `wasmJsNodeTest`. Kotlin downloads Node + Yarn: repos are `FAIL_ON_PROJECT_REPOS`, so `settings.gradle.kts` declares `exclusiveContent` ivy repos (`org.nodejs:node`, `com.yarnpkg:yarn`) and root `build.gradle.kts` nulls `downloadBaseUrl` of every project's wasm Node/Yarn spec. Binaryen (production `wasmJsBrowserDistribution`) not wired yet: same pattern if needed. `kotlin-js-store/wasm/yarn.lock` committed; dep change → `./gradlew kotlinWasmUpgradeYarnLock`.
- **java-library**: `java-library`, JDK 21, sources jar (KSP processors, annotations, color utils, lint-check projects). No `maven-publish` itself; lint-check projects skip publish conventions.

## Per-module versions

- Each module sets `version = AndroidConfig.<CONST>` in its `build.gradle.kts`; constants in `buildSrc/src/main/kotlin/AndroidConfig.kt`.
- Naming rule (comment in file): module name `UPPER_CASE`, `-` → `_`, suffix `_VERSION`. Compose modules get `LBC` prefix (`LBCCORE_VERSION`, `LBCPRESENTER_KSP_VERSION`).
- Families share version via aliasing or reuse: `LBCUIFIELD_{PHONE,COUNTRY}PICKER_VERSION = LBCUIFIELD_CORE_VERSION`, `MONITORING_* = MONITORING_CORE_VERSION`, `LBCPRESENTER_{KOIN,HILT}_KSP_VERSION = LBCPRESENTER_KSP_VERSION`, `SYNCHRONIZATION_{EVENTS,CORE_DATASTORE,CORE_ROOM,PARSE_ROOM,PARSE_KTOR_ROOM,REMOTE}_VERSION = SYNCHRONIZATION_CORE_VERSION`, `FEEDBACK_{PLANE,UI}_VERSION = FEEDBACK_CORE_VERSION` (`feedback-test` unpublished, no version); `CORE_VERSION`, `KTOR_VERSION`, `LOADING_VERSION`, `LOGGER_KERMIT_VERSION` used by several modules; `:synchronization-checks` uses `SYNCHRONIZATION_CORE_VERSION` directly.
- Presenter modules versioned independently: `LBCPRESENTER_VERSION`, `LBCPRESENTER_ANNOTATIONS_VERSION`, `LBCPRESENTER_HILT_VERSION`, `LBCPRESENTER_KOIN_VERSION`, `LBCPRESENTER_KSP_VERSION` (KSP processors alias it).
- Gotcha: `compose/crop` currently uses `LBCHAPTIC_VERSION`.
- Library version read at runtime → generate it, don't hand-sync: `feedback-core` task `generateFeedbackVersion` writes `FeedbackCoreVersion` from `AndroidConfig.FEEDBACK_CORE_VERSION` into `build/generated/feedbackVersion`, added as `commonMain` srcDir (sent in feedback metadata, see [[feedback]]).
- Rule matters for `setAllSnapshotVersion` (below), which derives constant names from project names.

## Versioning and changelog rules (AGENTS.MD)

- Semver per module. Major reserved for wide-reaching change (rewrite, API-surface redesign, migration consumers must plan). Narrow break (one removed symbol, dropped transitive dep, renamed param) = **minor** bump, flagged `**break:**` in changelog.
- Bump module **once per branch** — fold later work into existing unreleased bump.
- Module's transitive dependency moves → bump that module's minor too (e.g. synchronization adapters bumped with `synchronization-core`).
- Every user-visible change updates `CHANGELOG.MD`, and every release bumps BOM (`PLATFORM_VERSION`: patch when all module bumps are patches, else minor). Entry since BOM 4.25.0 (LBA-10): `## BOM <version> (<yyyy-mm-dd>)`, fenced block of released artifacts as Maven coordinates `group:artifact:version` (BOM line included), then bullets; breaking items prefixed `**break:**`. Older entries keep `## YYYY-MM-DD` + `Module version` lines.
- Why coordinates: Renovate reads root `CHANGELOG.MD` of default branch (POM SCM → GitHub repo). BOM dep matches version word in `##` header; module dep matches only when header holds `yyyy-mm-dd` date **and** a body line contains `group:artifact` + version. GitHub releases never match (tag `bom/<v>` ≠ `<v>`/`v<v>`/`<group:artifact>-<v>`).

## BOM versioning

- `common/bom` version = `AndroidConfig.bomVersion()`: env var `ANDROID_VERSION_NAME` (`EnvConfig.EnvVersionName`) if non-blank, else `PLATFORM_VERSION`.
- Constraints reference project versions → BOM always pins what's in `AndroidConfig.kt`. Pins every published module, `compose/*` included since 4.25.0 → every release bumps BOM. Contents: [[architecture]].

## Publishing (`build-logic/src/main/kotlin/lunabee.library-publish-conventions.gradle.kts`)

- Publication type inferred from applied plugins: **Kmp** (kotlin.multiplatform) > **Android** (`android-library`) > **Java** (`java-library`) > **Bom** (`java-platform`).
- Android/Java: `from(release|java)` + Dokka `javadoc` and `html-doc` jars (Dokka wired manually, Dokka#2956). KMP: one empty `javadoc` jar per publication (Dokka#1753). Bom: `javaPlatform` component.
- POM: Apache-2.0, Lunabee Studio org, GitHub `LunabeeStudio/LBAndroid` SCM.
- Signing: in-memory PGP from Gradle properties `signingKey` / `signingPassword`, only when `signingKey` set.
- Repositories: `staging` (local `build/staging-deploy`, JReleaser input) and `artifactory` (`https://artifactory.lunabee.studio/artifactory/libs-release-local`, `libs-snapshot-local` for `-SNAPSHOT` versions, URL set in `afterEvaluate` because module sets `version` after plugin applied). Artifactory credentials: env `ARTIFACTORY_USER` / `ARTIFACTORY_API_KEY` (TeamCity project params), else Gradle properties `artifactoryUsername` / `artifactoryPassword`. Plain `publish` hits both → CI calls `publishAllPublicationsToArtifactoryRepository` or `publishAllPublicationsToStagingRepository` explicitly.
- Hybrid release (Dec 2026, Maven Central publishing limits refused `feedback-plane` 1.0.1): every module version goes to Artifactory on each master push; Maven Central only gets batched releases, so intermediate versions can be Artifactory-only.
- Central flow: `maven-publish` writes to local staging repo `build/staging-deploy`; JReleaser (`mavenCentral` deployer, `https://central.sonatype.com/api/v1/publisher`, `active = RELEASE`) uploads it w/ `mavenCentralUsername` / `mavenCentralPassword`. GitHub release/tag disabled. `verifyPom = false` (jreleaser.github.io#85).
- **jreleaser#1746 workaround**: `applyMavenCentralRules = false` plus `artifactOverride { jar = false }` for `-iosarm64`, `-iossimulatorarm64`, `-macosarm64`, `-linuxx64`, `-mingwx64`, `-wasm-js`. Native and wasm targets produce klibs only; adding new native target to any module → add its override here (#299 fixed exactly this for desktop targets).
- Android publications depend on `bundleReleaseAar`.
- Root `build.gradle.kts` puts JReleaser plugin on buildscript classpath.
- Consumers add the Artifactory repo (anonymous read on `libs-release-local`, documented in `README.md`) to get versions not yet on Central. Consumers can resolve snapshots from `s01.oss.sonatype.org` (declared in `settings.gradle.kts`, documented in `README.md`).
- Validate in another local project with `./gradlew publishToMavenLocal`. `./dev publish-local [module…]` (`tools/cli`) does the same for named modules.

## Utility tasks

| Task | Defined in | Does |
|---|---|---|
| `publishList` | root `build.gradle.kts` | Prints `;`-joined names of projects with `publish` task (CI uses). |
| `:<path>:PrintCoordinates` | publish conventions | Prints `group:name:version`. |
| `setAllSnapshotVersion --buildNumber=N` | `buildSrc/.../SetAllSnapshotVersionTask.kt` | Rewrites `AndroidConfig.kt` **in place**: for every `maven-publish` project, appends `-alpha-<N>-<branch last segment>-SNAPSHOT` to constants matching `<NAME>_VERSION`. Regex unanchored → `LBC`-prefixed constants match; only `= "…"` literals rewritten, so aliases (`= SYNCHRONIZATION_CORE_VERSION`) follow their source; shared constants not named after project (e.g. `KTOR_VERSION`, `LOADING_VERSION`, `PLATFORM_VERSION`) untouched. |

## Detekt

- Root applies `studio.lunabee.plugin.detekt` (catalog alias `lbDetekt`) w/ Lunabee base config + `lunabee-detekt-config.yml`.
- `lunabee-detekt-config.yml`: `warningsAsErrors: true`; `AbsentOrWrongFileLicense` requires Apache-2.0 header on every source file.
- `compose/presenter/template/*` excluded.
- Run `./gradlew detekt -Pstudio.lunabee.detekt.skipDependencySorting` by default; drop flag when any `*.gradle*` or `*.toml` changed (AGENTS.MD). Fix warnings, never suppress.

## CI

- TeamCity project `LunabeeStudio_Android_LunabeeComposeAndroid` on `ci-android.lunabee.studio`; inspect with `teamcity` CLI. Pipeline config not stored in repo: jobs in `LunabeeStudio/TeamCity_Config` (template `Android_LunabeeComposeAndroid_MavenCentralPublish.kt`, LBAndroid job `Android_LunabeeComposeAndroid_Publish.kt` overriding "Tag release" + "Github release", `Android_LunabeeComposeAndroid_PullRequest.kt`), scripts in `LunabeeStudio/CI_Android` (`jreleaser_publish.py`, `bom_release.py`).
- Publishing jobs: each master push publishes unpublished versions to Artifactory (`--target=artifactory`), then `bom_release.py tag` pushes `bom/<version>` (per-module tags stopped at BOM 4.24.0; old tags stay) and `bom_release.py release` creates one GitHub release `LBAndroid BOM <version>`; a separate monthly/manual job publishes the current versions missing from Maven Central (`--target=central`, no tag or release).
- Release body (`bom_release.py` of CI_Android, LBAndroid only; LBGradlePlugins keeps per-module tags + `github_release.py`): Claude (Sonnet, low effort, no tools) writes summary → breaking changes with what to do → other changes from the `## BOM <version>` entry; script appends module table (generated BOM POM diffed against previous `bom/` POM on Artifactory, `-jvm` folded, new artifacts marked `new`) and compare link to previous `bom/` tag. Claude fails → raw entry, build green. Slack #android-library-release-and-news gets it via GitHub RSS (first lines only → summary first).
- PR build step "BOM version check" (`bom_release.py check`): fails when a module version is unpublished on Artifactory but BOM version is, when first `##` header is not `## BOM <version> (<date>)`, or when an unpublished version has no coordinates line in that entry. Runs right after PR init (`stepsOrder`), before build. Changelog without any `## BOM` entry + nothing to publish → pass (PRs forked before LBA-10). Warnings = `##teamcity[message status='WARNING']`.
- Maven Central limits (https://central.sonatype.org/publish/maven-central-publishing-limits/): monthly per-organization caps on file count, release size, release count; past limit + 30-day grace → publish refused. JReleaser only logs `Unexpected error` after `Publishing deployment <id>`; real reason in `build/jreleaser/trace.log` on the agent or the Portal deployment page. Refused deployments stay `VALIDATED` in the Portal: drop them before retrying.
- Dependency updates arrive as Renovate PRs.