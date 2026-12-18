# coil의 Skia 디코더가 EXIF 방향을 무시함

| 항목 | 값 |
| --- | --- |
| 상태 | 해소 |
| 종류 | 우회 |
| 기록 | 2026-12-04, updateTechDebt (기존 코드 정리). 도입은 7cef3d15c(2026-09-24) |
| 기준 | coil 3.7.0, Compose Multiplatform 1.13.0 |
| 해소 신호 | coil의 non-Android `SkiaImageDecoder`가 EXIF 방향(`Codec.encodedOrigin`)을 반영하는 릴리스. JVM·iOS용 이슈는 없다(가까운 것: [coil-kt/coil#3388](https://github.com/coil-kt/coil/issues/3388) Wasm 비율 문제, 2026-12-16 열림, [#3405](https://github.com/coil-kt/coil/pull/3405)) |

## 현상

coil의 Android 외 기본 디코더(`coil-core`의 `nonAndroidMain/.../SkiaImageDecoder.kt`)는 `Image.makeFromEncoded(bytes)`로만 디코딩하고 EXIF 방향을 보지 않는다. 그래서 JVM·iOS에서 세워 찍은 사진(EXIF orientation 6 등)이 누운 채로 그려진다. Android는 플랫폼 디코더가 방향을 반영하므로 해당하지 않는다.

## 지금 처리

2026-12-16에 아래 우회를 지웠다(해소). 기록으로 남긴다.

- `compose/core/src/nonAndroidMain/kotlin/io/github/taetae98coding/diary/compose/core/image/ExifOrientedSkiaImageDecoder.kt`: Skia `Codec`으로 방향 태그를 읽어, 기본 방향이 아니고 한 장짜리인 이미지만 직접 회전해 디코딩한다. 나머지는 `null`을 돌려 기본 디코더에 맡긴다.
- `compose/core/src/nonAndroidMain/.../image/PlatformImageDecoders.nonAndroid.kt`가 이 디코더를 등록하고, `DiaryImageLoaderEffect`가 앱 루트(`app/shared`의 `App`)에서 이미지 로더에 넣는다.

## 해소 방법

1. coil을 올릴 때 `coil-core`의 `nonAndroidMain/kotlin/coil3/decode/SkiaImageDecoder.kt`가 EXIF 방향을 처리하는지 본다.
2. 처리하면 `ExifOrientedSkiaImageDecoder`와 등록 코드(`PlatformImageDecoders.nonAndroid.kt`의 `add(...)`)를 지운다.
3. 데스크톱 앱에서 iPhone으로 세워 찍은 JPEG을 열어 바로 서 있는지 확인한다. 이 항목의 상태를 `해소`로 바꾼다.

## 근거

- coil `main` 브랜치의 `coil-core/src/nonAndroidMain/kotlin/coil3/decode/SkiaImageDecoder.kt`: `Image.makeFromEncoded(bytes)`만 호출하고 방향 처리가 없다(2026-12-04 확인). 3.6.3이 최신 릴리스다.
- 커밋 7cef3d15c "fix: Skia 플랫폼에서 EXIF 방향을 반영해 이미지를 표시한다"
- 2026-12-04 신호 점검: coil 최신 릴리스 3.6.3, `main`의 `SkiaImageDecoder`도 `Image.makeFromEncoded(bytes)`만 부른다.
- 2026-12-14 신호 점검: coil 3.7.0의 `SkiaImageDecoder`도 `Image.makeFromEncoded(bytes)`만 부르고 방향을 처리하지 않는다. 3.7.0 CHANGELOG에도 EXIF 항목이 없다.
- 2026-12-16 신호 점검: coil 최신 릴리스는 3.7.0(카탈로그와 같음)이고, `main`의 `SkiaImageDecoder`도 여전히 `Image.makeFromEncoded(bytes)`만 부른다. [#3388](https://github.com/coil-kt/coil/issues/3388)은 열려 있다.
- 2026-12-16 해소, checkTechDebt: coil은 그대로 `Image.makeFromEncoded(bytes)`만 부르지만, 지금 쓰는 skiko(0.156.1)의 `Image.makeFromEncoded`가 EXIF 방향을 반영한다. EXIF 방향 1·3·6·8을 넣은 40x20 JPEG으로 기본 이미지 로더와 우회 디코더를 넣은 로더를 JVM에서 비교했고, 크기와 픽셀이 같았다(방향 6에서 둘 다 20x40). 그래서 `ExifOrientedSkiaImageDecoder`, `PlatformImageDecoders`, `DiaryImageLoaderEffect`와 `App`의 호출을 지웠다. iOS는 이 저장소에 iOS 테스트 실행 구성이 없어 같은 Skia라는 근거로만 판단했다. 데스크톱·iOS에서 세워 찍은 사진이 누워 보이면 이 항목을 다시 연다.
