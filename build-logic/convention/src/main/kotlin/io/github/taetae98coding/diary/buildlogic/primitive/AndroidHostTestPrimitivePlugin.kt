@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

package io.github.taetae98coding.diary.buildlogic.primitive

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import io.github.taetae98coding.diary.buildlogic.library
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.invoke
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal class AndroidHostTestPrimitivePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            configurePlugin()
            configureHostTest()
            configureDependencies()
            configureTestHeap()
        }
    }

    private fun Project.configurePlugin() {
        pluginManager.apply(AndroidLibraryPrimitivePlugin::class.java)
    }

    private fun Project.configureHostTest() {
        extensions.configure<KotlinMultiplatformExtension> {
            extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                withHostTest {
                    isIncludeAndroidResources = true
                }
            }
        }
    }

    private fun Project.configureDependencies() {
        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets {
                getByName("androidHostTest") {
                    dependencies {
                        implementation(kotlin("test"))
                        implementation(library("robolectric"))
                    }
                }
            }
        }
    }

    private fun Project.configureTestHeap() {
        tasks.withType<Test>().configureEach {
            maxHeapSize = HOST_TEST_MAX_HEAP_SIZE
        }
    }
}

private const val HOST_TEST_MAX_HEAP_SIZE = "2g"
