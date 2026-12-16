@file:OptIn(ExperimentalSwiftExportDsl::class)

import org.jetbrains.kotlin.gradle.swiftexport.ExperimentalSwiftExportDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.primitive.kotlin)
    alias(libs.plugins.primitive.compose)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    export {
        swift {
            moduleName = "DiaryIos"
            rootPackage = "io.github.taetae98coding.diary"
            xcodeIntegration {}
        }
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.app.shared)
                implementation(projects.compose.core)
                implementation(projects.compose.qr)
                implementation(projects.core.navigation)
                implementation(projects.core.network.impl)
                implementation(projects.work.appaction)
                implementation(projects.work.fileUpload)
                implementation(libs.jetbrains.compose.ui)
            }
        }
    }
}
