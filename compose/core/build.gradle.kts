plugins {
    alias(libs.plugins.convention.compose)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.compose.icon)
                api(projects.compose.theme)
                implementation(projects.library.composeUi)
                implementation(libs.coil.compose)
                implementation(libs.jetbrains.lifecycle.runtime.compose)
                implementation(libs.jetbrains.lifecycle.viewmodel.compose)
                implementation(libs.markdown.renderer.m3)
                api(libs.androidx.paging.compose)
                api(libs.jetbrains.compose.material3.adaptive.navigation3)
                api(libs.kotlinx.datetime)
            }
        }

        jvmMain {
            dependencies {
                implementation(projects.library.appkit)
            }
        }

        androidHostTest {
            dependencies {
                implementation(libs.androidx.lifecycle.runtime.testing)
            }
        }
    }
}
