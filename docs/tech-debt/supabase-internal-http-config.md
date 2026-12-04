# supabase-kt의 내부 API `httpConfig`로 Ktor 플러그인을 설치함

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 427a7606a(2026-11-04) |
| 기준 | supabase-kt 3.9.0(`supabaseKt`) |
| 해소 신호 | supabase-kt가 내부 HTTP 클라이언트에 Ktor 플러그인을 더하는 공개 API를 내거나 `httpConfig`의 `@SupabaseInternal`을 뗄 때. 2026-12-04 기준 4.0.0-alpha-1과 master도 내부 API다 |

## 현상

원격 응답 실패를 Crashlytics에 보고하는 `RemoteResponseFailureReport`(`library/ktor`)는 Ktor 클라이언트 플러그인이다. 다른 원격 모듈은 자기 `HttpClient`에 설치하지만, Supabase 요청은 supabase-kt가 만드는 내부 클라이언트로 나가고 거기에 플러그인을 더하는 공개 수단은 `SupabaseClientBuilder.httpConfig`뿐이다. 이 함수는 `@SupabaseInternal`로 표시되어 opt-in 없이는 컴파일 경고가 아니라 오류가 난다.

## 지금 처리

`core/supabase/impl/src/commonMain/kotlin/io/github/taetae98coding/diary/core/supabase/impl/SupabaseModule.kt`가 파일 상단에 `@file:OptIn(SupabaseInternal::class)`를 달고 `httpConfig { install(RemoteResponseFailureReport) }`를 부른다.

내부 API라 supabase-kt의 마이너 릴리스에서도 예고 없이 바뀌거나 사라질 수 있다. 특히 4.0에서 패키지가 `io.github.jan.supabase`에서 `io.supabase`로 바뀌므로 그때 함께 확인한다.

## 해소 방법

supabase-kt를 올릴 때 `SupabaseClientBuilder`에서 다음을 본다.

1. `httpConfig`가 공개 API가 되었거나 플러그인 설치용 공개 함수가 생겼으면 그것으로 바꾸고 `@file:OptIn(SupabaseInternal::class)`와 주석을 지운다.
2. `httpConfig`가 사라졌으면 대체 수단을 찾을 때까지 업그레이드를 멈추고, Supabase 요청의 실패 보고를 어떻게 유지할지 정한다.
3. `core/supabase/impl`의 `SupabaseRemoteResponseFailureReportTest`가 통과하는지 확인하고, 1을 했으면 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- supabase-kt 3.9.0 `SupabaseClientBuilder.httpConfig`의 KDoc: `**Warning:** This is an internal function and should only be used if you know what you are doing.`
- [supabase-kt master의 SupabaseClientBuilder.kt](https://github.com/supabase-community/supabase-kt/blob/master/Supabase/src/commonMain/kotlin/io/supabase/SupabaseClientBuilder.kt): 2026-12-04 확인. 여전히 `@SupabaseInternal`이다
- [supabase-kt 릴리스](https://github.com/supabase-community/supabase-kt/releases)
- 2026-12-04 신호 점검: 최신 릴리스는 3.9.0, 4.0.0-alpha-1(2026-11-25)이고 master의 `httpConfig`도 `@SupabaseInternal`이다.
