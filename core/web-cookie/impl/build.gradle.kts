plugins {
    alias(libs.plugins.convention.core.impl)
    alias(libs.plugins.primitive.android.host.test)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
            }
        }

        androidMain {
            dependencies {
                implementation(libs.androidx.webkit)
            }
        }

        jvmMain {
            dependencies {
                implementation(projects.library.webkit)
            }
        }

        androidHostTest {
            dependencies {
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}
