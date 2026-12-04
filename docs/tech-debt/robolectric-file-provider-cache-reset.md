# Robolectric 테스트 사이에 `FileProvider` 경로 캐시를 리플렉션으로 비움

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리) |
| 기준 | androidx.core 1.19.0(직접 선언 없음, `androidx.activity` 1.13.0 등이 끌어오는 전이 의존), Robolectric 4.18.1 |
| 해소 신호 | androidx.core나 Robolectric이 테스트 사이 `FileProvider` 정적 캐시를 초기화하는 방법을 제공할 때. 또는 androidx.core를 올려 비공개 필드 `sCache`가 바뀌어 `NoSuchFieldException`이 날 때 |

## 현상

`FileProvider`는 authority별로 처음 찾은 폴더 경로를 정적 맵 `sCache`에 기억한다. Robolectric은 테스트마다 앱 폴더를 새로 만들어, 앞선 테스트의 경로가 남은 상태에서 새 폴더의 파일을 공유하면 "설정한 경로 밖"으로 판단해 URI를 만들지 못한다. 공개 API로 이 캐시를 비울 방법이 없다.

## 지금 처리

- `feature/qr/ui/src/androidHostTest/.../detail/QrDetailShareTest.kt`의 `@Before clearFileProviderPathCache()`
- `compose/core/src/androidHostTest/.../share/AndroidContentSharerTest.kt`의 같은 함수

두 곳 모두 `FileProvider::class.java.getDeclaredField("sCache")`를 열어 `synchronized`로 비운다. 절차는 [testcode-wave](../../.claude/skills/testcode-wave/SKILL.md)의 `FileProvider` 항목이 소유한다.

## 해소 방법

1. androidx.core를 올리거나 Robolectric을 올릴 때 두 테스트 클래스를 전체 실행해 리플렉션이 여전히 동작하는지 본다. `NoSuchFieldException`이 나면 새 필드 이름을 찾아 두 곳을 함께 고친다.
2. 테스트용 공개 초기화 방법이 생기면 그것으로 바꾸고, 필요 없어지면 두 함수와 testcode-wave의 항목을 지운다. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- 2026-12-04 두 함수의 비우기를 빼고 `QrDetailShareTest`와 `AndroidContentSharerTest`를 돌리자 각 2건씩 실패했다. `AndroidContentSharerTest`는 `IllegalArgumentException: Failed to find configured root that contains /private/var/folders/.../robolectric-AndroidContentSharerTest_.../...`, `QrDetailShareTest`는 공유 Intent의 URI가 `null`이었다. SDK 37(Robolectric 4.18.1, androidx.core 1.19.0)에서도 리셋이 필요하다.
- `git log -S"sCache"`: 도입 `744ad0262`(2026-11-14, 상세 화면 공유)
- androidx.core `FileProvider`의 비공개 정적 필드 `sCache`(authority별 경로 전략 맵)
