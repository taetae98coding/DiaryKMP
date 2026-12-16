package io.github.taetae98coding.diary.buildlogic.convention

import io.github.taetae98coding.diary.buildlogic.primitive.KotestPrimitivePlugin
import io.github.taetae98coding.diary.buildlogic.primitive.KotlinPrimitivePlugin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal class LibraryMacosConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            configurePlugin()
            configureTargets()
            configureJvmTest()
        }
    }

    private fun Project.configurePlugin() {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply(KotlinPrimitivePlugin::class.java)
        pluginManager.apply(KotestPrimitivePlugin::class.java)
    }

    private fun Project.configureTargets() {
        extensions.configure<KotlinMultiplatformExtension> {
            jvm()
        }
    }

    private fun Project.configureJvmTest() {
        val isMacOsProvider = providers.systemProperty("os.name").map { it.startsWith("Mac") }

        tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach {
            val isMacOs = isMacOsProvider.getOrElse(false)
            onlyIf("macOS 시스템 프레임워크가 필요하다") { isMacOs }
        }
    }
}
