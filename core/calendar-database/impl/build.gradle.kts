plugins {
    alias(libs.plugins.convention.core.impl)
    alias(libs.plugins.primitive.android.library)
    alias(libs.plugins.primitive.room)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.library.room3)
                implementation(libs.androidx.sqlite.bundled)
                api(libs.androidx.room3.runtime)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.dataTesting)
                implementation(projects.core.testing)
            }
        }

        jvmMain {
            dependencies {
                implementation(projects.library.applicationSupport)
            }
        }

        iosMain {
            dependencies {
                implementation(projects.library.applicationSupport)
            }
        }
    }
}
