import DiaryIos
import Foundation

// 시스템이 파일 올리기 전송의 이벤트를 모두 넘겼는지 기다린다.
final class FileUploadBackgroundEvents {
    static let shared = FileUploadBackgroundEvents()

    static let sessionIdentifier = DiaryFileUpload.shared.backgroundSessionIdentifier

    private static let finishedNotification = Notification.Name(DiaryFileUpload.shared.backgroundEventsFinishedNotificationName)

    private var observer: NSObjectProtocol?
    private var continuation: CheckedContinuation<Void, Never>?

    // 전송 세션이 기다리기 시작하기 전에 이벤트를 모두 넘길 수 있으므로, 먼저 온 알림은 다음 기다림에서 바로 끝낸다.
    private var isFinished = false

    private init() {}

    func observe() {
        guard observer == nil else { return }

        observer = NotificationCenter.default.addObserver(
            forName: Self.finishedNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            MainActor.assumeIsolated {
                self?.finish()
            }
        }
    }

    func waitUntilFinished() async {
        if isFinished {
            isFinished = false
            return
        }

        await withCheckedContinuation { continuation in
            self.continuation = continuation
        }
    }

    private func finish() {
        guard let continuation else {
            isFinished = true
            return
        }

        self.continuation = nil
        continuation.resume()
    }
}
