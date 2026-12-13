import DiaryIos
import UserNotifications

final class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = NotificationDelegate()

    // work/file-upload의 FILE_UPLOAD_RESULT_NOTIFICATION_IDENTIFIER와 같은 값이다. 이 모듈은 그 값을 직접 참조하지 않으므로 바꾸면 함께 바꾼다.
    private static let fileUploadResultIdentifier = "fileUploadResult"

    private override init() {
        super.init()
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        // 앱이 앞에 있는 동안 끝난 파일 올리기의 결과는 배너 없이 알림 센터에만 남긴다. 그 밖의 알림은 앱 밖에서와 같이 배너로도 표시한다.
        notification.request.identifier == Self.fileUploadResultIdentifier ? [.list] : [.banner, .list]
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse
    ) async {
        if let value = response.notification.request.content.userInfo[DiaryDeepLink.shared.notificationDataKey] as? String {
            await MainActor.run {
                DiaryDeepLink.shared.open(deepLink: value)
            }
        }
    }
}
