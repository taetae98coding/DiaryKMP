plugins {
    alias(libs.plugins.primitive.kmp)
    alias(libs.plugins.primitive.kotest)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.coroutines.core)

                implementation(projects.logger.console.api)
            }
        }

        jvmTest {
            dependencies {
                implementation(projects.logger.testing)
            }
        }
    }
}
