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

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * Copyright © 2022 Lunabee Studio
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
 *
 * AndroidConfig.kt
 * Lunabee Compose
 *
 * Created by Lunabee Studio / Date - 4/8/2022 - for the Lunabee Compose library.
 */

@Suppress("PropertyName")
object AndroidConfig {
    const val VersionCode: Int = 1
    const val VersionName: String = BuildConfigs.LunabeeCompose

    const val CompileSdk: Int = BuildConfigs.CompileSdk
    const val CompileSdkMinor: Int = 2
    const val TargetSdk: Int = CompileSdk
    const val MinSdk: Int = BuildConfigs.MinSdk

    /** The synchronization modules rely on API 24 network callbacks (`registerDefaultNetworkCallback`). */
    const val SynchronizationMinSdk: Int = 24

    /** The Compose Multiplatform UI modules (`feedback-ui`, `monitoring-ui`) require API 24 since Compose Multiplatform 1.13. */
    const val ComposeMultiplatformMinSdk: Int = 24

    // ⚠️ Match module name in UPPER_CASE ('-' -> '_')
    const val LBCCORE_VERSION: String = "1.14.0"
    const val LBCFOUNDATION_VERSION: String = "1.12.0"
    const val LBCANDROIDTEST_VERSION: String = "1.15.0"
    const val LBCACCESSIBILITY_VERSION: String = "1.14.0"
    const val LBCTHEME_VERSION: String = "1.10.0"
    const val MATERIAL_COLOR_UTILITIES_VERSION: String = "1.10.0"
    const val LBCHAPTIC_VERSION: String = "1.8.0"
    const val LBCUIFIELD_CORE_VERSION: String = "2.0.1"
    const val LBCUIFIELD_PHONEPICKER_VERSION: String = LBCUIFIELD_CORE_VERSION
    const val LBCUIFIELD_COUNTRYPICKER_VERSION: String = LBCUIFIELD_CORE_VERSION
    const val LBCUIFIELD_FORM_VERSION: String = "0.9.0"
    const val LBCIMAGE_VERSION: String = "1.9.2"
    const val LBCGLANCE_VERSION: String = "1.6.0"
    const val LBCPRESENTER_VERSION: String = "2.1.0"
    const val LBCPRESENTER_ANNOTATIONS_VERSION: String = "2.0.0"
    const val LBCPRESENTER_HILT_VERSION: String = "2.1.0"
    const val LBCPRESENTER_KOIN_VERSION: String = "2.1.0"
    const val LBCPRESENTER_KSP_VERSION: String = "2.1.0"
    const val LBCPRESENTER_KOIN_KSP_VERSION: String = LBCPRESENTER_KSP_VERSION
    const val LBCPRESENTER_HILT_KSP_VERSION: String = LBCPRESENTER_KSP_VERSION
    const val LBCNAVIGATION_VERSION: String = "1.1.0"
    const val LBCROBOLECTRICTEST_VERSION: String = "1.1.0"
    const val LOGGER_KERMIT_VERSION: String = "4.11.0"
    const val CORE_VERSION: String = "4.12.0"
    const val EXTENSIONS_VERSION: String = "4.11.0"
    const val TEST_CORE_VERSION: String = "4.9.0"
    const val TEST_ROOM_VERSION: String = "1.0.0"
    const val KTOR_VERSION: String = "4.11.0"
    const val PARSE_KTOR_VERSION: String = "1.1.0"
    const val PARSE_KTOR_TEST_VERSION: String = PARSE_KTOR_VERSION
    const val LOADING_VERSION: String = "4.10.1"
    const val FEEDBACK_CORE_VERSION: String = "1.0.0"
    const val FEEDBACK_PLANE_VERSION: String = FEEDBACK_CORE_VERSION
    const val FEEDBACK_UI_VERSION: String = "1.1.0"
    const val MIGRATION_CORE_VERSION: String = "1.0.0"
    const val MIGRATION_DATASTORE_VERSION: String = MIGRATION_CORE_VERSION
    const val PLATFORM_VERSION: String = "4.23.0"
    const val EXTENSIONS_ANDROID_VERSION: String = "4.9.0"
    const val MONITORING_CORE_VERSION: String = "4.10.0"
    const val MONITORING_KTOR_VERSION: String = MONITORING_CORE_VERSION
    const val MONITORING_OKHTTP_VERSION: String = MONITORING_CORE_VERSION
    const val MONITORING_ROOM_VERSION: String = MONITORING_CORE_VERSION
    const val MONITORING_UI_VERSION: String = "4.11.0"
    const val SYNCHRONIZATION_CORE_VERSION: String = "2.3.0"
    const val SYNCHRONIZATION_EVENTS_VERSION: String = SYNCHRONIZATION_CORE_VERSION
    const val SYNCHRONIZATION_CORE_DATASTORE_VERSION: String = SYNCHRONIZATION_CORE_VERSION
    const val SYNCHRONIZATION_CORE_ROOM_VERSION: String = SYNCHRONIZATION_CORE_VERSION
    const val SYNCHRONIZATION_PARSE_ROOM_VERSION: String = SYNCHRONIZATION_CORE_VERSION
    const val SYNCHRONIZATION_PARSE_KTOR_ROOM_VERSION: String = SYNCHRONIZATION_CORE_VERSION
    const val SYNCHRONIZATION_REMOTE_VERSION: String = SYNCHRONIZATION_CORE_VERSION

    val JDK_VERSION: JavaVersion = JavaVersion.VERSION_21
    val JVM_TARGET: JvmTarget = JvmTarget.JVM_21

    fun bomVersion(): String = System.getenv(EnvConfig.EnvVersionName)?.takeIf { it.isNotBlank() } ?: PLATFORM_VERSION
}
