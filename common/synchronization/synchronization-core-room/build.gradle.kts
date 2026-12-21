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

plugins {
    id("lunabee.kmp-android-library-conventions")
    id("lunabee.library-publish-conventions")
    alias(libs.plugins.androidxRoom3)
    alias(libs.plugins.ksp)
}

description = "Room-backed cursor storage for the Lunabee synchronization engine"
version = AndroidConfig.SYNCHRONIZATION_CORE_ROOM_VERSION

kotlin {
    android {
        namespace = "studio.lunabee.synchronization.room"
        minSdk = AndroidConfig.SynchronizationMinSdk

        withHostTest {
        }
    }

    sourceSets {
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }

        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.kotlinxCoroutinesBom))

            api(libs.androidxRoom3Runtime)
            api(libs.androidxSqliteBundled)
            implementation(libs.kotlinxCoroutinesCore)

            api(projects.synchronizationCore)
        }
        commonTest.dependencies {
            implementation(project.dependencies.platform(libs.kotlinxCoroutinesBom))

            implementation(libs.kotlinTest)
            implementation(libs.kotlinxCoroutinesTest)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.androidxTestCoreKtx)
            implementation(libs.robolectric)
        }
    }
}

val sqliteHostNative: Configuration by configurations.creating {
    isTransitive = false
}

dependencies {
    add("kspAndroid", libs.androidxRoom3Compiler)
    add("kspIosArm64", libs.androidxRoom3Compiler)
    add("kspIosSimulatorArm64", libs.androidxRoom3Compiler)
    sqliteHostNative(libs.androidxSqliteBundledJvm)

    lintPublish(projects.synchronizationChecks)
}

val extractSqliteHostNative: TaskProvider<Sync> = tasks.register<Sync>("extractSqliteHostNative") {
    from(sqliteHostNative.elements.map { jars -> jars.map { zipTree(it) } })
    include("natives/**")
    into(layout.buildDirectory.dir("sqliteHostNative"))
}

tasks.withType<Test>().configureEach {
    useJUnit()
    val osName = System.getProperty("os.name").lowercase()
    val isArm = System.getProperty("os.arch") in setOf("aarch64", "arm64")
    val (nativeFolder, nativeName) = when {
        osName.contains("mac") -> "osx_arm64" to "libsqliteJni.dylib"
        osName.contains("linux") && isArm -> "linux_arm64" to "libsqliteJni.so"
        osName.contains("linux") -> "linux_x64" to "libsqliteJni.so"
        else -> "windows_x64" to "sqliteJni.dll"
    }
    val nativeDirectory = layout.buildDirectory.dir("sqliteHostNative/natives/$nativeFolder").get().asFile
    dependsOn(extractSqliteHostNative)
    systemProperty("androidx.sqlite.driver.bundled.path", nativeDirectory.absolutePath)
    systemProperty("androidx.sqlite.driver.bundled.name", nativeName)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}
