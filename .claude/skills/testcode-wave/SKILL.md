---
name: testcode-wave
description: 테스트 케이스 문서를 jvmTest와 androidHostTest의 테스트 코드로 자동화한다. 유닛 테스트나 Compose UI 테스트 작성, 테스트 소스셋·프레임워크·mock·테스트 데이터 선택이 필요할 때와 코드를 바꾼 뒤 작업 iterator의 테스트 코드 단계에서 사용한다.
argument-hint: "[slug]"
---

# Testcode Wave

`docs/testcase`의 테스트 케이스를 자동화한 테스트 코드를 작성한다.

대상 문서를 찾는 절차는 `.claude/references/doc-wave.md`의 `대상 문서 탐색`을 따른다. 스펙이나 테스트 케이스의 공백을 알리는 형식은 `.claude/references/confirm.md`를 따른다. 테스트 케이스 문서의 형식과 고유 ID 규칙은 `docs/testcase/README.md`를 따른다.

## 범위와 추적성

관련 스펙과 테스트 케이스 문서를 먼저 읽고, 작업 범위의 모든 케이스를 목록화한다. `jvmTest`와 `androidHostTest`에서 결정적으로 자동화할 수 있는 케이스는 100% 작성하는 것을 목표로 한다.

각 케이스에는 그 고유 ID를 이름에 포함한 테스트를 하나 이상 연결한다. 테스트 데이터만 다른 동일 행동은 한 테스트에서 순회할 수 있지만, 기대 결과가 다른 케이스를 하나로 합치지 않는다.

테스트 이름의 설명은 짧게 쓴다. 이름이 class 파일 이름에 들어가는데, CI의 Linux는 파일 이름을 UTF-8 255바이트까지만 허용하고 한글은 한 글자가 3바이트다. TC ID를 둘 이상 붙이는 테스트는 특히 설명을 줄인다. 한도를 넘었는지는 `ship`의 전체 테스트가 함께 실행하는 class 파일 이름 검사가 확인한다.

자동화할 수 없는 케이스를 조용히 생략하지 않는다. 해당 케이스 아래에 `작성하지 않는 이유`를 기록하고, 작업 결과에도 미작성 ID를 요약한다. 테스트 실패를 피하려고 기대 결과를 약화하거나 문서와 다른 동작에 맞추지 않는다.

## 테스트를 두는 모듈

테스트는 검증하는 선언이 있는 모듈의 테스트 소스셋에 둔다. 다른 모듈의 테스트가 쓰게 하려고 선언을 `public`으로 열지 않는다([kotlin.md](../../rules/kotlin.md)의 `접근 지정자`).

- 한 케이스가 두 모듈의 동작을 함께 말하면 각 모듈의 테스트가 자기 모듈의 동작을 같은 TC ID로 나눠 확인한다. 예: 체크리스트의 태그 입력에서 연 태그 화면의 배치는 체크리스트 쪽 판정을 `feature:checklist:ui`가, 태그 쪽 판정을 `feature:tag:ui`가 확인한다.
- TC ID가 없는 구현 계약 테스트는 그 함수가 있는 모듈에 두고 함수를 직접 부른다. 소비자 모듈이 한 줄 래퍼를 거쳐 같은 표본을 검증하지 않는다. 예: `core:model`의 `toPlaceCoordinateText()` 표본은 `core:model`의 `jvmTest`에 있다.
- `:core:testing`을 받을 수 없는 `core:model`의 테스트는 필요한 값을 `:library:fixture`와 고정 표본으로 만든다. 어느 모듈이 받을 수 있는지는 `테스트 데이터` 절이 가리키는 `projectGuard`가 정한다.

## 작성 중 확인

테스트를 작성하는 동안에는 바뀐 모듈의 테스트만 돌려 확인한다. 같은 테스트를 `gate`가 다시 확인하고, 저장소 전체 실행은 커밋 직전에 `ship`이 한 번만 맡는다.

```bash
./gradlew $(.claude/scripts/gate.py tasks jvmTest testAndroidHostTest) --continue
```

작성을 마치면 `.claude/scripts/check-testcase-trace.py <slug>`로 ID 누락과 문서에 없는 ID가 없는지 확인한다.

## 추가 테스트

문서 케이스를 모두 구현한 뒤 회귀 위험과 구현 계약을 검토해 필요한 테스트를 추가한다.

- 경계 입력, 왕복 보존 계약(직렬화, 저장·복원), 실행 순서에 민감한 동작(취소, 동시 실행, 재시도), 실패 시 보장, 수정한 분기의 회귀 시나리오
- 테스트 케이스가 `실제 화면의 픽셀, 색상` 기준으로 판정하지 않는 시각 표현을 화면 캡처로 결정적으로 확인하는 회귀 테스트. 예: 카드와 칩의 컬러 표시. 이 테스트는 케이스의 `작성하지 않는 이유`를 바꾸지 않으며 TC ID를 붙이지 않는다

추가 테스트는 새로운 제품 정책을 임의로 확정할 수 없다. 외부에서 관찰되는 동작을 새로 정해야 한다면 스펙이나 테스트 케이스의 공백으로 알린다. 문서 케이스를 보강하는 테스트에는 기존 TC ID를 쓰고, 구현 계약만 검증하는 테스트에는 TC ID를 붙이지 않아 문서 커버리지와 구분한다.

## 소스셋과 도구

테스트는 다음 두 소스셋에만 작성한다. `commonTest`에는 테스트를 두지 않고, `테스트 데이터`의 생성 규칙만 둔다.

| 소스셋 | 대상 | 프레임워크 |
| --- | --- | --- |
| `jvmTest` | Compose UI를 다루지 않는 유닛 테스트(feature의 ViewModel, domain, data) | Kotest |
| `androidHostTest` | Compose UI 테스트. 실행 태스크는 `testAndroidHostTest` | JUnit4 |

- `androidHostTest`의 assertion도 JUnit4 대신 Kotest assertions(`shouldBe` 등)를 쓴다.
- Flow 검증은 Turbine(`flow.test { ... }`)을 쓴다. one-shot Effect는 `awaitItem()`으로 수신을, `expectNoEvents()`로 추가 발행이 없음을 검증한다.
- UseCase 테스트는 Kotest `BehaviorSpec`의 Given/When/Then으로 작성한다.
- 여러 구현이 같은 시나리오를 확인하는 테스트는 추상 스펙을 상속하지 않고 `funSpec { }`으로 만든 `TestFactory`를 `include`한다([kotlin.md](../../rules/kotlin.md)의 `상속 대신 합성`).
- `Pager`가 만든 흐름을 `asSnapshot`으로 검증하는 테스트는 `runTest` 안에서 실행한다. paging-testing의 `asSnapshot`과(3.5.3까지 확인) 그 안의 `refresh`·`scrollTo`·`appendScrollWhile`은 로딩이 끝났는지를 상태가 1ms 동안 바뀌지 않는지(`debounce`)로 판단한다. `runTest` 밖에서는 이 1ms가 실제 시간이라, 부하가 걸리면 새 세대나 다음 페이지가 도착하기 전에 대기가 끝나 이전 목록을 돌려주고 전체 실행에서만 간헐적으로 실패한다. `FileRepositoryImplTest`의 다시 불러오기 테스트가 이렇게 실패했다. `runTest` 안에서는 1ms가 가상 시간이라 밀린 작업을 모두 처리한 뒤에야 대기가 끝난다. 라이브러리가 시간 대신 세대 완료를 기다리게 바뀌면 이 규칙과 `runTest` 감싸기를 지워도 된다. `flowOf(PagingData.from(list))`처럼 한 세대뿐인 정적 데이터는 대상이 아니다.

## Mock

mock 라이브러리는 MockK를 쓴다. 외부 경계와 협력 객체는 MockK mock으로 제어하고, 자동화를 위한 별도 Fake 구현은 작성하거나 유지하지 않는다.

예외로, [compose.md](../../rules/compose.md)의 `플랫폼별 표현은 Override로 바꿔 끼운다`가 정한 `XxxOverride`는 `@Composable` 멤버를 MockK로 흉내 낼 수 없으므로 테스트가 직접 구현해 `LocalXxxOverride`에 넣는다. 구현은 Scope를 기록하고 테스트가 관찰할 노드를 그리는 데서 그치며 판정 규칙을 담지 않는다. 한 파일에서만 쓰면 그 파일에 `private`으로 두고, 같은 모듈의 여러 파일이 쓰면 그 모듈 테스트 소스셋에 하나만 둔다.

[di.md](../../rules/di.md)의 `XxxFactory`처럼 `@Composable` 멤버를 가진 팩토리도 같은 이유로 테스트가 직접 구현한다. 구현은 협력 객체를 돌려주는 데서 그치며, 돌려주는 협력 객체는 MockK mock이거나 실제 플랫폼 구현이어야 하고 판정 규칙을 담지 않는다. 두는 자리는 `XxxOverride`와 같다.

반환값, 연속 응답, 예외, 호출 기록, 변경 가능한 상태가 필요하면 MockK의 stub, answer, verify와 mock이 반환하는 테스트 데이터 또는 상태 스트림을 쓴다.

플랫폼이나 라이브러리가 `TestLifecycleOwner`, `TestDispatcher`처럼 상태를 제어하는 공식 테스트 유틸리티를 제공하면 직접 구현하거나 MockK로 흉내 내지 않고 그 유틸리티를 먼저 쓴다.

## 로그 기록

`DiaryLogger`에 남는 오류 보고나 모든 기록을 확인하는 테스트는 `:logger:testing`의 다음 함수로 기록을 모은다. 함수는 MockK mock으로 만든 기록 수단을 `DiaryLogger`에 등록하고, 부른 뒤에 남는 기록이 쌓이는 목록을 돌려준다. 테스트 소스셋에 같은 선언을 복사해 두지 않는다. 사본은 `DiaryLogger`에 기록 수단을 등록하는 방식이 바뀔 때 일부만 고쳐진다.

| 선언 | 모으는 것 |
| --- | --- |
| `recordCrashlyticsLog()` | 오류 보고(`CrashlyticsLog`) |
| `recordDiaryLog()` | 모든 기록. 한 테스트가 여러 종류의 기록을 함께 확인할 때 쓰고 `filterIsInstance`로 종류를 가른다 |

- 쓰는 모듈이 `jvmTest`나 `androidHostTest`에 `:logger:testing`을 직접 선언한다. 네트워크 구현 모듈은 `convention.core.network`가 `jvmTest`에 넣는다. `:logger:testing`이 `logger:crashlytics:api`를 함께 노출하므로 그 소스셋에 `logger:crashlytics:api`를 따로 선언하지 않는다.
- `:logger:testing`을 어느 모듈이 쓸 수 있는지는 루트 `build.gradle.kts`의 `projectGuard`가 정하고 막는다([gradle.md](../../rules/gradle.md)의 `모듈 의존 규칙`). 받을 수 없는 모듈의 테스트는 기록 수단을 직접 만든다. 예: `logger:core`의 `DiaryLoggerTest`.
- 함수는 MockK를 쓰므로 `:logger:testing`의 `jvmMain`에 있고 `commonTest`에서는 부를 수 없다.

## 테스트 데이터

테스트 데이터는 Kotest property의 `Arb`로 항상 임의 생성하고, 검증은 생성된 인스턴스의 필드 값을 참조한다. 값 하나는 `Arb.memo().next()`처럼 꺼내고, 특정 필드만 정해야 하면 `Arb.memo().next().copy(isFinished = false)`처럼 만들어진 인스턴스를 `copy`로 바꾼다.

생성 규칙은 리플렉션 없이 생성자를 직접 호출하는 `Arb.Companion` 확장 함수로 둔다. 이후 `commonTest`로 옮길 테스트가 iOS에서도 같은 규칙을 쓰게 하기 위해서다. Kotest의 `Arb.bind<T>()`처럼 리플렉션으로 생성자를 채우는 API는 JVM에서만 동작하므로 쓰지 않는다. 예외로 화면 키 클래스처럼 대상 클래스를 런타임에야 알 수 있는 JVM 테스트만 `Arb.bind(arbs, kClass)`를 쓴다.

생성 규칙은 다음 세 모듈이 소유하고 테스트 파일에서 같은 타입의 규칙을 다시 만들지 않는다. 파일마다 규칙을 두면 같은 타입을 새 테스트가 다시 만들지 못하는 함정이 반복된다.

| 모듈 | 두는 것 | 주입 |
| --- | --- | --- |
| `:library:fixture` | 라이브러리 타입의 규칙과 Kotest 기본 규칙을 대신하는 규칙. `kotest-property`를 함께 노출한다 | `KotestPrimitivePlugin`이 모든 모듈의 `commonTest`에 주입한다 |
| `:core:testing` | `:core:model`의 모델 규칙(`Arb.memo()` 등)과 고정 값 헬퍼, 여러 모듈의 테스트가 함께 쓰는 `PagingData` 준비 코드(`tagPagingDataOf()`, `appendFailingPagingData()`). `paging-common`을 함께 노출한다 | 쓰는 모듈이 테스트 소스셋에 의존성을 직접 선언한다 |
| `:core:data-testing` | `:core:*:api`의 local·remote 엔티티 규칙(`Arb.tagLocalEntity()`, `Arb.memoRemoteEntity()` 등)과 모델·엔티티를 짝지은 헬퍼(`contactDetailCaseList()` 등), Repository가 돌려준 `PagingData`의 항목을 읽는 `items()` | 엔티티를 다루는 `:core:*:impl`, `:data:*`, `:work:*`가 테스트 소스셋에 직접 선언한다 |

`:core:testing`의 `PagingData` 준비 코드와 `:core:data-testing`의 `items()`도 테스트 소스셋에 같은 선언을 복사해 두지 않는다. 사본은 Paging을 올려 API가 바뀔 때 일부만 고쳐진다.

이 표의 모듈을 어느 모듈이 쓸 수 있는지는 루트 `build.gradle.kts`의 `projectGuard`가 정하고 막는다([gradle.md](../../rules/gradle.md)의 `모듈 의존 규칙`). 모델과 엔티티가 같은 값에서 출발해야 하면 계층에 묶이지 않은 값을 `:core:testing`에 두고(`ContactDetailSource`) `:core:data-testing`이 그 값으로 엔티티를 만든다.

`:library:fixture`가 Kotest 기본 규칙 대신 쓰게 하는 타입은 다음과 같다.

| 타입 | 규칙 | 이유 |
| --- | --- | --- |
| `Instant` | `Arb.secondPrecisionInstant()` | 저장소는 에포크 밀리초로, 일부 원격 계약은 에포크 초로 다루므로 그보다 정밀한 값은 왕복하면 달라진다. 1970~2100년의 초 정밀도 값을 만든다. 시각을 직접 만들어 넣을 때도 이 정밀도를 지킨다 |
| `Uuid` | `Arb.kotlinUuid()` | Kotest의 `Arb.uuid()`는 `java.util.UUID`를 만든다 |
| `LocalDate`, `LocalTime`, `LocalDateTime` | `Arb.kotlinxLocalDate()` 등 | Kotest의 `Arb.localDate()` 등은 `java.time` 타입을 만든다 |
| `LocalDateRange` | `Arb.localDateRange()` | 시작일이 종료일보다 뒤가 아닌 30일 이내의 기간을 만든다 |
| `ByteArray` | `Arb.randomByteArray()` | Kotest의 `Arb.byteArray()`는 길이와 내용 규칙을 따로 받는다 |
| `Double`, `Float` | Kotest의 `Arb.numericDouble()`, `Arb.numericFloat()` | `Arb.double()`과 `Arb.float()`는 `next()`로 꺼내도 NaN과 무한대를 내므로 직렬화나 비교가 깨진다 |

모델이 담는 목록·집합·맵은 `MAX_COLLECTION_SIZE`(3)개까지 만든다. 크기 자체를 검증하는 테스트는 목록을 직접 만든다.

`Arb.string()`은 약 1%가 빈 문자열이다. 비어 있지 않아야 판정이 성립하면 `Arb.nonBlankString()`을 쓰고, 빈 문자열 자체가 목적이면 직접 지정한다.

다른 값의 일부로 찾거나 이어 붙이는 문자열(부분 문자열로 노드를 찾는 제목, 경로·식별자 조각)처럼 공백·줄바꿈·기호가 섞이면 탐색이나 해석이 값에 따라 달라지는 곳은 `Arb.alphanumericString()`으로 만든다. 이 규칙은 빈 문자열도 만들므로 어느 값인지 알아보는 접두사를 함께 넘긴다(`Arb.alphanumericString(prefix = "FinishedMemo").next()`). 화면에 보이는 값 전체로 노드를 찾는 글에 어느 필드인지 알아보는 접두사를 붙일 때는 `"제목-${Arb.nonBlankString().next()}"`처럼 쓴다.

공용 규칙에서 값 하나를 꺼내기만 하는 래퍼(`fun instant(): Instant = Arb.secondPrecisionInstant().next()`)는 두지 않고 `Arb.secondPrecisionInstant().next()`를 직접 쓴다. 날짜와 시각도 `Arb.int().next().mod(...)`로 조립하지 않고 `Arb.kotlinxLocalDate()`·`Arb.localDateRange()`를 쓰며, 월·연도처럼 범위가 판정에 걸리면 `Arb.int(range)`로 그 범위를 드러낸다.

`:core:testing`과 `:core:data-testing`의 규칙은 `<타입 이름의 lowerCamel>()`로 이름 짓고, 도메인 패키지(`core.testing.memo`, `core.data.testing.memo` 등)에 계층별 파일(`:core:testing`의 `MemoModelArb.kt`, `:core:data-testing`의 `MemoLocalEntityArb.kt`·`MemoRemoteEntityArb.kt`)로 둔다. enum은 `Arb.enum<T>()`, object는 `Arb.constant(T)`를 그대로 쓰고 별도 규칙을 두지 않는다. sealed 타입은 하위 타입 규칙을 `Arb.choice`로 묶는다. 생성자가 private인 타입은 공개된 생성 경로로 만든다(`Arb.length()`).

엔티티와 모델의 일부 필드를 고정한 규칙(`Arb.tag(isFinished, isDeleted)`, `Arb.localTag(isFinished, isDeleted)` 등)은 `Arb`를 돌려주는 `Arb.Companion` 확장 함수로, 여러 조건을 나열하는 목록(`memoCaseList()`, `contactDetailCaseList()` 등)은 일반 함수로 둔다. 모델만 다루면 `:core:testing`의 `XxxFixture.kt`에, 엔티티가 드러나면 `:core:data-testing`의 같은 이름 파일에 둔다. 무작위 기본값이 필요한 파라미터는 `title: String? = null`로 받아 `arbitrary` 안에서 `title ?: ...`로 채워, 같은 `Arb`에서 꺼낸 값마다 새로 만들어지게 한다. 두 모듈 이상의 테스트가 같은 타입을 만들면 그 규칙은 타입에 따라 `:core:testing`이나 `:core:data-testing`으로 옮긴다. 두 모듈이 의존할 수 없는 타입(feature·compose·domain·impl 모듈의 타입)은 그 타입을 쓰는 모듈의 `commonTest`에 `internal`로 둔다. 다만 그 모듈에 `jvmTest` 테스트가 없으면 `commonTest`의 소스만으로도 `jvmTest`가 테스트를 찾지 못해 실패하므로, 쓰는 소스셋(`androidHostTest`)에 둔다. `androidMain`에만 있는 타입도 `androidHostTest`에 둔다.

fixture는 최상위 프로퍼티가 아니라 각 테스트 본문 안에서 생성한다. 테스트마다 다른 값이 생성되어 테스트 간 상관관계가 없고, 실패한 테스트에 쓰인 값을 그 테스트 안에서 바로 확인할 수 있다.

빈 값 확인처럼 특정 값 자체가 검증 대상인 경우에만 고정 값을 쓴다. 예를 들어 언어별 UI 문구 검증은 실제 리소스 문자열을 고정 값으로 쓴다.

Compose UI 테스트에서 화면에 입력하거나 표시해 글자로 노드를 찾는 사용자 데이터(제목, 설명, 항목 내용, URL 등)는 예외로, 읽기 쉬운 고정 문자열 상수를 써도 된다. 임의 문자열은 길이와 공백, 줄바꿈에 따라 표시와 노드 탐색이 흔들리고, 실패한 화면에서 어떤 값을 찾던 중인지 알아보기 어렵다. 이 예외는 화면에 보이는 글에만 적용하며, 식별자·시각처럼 화면에서 글자로 찾지 않는 값과 jvmTest의 데이터는 그대로 `Arb`로 만든다.

## Compose UI 테스트

Compose UI 테스트는 `androidHostTest`에서 Robolectric을 사용해 작성한다.

`:compose:testing`은 여러 모듈의 화면 테스트가 함께 쓰는 다음 선언을 소유하고, `ComposeTestPrimitivePlugin`이 적용 모듈의 `androidHostTest`에 주입한다. 테스트 소스셋에 같은 선언을 복사해 두지 않는다. 사본은 Compose를 올려 `AndroidUiDispatcher`의 비공개 필드 이름이 바뀌거나 `compose:core`의 테스트 태그와 단축키가 바뀔 때 일부만 고쳐진다.

| 선언 | 하는 일 |
| --- | --- |
| `resetAndroidUiDispatcher()` | `AndroidUiDispatcher.Main`의 남은 예약 상태를 비운다. 부르는 때는 아래 항목이 정한다 |
| `refreshableList()` | 당겨서 새로고침 영역 안의 스크롤 목록을 찾는다 |
| `performAddShortcut()` | 받은 노드에 추가 단축키를 보낸다. 입력만 하므로 결과를 기다려야 하면 이어서 `waitForIdle()`을 부른다 |
| `TestViewModelFactory` | 화면이 얻는 ViewModel을 바꿔 끼운다. 쓰는 방법은 아래 항목이 정한다 |

- 테스트의 입력 모드는 `ComposeUiTestConfig`의 `inputMode`가 정하고, 기본값은 Touch다(Compose 1.13부터). Tab 이동, Enter, 초점 복귀처럼 하드웨어 키보드 시나리오를 확인하는 클래스는 `createComposeRule(ComposeUiTestConfig(inputMode = InputMode.Keyboard))`로 만든다. `Instrumentation.setInTouchMode`는 이 설정에 덮여 효과가 없으므로 쓰지 않는다. Touch 시나리오를 Keyboard 모드로 돌리면 새 창이 첫 입력에 초점을 자동으로 주어, 코드가 요청한 초점인지 가릴 수 없다.
- 이미 그려진 화면에서 나중에 연 다이얼로그의 입력에 다이얼로그 바깥 composition이 요청한 초점은 Robolectric Touch 모드에서 잡히지 않는다. 같은 코드가 에뮬레이터에서는 초점과 키보드를 얻는 것을 확인했으므로(2026-12, 이모지·루틴 양 입력·장소 검색 다이얼로그) 이 경우는 자동화하지 않고, Keyboard 모드로 바꿔 통과시키지 않는다.
- 상태 홀더의 순수한 상태 전이와 제품 규칙은 생성자로 만든 인스턴스를 사용해 `jvmTest`에서 검증한다.
- 애니메이션 suspend 함수처럼 `MonotonicFrameClock` 등 Compose 런타임 서비스가 필요한 동작은 `jvmTest`에서 클록을 직접 구현하지 않고, `androidHostTest`에서 Compose 테스트 규칙이 제공하는 클록으로 검증한다. 상태 홀더는 생성자로 만들고 `setContent`의 `LaunchedEffect`에서 동작을 실행한 뒤 `waitForIdle`로 완료를 기다린다.
- `rememberXxxState`처럼 Composable 팩토리가 제공하는 초기화, 같은 Composition 안의 인스턴스 유지, 저장·복원 동작은 그 팩토리로 상태를 생성해 `androidHostTest`에서 별도로 검증한다.
- 스펙이 화면 재생성 후 상태 유지를 요구하고 팩토리가 `rememberSaveable` 또는 저장 가능한 내비게이션 상태를 쓰면 `StateRestorationTester`로 실제 복원을 검증한다. 이 테스트를 생성자 기반 상태 전이 테스트로 대체하지 않는다.
- 시스템이 앱을 정리한 뒤 복원하는 경우를 `StateRestorationTester`로 흉내 낼 때는, 복원된 화면이 쓸 새 ViewModel(새 화면 객체)을 담는 변수를 snapshot state(`mutableStateOf`)가 아닌 일반 `var`로 두고 `emulateSavedInstanceStateRestore()` 직전에 바꾼다. state로 두면 저장하기 전에 옛 composition이 새 ViewModel로 다시 구성되어, 실제와 달리 불러오기 전 상태에서 저장이 일어난다. 실제로는 옛 화면 상태에서 저장되고 복원된 화면이 새 ViewModel과 새로 전달되는 생명주기 이벤트로 처음부터 구성된다. 화면을 떠났다 다시 들어오는 경우처럼 composition을 바꿔 끼워야 하는 변수는 state로 둔다.
- `rememberSaveable`만 쓰는 상태는 화면 회전과 시스템이 앱을 정리했다가 다시 만드는 경우가 모두 저장 상태에서 복원되므로, 두 경계를 묶은 케이스를 `emulateSavedInstanceStateRestore()` 한 번으로 확인한다. `retain`이 섞이면 두 경계의 결과가 갈린다. Android는 구성 변경 동안 저장 상태와 retain 값을 함께 보관하므로, 구성 변경은 `LocalRetainedValuesStoreProvider(store = ManagedRetainedValuesStore())`로 감싼 `StateRestorationTester`로, 프로세스 재생성은 감싸지 않은 `StateRestorationTester`로 흉내 낸다(`RequestPermissionEffectTest`).
- `StateRestorationTester.setContent`에서 최신 상태 홀더를 캡처하고, 상태 변경과 검증은 `runOnIdle`에서 수행한다. 복원 후에는 현재 화면뿐 아니라 스펙이 요구하는 뒤로가기 결과처럼 관찰되는 전환 이력도 검증한다.
- Pager나 Flow의 결과가 이어서 전달되기를 기다리는 Robolectric 화면 테스트는 테스트마다 시작 전에 `AndroidUiDispatcher.Main`의 남은 예약 상태를 비운다. 조회 결과는 앱 전체가 함께 쓰는 이 디스패처로 화면에 전달되는데, Robolectric은 테스트가 끝날 때 메인 스레드 대기열만 비우고 디스패처는 "이미 예약했다"는 표시와 앞선 테스트가 남긴 작업을 그대로 들고 있어 뒤이은 테스트의 작업을 다시 예약하지 않는다. 비우지 않으면 앞선 테스트에 따라 결과가 전달되지 않아 전체 실행에서만 실패한다. 비우는 함수는 `:compose:testing`의 `resetAndroidUiDispatcher()`이고 `@Before`에서 부른다.
- `@GraphicsMode(GraphicsMode.Mode.NATIVE)`로 픽셀을 캡처하는 Robolectric 테스트는 같은 자리에 `@Config(sdk = [36])`을 둔다(클래스에 `@Config`가 있으면 그 안에 `sdk`를 더한다). SDK 37에서는 같은 JVM의 두 번째 창부터 `basicMarquee`의 녹화 레이어가 빈 채로 그려져, 실행 순서에 따라 다른 테스트가 배경색만 캡처한다. 다시 볼 조건은 [docs/tech-debt](../../../docs/tech-debt/robolectric-sdk-37-marquee-capture.md)가 소유한다.
- `FileProvider`로 파일 URI를 만드는 Robolectric 테스트는 테스트마다 시작 전에 `FileProvider`의 정적 경로 캐시(`sCache`)를 비운다. `FileProvider`는 처음 찾은 폴더 경로를 정적으로 기억하는데, Robolectric은 테스트마다 앱 폴더를 새로 만들어 이전 테스트의 경로가 남는다. 비우지 않으면 새 폴더의 파일이 설정한 경로 밖에 있다고 판단해 URI를 만들지 못한다.
- ViewModel을 바꿔 끼우는 화면 테스트는 `:compose:testing`의 `TestViewModelFactory`를 `LocalMetroViewModelFactory`로 제공한다. 전역 상태가 없으므로 테스트 사이에 정리할 것은 없다.
- ViewModel을 얻는 화면은 `setContent` 안에서 `remember`로 만든 새 `ViewModelStoreOwner`를 `LocalViewModelStoreOwner`로 제공한다. 테스트 호스트 Activity의 `ViewModelStore`는 테스트 사이에 유지되므로, 테스트마다 새 소유자를 두지 않으면 이전 테스트의 ViewModel이 재사용된다.

