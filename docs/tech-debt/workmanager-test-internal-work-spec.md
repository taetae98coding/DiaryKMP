# 동기화 예약기 테스트가 WorkManager 내부 저장소를 리플렉션으로 읽음

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 해소 | 2026-12-04, updateTechDebt (커밋 전) |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 71fba6b36(2026-10-30) |
| 기준 | androidx.work 2.12.0(`androidxWork`) |
| 해소 신호 | `WorkInfo`가 즉시 실행(expedited) 여부와 `OutOfQuotaPolicy`를 공개하거나 `work-testing`이 저장된 요청을 읽는 API를 낼 때. 그 전에도 WorkManager를 올리다 이 테스트가 깨지면 다시 본다 |

## 현상

`AndroidSyncWorkScheduler`가 넣는 동기화 작업이 즉시 실행 요청인지와 한도 초과 정책을 테스트로 확인해야 하는데, 공개 API인 `WorkInfo`에는 두 값이 없다. 저장된 요청(`WorkSpec`)은 `@RestrictTo` 내부 API인 `WorkManagerImpl.getWorkDatabase().workSpecDao()`로만 읽을 수 있다. 게다가 `WorkDatabase`의 상위 타입(Room의 `RoomDatabase`)이 테스트 컴파일 경로에 없어 그 메서드를 직접 부를 수 없다.

## 지금 처리

`work/sync/src/androidHostTest/kotlin/io/github/taetae98coding/diary/work/sync/scheduler/AndroidSyncWorkSchedulerTest.kt`의 `enqueuedWorkSpec()`이 `getWorkDatabase`·`workSpecDao`를 이름으로 찾아 리플렉션으로 부른다. 내부 메서드 이름이나 저장소 구조가 바뀌면 컴파일은 되고 테스트 실행에서만 깨진다.

## 해소 방법

1. WorkManager를 올릴 때 `WorkInfo`에 즉시 실행 여부와 한도 초과 정책이 생겼는지 본다. 생겼으면 `enqueuedWorkSpec()`을 지우고 `WorkInfo`로 확인하게 바꾼 뒤 이 항목의 상태를 `해소`로 바꾼다.
2. 그 전에 리플렉션만 없애려면 `work:sync`의 androidHostTest 컴파일 경로에 Room 2 런타임(`androidx.room:room-runtime`)을 더해 `WorkManagerImpl.getInstance(context).workDatabase.workSpecDao()`를 직접 부를 수 있다. 2026-12-04에 `room-runtime:2.7.0`을 더해 `:work:sync:testAndroidHostTest --rerun --tests '*AndroidSyncWorkSchedulerTest'`가 통과하는 것을 확인했다. 다만 다음 이유로 적용하지 않았다. 내부 API 의존은 남으므로 적용해도 이 항목은 닫지 않는다.
   - `work-runtime`은 Room을 runtime 범위로만 주므로 버전 없이 선언하면 compile classpath에서 `Could not find androidx.room:room-runtime:.`로 실패한다. 카탈로그에 앱이 쓰는 `androidxRoom3`과 별개인 Room 2 버전을 새로 둬야 한다.
   - 그 버전은 WorkManager가 요구하는 Room(2.12.0 기준 2.7.0)을 따라가야 하는데, 라이브러리 일괄 업데이트에서 최신으로 올리면 테스트 runtime의 Room만 앱과 달라진다.
3. WorkManager를 올린 뒤 `:work:sync:testAndroidHostTest`가 `NoSuchMethodException`으로 깨지면 이 항목부터 본다.
4. 테스트 불가로 정리한다: 공개 API로 관찰할 수 없는 두 값은 자동화하지 않는 케이스로 바꾸고 리플렉션 테스트를 지운다. 이 항목은 이 방법으로 해소했다.

## 해소 기록

2026-12-04 사용자 결정에 따라 테스트 불가로 정리했다. 즉시 실행 여부와 `OutOfQuotaPolicy`는 `WorkInfo`로 관찰할 수 없으므로 [데이터 동기화 테스트 케이스](../testcase/data-sync.md)의 `TC-256bc8db-cc86-4649-a40c-f44095821c08`과 `TC-8c8013fd-784a-49d3-9fe9-b4610fba2bc8`의 `작성하지 않는 이유`를 요청 여부까지 자동화하지 않는다고 바꾸고, 공개 상태 정보가 두 값을 노출하면 작성한다고 적었다. `AndroidSyncWorkSchedulerTest`에서 `enqueuedWorkSpec()`과 그것에 기대는 두 테스트, 내부 API import를 지웠다. 이제 내부 API나 리플렉션에 기대는 테스트가 없다.

`WorkInfo`가 두 값을 공개하면 그때 두 케이스의 요청 여부를 `WorkInfo`로 자동화한다. 이 일은 테스트 케이스의 `작성하지 않는 이유`가 소유하므로 이 항목을 다시 열지 않는다.

## 근거

- androidx.work 2.12.0의 `WorkInfo` 공개 프로퍼티(즉시 실행 여부·`OutOfQuotaPolicy` 없음)와 `WorkManagerImpl`·`WorkSpecDao`의 `@RestrictTo`
- [WorkManager 릴리스 노트](https://developer.android.com/jetpack/androidx/releases/work). 2026-12-04 확인 기준 최신 릴리스는 쓰고 있는 2.12.0이다.
- `work-runtime-2.12.0.module`: `androidx.room:room-runtime`(2.7.0)은 `releaseVariantReleaseRuntimePublication`에만 있다.
