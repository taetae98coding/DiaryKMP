package io.github.taetae98coding.diary.library.ktor

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

// 기본 세션 설정은 응답의 쿠키를 앱 공용 저장소에 남기고 다음 요청에 다시 보낸다. Android·데스크톱의 엔진처럼 쿠키를 다루지 않게 끈다.
public actual fun createPlatformHttpClientEngine(): HttpClientEngine =
    Darwin.create {
        configureSession {
            HTTPCookieStorage = null
            HTTPShouldSetCookies = false
        }
    }
