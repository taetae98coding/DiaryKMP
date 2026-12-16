plugins {
    alias(libs.plugins.primitive.android.library)
}

kotlin {
    sourceSets {
        androidMain {
            dependencies {
                implementation(projects.compose.core)
                api(libs.jetbrains.compose.ui.test.junit4)
                api(libs.metrox.viewmodel)
            }
        }
    }
}
