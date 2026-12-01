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
}

description = "Synchronization events listeners for the Lunabee synchronization engine"
version = AndroidConfig.SYNCHRONIZATION_EVENTS_VERSION

kotlin {
    android {
        namespace = "studio.lunabee.synchronization.events"
        minSdk = AndroidConfig.SynchronizationMinSdk

        withHostTest {
        }
    }

    sourceSets {
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }

        androidMain.dependencies {
            implementation(libs.androidxLifecycleProcess)
            implementation(libs.kotlinxCoroutinesAndroid)
        }

        commonMain.dependencies {
            implementation(project.dependencies.platform(libs.kotlinxCoroutinesBom))

            implementation(libs.kotlinxCoroutinesCore)

            implementation(projects.loggerKermit)
            implementation(projects.synchronizationCore)
        }

        getByName("androidHostTest").dependencies {
            implementation(project.dependencies.platform(libs.junitJupiterBom))

            implementation(libs.junit4)
            runtimeOnly(libs.junitVintageEngine)
            implementation(libs.kotlinTest)
            implementation(libs.kotlinxCoroutinesTest)
            implementation(libs.robolectric)
        }
    }
}
