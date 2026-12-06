plugins {
    alias(libs.plugins.primitive.kmp)
    alias(libs.plugins.primitive.android.host.test)
    alias(libs.plugins.primitive.kotest)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.coroutines.core)
            }
        }

        jvmMain {
            dependencies {
                implementation(projects.library.avfoundation)
                implementation(projects.library.usernotifications)
            }
        }
    }
}
