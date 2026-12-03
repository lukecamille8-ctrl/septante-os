import SwiftUI
import UIKit

/// `UIInputViewController` hosting the SwiftUI `SeptanteKeyboardView` and connecting it
/// to `IosTextContextBridge` and the KMP `SeptanteAiKit` framework.
final class SeptanteKeyboardViewController: UIInputViewController {

    private lazy var bridge = IosTextContextBridge(proxy: textDocumentProxy)
    private var hostingController: UIHostingController<SeptanteKeyboardView>?

    private var previewText: String?
    private var pendingOriginalText: String = ""
    private var isLoading: Bool = false
    private var errorMessage: String?

    override func viewDidLoad() {
        super.viewDidLoad()
        renderKeyboard()
    }

    override func textDidChange(_ textInput: UITextInput?) {
        super.textDidChange(textInput)
        bridge.updateProxy(textDocumentProxy)
    }

    private func renderKeyboard() {
        let rootView = SeptanteKeyboardView(
            bridge: bridge,
            hasFullAccess: hasFullAccess,
            onInsertText: { [weak self] text in
                self?.textDocumentProxy.insertText(text)
            },
            onBackspace: { [weak self] in
                self?.textDocumentProxy.deleteBackward()
            },
            onNextKeyboard: { [weak self] in
                self?.advanceToNextInputMode()
            },
            onRunAiTask: { [weak self] taskName, argument in
                self?.handleAiTask(taskName: taskName, argument: argument)
            },
            previewText: previewText,
            isLoading: isLoading,
            errorMessage: errorMessage,
            onAcceptPreview: { [weak self] in
                guard let self, let preview = self.previewText else { return }
                let hadSelection = !(self.textDocumentProxy.selectedText ?? "").isEmpty
                self.bridge.commitGeneratedText(
                    preview,
                    replacingOriginal: self.pendingOriginalText,
                    replaceSelection: hadSelection
                )
                self.previewText = nil
                self.renderKeyboard()
            },
            onCancelPreview: { [weak self] in
                self?.previewText = nil
                self?.errorMessage = nil
                self?.renderKeyboard()
            }
        )

        if let hostingController {
            hostingController.rootView = rootView
        } else {
            let hc = UIHostingController(rootView: rootView)
            hc.view.translatesAutoresizingMaskIntoConstraints = false
            hc.view.backgroundColor = .clear
            addChild(hc)
            view.addSubview(hc.view)
            NSLayoutConstraint.activate([
                hc.view.leadingAnchor.constraint(equalTo: view.leadingAnchor),
                hc.view.trailingAnchor.constraint(equalTo: view.trailingAnchor),
                hc.view.topAnchor.constraint(equalTo: view.topAnchor),
                hc.view.bottomAnchor.constraint(equalTo: view.bottomAnchor),
            ])
            hc.didMove(toParent: self)
            hostingController = hc
        }
    }

    private func handleAiTask(taskName: String, argument: String?) {
        if bridge.isSensitiveField {
            errorMessage = "AI is disabled in password or PIN fields."
            renderKeyboard()
            return
        }
        if !hasFullAccess {
            errorMessage = "Enable 'Allow Full Access' in iOS Settings to use Cloud AI."
            renderKeyboard()
            return
        }

        let context = bridge.captureContext()
        pendingOriginalText = context.selected?.isEmpty == false ? (context.selected ?? "") : context.before

        // Wire to KMP `SeptanteAiKit` (`AiRouter` / `AiController`) once XCFramework is linked in Xcode.
        isLoading = false
        errorMessage = nil
        previewText = "[Septante iOS \(taskName)\(argument.map { " (\($0))" } ?? "")] Ready for SeptanteAiKit XCFramework."
        renderKeyboard()
    }
}
