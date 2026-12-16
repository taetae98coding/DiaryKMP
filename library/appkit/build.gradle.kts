plugins {
    alias(libs.plugins.convention.library.macos)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.library.objc)
            }
        }
    }
}
