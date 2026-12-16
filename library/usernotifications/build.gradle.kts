plugins {
    alias(libs.plugins.convention.library.macos)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.library.objc)
                implementation(libs.kotlinx.coroutines.core)
            }
        }
    }
}
