# MockK agent가 남기는 CDS 경고를 테스트 JVM의 클래스 공유를 꺼서 숨김

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 수용한 경고 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 e27c51908(2026-11-17) |
| 기준 | MockK 1.14.13, JDK 25 |
| 해소 신호 | MockK가 부트 classpath를 늘리지 않고 agent를 붙이는 릴리스. [mockk/mockk#1120](https://github.com/mockk/mockk/issues/1120)은 `-Xshare:off`를 공식 우회로 문서에 적고 닫혔다 |

## 현상

MockK가 테스트 중에 inline agent를 붙이면서 부트 classpath를 늘리면 JVM이 클래스 공유(CDS)를 부트 로더 클래스로 줄이며 테스트 JVM마다 `Sharing is only supported for boot loader classes because bootstrap classpath has been appended` 경고를 남긴다. `-Xlog:cds=off`로는 사라지지 않는다.

## 지금 처리

`build-logic/convention/src/main/kotlin/io/github/taetae98coding/diary/buildlogic/primitive/KotestPrimitivePlugin.kt`의 `configureTestClassSharing()`가 모든 `Test` 태스크에 `-Xshare:off`를 붙인다. 테스트 JVM 시작 때 JDK 클래스 아카이브를 쓰지 않으므로 JVM 하나당 시작이 조금 느려진다.

MockK가 문서(`doc/md/jep451-dynamic-agent-loading.md`)에서 같은 우회를 안내하므로 라이브러리 쪽 변경은 기대하기 어렵다. 다시 볼 때는 MockK의 agent 부착 방식이 바뀌었는지와, 테스트 JVM 시작 시간이 문제가 되는지를 본다.

## 해소 방법

MockK나 JDK를 올릴 때 다음을 한다.

1. `configureTestClassSharing()`을 잠시 빼고 MockK를 쓰는 모듈의 `jvmTest --rerun`·`testAndroidHostTest --rerun` 출력에 CDS 경고가 남는지 본다.
2. 남지 않으면 함수와 상수를 지우고 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- e27c51908 커밋 메시지: `MockK가 테스트 중 agent를 붙여 부트 classpath를 늘리면 JVM이 테스트 JVM마다 CDS 경고를 남긴다. -Xlog:cds=off로는 사라지지 않아 테스트 JVM에서 -Xshare:off로 클래스 공유를 끈다.`
- [mockk/mockk#1120](https://github.com/mockk/mockk/issues/1120) "Adding MockK logs JDK Sharing warning"(2026-11-30 닫힘, 2026-12-04 확인). 닫힌 이유는 README의 Known issues에 `-Xshare:off` 우회를 더한 문서 보강이고, agent 부착 방식은 바뀌지 않았다.
- 2026-12-04 확인: 최신 릴리스는 쓰고 있는 1.14.13(2026-12-01)이고, 그 뒤 master 커밋에도 부트 classpath를 늘리지 않게 바꾼 변경은 없다.
