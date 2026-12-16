plugins {
    alias(libs.plugins.primitive.kmp)
}

kotlin {
    sourceSets {
        jvmMain {
            dependencies {
                api(projects.logger.crashlytics.api)

                implementation(libs.mockk)
            }
        }
    }
}
