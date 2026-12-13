# Guava 33의 Android 런타임 변형은 j2objc-annotations를 의존성에서 빼지만 클래스가 그 주석을 참조한다.
# 주석은 런타임에 쓰이지 않으므로 R8이 없는 클래스로 실패하지 않게 경고만 끈다.
-dontwarn com.google.j2objc.annotations.**

# 기능 실패 로그는 UseCase의 클래스 이름을 기능 이름으로 담는다. 배포 빌드에서도 오류 보고 메시지로 어느 기능이 실패했는지 구분하도록
# UseCase 클래스의 이름은 난독화하지 않는다. 쓰이지 않는 클래스를 지우는 줄이기는 그대로 적용된다.
-keepnames class io.github.taetae98coding.diary.**.*UseCase
