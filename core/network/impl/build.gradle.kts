plugins {
    alias(libs.plugins.convention.core.network)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.core.supabase.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.dataTesting)
                implementation(projects.core.testing)
            }
        }

        iosMain {
            dependencies {
                implementation(projects.library.coroutines)
            }
        }

        jvmTest {
            dependencies {
                implementation(ktorLibs.client.contentNegotiation)
                implementation(ktorLibs.serialization.kotlinx.json)
            }
        }
    }
}
