plugins {
    alias(libs.plugins.convention.feature.ui)
}

kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.compose.list)
                api(projects.compose.memo)
                api(projects.compose.tag)
                implementation(projects.domain.sync)
                api(projects.domain.tag)
                implementation(projects.feature.tag.api)
            }
        }

        commonTest {
            dependencies {
                implementation(projects.core.testing)
            }
        }

        jvmTest {
            dependencies {
                implementation(projects.domain.memo)
                implementation(libs.androidx.paging.testing)
            }
        }
    }
}
