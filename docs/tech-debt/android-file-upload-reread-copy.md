# Android 파일 올리기가 고른 파일을 영구 읽기 허락으로 다시 읽음

| 항목 | 값 |
| --- | --- |
| 상태 | 열림 |
| 종류 | 보류 |
| 기록 | 2026-12-07, taetae98coding/g3-tag-file |
| 기준 | androidx.work(WorkManager, `gradle/libs.versions.toml`의 버전), Android 문서 선택 도구 |
| 해소 신호 | 최대 크기(50MB) 파일을 올리기 전에 앱 저장 공간에 복사하는 시간과 임시 공간이 받아들일 만한지 확인했을 때 |

## 현상

올리기가 끝날 때까지 고른 파일을 다시 읽는 방법이 플랫폼마다 다르다. iOS는 파일 선택 도구가 앱 임시 폴더에 둔 사본을 읽고, Android는 고른 파일의 영구 읽기 허락을 받아 원본을 다시 읽는다. 그래서 Android만 "파일을 제공하는 앱이 허락을 받아 두는 것을 허용하지 않으면 올리기를 시작하지 않는다"는 분기가 있다([파일 보관 스펙](../spec/client/file-storage.md)의 `data > 기기에 두는 것`).

## 지금 처리

Android는 올리기를 맡기기 전에 영구 읽기 허락을 받고, 끝나면 돌려준다.

- `core/file/impl/src/androidMain/kotlin/io/github/taetae98coding/diary/core/file/impl/datasource/AndroidFileLocalDataSource.kt`
- `work/file-upload/src/androidMain/kotlin/io/github/taetae98coding/diary/work/fileupload/scheduler/AndroidFileUploadWorkScheduler.kt`
- `work/file-upload/src/commonMain/kotlin/io/github/taetae98coding/diary/work/fileupload/manager/FileUploadManagerImpl.kt`의 `requestUpload`

## 해소 방법

Android도 올리기를 맡기기 전에 고른 파일을 앱 저장 공간의 사본으로 복사하고, 작업은 그 사본을 읽게 바꾼다. 그러면 영구 읽기 허락을 받고 돌려주는 코드, 작업 태그로 파일 위치를 찾는 코드, 허락을 받지 못했을 때의 분기를 지울 수 있다. 바꾸기 전에 50MB 파일의 복사 시간과 저장 공간 부족 때의 결과를 정해 스펙에 적고, 그 뒤 `file-storage`·`file-add` 테스트 케이스의 붙들어 두기 실패 케이스(TC-5069ce91, TC-4828e410)를 정리한다.

## 근거

2026-12 정합화 작업에서 사용자가 이번 범위에서는 유지하고 통일 후보로 기록하기로 정했다. 사본 방식은 실패 분기를 없애지만, 최대 50MB를 미리 복사하는 시간과 임시 공간이 들어 성능 영향을 먼저 확인해야 한다.
