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

import org.gradle.api.internal.catalog.DelegatingProjectDependency

plugins {
    `java-platform`
    id("lunabee.library-publish-conventions")
}

val rootProjectGroup: String = "studio.lunabee"
description = "Lunabee libraries bill of materials"
version = AndroidConfig.bomVersion()

dependencies {
    constraints {
        addModule(projects.compose.accessibility)
        addModule(projects.compose.androidtest)
        addModule(projects.compose.core)
        addModule(projects.compose.crop)
        addModule(projects.compose.foundation)
        addModule(projects.compose.glance)
        addModule(projects.compose.haptic)
        addModule(projects.compose.image)
        addModule(projects.compose.materialColorUtilities)
        addModule(projects.compose.navigation)
        addModule(projects.compose.presenter)
        addModule(projects.compose.presenterAnnotations)
        addModule(projects.compose.presenterHilt)
        addModule(projects.compose.presenterHiltKsp)
        addModule(projects.compose.presenterKoin)
        addModule(projects.compose.presenterKoinKsp)
        addModule(projects.compose.presenterKsp)
        addModule(projects.compose.robolectrictest)
        addModule(projects.compose.theme)
        addModule(projects.compose.uifieldCore)
        addModule(projects.compose.uifieldCountrypicker)
        addModule(projects.compose.uifieldForm)
        addModule(projects.compose.uifieldPhonepicker)
        addJvmModule(projects.core)
        addModule(projects.coreAndroid)
        addModule(projects.coreCompose)
        addModule(projects.extension)
        addModule(projects.extensionAndroid)
        addModule(projects.feedbackCore)
        addModule(projects.feedbackPlane)
        addModule(projects.feedbackUi)
        addJvmModule(projects.ktorCore)
        addJvmModule(projects.ktorJson)
        addJvmModule(projects.ktorKermit)
        addModule(projects.loadingCompose)
        addModule(projects.loadingChecks)
        addJvmModule(projects.loadingCore)
        addModule(projects.loadingHilt)
        addModule(projects.loadingKoin)
        addJvmModule(projects.loggerKermit)
        addModule(projects.loggerKermitCrashlytics)
        addJvmModule(projects.migrationCore)
        addJvmModule(projects.migrationDatastore)
        addModule(projects.testCore)
        addModule(projects.testRoom)
        addModule(projects.monitoringCore)
        addModule(projects.monitoringKtor)
        addModule(projects.monitoringOkhttp)
        addModule(projects.monitoringRoom)
        addModule(projects.monitoringUi)
        addJvmModule(projects.parseKtor)
        addJvmModule(projects.parseKtorTest)
        addJvmModule(projects.synchronizationCore)
        addModule(projects.synchronizationEvents)
        addJvmModule(projects.synchronizationCoreDatastore)
        addModule(projects.synchronizationCoreRoom)
        addModule(projects.synchronizationParseKtorRoom)
        addModule(projects.synchronizationParseRoom)
        addJvmModule(projects.synchronizationRemote)
    }
}

private fun DependencyConstraintHandlerScope.addModule(module: DelegatingProjectDependency) {
    this@addModule.api(module)
}

private fun DependencyConstraintHandlerScope.addJvmModule(module: DelegatingProjectDependency) {
    addModule(module)
    this@addJvmModule.api(mapOf("group" to module.group, "name" to module.name + "-jvm", "version" to module.version))
}
