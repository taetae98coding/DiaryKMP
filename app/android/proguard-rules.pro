# Guava 33의 Android 런타임 변형은 j2objc-annotations를 의존성에서 빼지만 클래스가 그 주석을 참조한다.
# 주석은 런타임에 쓰이지 않으므로 R8이 없는 클래스로 실패하지 않게 경고만 끈다.
-dontwarn com.google.j2objc.annotations.**
