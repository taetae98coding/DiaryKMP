import DiaryIos
import UIKit
import VisionKit

// 공유 화면의 QR 스캔 시작을 VisionKit의 시스템 QR 스캐너로 연다. 카메라 권한은 Kotlin이 스캔을 시작하기 전에 확인한다.
// 부모인 Kotlin 클래스가 격리되지 않았으므로 이 클래스도 격리하지 않고, Compose가 메인 스레드에서 부르는 것에 기대어 화면을 다룬다.
nonisolated final class DiaryQrScannerImpl: DiaryQrScannerBase, DiaryQrScanner {
    func scan(request: DiaryQrScanRequest) {
        MainActor.assumeIsolated {
            DiaryQrScannerPresenter.present(request: request)
        }
    }
}

@MainActor
private enum DiaryQrScannerPresenter {
    static func present(request: DiaryQrScanRequest) {
        guard DataScannerViewController.isSupported,
              DataScannerViewController.isAvailable,
              let presenter = topViewController() else {
            request.unavailable()
            return
        }

        let scanner = DataScannerViewController(
            recognizedDataTypes: [.barcode(symbologies: [.qr])],
            qualityLevel: .balanced,
            recognizesMultipleItems: false,
            isHighFrameRateTrackingEnabled: false,
            isHighlightingEnabled: true
        )
        let navigationController = DiaryQrScannerNavigationController(scanner: scanner, request: request)
        presenter.present(navigationController, animated: true) {
            try? scanner.startScanning()
        }
    }

    private static func topViewController() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        var top = scene?.keyWindow?.rootViewController
        while let presented = top?.presentedViewController {
            top = presented
        }
        return top
    }
}

// 스캐너 화면이 떠 있는 동안 대리 객체를 붙잡아 두고, 닫기 버튼으로 값을 넘기지 않고 닫을 수 있게 한다.
@MainActor
private final class DiaryQrScannerNavigationController: UINavigationController, DataScannerViewControllerDelegate {
    private let request: DiaryQrScanRequest
    private var isCompleted = false

    init(scanner: DataScannerViewController, request: DiaryQrScanRequest) {
        self.request = request
        super.init(rootViewController: scanner)
        modalPresentationStyle = .fullScreen
        scanner.delegate = self
        scanner.navigationItem.leftBarButtonItem = UIBarButtonItem(
            systemItem: .close,
            primaryAction: UIAction { [weak self] _ in
                self?.dismiss(animated: true)
            }
        )
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    func dataScanner(_ dataScanner: DataScannerViewController, didAdd addedItems: [RecognizedItem], allItems: [RecognizedItem]) {
        guard !isCompleted else { return }

        for item in addedItems {
            guard case let .barcode(barcode) = item,
                  let value = barcode.payloadStringValue,
                  request.accepts(value: value) else { continue }

            isCompleted = true
            dataScanner.stopScanning()
            dismiss(animated: true)
            request.complete(value: value)
            return
        }
    }
}
