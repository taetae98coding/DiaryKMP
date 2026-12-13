# 테스트 케이스 문서

테스트 케이스는 [스펙](../spec/README.md)이 확정한 입력과 외부에서 관찰 가능한 결과만 사용해, 코드를 보지 않고도 결과를 판정할 수 있는 블랙박스 관점으로 작성한다.

## 문서 소유권

- 실행 조건(`Given`), 하나의 행동이나 발생 조건(`When`), 관찰 가능한 결과(`Then`)
- 각 케이스의 고유 ID와 근거가 되는 스펙 절
- 조건과 기대 결과의 조합이 여러 개일 때의 테스트 데이터
- 스펙에는 있지만 현재 결정적으로 자동화할 수 없는 케이스의 `작성하지 않는 이유`

클래스, 함수, 레이어, 내부 상태, mock, fixture 같은 구현과 자동화 수단은 문서에 쓰지 않는다. 테스트 코드는 이 문서의 ID를 참조해 추적성을 유지한다.

## 케이스 항목

`Given`, `When`, `Then`, 고유 ID, `근거`는 모든 케이스에 쓴다. `테스트 데이터`와 `작성하지 않는 이유`는 필요할 때만 쓰고, `검증 대상` 항목은 쓰지 않는다.

`작성하지 않는 이유`에는 자동화하지 않는 이유와, 자동화하려면 무엇이 갖춰져야 하는지를 함께 적는다.

## 고유 ID

```text
TC-<UUID>
```

- `UUID`: 소문자 16진수 `8-4-4-4-12` 형식의 무작위 UUID. 예: `TC-3f6c2a1e-9b4d-4c7a-8e21-5d0f7b9a6c13`

ID는 문서, 영역, 순서를 담지 않는다. 케이스를 다른 영역이나 문서로 옮겨도 ID는 바뀌지 않는다.

삭제되거나 제거된 ID는 재사용하지 않는다.

## 목록

| 테스트 케이스 | 기준 스펙 |
| --- | --- |
| [AI 도구 연결](./mcp-server.md) | [AI 도구 연결](../spec/client/mcp-server.md) |
| [AI 도구 제공 공통](./ai-tool.md) | [AI 도구 제공 공통](../spec/client/ai-tool.md) |
| [계정 조회](./account.md) | [계정 조회](../spec/client/account.md) |
| [계정 탈퇴](./account-deletion.md) | [계정 탈퇴(client)](../spec/client/account-deletion.md), [계정 탈퇴(common)](../spec/common/account-deletion.md), [계정 탈퇴(server)](../spec/server/account-deletion.md) |
| [앱 동작 제공](./app-action.md) | [앱 동작 제공](../spec/client/app-action.md) |
| [앱 로깅](./app-logging.md) | [앱 로깅](../spec/client/app-logging.md) |
| [앱 안 웹 로그인 유지](./web-login-persistence.md) | [앱 안 웹 로그인 유지](../spec/client/web-login-persistence.md) |
| [앱 이름](./app-name.md) | [앱 이름](../spec/client/app-name.md) |
| [CalendarBarText](./calendar-bar-text.md) | [CalendarBarText 컴포넌트](../spec/client/calendar-bar-text.md) |
| [CalendarHome](./calendar-home.md) | [CalendarHome](../spec/client/calendar-home.md) |
| [캘린더 디데이 표시](./calendar-dday.md) | [캘린더 디데이 표시](../spec/client/calendar-dday.md) |
| [캘린더 루틴 기록 표시](./calendar-routine.md) | [캘린더 루틴 기록 표시](../spec/client/calendar-routine.md) |
| [캘린더 메모 이동](./calendar-memo-move.md) | [캘린더 메모 이동](../spec/client/calendar-memo-move.md) |
| [캘린더 메모 표시](./calendar-memo.md) | [캘린더 메모 표시](../spec/client/calendar-memo.md) |
| [캘린더 연락처 생일 표시](./calendar-contact-birthday.md) | [캘린더 연락처 생일 표시](../spec/client/calendar-contact-birthday.md) |
| [CalendarMonth](./calendar-month.md) | [CalendarMonth 컴포넌트](../spec/client/calendar-month.md) |
| [Calendar 날짜 선택](./calendar-select.md) | [Calendar 날짜 선택](../spec/client/calendar-select.md) |
| [CalendarTimetable](./calendar-timetable.md) | [CalendarTimetable 화면](../spec/client/calendar-timetable.md) |
| [CalendarText](./calendar-text.md) | [CalendarText 컴포넌트](../spec/client/calendar-text.md) |
| [CalendarWeekOfMonth](./calendar-week-of-month.md) | [CalendarWeekOfMonth 컴포넌트](../spec/client/calendar-week-of-month.md) |
| [Calendar](./calendar.md) | [Calendar 컴포넌트](../spec/client/calendar.md) |
| [카메라 권한 요청](./camera-permission.md) | [카메라 권한 요청](../spec/client/camera-permission.md) |
| [ChecklistAdd](./checklist-add.md) | [ChecklistAdd 화면](../spec/client/checklist-add.md) |
| [ChecklistDetail](./checklist-detail.md) | [ChecklistDetail 화면](../spec/client/checklist-detail.md) |
| [ChecklistHome](./checklist-home.md) | [ChecklistHome 화면](../spec/client/checklist-home.md) |
| [Checklist 목록·상세 배치](./checklist-list-detail.md) | [Checklist 목록·상세 배치](../spec/client/checklist-list-detail.md) |
| [ContactAdd](./contact-add.md) | [ContactAdd 화면](../spec/client/contact-add.md) |
| [ContactDetail](./contact-detail.md) | [ContactDetail 화면](../spec/client/contact-detail.md) |
| [ContactDetail 메모 탭](./contact-detail-memo.md) | [ContactDetail 메모 탭](../spec/client/contact-detail-memo.md) |
| [ContactHome](./contact-home.md) | [ContactHome 화면](../spec/client/contact-home.md) |
| [Contact 목록·상세 배치](./contact-list-detail.md) | [Contact 목록·상세 배치](../spec/client/contact-list-detail.md) |
| [현재 위치 확인](./current-location.md) | [현재 위치 확인](../spec/client/current-location.md) |
| [일일 알림](./daily-notification.md) | [일일 알림(client)](../spec/client/daily-notification.md), [일일 알림(common)](../spec/common/daily-notification.md), [일일 알림(server)](../spec/server/daily-notification.md) |
| [데이터 동기화](./data-sync.md) | [데이터 동기화(client)](../spec/client/data-sync.md), [데이터 동기화(common)](../spec/common/data-sync.md), [데이터 동기화(server)](../spec/server/data-sync.md) |
| [디데이](./dday.md) | [디데이(client)](../spec/client/dday.md), [디데이(common)](../spec/common/dday.md) |
| [디데이 태그](./dday-tag.md) | [디데이 태그](../spec/client/dday-tag.md), [디데이 태그](../spec/common/dday-tag.md) |
| [DDay 목록·상세 배치](./dday-list-detail.md) | [DDay 목록·상세 배치](../spec/client/dday-list-detail.md) |
| [DDayAdd](./dday-add.md) | [DDayAdd 화면](../spec/client/dday-add.md) |
| [DDayDetail](./dday-detail.md) | [DDayDetail 화면](../spec/client/dday-detail.md) |
| [DDayHome](./dday-home.md) | [DDayHome 화면](../spec/client/dday-home.md) |
| [설명 입력 컴포넌트](./description-input.md) | [설명 입력 컴포넌트](../spec/client/description-input.md) |
| [컬러 입력 컴포넌트](./diary-color-input.md) | [컬러 입력 컴포넌트](../spec/client/diary-color-input.md) |
| [DiaryDateTimeInput](./diary-date-time-input.md) | [날짜·시간 입력 컴포넌트](../spec/client/diary-date-time-input.md) |
| [DiaryMap](./diary-map.md) | [DiaryMap 컴포넌트](../spec/client/diary-map.md) |
| [푸시 알림 수신 등록](./fcm-token.md) | [푸시 알림 수신 등록(client)](../spec/client/fcm-token.md), [푸시 알림 수신 등록(common)](../spec/common/fcm-token.md), [푸시 알림 수신 등록(server)](../spec/server/fcm-token.md) |
| [FileAdd](./file-add.md) | [FileAdd 화면](../spec/client/file-add.md) |
| [FileDetail](./file-detail.md) | [FileDetail 화면](../spec/client/file-detail.md) |
| [파일 내려받기](./file-download.md) | [파일 내려받기](../spec/client/file-download.md) |
| [FileHome](./file-home.md) | [FileHome 화면](../spec/client/file-home.md) |
| [File 목록·상세 배치](./file-list-detail.md) | [File 목록·상세 배치](../spec/client/file-list-detail.md) |
| [파일 보관](./file-storage.md) | [파일 보관(client)](../spec/client/file-storage.md), [파일 보관(common)](../spec/common/file-storage.md), [파일 보관(server)](../spec/server/file-storage.md) |
| [파일 올리기 알림](./file-upload-notification.md) | [파일 올리기 알림](../spec/client/file-upload-notification.md) |
| [Gemini 모델 목록 조회](./gemini-model-list.md) | [Gemini 모델 목록 조회](../spec/client/gemini-model-list.md) |
| [Google 장소 검색](./google-place-search.md) | [Google 장소 검색](../spec/client/google-place-search.md) |
| [공휴일 국가 설정](./holiday-country.md) | [공휴일 국가 설정](../spec/client/holiday-country.md) |
| [기기에 저장한 공휴일](./holiday-database.md) | [기기에 저장한 공휴일](../spec/client/holiday-database.md) |
| [공휴일 동기화](./holiday-fetch.md) | [공휴일 동기화](../spec/client/holiday-fetch.md) |
| [HolidayHome](./holiday-home.md) | [HolidayHome 화면](../spec/client/holiday-home.md) |
| [공휴일 노출 설정](./holiday-visibility.md) | [공휴일 노출 설정](../spec/client/holiday-visibility.md) |
| [데스크톱 앱 데이터 저장 위치](./jvm-database-storage.md) | [데스크톱 앱 데이터 저장 위치](../spec/client/jvm-database-storage.md) |
| [위치 권한 요청](./location-permission.md) | [위치 권한 요청](../spec/client/location-permission.md) |
| [Login](./login.md) | [Login 화면(client)](../spec/client/login.md), [로그인(common)](../spec/common/login.md), [로그인(server)](../spec/server/login.md) |
| [음력 자료 동기화](./lunar-fetch.md) | [음력 자료 동기화](../spec/client/lunar-fetch.md) |
| [MemoAdd](./memo-add.md) | [MemoAdd 화면](../spec/client/memo-add.md) |
| [MemoDetail](./memo-detail.md) | [MemoDetail 화면](../spec/client/memo-detail.md) |
| [MemoFinishedList](./memo-finished-list.md) | [MemoFinishedList 화면](../spec/client/memo-finished-list.md) |
| [MemoFinishedList 목록·상세 배치](./memo-finished-list-detail.md) | [MemoFinishedList 목록·상세 배치](../spec/client/memo-finished-list-detail.md) |
| [메모 Gemini 작성 도우미](./memo-gemini.md) | [메모 Gemini 작성 도우미](../spec/client/memo-gemini.md) |
| [MemoHome 목록](./memo-home.md) | [MemoHome 목록](../spec/client/memo-home.md) |
| [Memo 목록·상세 배치](./memo-list-detail.md) | [Memo 목록·상세 배치](../spec/client/memo-list-detail.md) |
| [메모 연락처](./memo-contact.md) | [메모 연락처](../spec/client/memo-contact.md), [메모 연락처](../spec/common/memo-contact.md) |
| [메모 연락처 입력 컴포넌트](./memo-contact-input.md) | [메모 연락처 입력 컴포넌트](../spec/client/memo-contact-input.md) |
| [메모 장소 카드](./memo-place-card.md) | [메모 장소 카드 컴포넌트](../spec/client/memo-place-card.md) |
| [메모 장소](./memo-place.md) | [메모 장소](../spec/client/memo-place.md), [메모 장소](../spec/common/memo-place.md) |
| [대표 태그](./primary-tag.md) | [대표 태그](../spec/client/primary-tag.md), [대표 태그](../spec/common/primary-tag.md) |
| [대표 태그 입력 컴포넌트](./primary-tag-input.md) | [대표 태그 입력 컴포넌트](../spec/client/primary-tag-input.md) |
| [메모 태그](./memo-tag.md) | [메모 태그](../spec/client/memo-tag.md), [메모 태그](../spec/common/memo-tag.md) |
| [메모 웹 입력 컴포넌트](./memo-web-input.md) | [메모 웹 입력 컴포넌트](../spec/client/memo-web-input.md) |
| [메모 웹](./memo-web.md) | [메모 웹](../spec/client/memo-web.md), [메모 웹](../spec/common/memo-web.md) |
| [항목 공유 공통](./entity-share.md) | [항목 공유 공통](../spec/client/entity-share.md) |
| [항목 완료 메모 목록](./entity-memo-finished-list.md) | [항목 완료 메모 목록 화면](../spec/client/entity-memo-finished-list.md) |
| [항목 완료 메모 목록·상세 배치](./entity-memo-finished-list-detail.md) | [항목 완료 메모 목록·상세 배치](../spec/client/entity-memo-finished-list-detail.md) |
| [항목 태그 입력 컴포넌트](./entity-tag-input.md) | [항목 태그 입력 컴포넌트](../spec/client/entity-tag-input.md) |
| [MoreHome](./more-home.md) | [MoreHome 화면](../spec/client/more-home.md) |
| [MusicAdd](./music-add.md) | [MusicAdd 화면](../spec/client/music-add.md) |
| [MusicDetail](./music-detail.md) | [MusicDetail 화면](../spec/client/music-detail.md) |
| [네이버 장소 검색](./naver-place-search.md) | [네이버 장소 검색](../spec/client/naver-place-search.md) |
| [알림 권한 요청](./notification-permission.md) | [알림 권한 요청](../spec/client/notification-permission.md) |
| [Play Integrity 판정 기록](./play-integrity-logging.md) | [Play Integrity 판정 기록(client)](../spec/client/play-integrity-logging.md), [Play Integrity 판정 기록(common)](../spec/common/play-integrity-logging.md), [Play Integrity 판정 기록(server)](../spec/server/play-integrity-logging.md) |
| [PlaceAdd](./place-add.md) | [PlaceAdd 화면](../spec/client/place-add.md) |
| [PlaceDetail](./place-detail.md) | [PlaceDetail 화면](../spec/client/place-detail.md) |
| [PlaceDetail 메모 탭](./place-detail-memo.md) | [PlaceDetail 메모 탭](../spec/client/place-detail-memo.md) |
| [PlaceHome](./place-home.md) | [PlaceHome 화면](../spec/client/place-home.md) |
| [장소 태그](./place-tag.md) | [장소 태그](../spec/client/place-tag.md), [장소 태그](../spec/common/place-tag.md) |
| [연락처 태그](./contact-tag.md) | [연락처 태그](../spec/client/contact-tag.md), [연락처 태그](../spec/common/contact-tag.md) |
| [체크리스트 태그](./checklist-tag.md) | [체크리스트 태그](../spec/client/checklist-tag.md), [체크리스트 태그](../spec/common/checklist-tag.md) |
| [곡 태그](./music-tag.md) | [곡 태그](../spec/client/music-tag.md), [곡 태그](../spec/common/music-tag.md) |
| [QR 태그](./qr-tag.md) | [QR 태그](../spec/client/qr-tag.md), [QR 태그](../spec/common/qr-tag.md) |
| [장소 검색 다이얼로그](./place-search-dialog.md) | [장소 검색 다이얼로그 컴포넌트](../spec/client/place-search-dialog.md) |
| [PlaylistHome](./playlist-home.md) | [PlaylistHome 화면](../spec/client/playlist-home.md) |
| [Playlist 목록·상세 배치](./playlist-list-detail.md) | [Playlist 목록·상세 배치](../spec/client/playlist-list-detail.md) |
| [프로필 이미지 변경](./profile-image.md) | [프로필 이미지 변경(client)](../spec/client/profile-image.md), [프로필 이미지 변경(common)](../spec/common/profile-image.md), [프로필 이미지 변경(server)](../spec/server/profile-image.md) |
| [Profile](./profile.md) | [Profile 화면](../spec/client/profile.md) |
| [ProfileImageEdit](./profile-image-edit.md) | [ProfileImageEdit 화면](../spec/client/profile-image-edit.md) |
| [ProfileImageViewer](./profile-image-viewer.md) | [ProfileImageViewer 화면](../spec/client/profile-image-viewer.md) |
| [QrAdd](./qr-add.md) | [QrAdd 화면](../spec/client/qr-add.md) |
| [QrDetail](./qr-detail.md) | [QrDetail 화면](../spec/client/qr-detail.md) |
| [QrHome](./qr-home.md) | [QrHome 화면](../spec/client/qr-home.md) |
| [QrScan](./qr-scan.md) | [QrScan 화면](../spec/client/qr-scan.md) |
| [QR 목록·상세 배치](./qr-list-detail.md) | [QR 목록·상세 배치](../spec/client/qr-list-detail.md) |
| [원격 응답 실패 보고](./remote-response-failure-logging.md) | [원격 응답 실패 보고](../spec/client/remote-response-failure-logging.md) |
| [루틴](./routine.md) | [루틴(client)](../spec/client/routine.md), [루틴(common)](../spec/common/routine.md) |
| [루틴 태그](./routine-tag.md) | [루틴 태그](../spec/client/routine-tag.md), [루틴 태그](../spec/common/routine-tag.md) |
| [RoutineAdd](./routine-add.md) | [RoutineAdd 화면](../spec/client/routine-add.md) |
| [RoutineDetail](./routine-detail.md) | [RoutineDetail 화면](../spec/client/routine-detail.md) |
| [RoutineFinishedList](./routine-finished-list.md) | [RoutineFinishedList 화면](../spec/client/routine-finished-list.md) |
| [RoutineFinishedList 목록·상세 배치](./routine-finished-list-detail.md) | [RoutineFinishedList 목록·상세 배치](../spec/client/routine-finished-list-detail.md) |
| [RoutineHome](./routine-home.md) | [RoutineHome 화면](../spec/client/routine-home.md) |
| [Routine 목록·상세 배치](./routine-list-detail.md) | [Routine 목록·상세 배치](../spec/client/routine-list-detail.md) |
| [맨 위로 돌아가기](./scroll-to-top.md) | [맨 위로 돌아가기](../spec/client/scroll-to-top.md) |
| [SearchHome](./search-home.md) | [SearchHome 화면](../spec/client/search-home.md) |
| [화면 조회 로깅](./screen-view-logging.md) | [화면 조회 로깅](../spec/client/screen-view-logging.md) |
| [SettingGemini](./setting-gemini.md) | [SettingGemini 화면](../spec/client/setting-gemini.md) |
| [SettingHoliday](./setting-holiday.md) | [SettingHoliday 화면](../spec/client/setting-holiday.md) |
| [SettingHome](./setting-home.md) | [SettingHome 화면](../spec/client/setting-home.md) |
| [Setting 목록·상세 배치](./setting-list-detail.md) | [Setting 목록·상세 배치](../spec/client/setting-list-detail.md) |
| [SettingMap](./setting-map.md) | [SettingMap 화면](../spec/client/setting-map.md) |
| [SettingMcp](./setting-mcp.md) | [SettingMcp 화면](../spec/client/setting-mcp.md) |
| [공유로 항목 추가](./share-add.md) | [공유로 항목 추가](../spec/client/share-add.md) |
| [Spotlight 항목 노출](./spotlight.md) | [Spotlight 항목 노출](../spec/client/spotlight.md) |
| [SwipeToFinishAndDelete 컴포넌트](./swipe-to-finish-and-delete.md) | [SwipeToFinishAndDelete 컴포넌트](../spec/client/swipe-to-finish-and-delete.md) |
| [새로고침](./sync-refresh.md) | [새로고침](../spec/client/sync-refresh.md) |
| [TagAdd](./tag-add.md) | [TagAdd 화면](../spec/client/tag-add.md) |
| [TagDetail](./tag-detail.md) | [TagDetail 화면](../spec/client/tag-detail.md) |
| [TagDetail 메모 탭](./tag-detail-memo.md) | [TagDetail 메모 탭](../spec/client/tag-detail-memo.md) |
| [TagDetail 웹 탭](./tag-detail-web.md) | [TagDetail 웹 탭](../spec/client/tag-detail-web.md) |
| [TagDetail 장소 탭](./tag-detail-place.md) | [TagDetail 장소 탭](../spec/client/tag-detail-place.md) |
| [TagDetail 연락처 탭](./tag-detail-contact.md) | [TagDetail 연락처 탭](../spec/client/tag-detail-contact.md) |
| [TagDetail 체크리스트 탭](./tag-detail-checklist.md) | [TagDetail 체크리스트 탭](../spec/client/tag-detail-checklist.md) |
| [TagDetail 곡 탭](./tag-detail-music.md) | [TagDetail 곡 탭](../spec/client/tag-detail-music.md) |
| [TagDetail QR 탭](./tag-detail-qr.md) | [TagDetail QR 탭](../spec/client/tag-detail-qr.md) |
| [TagDetail 디데이 탭](./tag-detail-dday.md) | [TagDetail 디데이 탭](../spec/client/tag-detail-dday.md) |
| [TagDetail 루틴 탭](./tag-detail-routine.md) | [TagDetail 루틴 탭](../spec/client/tag-detail-routine.md) |
| [TagFinishedList](./tag-finished-list.md) | [TagFinishedList 화면](../spec/client/tag-finished-list.md) |
| [TagFinishedList 목록·상세 배치](./tag-finished-list-detail.md) | [TagFinishedList 목록·상세 배치](../spec/client/tag-finished-list-detail.md) |
| [TagHome 목록](./tag-home.md) | [TagHome 목록](../spec/client/tag-home.md) |
| [태그 연결](./tag-link.md) | [태그 연결](../spec/client/tag-link.md), [태그 연결](../spec/common/tag-link.md) |
| [태그 연결 입력 컴포넌트](./tag-link-input.md) | [태그 연결 입력 컴포넌트](../spec/client/tag-link-input.md) |
| [Tag 목록·상세 배치](./tag-list-detail.md) | [Tag 목록·상세 배치](../spec/client/tag-list-detail.md) |
| [TagMemoFinishedList](./tag-memo-finished-list.md) | [TagMemoFinishedList 화면](../spec/client/tag-memo-finished-list.md) |
| [TagMemoFinishedList 목록·상세 배치](./tag-memo-finished-list-detail.md) | [TagMemoFinishedList 목록·상세 배치](../spec/client/tag-memo-finished-list-detail.md) |
| [TagRoutineFinishedList](./tag-routine-finished-list.md) | [TagRoutineFinishedList 화면](../spec/client/tag-routine-finished-list.md) |
| [TagRoutineFinishedList 목록·상세 배치](./tag-routine-finished-list-detail.md) | [TagRoutineFinishedList 목록·상세 배치](../spec/client/tag-routine-finished-list-detail.md) |
| [제목 입력](./title-input.md) | [제목 입력](../spec/client/title-input.md) |
| [Timetable](./timetable.md) | [Timetable 컴포넌트](../spec/client/timetable.md) |
| [TopLevelNavigation](./top-level-navigation.md) | [TopLevelNavigation](../spec/client/top-level-navigation.md) |
| [기능 실패 로깅](./usecase-failure-logging.md) | [기능 실패 로깅](../spec/client/usecase-failure-logging.md) |
| [WebAdd](./web-add.md) | [WebAdd 화면](../spec/client/web-add.md) |
| [WebDetail](./web-detail.md) | [WebDetail 화면](../spec/client/web-detail.md) |
| [WebDetail 메모 탭](./web-detail-memo.md) | [WebDetail 메모 탭](../spec/client/web-detail-memo.md) |
| [WebHome](./web-home.md) | [WebHome 화면](../spec/client/web-home.md) |
| [웹 태그](./web-tag.md) | [웹 태그](../spec/client/web-tag.md), [웹 태그](../spec/common/web-tag.md) |
| [Web 목록·상세 배치](./web-list-detail.md) | [Web 목록·상세 배치](../spec/client/web-list-detail.md) |
| [현재 날씨 동기화](./weather-fetch.md) | [현재 날씨 동기화](../spec/client/weather-fetch.md) |

다음 공통 스펙은 전용 테스트 케이스 문서를 두지 않고, 그 스펙을 사용하는 화면의 문서에 케이스를 둔다.

- [태그 필터 스펙](../spec/client/tag-filter.md) → [MemoHome 목록](./memo-home.md), [CalendarHome](./calendar-home.md), [DDayHome](./dday-home.md), [RoutineHome](./routine-home.md)
- [연도별 자료 동기화 스펙](../spec/client/yearly-data-sync.md) → [공휴일 동기화](./holiday-fetch.md), [음력 자료 동기화](./lunar-fetch.md), [기기에 저장한 공휴일](./holiday-database.md)
- [태그 선택 입력 공통 스펙](../spec/client/tag-select-input.md) → [대표 태그 입력 컴포넌트](./primary-tag-input.md), [항목 태그 입력 컴포넌트](./entity-tag-input.md), [태그 연결 입력 컴포넌트](./tag-link-input.md)
  - 세 입력 문서가 공통 스펙의 같은 절을 각자의 대상과 문구에 맞춰 갖는다.
- [메모 항목 선택 입력 공통 스펙](../spec/client/memo-entity-input.md) → [메모 웹 입력 컴포넌트](./memo-web-input.md), [메모 연락처 입력 컴포넌트](./memo-contact-input.md)
  - 두 입력 문서가 공통 스펙의 절을 기준 스펙의 절 이름으로 각자 갖는다.
- [페이지 조회 목록의 자리 표시 스펙](../spec/client/paged-list-placeholder.md) → [ContactHome](./contact-home.md), [TagHome 목록](./tag-home.md), [TagFinishedList](./tag-finished-list.md), [TagDetail 메모 탭](./tag-detail-memo.md), [TagDetail 웹 탭](./tag-detail-web.md), [TagDetail 장소 탭](./tag-detail-place.md), [TagDetail 연락처 탭](./tag-detail-contact.md), [TagDetail 체크리스트 탭](./tag-detail-checklist.md), [TagDetail 곡 탭](./tag-detail-music.md), [TagDetail QR 탭](./tag-detail-qr.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md), [MemoHome 목록](./memo-home.md), [MemoFinishedList](./memo-finished-list.md), [PlaceHome](./place-home.md), [SearchHome](./search-home.md), [메모 장소 카드](./memo-place-card.md), [대표 태그 입력 컴포넌트](./primary-tag-input.md), [메모 웹 입력 컴포넌트](./memo-web-input.md), [메모 연락처 입력 컴포넌트](./memo-contact-input.md), [태그 연결 입력 컴포넌트](./tag-link-input.md), [항목 태그 입력 컴포넌트](./entity-tag-input.md), [WebHome](./web-home.md), [PlaylistHome](./playlist-home.md), [QrHome](./qr-home.md), [ChecklistHome](./checklist-home.md), [DDayHome](./dday-home.md), [TagDetail 디데이 탭](./tag-detail-dday.md), [RoutineHome](./routine-home.md), [RoutineDetail](./routine-detail.md), [TagDetail 루틴 탭](./tag-detail-routine.md), [RoutineFinishedList](./routine-finished-list.md), [TagRoutineFinishedList](./tag-routine-finished-list.md)
  - `보던 자리 유지`에서 시스템이 앱을 정리했다가 다시 만든 뒤 위치를 복원하는 케이스는 [MemoHome 목록](./memo-home.md)의 `TC-7618a751-a446-4f00-9e92-d70f6033fb40`이 대표로 갖는다. 이 경계의 케이스를 이미 가진 [TagHome 목록](./tag-home.md), [TagFinishedList](./tag-finished-list.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [MemoFinishedList](./memo-finished-list.md), [WebHome](./web-home.md), [ContactHome](./contact-home.md), [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md)은 그 케이스를 그대로 두고, 나머지 목록은 이 경계의 케이스를 따로 두지 않는다.
- [목록 빈 상태 스펙](../spec/client/list-empty-state.md) → [ContactHome](./contact-home.md), [TagHome 목록](./tag-home.md), [TagFinishedList](./tag-finished-list.md), [TagDetail 메모 탭](./tag-detail-memo.md), [TagDetail 웹 탭](./tag-detail-web.md), [TagDetail 장소 탭](./tag-detail-place.md), [TagDetail 연락처 탭](./tag-detail-contact.md), [TagDetail 체크리스트 탭](./tag-detail-checklist.md), [TagDetail 곡 탭](./tag-detail-music.md), [TagDetail QR 탭](./tag-detail-qr.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md), [MemoHome 목록](./memo-home.md), [MemoFinishedList](./memo-finished-list.md), [RoutineHome](./routine-home.md), [PlaceHome](./place-home.md), [WebHome](./web-home.md), [PlaylistHome](./playlist-home.md), [QrHome](./qr-home.md), [ChecklistHome](./checklist-home.md), [DDayHome](./dday-home.md), [TagDetail 디데이 탭](./tag-detail-dday.md), [TagDetail 루틴 탭](./tag-detail-routine.md), [RoutineFinishedList](./routine-finished-list.md), [TagRoutineFinishedList](./tag-routine-finished-list.md), [SearchHome](./search-home.md)
- [목록 추가 단축키 스펙](../spec/client/list-add-shortcut.md) → [MemoHome 목록](./memo-home.md), [TagHome 목록](./tag-home.md), [RoutineHome](./routine-home.md), [ContactHome](./contact-home.md), [FileHome](./file-home.md), [PlaceHome](./place-home.md), [PlaylistHome](./playlist-home.md), [QrHome](./qr-home.md), [ChecklistHome](./checklist-home.md), [WebHome](./web-home.md), [DDayHome](./dday-home.md)
  - 각 화면 문서가 자기 화면의 추가로 이동하는 케이스를 갖는다. 목록과 상세를 함께 쓰는 동안 상세 영역에 추가가 놓여 단축키로도 추가하지 않는 경우는 각 목록·상세 배치 문서의 추가 수단 케이스가 함께 다룬다. 상세 영역 화면의 탭 단축키와 겹칠 때 초점이 있는 영역이 단축키를 처리하는 케이스와 화면이 다시 만들어진 뒤 직전 영역에 초점이 놓이는 케이스는 [Tag 목록·상세 배치](./tag-list-detail.md)와 [Contact 목록·상세 배치](./contact-list-detail.md)가 갖는다. 직전 영역 없이 목록과 상세가 처음 함께 열려 상세 영역에 초점이 놓이는 케이스, 다른 화면에서 함께 돌아온 뒤 직전 영역에 초점이 놓이는 케이스, 다시 만들어진 뒤 상세 영역에서 빠졌다가 다시 놓인 상세에 초점이 놓이는 케이스는 모든 배치가 같은 목록·상세 공통 처리를 쓰므로 [Tag 목록·상세 배치](./tag-list-detail.md)가 대표로 갖는다. 정한 영역의 화면이 단축키를 처리하지 않아 다른 영역에 초점이 놓이는 케이스는 상세 화면에 추가 단축키가 없는 [Memo 목록·상세 배치](./memo-list-detail.md)가 대표로 갖는다. 다른 화면에서 돌아온 뒤와 화면이 다시 만들어진 뒤 단축키가 바로 동작하는 케이스는 모든 화면이 같은 처리기를 쓰므로 [MemoHome 목록](./memo-home.md)이 대표로 갖는다. 추가를 실행할 수 없다가 다시 할 수 있게 되어도 사용자가 옮긴 초점이 남는 케이스는 실행할 수 없는 동안이 분명한 [FileHome](./file-home.md)이 대표로 갖는다. 목록과 상세를 함께 보는 동안 초점이 있던 상세 영역의 화면이 사라진 뒤 목록이 초점을 받는 케이스는 모든 배치가 같은 목록·상세 공통 처리를 쓰므로 [Memo 목록·상세 배치](./memo-list-detail.md)가 대표로 갖는다. 웹 상세는 목록과 함께 표시하지 않으므로 겹치는 경우가 없다.
- [목록 필터 반영 스펙](../spec/client/list-filter.md) → [TagHome 목록](./tag-home.md), [MemoHome 목록](./memo-home.md), [CalendarHome](./calendar-home.md), [ContactHome](./contact-home.md), [DDayHome](./dday-home.md), [RoutineHome](./routine-home.md)
  - 여섯 문서가 각자의 필터와 목록 항목에 맞춰 같은 공통 규칙의 케이스를 각각 갖는다.
- [목록 정렬 스펙](../spec/client/list-sort.md) → [TagHome 목록](./tag-home.md), [MemoHome 목록](./memo-home.md), [WebHome](./web-home.md), [ContactHome](./contact-home.md), [MemoFinishedList](./memo-finished-list.md), [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md), [ChecklistDetail](./checklist-detail.md), [SearchHome](./search-home.md), [PlaceHome](./place-home.md), [TagDetail 장소 탭](./tag-detail-place.md), [TagFinishedList](./tag-finished-list.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [PlaylistHome](./playlist-home.md)
  - 메모 목록의 세 정렬은 [MemoHome 목록](./memo-home.md)이, 그 밖의 목록이 함께 쓰는 두 정렬은 [WebHome](./web-home.md)이 대표로 갖는다. 제목순 대신 이름순을 쓰는 연락처 목록은 [ContactHome](./contact-home.md)이, 완료된 메모 목록의 세 정렬은 [MemoFinishedList](./memo-finished-list.md)가 갖는다. 항목 상세 메모 탭은 [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md)이 각자 정렬 표시, 정렬 선택과 반영, 빈 목록에서의 정렬 컨트롤 케이스를 갖는다. 세 메모 탭은 메모 목록과 같은 정렬 상태 관리를 쓰므로, 처음부터 새 순서로 보이는 반영 방식과 같은 기준을 다시 고를 때의 순서 유지, `정렬 선택 유지`의 재생성·시스템 종료·재실행 경계는 [MemoHome 목록](./memo-home.md)이 대표로 갖는다. 다른 목록에 없는 두 정렬(추가순, 체크 안 된 항목 우선)을 쓰는 체크 항목 목록은 [ChecklistDetail](./checklist-detail.md)이 정렬 표시, 선택과 반영, 선택 유지, 빈 목록에서의 정렬 컨트롤 케이스를 갖는다. 유형마다 정렬을 따로 고르는 [SearchHome](./search-home.md)은 유형별 정렬 선택과 그 유지 케이스, 그리고 `정렬 반영`에서 처음으로 돌아가는 시점과 같은 정렬을 다시 고를 때 보던 자리를 지키는 케이스를, 두 보기 모드가 정렬을 함께 쓰는 [PlaceHome](./place-home.md)과 [TagDetail 장소 탭](./tag-detail-place.md)은 그 공유 케이스를 갖는다. [PlaceHome](./place-home.md), [TagFinishedList](./tag-finished-list.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md)은 각자 `정렬 선택 유지`의 경계 케이스를 갖는다. [PlaylistHome](./playlist-home.md)은 곡 목록에서 두 정렬의 표시, 선택과 반영, 최근 수정순의 순서, 목록에 곡이 없을 때의 정렬 컨트롤과 `정렬 선택 유지`의 경계 케이스를 갖는다. 그 밖의 목록은 각자의 정렬 케이스를 두지 않는다.
- [입력 정지 대기 시간 스펙](../spec/client/input-idle-delay.md) → [대표 태그 입력 컴포넌트](./primary-tag-input.md), [PlaceAdd](./place-add.md), [PlaceDetail](./place-detail.md), [QrAdd](./qr-add.md), [QrDetail](./qr-detail.md), [장소 검색 다이얼로그 컴포넌트](./place-search-dialog.md)
  - 직접 입력한 좌표를 지도에 반영하는 대기의 케이스는 [PlaceAdd](./place-add.md)가 대표로 갖고, [PlaceDetail](./place-detail.md)은 기본 지도가 바뀐 뒤의 반영을 `TC-249e3f61-04fd-4c80-9aa1-9e9583f6dbca`로 갖는다.
- [검색어 일치 판정 스펙](../spec/client/search-match.md) → [SearchHome](./search-home.md), [대표 태그 입력 컴포넌트](./primary-tag-input.md), [메모 장소 카드](./memo-place-card.md), [메모 웹 입력 컴포넌트](./memo-web-input.md), [메모 연락처 입력 컴포넌트](./memo-contact-input.md), [태그 연결 입력 컴포넌트](./tag-link-input.md), [항목 태그 입력 컴포넌트](./entity-tag-input.md), [장소 검색 다이얼로그 컴포넌트](./place-search-dialog.md)
  - `검색어 반영 시점`의 케이스는 [대표 태그 입력 컴포넌트](./primary-tag-input.md)와 [SearchHome](./search-home.md)이 대표로 갖는다. 메모의 연락처·웹·장소 선택 목록은 따로 같은 반영 시점을 쓰므로, 입력하는 동안 기다리는 것과 비우면 곧바로 반영하는 케이스는 [메모 연락처 입력 컴포넌트](./memo-contact-input.md)가 세 목록을 대표해 갖고, 종료 뒤 복원한 검색어의 반영 케이스는 세 문서가 각자 갖는다. 같은 정책을 쓰는 나머지 목록은 각자의 검색 케이스만 둔다.
- [장소 보기 모드 스펙](../spec/client/place-view-mode.md) → [PlaceHome](./place-home.md), [TagDetail 장소 탭](./tag-detail-place.md)
  - 두 문서가 각자의 기본 보기 모드와 노출 대상 장소, 현재 위치 확인 시점에 맞춰 같은 공통 규칙의 케이스를 각각 갖는다.
- [권한 요청 공통 스펙](../spec/client/permission.md) → [알림 권한 요청](./notification-permission.md), [위치 권한 요청](./location-permission.md), [카메라 권한 요청](./camera-permission.md)
  - 세 권한 문서가 공통 스펙의 요청 시점, 요청 기준, 요청 결과 케이스를 각자의 권한과 요청 지점에 맞춰 각각 갖는다.
- [항목 연결 공통 스펙](../spec/common/entity-link.md)과 [앱 스펙](../spec/client/entity-link.md) → [메모 태그](./memo-tag.md), [메모 장소](./memo-place.md), [메모 웹](./memo-web.md), [메모 연락처](./memo-contact.md), [웹 태그](./web-tag.md), [장소 태그](./place-tag.md), [연락처 태그](./contact-tag.md), [체크리스트 태그](./checklist-tag.md), [곡 태그](./music-tag.md), [QR 태그](./qr-tag.md), [태그 연결](./tag-link.md), [디데이 태그](./dday-tag.md), [루틴 태그](./routine-tag.md)
  - 각 연결 문서가 공통 스펙의 절을 자기 연결 종류에 맞춰 각각 갖는다.
- [항목 태그 연결 공통 스펙](../spec/common/entity-tag.md)과 [앱 스펙](../spec/client/entity-tag.md) → [메모 태그](./memo-tag.md), [웹 태그](./web-tag.md), [장소 태그](./place-tag.md), [연락처 태그](./contact-tag.md), [체크리스트 태그](./checklist-tag.md), [곡 태그](./music-tag.md), [QR 태그](./qr-tag.md), [디데이 태그](./dday-tag.md), [루틴 태그](./routine-tag.md)
- [항목 추가 화면 공통 스펙](../spec/client/entity-add.md) → [MemoAdd](./memo-add.md), [TagAdd](./tag-add.md), [PlaceAdd](./place-add.md), [WebAdd](./web-add.md), [ContactAdd](./contact-add.md), [MusicAdd](./music-add.md), [QrAdd](./qr-add.md), [RoutineAdd](./routine-add.md), [ChecklistAdd](./checklist-add.md), [DDayAdd](./dday-add.md)
  - 각 추가 화면 문서가 공통 스펙의 절을 자기 화면의 입력과 동작에 맞춰 각각 갖는다.
- [입력 글자 다듬기 스펙](../spec/common/text-input.md)과 [앱 스펙](../spec/client/text-input.md), [서버 스펙](../spec/server/text-input.md) → [MemoAdd](./memo-add.md), [TagAdd](./tag-add.md), [PlaceAdd](./place-add.md), [WebAdd](./web-add.md), [ContactAdd](./contact-add.md), [MusicAdd](./music-add.md), [QrAdd](./qr-add.md), [RoutineAdd](./routine-add.md), [ChecklistAdd](./checklist-add.md), [DDayAdd](./dday-add.md), [MemoDetail](./memo-detail.md), [TagDetail](./tag-detail.md), [PlaceDetail](./place-detail.md), [WebDetail](./web-detail.md), [ContactDetail](./contact-detail.md), [MusicDetail](./music-detail.md), [QrDetail](./qr-detail.md), [RoutineDetail](./routine-detail.md), [ChecklistDetail](./checklist-detail.md), [DDayDetail](./dday-detail.md), [FileDetail](./file-detail.md), [SettingGemini](./setting-gemini.md), [파일 보관](./file-storage.md), [데이터 동기화](./data-sync.md)
  - 각 추가·상세·설정 문서가 자기 화면이 기록하는 글자 값의 다듬기와 저장된 내용과의 비교 케이스를 갖는다. 앱이 파일을 올릴 때와 서버가 보관할 때의 케이스는 [파일 보관](./file-storage.md)이, 서버가 동기화 업로드를 받을 때의 케이스는 [데이터 동기화](./data-sync.md)가 갖는다.
- [기기 설정 화면 공통 스펙](../spec/client/device-setting.md) → [SettingMap](./setting-map.md), [SettingGemini](./setting-gemini.md), [SettingMcp](./setting-mcp.md)
  - 각 설정 문서가 공통 스펙의 절을 자기 설정 값과 화면에 맞춰 각각 갖는다. `환경별 저장 영역`의 케이스는 [SettingMap](./setting-map.md)이 갖고, 같은 저장 영역을 쓰는 나머지 설정 문서는 이 절의 케이스를 따로 두지 않는다.
- [새로고침 스펙](../spec/client/sync-refresh.md) → [새로고침](./sync-refresh.md), 각 새로고침 대상 화면의 테스트 케이스 문서
  - [새로고침](./sync-refresh.md)이 계기, 진행 표시 기준, 중복 요청 처리와 실행 경계의 케이스를 갖는다. TagDetail 웹·장소·연락처·체크리스트·곡·QR·디데이·루틴 탭, PlaceHome, WebHome, ContactHome, PlaylistHome, QrHome, ChecklistHome, DDayHome에서 당겨 요청하고 진행을 표시하는 케이스와 새로 받은 내용이 화면에 반영되는 케이스는 각 화면 문서가 갖는다.
- [앱 활성 상태 스펙](../spec/client/app-active-state.md) → [데이터 동기화](./data-sync.md), [푸시 알림 수신 등록](./fcm-token.md), [Play Integrity 판정 기록](./play-integrity-logging.md), [앱 안 웹 로그인 유지](./web-login-persistence.md)
  - 각 문서가 활성 상태를 계기로 하는 자기 동작의 케이스를 갖는다. 플랫폼별 활성 상태 판정의 케이스는 [데이터 동기화](./data-sync.md)가 대표로 갖는다.
- [앱 밖 브라우저 열기 스펙](../spec/client/external-browser-open.md) → [CalendarHome](./calendar-home.md), [CalendarTimetable](./calendar-timetable.md), [PlaceDetail](./place-detail.md), [WebDetail](./web-detail.md), [MusicDetail](./music-detail.md), [SettingGemini](./setting-gemini.md)
  - 각 화면 문서가 `열지 못했을 때`의 케이스를 자기 화면과 안내 문구에 맞춰 각각 갖는다.
- [장소 앱 스펙](../spec/client/place.md)과 [장소 스펙](../spec/common/place.md) → [PlaceAdd](./place-add.md), [PlaceDetail](./place-detail.md), [QrAdd](./qr-add.md), [QrDetail](./qr-detail.md)
  - PlaceAdd와 PlaceDetail은 장소 좌표의 규칙을, QrAdd와 QrDetail은 위치 QR 값의 좌표에 적용되는 부분을 각자의 케이스로 갖는다.
- [장소 검색 공통 스펙](../spec/client/place-search.md) → [Google 장소 검색](./google-place-search.md), [네이버 장소 검색](./naver-place-search.md)
- [SwipeToFinishAndDelete 컴포넌트 스펙](../spec/client/swipe-to-finish-and-delete.md)의 `안내와 실행 취소` → [MemoHome 목록](./memo-home.md), [MemoFinishedList](./memo-finished-list.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [TagDetail 메모 탭](./tag-detail-memo.md), [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md), [TagHome 목록](./tag-home.md), [TagFinishedList](./tag-finished-list.md), [WebHome](./web-home.md), [TagDetail 웹 탭](./tag-detail-web.md), [PlaceHome](./place-home.md), [TagDetail 장소 탭](./tag-detail-place.md), [TagDetail 연락처 탭](./tag-detail-contact.md), [TagDetail 체크리스트 탭](./tag-detail-checklist.md), [TagDetail 곡 탭](./tag-detail-music.md), [TagDetail QR 탭](./tag-detail-qr.md), [ContactHome](./contact-home.md), [PlaylistHome](./playlist-home.md), [QrHome](./qr-home.md), [ChecklistHome](./checklist-home.md), [SearchHome](./search-home.md), [DDayHome](./dday-home.md), [TagDetail 디데이 탭](./tag-detail-dday.md), [RoutineHome](./routine-home.md), [TagDetail 루틴 탭](./tag-detail-routine.md), [RoutineFinishedList](./routine-finished-list.md), [TagRoutineFinishedList](./tag-routine-finished-list.md)
  - 화면이 재생성되거나 앱이 백그라운드에 다녀올 때의 실행 경계 케이스는 [MemoHome 목록](./memo-home.md)이 대표로 갖고, 나머지 목록 문서는 이 경계의 케이스를 따로 두지 않는다. 그 밖의 케이스는 각 문서가 자기 목록의 안내와 동작에 맞춰 갖는다.
- [항목 목록 화면 공통 스펙](../spec/client/entity-home.md) → [ContactHome](./contact-home.md), [QrHome](./qr-home.md), [WebHome](./web-home.md), [PlaceHome](./place-home.md), [ChecklistHome](./checklist-home.md), [PlaylistHome](./playlist-home.md), [MemoHome 목록](./memo-home.md), [TagHome 목록](./tag-home.md), [DDayHome](./dday-home.md), [RoutineHome](./routine-home.md)

- [완료 목록 공통 스펙](../spec/client/finished-list.md) → [MemoFinishedList](./memo-finished-list.md), [TagFinishedList](./tag-finished-list.md), [TagMemoFinishedList](./tag-memo-finished-list.md), [항목 완료 메모 목록](./entity-memo-finished-list.md), [RoutineFinishedList](./routine-finished-list.md), [TagRoutineFinishedList](./tag-routine-finished-list.md)
  - 여섯 문서가 공통 스펙의 절을 각자의 대상 항목과 동작에 맞춰 각각 갖는다.
- [항목 상세 화면 공통 스펙](../spec/client/entity-detail.md) → [ContactDetail](./contact-detail.md), [MemoDetail](./memo-detail.md), [MusicDetail](./music-detail.md), [PlaceDetail](./place-detail.md), [QrDetail](./qr-detail.md), [TagDetail](./tag-detail.md), [WebDetail](./web-detail.md), [ChecklistDetail](./checklist-detail.md), [DDayDetail](./dday-detail.md), [RoutineDetail](./routine-detail.md)
  - 각 상세 화면 문서가 공통 스펙의 절을 자기 화면의 입력과 동작에 맞춰 각각 갖는다.
- [항목 공유 공통 스펙](../spec/client/entity-share.md) → [WebDetail](./web-detail.md), [MusicDetail](./music-detail.md), [PlaceDetail](./place-detail.md), [ContactDetail](./contact-detail.md), [MemoDetail](./memo-detail.md), [QrDetail](./qr-detail.md)
  - 화면과 무관하게 한 번만 판정하는 글 형식, 파일 이름, 플랫폼마다 공유 시트에 요청하는 내용과 공유 시트를 열지 못한 결과는 [항목 공유 공통](./entity-share.md)이 갖는다. 각 상세 화면 문서는 공유 버튼의 제공과 조회 중 표현, 보내는 내용, 공유할 수 없을 때의 피드백, 공유하지 못했을 때의 안내, 공유가 화면의 입력과 상태를 바꾸지 않는 것, 공유 시트가 열린 동안 화면이 재생성되어도 공유를 다시 시작하지 않는 것의 케이스를 자기 화면에 맞춰 각각 갖는다.
- [항목 상세 메모 탭 공통 스펙](../spec/client/entity-detail-memo.md) → [ContactDetail 메모 탭](./contact-detail-memo.md), [PlaceDetail 메모 탭](./place-detail-memo.md), [WebDetail 메모 탭](./web-detail-memo.md)
  - 세 메모 탭 문서가 공통 스펙의 같은 절을 각자의 상세 대상 항목과 입력에 맞춰 각각 갖는다.
- [목록·상세 배치 공통 스펙](../spec/client/list-detail-pane.md) → [Checklist](./checklist-list-detail.md), [Contact](./contact-list-detail.md), [File](./file-list-detail.md), [Memo](./memo-list-detail.md), [MemoFinishedList](./memo-finished-list-detail.md), [Playlist](./playlist-list-detail.md), [QR](./qr-list-detail.md), [Routine](./routine-list-detail.md), [Setting](./setting-list-detail.md), [Tag](./tag-list-detail.md), [TagFinishedList](./tag-finished-list-detail.md), [TagMemoFinishedList](./tag-memo-finished-list-detail.md), [항목 완료 메모 목록](./entity-memo-finished-list-detail.md), [Web](./web-list-detail.md) 목록·상세 배치, [DDay](./dday-list-detail.md), [RoutineFinishedList](./routine-finished-list-detail.md), [TagRoutineFinishedList](./tag-routine-finished-list-detail.md)
  - `유지와 초기화 기준`에서 시스템이 앱을 정리했다가 다시 만든 뒤 상세 선택과 뒤로가기 기록을 복원하는 케이스는 [Memo 목록·상세 배치](./memo-list-detail.md)의 `TC-6be9adcd-df35-4fb3-886c-8b2b6762a465`가 대표로 갖는다. 이 경계의 케이스를 이미 가진 [Checklist](./checklist-list-detail.md), [Contact](./contact-list-detail.md), [File](./file-list-detail.md), [MemoFinishedList](./memo-finished-list-detail.md), [Playlist](./playlist-list-detail.md), [QR](./qr-list-detail.md), [Setting](./setting-list-detail.md), [Tag](./tag-list-detail.md), [TagFinishedList](./tag-finished-list-detail.md), [TagMemoFinishedList](./tag-memo-finished-list-detail.md), [항목 완료 메모 목록](./entity-memo-finished-list-detail.md), [Web](./web-list-detail.md) 목록·상세 배치는 그 케이스를 그대로 두고, 나머지 배치는 이 경계의 케이스를 따로 두지 않는다.
