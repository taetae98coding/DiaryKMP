import io.github.taetae98coding.diary.buildlogic.BuildLogic
import io.github.taetae98coding.diary.buildlogic.localProperties
import org.gradle.api.tasks.JavaExec
import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.primitive.kotlin)
    alias(libs.plugins.primitive.compose)
}

private val buildKonfigFlavor = providers.gradleProperty("buildkonfig.flavor").orElse("dev")
private val appName = buildKonfigFlavor.map { if (it == "dev") "DiaryDev" else "Diary" }
private val naverMapNcpKeyIdProperty = buildKonfigFlavor.map { "$it.naverMapNcpKeyId" }
private val googleMapApiKeyProperty = buildKonfigFlavor.map { "$it.web.googleMapApiKey" }
private val naverMapNcpKeyId =
    naverMapNcpKeyIdProperty.map { propertyName ->
        requireNotNull(localProperties().getProperty(propertyName)) {
            "$propertyName is missing from local.properties"
        }
    }
private val googleMapApiKey =
    googleMapApiKeyProperty.map { propertyName ->
        requireNotNull(localProperties().getProperty(propertyName)) {
            "$propertyName is missing from local.properties"
        }
    }

private val runJvmArgs =
    listOf(
        "-Dio.github.taetae98coding.diary.appName=${appName.get()}",
        "-Dio.github.taetae98coding.diary.naverMapNcpKeyId=${naverMapNcpKeyId.get()}",
        "-Dio.github.taetae98coding.diary.googleMapApiKey=${googleMapApiKey.get()}",
    )

// Mac App Store 빌드는 CI가 -Pdiary.mac.appStore=true와 프로비저닝 프로파일 경로를 넘길 때만 켠다.
private val isMacAppStore = providers.gradleProperty("diary.mac.appStore").map(String::toBoolean).orElse(false)
private val macProvisioningProfile = providers.gradleProperty("diary.mac.provisioningProfile")
private val macRuntimeProvisioningProfile = providers.gradleProperty("diary.mac.runtimeProvisioningProfile")
private val macAppResourcesDir = layout.buildDirectory.dir("macAppResources")
private val macPkgResourcesDir = layout.buildDirectory.dir("macPkgResources")
private val macMinimumSystemVersion = libs.versions.iosDeploymentTarget.get()

// 샌드박스 앱은 번들 밖에 풀어 둔 네이티브 라이브러리를 불러올 수 없으므로, SQLite 드라이버의 라이브러리를 번들 resources로 옮긴다.
private val prepareMacAppResources =
    tasks.register<Sync>("prepareMacAppResources") {
        val runtimeClasspath = configurations.named("jvmRuntimeClasspath")

        from(runtimeClasspath.map { classpath -> classpath.filter { file -> file.name.startsWith("sqlite-bundled-jvm") }.map(::zipTree) }) {
            include("natives/osx_arm64/libsqliteJni.dylib")
            eachFile { path = "macos-arm64/$name" }
            includeEmptyDirs = false
        }
        into(macAppResourcesDir)
    }

// App Store는 pkg의 product definition에 적힌 최소 OS가 앱의 LSMinimumSystemVersion과 같아야 받는다(ITMS 90264).
// Compose는 앱 이미지를 만들 때만 --resource-dir을 넘겨, 앱 이미지로 pkg를 만드는 jpackage가 기본값(10.11)을 적으므로 직접 넘긴다.
private val prepareMacPkgResources =
    tasks.register("prepareMacPkgResources") {
        val productDefinition = macPkgResourcesDir.map { directory -> directory.file("product-def.plist") }
        val minimumSystemVersion = macMinimumSystemVersion
        inputs.property("minimumSystemVersion", minimumSystemVersion)
        outputs.file(productDefinition)
        doLast {
            productDefinition.get().asFile.writeText(
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                <plist version="1.0">
                <dict>
                    <key>os</key>
                    <array>
                        <string>$minimumSystemVersion</string>
                    </array>
                </dict>
                </plist>
                """.trimIndent(),
            )
        }
    }

kotlin {
    jvm()

    sourceSets {
        commonMain {
            dependencies {
                implementation(projects.app.shared)
                implementation(projects.compose.core)
                implementation(libs.jetbrains.compose.ui)
            }
        }
    }
}

compose.desktop {
    application {
        mainClass = "${BuildLogic.NAMESPACE}.JvmAppKt"
        jvmArgs += runJvmArgs
        jvmArgs +=
            listOf(
                "--enable-native-access=ALL-UNNAMED",
                "-Dandroidx.sqlite.driver.bundled.path=\$APPDIR/resources",
            )

        // 앱이 리플렉션과 java.lang.foreign 바인딩에 기대므로, ProGuard 규칙을 맞추는 대신 줄이기를 끈다.
        buildTypes.release.proguard {
            isEnabled.set(false)
        }

        // 패키징 중 학습 실행으로 시작에 쓰는 클래스를 미리 담아 첫 실행부터 시작 시간을 줄인다.
        // App Store 빌드는 샌드박스로 서명된 뒤 학습 실행이 번들에 캐시를 쓰지 못해 켜지 않는다.
        if (!isMacAppStore.get()) {
            buildTypes.release.aot {
                mode = AotMode.AotPrebuild
            }
        }

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Pkg)
            packageName = appName.get()
            packageVersion = BuildLogic.VERSION_NAME
            includeAllModules = true
            appResourcesRootDir.set(macAppResourcesDir)

            macOS {
                iconFile.set(layout.projectDirectory.file("icons/diary.icns"))
                bundleID = buildKonfigFlavor.map { if (it == "dev") "${BuildLogic.NAMESPACE}.dev" else BuildLogic.NAMESPACE }.get()
                packageBuildVersion = BuildLogic.VERSION_CODE.toString()
                appCategory = "public.app-category.productivity"
                minimumSystemVersion = macMinimumSystemVersion
                infoPlist {
                    extraKeysRawXml =
                        """
                        <key>NSCameraUsageDescription</key>
                        <string>Allow camera access to scan QR codes.</string>
                        <key>ITSAppUsesNonExemptEncryption</key>
                        <false/>
                        """.trimIndent()
                }

                if (isMacAppStore.get()) {
                    appStore = true
                    entitlementsFile.set(layout.projectDirectory.file("macos/app.entitlements"))
                    runtimeEntitlementsFile.set(layout.projectDirectory.file("macos/runtime.entitlements"))
                    provisioningProfile.set(file(macProvisioningProfile.get()))
                    runtimeProvisioningProfile.set(file(macRuntimeProvisioningProfile.get()))
                }
            }
        }
    }
}

tasks.withType<AbstractJPackageTask>().matching { it.name.endsWith("Pkg") }.configureEach {
    if (isMacAppStore.get()) {
        dependsOn(prepareMacPkgResources)
        freeArgs.addAll(macPkgResourcesDir.map { directory -> listOf("--resource-dir", directory.asFile.absolutePath) })
    }
}

tasks.matching { it.name == "prepareAppResources" }.configureEach {
    dependsOn(prepareMacAppResources)
}

tasks.withType<JavaExec>().matching { it.name == "hotRunJvm" }.configureEach {
    jvmArgs(runJvmArgs)
}

// $APPDIR는 패키징된 앱의 실행기만 앱 경로로 바꾸므로, Gradle로 실행할 때는 이 경로를 빼서 드라이버가 jar 안의 라이브러리를 쓰게 한다.
tasks.withType<JavaExec>().matching { it.name == "run" }.configureEach {
    doFirst {
        jvmArgs = jvmArgs.orEmpty().filterNot { arg -> arg.startsWith("-Dandroidx.sqlite.driver.bundled.path=") }
    }
}
