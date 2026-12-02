/*
 * Copyright (c) 2026 Lunabee Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
        mavenLocal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://s01.oss.sonatype.org/content/repositories/snapshots/")
        }
        maven {
            // Parse SDK / ParseLiveQuery are published on JitPack only (used by :synchronization-parse-room).
            url = uri("https://jitpack.io")
            content {
                includeGroupByRegex("com\\.github\\.parse-community.*")
            }
        }
        exclusiveContent {
            forRepository {
                ivy("https://nodejs.org/dist") {
                    patternLayout {
                        artifact("v[revision]/[artifact](-v[revision]-[classifier]).[ext]")
                    }
                    metadataSources {
                        artifact()
                    }
                }
            }
            filter {
                includeModule("org.nodejs", "node")
            }
        }
        exclusiveContent {
            forRepository {
                ivy("https://github.com/yarnpkg/yarn/releases/download") {
                    patternLayout {
                        artifact("v[revision]/[artifact](-v[revision]).[ext]")
                    }
                    metadataSources {
                        artifact()
                    }
                }
            }
            filter {
                includeModule("com.yarnpkg", "yarn")
            }
        }
        mavenLocal()
    }
}

rootProject.name = "LBAndroid"

includeBuild("build-logic")

include(
    "demo-compose",
    "demo-cli",
    "demo-wasm",
    "ios-demo",
)

/**
 * Add module locate in ./compose folder. Subproject :compose will be used.
 */
fun addComposeModule(vararg projectRelPath: String) {
    projectRelPath.forEach { path ->
        val projectName = ":compose:${path.split(File.separator).last()}"
        val projectDir = File("compose/$path")
        addModule(projectName, projectDir)
    }
}

/**
 * Add module locate in ./common folder
 */
fun addCommonModule(vararg projectRelPath: String) {
    projectRelPath.forEach { path ->
        val projectName = ":${path.split(File.separator).last()}"
        val projectDir = File("common/$path")
        addModule(projectName, projectDir)
    }
}

fun addModule(path: String, projectDir: File, name: String = projectDir.name) {
    include(path)
    project(path).apply {
        this.projectDir = projectDir
        this.name = name
    }
}

addComposeModule(
    "material-color-utilities",
    "accessibility",
    "test/androidtest",
    "core",
    "crop",
    "foundation",
    "glance",
    "haptic",
    "image",
    "theme",
    "navigation",
    "test/robolectrictest",
    "presenter/presenter",
    "presenter/presenter-annotations",
    "presenter/presenter-hilt",
    "presenter/presenter-hilt-ksp",
    "presenter/presenter-koin",
    "presenter/presenter-koin-ksp",
    "presenter/presenter-ksp",
    "uifield/uifield-core",
    "uifield/uifield-countrypicker",
    "uifield/uifield-phonepicker",
    "uifield/uifield-form",
)

addCommonModule(
    "bom",
    "logger/logger-kermit",
    "logger/logger-kermit-crashlytics",
    "core/core",
    "core/core-compose",
    "core/core-android",
    "extension/extension",
    "extension/extension-android",
    "feedback/feedback-core",
    "feedback/feedback-plane",
    "feedback/feedback-test",
    "feedback/feedback-ui",
    "test/test-core",
    "test/test-room",
    "ktor/ktor-core",
    "ktor/ktor-kermit",
    "ktor/ktor-json",
    "loading/loading-core",
    "loading/loading-compose",
    "loading/loading-hilt",
    "loading/loading-koin",
    "migration/migration-core",
    "migration/migration-datastore",
    "monitoring/monitoring-core",
    "monitoring/monitoring-ktor",
    "monitoring/monitoring-okhttp",
    "monitoring/monitoring-room",
    "monitoring/monitoring-ui",
    "parse/parse-ktor",
    "parse/parse-ktor-test",
    "synchronization/synchronization-core",
    "synchronization/synchronization-core-datastore",
    "synchronization/synchronization-core-room",
    "synchronization/synchronization-parse-ktor-room",
    "synchronization/synchronization-parse-room",
    "synchronization/synchronization-events",
    "synchronization/synchronization-remote",
)
addModule(":loading-checks", File("common/loading/loading-compose/checks"), "loading-checks")
addModule(":synchronization-checks", File("common/synchronization/checks"), "synchronization-checks")
