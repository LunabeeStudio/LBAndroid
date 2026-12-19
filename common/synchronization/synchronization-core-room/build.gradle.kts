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
        iosTest.dependencies {
            implementation(project.dependencies.platform(libs.kotlinxCoroutinesBom))

            implementation(libs.kotlinTest)
            implementation(libs.kotlinxCoroutinesTest)
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidxRoom3Compiler)
    add("kspIosArm64", libs.androidxRoom3Compiler)
    add("kspIosSimulatorArm64", libs.androidxRoom3Compiler)

    lintPublish(projects.synchronizationChecks)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}
