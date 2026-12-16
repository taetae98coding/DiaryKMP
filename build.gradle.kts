plugins {
    alias(libs.plugins.build.konfig) apply false
    alias(libs.plugins.dependency.guard) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.androidx.room3) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.firebase.performance) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.jetbrains.compose) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.project.guard)
    alias(libs.plugins.spotless)
}

spotless {
    kotlin {
        target("**/*.kt")
        // 외부에서 가져온 참고 코드는 원본 그대로 두어 다음 버전으로 갱신할 때 차이가 생기지 않게 한다.
        targetExclude("**/build/**", ".claude/vendor/android-skills/**")
        ktlint()
        trimTrailingWhitespace()
    }

    kotlinGradle {
        target("**/*.gradle.kts")
        targetExclude("**/build/**")
        ktlint()
        trimTrailingWhitespace()
    }
}

projectGuard {
    // 하위 프로젝트를 평가하지 않도록 settings가 정한 경로와 build 파일이 있는지만 읽는다.
    val modulePaths = subprojects.filter { it.buildFile.exists() }.map { it.path }.sorted()

    fun modulesIn(
        prefix: String,
        suffix: String = "",
    ) = modulePaths.filter { it.startsWith(prefix) && it.endsWith(suffix) }

    fun existing(path: String): String {
        check(modulesIn(path).isNotEmpty()) {
            "projectGuard 규칙의 대상 경로에 모듈이 없다: $path. 모듈을 옮기거나 지웠으면 루트 build.gradle.kts의 projectGuard 블록에서 이 경로를 고친다."
        }
        return path
    }

    val coreApi = modulesIn(":core:", ":api")
    val coreImpl = modulesIn(":core:", ":impl")
    val featureApi = modulesIn(":feature:", ":api")
    val featureUi = modulesIn(":feature:", ":ui")
    val loggerApi = modulesIn(":logger:", ":api")
    val loggerImpl = modulesIn(":logger:", ":impl")
    val loggerContract = loggerApi + ":logger:core"

    val fixture = ":library:fixture"
    val modelTesting = ":core:testing"
    val entityTesting = ":core:data-testing"
    val loggerTesting = ":logger:testing"

    val restricted = mutableListOf<String>()

    fun allowOnly(
        module: String,
        why: String,
        allowed: List<String>,
    ) {
        restricted += existing(module)
        restrictModule(module) {
            reason(why)
            allow(*allowed.toTypedArray())
            allowExternalLibraries()
        }
    }

    fun usedOnlyBy(
        dependency: String,
        why: String,
        consumers: List<String>,
    ) {
        restrictDependency(existing(dependency)) {
            reason(why)
            allow(*consumers.toTypedArray())
        }
    }

    val screenAllowed = featureApi + loggerContract + listOf(":feature:core", ":compose:", ":domain:", ":core:model", ":core:navigation", ":core:permission", modelTesting, ":library:", loggerTesting)
    val featureWebUi = ":feature:web:ui"
    (featureUi + ":feature:core" - featureWebUi).forEach {
        allowOnly(it, "feature의 화면 구현은 다른 화면의 구현과 데이터 계층을 모르고 feature api의 화면 키, compose 컴포넌트, domain 계약, 모델로만 만든다.", screenAllowed)
    }
    allowOnly(
        featureWebUi,
        "feature:web:ui는 다른 화면 구현이 쓰는 것에 더해, WebView가 연 주소를 콜백 안에서 바로 기록하려고 core:web-cookie:api만 데이터 소스 계약으로 쓴다.",
        screenAllowed + ":core:web-cookie:api",
    )
    featureApi.forEach {
        allowOnly(it, "feature api는 다른 모듈이 화면을 여는 데 필요한 화면 키만 두므로 core:navigation에만 의존한다.", listOf(":core:navigation", fixture))
    }

    allowOnly(
        ":compose:",
        "compose 컴포넌트는 화면과 데이터 계층을 모르고 모델과 domain의 순수 함수로만 그린다.",
        loggerContract + listOf(":compose:", ":domain:", ":core:model", ":core:permission", modelTesting, ":library:"),
    )
    allowOnly(
        ":domain:",
        "domain은 Repository와 Manager 계약을 선언하는 쪽이므로 그 구현인 data, work와 데이터 소스, 화면을 참조하지 않는다.",
        loggerContract + listOf(":domain:", ":core:model", modelTesting, ":library:", loggerTesting),
    )
    allowOnly(
        ":data:",
        "data는 domain 계약을 core api의 데이터 소스 계약으로 구현하므로 데이터 소스 구현, work, 화면을 참조하지 않는다.",
        coreApi + loggerContract + listOf(":data:", ":domain:", ":core:model", modelTesting, entityTesting, ":library:", loggerTesting),
    )
    allowOnly(
        ":work:",
        "work는 domain 계약과 core api로 작업을 구현하므로 data와 화면을 참조하지 않고, work 사이에서는 공용 액션인 work:appaction에만 의존한다.",
        coreApi + loggerContract + listOf(":work:appaction", ":domain:", ":core:model", ":core:navigation", modelTesting, entityTesting, ":library:", loggerTesting),
    )

    coreApi.forEach {
        allowOnly(it, "core api는 데이터 소스 계약과 그 계약이 주고받는 타입만 두므로 모델과 library에만 의존한다.", listOf(":core:model", ":library:"))
    }
    val coreImplAllowed = coreApi + loggerContract + listOf(":core:model", modelTesting, entityTesting, ":library:", loggerTesting)
    val coreFcmImpl = ":core:fcm:impl"
    (coreImpl - coreFcmImpl).forEach {
        allowOnly(it, "core impl은 core api 계약의 구현이므로 domain, data, work, 화면과 다른 core impl을 참조하지 않는다.", coreImplAllowed)
    }
    allowOnly(
        coreFcmImpl,
        "core:fcm:impl은 다른 core impl이 쓰는 것에 더해, 원격 알림이 여는 화면 주소를 만들려고 core:navigation만 쓴다.",
        coreImplAllowed + ":core:navigation",
    )
    allowOnly(
        ":core:model",
        "core:model은 모든 계층이 함께 쓰는 모델이므로 library에만 의존한다. core:testing이 core:model에 의존하므로 core:model의 테스트도 core:testing을 쓰지 않는다.",
        listOf(":library:"),
    )
    allowOnly(":core:navigation", "core:navigation은 화면을 모르는 모듈도 쓰는 화면 키와 주소만 두므로 다른 모듈에 의존하지 않는다.", listOf(fixture))
    allowOnly(":core:permission", "core:permission은 권한을 확인하고 요청하는 플랫폼 기능만 두므로 library에만 의존한다.", listOf(":library:"))
    allowOnly(
        modelTesting,
        "core:testing은 모든 계층의 테스트가 쓰는 모델 규칙이므로 모델과 library에만 의존하고 엔티티가 있는 core api를 참조하지 않는다.",
        listOf(":core:model", ":library:"),
    )
    allowOnly(
        entityTesting,
        "core:data-testing은 core api의 엔티티 규칙을 두므로 core api, 모델, core:testing, library에만 의존한다.",
        coreApi + listOf(":core:model", modelTesting, ":library:"),
    )

    allowOnly(":logger:core", "logger:core는 모든 계층이 쓰는 로그 계약이므로 다른 모듈에 의존하지 않는다.", listOf(fixture))
    loggerApi.forEach {
        allowOnly(it, "logger api는 로그 대상별 계약만 두므로 logger:core에만 의존한다.", listOf(":logger:core", fixture))
    }
    loggerImpl.forEach {
        allowOnly(it, "logger impl은 자기 api 계약의 구현이므로 logger:core와 짝 api에만 의존한다.", listOf(":logger:core", it.removeSuffix(":impl") + ":api", fixture))
    }
    modulesIn(loggerTesting).forEach {
        allowOnly(it, "logger:testing은 테스트용 로그 지원 모듈이므로 logger 계약에만 의존한다.", loggerContract + fixture)
    }

    allowOnly(
        ":library:",
        "library는 외부 라이브러리와 플랫폼을 감싸는 맨 아래 계층이므로 library와 logger 계약에만 의존한다.",
        loggerContract + listOf(":library:", loggerTesting),
    )
    allowOnly(fixture, "library:fixture는 모든 모듈의 테스트에 주입되므로 어떤 모듈에도 의존하지 않는다.", emptyList())

    // app은 모든 모듈을 조립하므로 허용 목록을 두지 않는다.
    // 종류가 정해지지 않은 모듈은 다른 모듈에 의존하지 않아도 검사에 걸리도록 외부 라이브러리도 허용하지 않는다.
    modulePaths.filterNot { path -> (restricted + ":app:").any { path.startsWith(it) } }.forEach {
        restrictModule(it) {
            reason("모듈 종류가 정해지지 않았으므로 루트 build.gradle.kts의 projectGuard에 이 모듈이 의존할 수 있는 모듈을 먼저 정한다.")
        }
    }

    val appOnly = listOf(":app:")
    featureUi.forEach {
        usedOnlyBy(it, "화면 구현은 app만 조립하고 다른 모듈은 feature api의 화면 키로 화면을 연다.", appOnly)
    }
    coreImpl.forEach {
        usedOnlyBy(it, "core impl은 app만 조립하고 다른 모듈은 core api 계약으로 쓴다.", appOnly)
    }
    loggerImpl.forEach {
        usedOnlyBy(it, "logger impl은 app만 조립하고 다른 모듈은 logger api 계약으로 쓴다.", appOnly)
    }
    usedOnlyBy(":data:", "data는 app이 조립하고 data끼리만 참조하며 다른 모듈은 domain 계약으로 쓴다.", appOnly + ":data:")
    usedOnlyBy(":work:", "work는 app이 조립하고 work끼리만 참조하며 다른 모듈은 domain 계약으로 쓴다.", appOnly + ":work:")
    usedOnlyBy(":app:", "app은 모든 모듈을 조립하는 맨 위 계층이므로 app이 아닌 모듈이 의존할 수 없다.", appOnly)
    usedOnlyBy(
        entityTesting,
        "core:data-testing은 엔티티를 다루는 core impl, data, work의 테스트만 쓴다. 다른 계층의 테스트가 쓰면 Room과 원격 엔티티가 바뀔 때마다 그 테스트까지 다시 컴파일되고 테스트가 계층 밖의 엔티티를 보게 된다.",
        coreImpl + listOf(":data:", ":work:"),
    )
    usedOnlyBy(
        ":library:ktor",
        "library:ktor는 요청을 직접 만드는 core impl만 쓰고 다른 모듈은 core api의 데이터 소스 계약으로 원격을 다룬다.",
        coreImpl + appOnly,
    )

    guard(":") {
        listOf("org.jetbrains.compose.material:material-icons", "androidx.compose.material:material-icons").forEach {
            deny(it) { reason("Material Icons 라이브러리는 더 이상 유지되지 않으므로 compose:icon의 DiaryIcons로 옮긴 아이콘을 쓴다.") }
        }
    }
    guard(existing(":work:appaction")) {
        listOf("androidx.appfunctions", "io.modelcontextprotocol").forEach {
            deny(it) { reason("work:appaction은 어댑터들이 함께 쓰는 공용 액션만 두므로 AppFunctions와 MCP SDK 같은 어댑터의 외부 형식을 참조하지 않는다.") }
        }
    }
}

tasks.named("projectGuardAggregateCheck") {
    val baseline = layout.projectDirectory.file("projectguard-baseline.yml").asFile
    doFirst {
        val entries = baseline.readLines().map { line -> line.trim() }.filter { line -> line.isNotEmpty() && line != "---" }
        if (entries != listOf("suppressions: {}")) {
            throw GradleException(
                "projectGuard baseline의 내용이 `suppressions: {}`가 아니다. projectguard-baseline.yml은 비워 두고, 위반은 의존을 빼서 고치거나 projectGuard 블록의 allow와 reason으로 정한다.",
            )
        }
    }
}
