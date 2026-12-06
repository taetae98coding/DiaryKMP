package io.github.taetae98coding.diary.buildlogic.primitive

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.kotlinExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinBasePlugin
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

internal class KotlinPrimitivePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            configurePlugin()
            configureExplicitApi()
            configureLanguageFeatures()
            configureDetekt()
        }
    }

    private fun Project.configurePlugin() {
        pluginManager.apply("dev.detekt")
    }

    private fun Project.configureExplicitApi() {
        plugins.withType<KotlinBasePlugin>().configureEach {
            kotlinExtension.explicitApi()
        }
    }

    private fun Project.configureLanguageFeatures() {
        tasks.withType<KotlinCompilationTask<*>>().configureEach {
            compilerOptions.freeCompilerArgs.addAll(EXPERIMENTAL_LANGUAGE_FEATURES)
        }
    }

    private fun Project.configureDetekt() {
        extensions.configure<DetektExtension> {
            source.setFrom(layout.projectDirectory.dir("src"))
            config.setFrom(layout.settingsDirectory.file("config/detekt/detekt.yml"))
            basePath.set(layout.settingsDirectory)

            buildUponDefaultConfig.set(true)
            parallel.set(true)
        }

        // detekt는 explicit API 모드를 main 컴파일·소스셋 태스크에만 전달하고 고치지 않기로 했으므로(https://github.com/detekt/detekt/issues/9063)
        // 집계 태스크에 직접 전달해 RedundantVisibilityModifier가 public 선언을 오탐하지 않게 한다.
        // 컴파일 태스크는 컴파일러 인자를 convention으로 받으므로 add가 그 값을 지우지 않게 집계 태스크에만 둔다.
        tasks.named<Detekt>("detekt") {
            freeCompilerArgs.add("-Xexplicit-api=strict")
        }
    }

    private companion object {
        val EXPERIMENTAL_LANGUAGE_FEATURES =
            listOf(
                "-Xcompanion-blocks-and-extensions",
                "-Xfull-value-classes",
                "-Xcollection-literals",
                "-Xexplicit-context-arguments",
                "-Xstrict-equality-for-structural-classes",
            )
    }
}
