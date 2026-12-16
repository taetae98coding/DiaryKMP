plugins {
    alias(libs.plugins.primitive.kmp)
    alias(libs.plugins.primitive.kotest)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(libs.kotlinx.datetime)
                implementation(projects.library.kotlin)
            }
        }
    }
}
