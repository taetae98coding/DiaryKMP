# Compose 1.13에서 다이얼로그 입력 칸을 처음 열 때 키보드가 간헐적으로 열리지 않음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 사용자 결정은 2026-12-02(`composeRefactor` 작업, Compose 1.13.0-rc01 업그레이드) |
| 기준 | Compose Multiplatform 1.13.0(androidx Compose UI·foundation 1.13.0). 2026-12-04에 이 버전에서 다시 재 재현을 확인했다 |
| 해소 신호 | 다이얼로그 창에서 입력 세션이 창 포커스를 기다리다 키보드를 놓치는 문제가 고쳐진 Compose foundation 릴리스. 등록된 이슈는 찾지 못했다. 2026-12-04 기준 androidx foundation 1.13.1과 1.14.0-alpha02의 릴리스 노트에는 관련 수정이 없다 |

## 현상

Android에서 앱을 새로 띄운 뒤 다이얼로그 안의 텍스트 입력을 처음 열면 초점은 오지만 소프트 키보드가 간헐적으로 열리지 않는다.

- 2026-12-02 에뮬레이터(1.13.0-rc01): 장소 검색 4/10, 이모지 1/3 실패
- 2026-12-04 에뮬레이터(1.13.0): 장소 검색 다이얼로그를 열기 직전에 키보드가 닫혀 있으면 6/16 실패. 실패한 경우 5초를 더 기다려도 열리지 않았다. PlaceAdd의 제목 입력이 연 키보드가 떠 있는 채로 다이얼로그를 열면 10/10 열렸다(키보드 동작 키가 검색으로 바뀌어 다이얼로그 입력의 키보드임을 확인)

Compose 1.12와 `ComposeFoundationFlags.isTextFieldWaitWindowFocusForInputSessionEnabled = false`에서는 재현되지 않았다(2026-12-02). 이 플래그는 1.13.0-beta01에서 들어온 변경(I4206b: 창이 포커스를 얻은 뒤에 입력 세션을 시작)을 되돌리므로, 이 변경과 관련 있는 것으로 본다.

## 지금 처리

우회 플래그를 넣지 않고 그대로 둔다(사용자 결정). 고쳐진 버전이 나오면 사용자가 직접 올린다. 다이얼로그 초점 요청은 `RequestFocusEffect`를 그대로 쓰고, Robolectric에서는 재현되지 않아 자동 테스트를 두지 않았다.

## 해소 방법

1. Compose를 올릴 때 릴리스 노트에서 텍스트 입력 세션·다이얼로그 창 포커스 수정을 찾는다. `isTextFieldWaitWindowFocusForInputSessionEnabled` 플래그가 사라졌는지도 본다(1.13.0에는 남아 있다).
2. 에뮬레이터에서 측정한다. `settings put secure show_ime_with_hard_keyboard 1`로 하드웨어 키보드가 있어도 소프트 키보드가 뜨게 하고, 위치·알림 권한은 `pm grant`로 미리 준다. 앱을 `force-stop` 뒤 새로 띄우고 `더보기` → `장소` → 장소 추가로 간다. 제목 입력의 키보드가 떠 있으면 뒤로 키로 닫고, 툴바의 검색으로 다이얼로그를 연다. 이 과정을 10회 이상 반복한다. 키보드는 `dumpsys window InputMethod`의 `isOnScreen=true`로, 다이얼로그는 `dumpsys window windows`에서 `DiaryActivity` 창이 2개인지로 판정한다.
3. 매번 열리면 이 항목의 상태를 `해소`로 바꾼다. 사용자가 그 전에 우회를 원하면 플래그를 앱 시작 시 끄는 방법이 있다(1.13.0-rc01에서 재현되지 않음을 확인).

## 근거

- 2026-12-02 에뮬레이터 실측(1.13.0-rc01, 1.12, 플래그 끔 비교)
- 2026-12-04 에뮬레이터 실측(1.13.0 devDebug, `android emulator create medium_phone`으로 만든 API 36 Google Play 이미지, 헤드리스 SwiftShader 렌더링): 위 `현상`의 결과
- `androidx.compose.foundation:foundation-android` 1.13.0 `ComposeFoundationFlags`에 `isTextFieldWaitWindowFocusForInputSessionEnabled`가 남아 있음(2026-12-04 확인)
- [Compose Foundation 릴리스 노트](https://developer.android.com/jetpack/androidx/releases/compose-foundation): 1.13.0-beta01의 I4206b가 입력 세션이 창 포커스를 기다리게 바꿨고, 1.13.1(2026-12-02)·1.14.0-alpha01·1.14.0-alpha02에는 관련 수정이 없음(2026-12-04 확인)
