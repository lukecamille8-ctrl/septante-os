import UIKit

/// Cursor navigation commands supported by the iOS UITextDocumentProxy bridge.
enum IosCursorCommand {
    case left, right, up, down
    case wordLeft, wordRight
    case lineStart, lineEnd
    case deleteWordBackward
    case paste
}

/// Undo/Redo entry for iOS keyboard edits.
struct IosEditEntry {
    let beforeText: String
    let afterText: String
}

/// Bridges iOS `UITextDocumentProxy` to Septante's AI, Undo/Redo, and Navigation features.
final class IosTextContextBridge: ObservableObject {
    private weak var proxy: UITextDocumentProxy?
    private var undoStack: [IosEditEntry] = []
    private var redoStack: [IosEditEntry] = []

    @Published private(set) var canUndo: Bool = false
    @Published private(set) var canRedo: Bool = false

    init(proxy: UITextDocumentProxy?) {
        self.proxy = proxy
    }

    func updateProxy(_ proxy: UITextDocumentProxy?) {
        self.proxy = proxy
    }

    var isSensitiveField: Bool {
        guard let proxy else { return false }
        if proxy.isSecureTextEntry == true { return true }
        let type = proxy.keyboardType
        return type == .numberPad || type == .asciiCapableNumberPad
    }

    func captureContext() -> (selected: String?, before: String, after: String) {
        let selected = proxy?.selectedText
        let before = proxy?.documentContextBeforeInput ?? ""
        let after = proxy?.documentContextAfterInput ?? ""
        return (selected, String(before.suffix(1500)), String(after.prefix(750)))
    }

    func commitGeneratedText(_ newText: String, replacingOriginal original: String, replaceSelection: Bool) {
        guard let proxy else { return }
        if replaceSelection, let selected = proxy.selectedText, !selected.isEmpty {
            for _ in 0..<selected.count {
                proxy.deleteBackward()
            }
        } else {
            let beforeCount = min(original.count, proxy.documentContextBeforeInput?.count ?? 0)
            for _ in 0..<beforeCount {
                proxy.deleteBackward()
            }
        }
        proxy.insertText(newText)
        recordEdit(before: original, after: newText)
    }

    func recordEdit(before: String, after: String) {
        guard before != after else { return }
        undoStack.append(IosEditEntry(beforeText: before, afterText: after))
        if undoStack.count > 50 { undoStack.removeFirst() }
        redoStack.removeAll()
        syncFlags()
    }

    func undo() {
        guard let proxy, let entry = undoStack.popLast() else { return }
        let current = proxy.documentContextBeforeInput ?? ""
        if current.hasSuffix(entry.afterText) {
            for _ in 0..<entry.afterText.count {
                proxy.deleteBackward()
            }
            proxy.insertText(entry.beforeText)
            redoStack.append(entry)
        }
        syncFlags()
    }

    func redo() {
        guard let proxy, let entry = redoStack.popLast() else { return }
        let current = proxy.documentContextBeforeInput ?? ""
        if current.hasSuffix(entry.beforeText) {
            for _ in 0..<entry.beforeText.count {
                proxy.deleteBackward()
            }
            proxy.insertText(entry.afterText)
            undoStack.append(entry)
        }
        syncFlags()
    }

    func moveCursor(characterOffset: Int) {
        proxy?.adjustTextPosition(byCharacterOffset: characterOffset)
    }

    func execute(_ command: IosCursorCommand) {
        guard let proxy else { return }
        let before = proxy.documentContextBeforeInput ?? ""
        let after = proxy.documentContextAfterInput ?? ""

        switch command {
        case .left:
            proxy.adjustTextPosition(byCharacterOffset: -1)
        case .right:
            proxy.adjustTextPosition(byCharacterOffset: 1)
        case .up:
            // Move to previous newline if available in context
            if let lastNewline = before.lastIndex(of: "\n") {
                let offset = before.distance(from: before.endIndex, to: lastNewline)
                proxy.adjustTextPosition(byCharacterOffset: offset)
            }
        case .down:
            if let nextNewline = after.firstIndex(of: "\n") {
                let offset = after.distance(from: after.startIndex, to: nextNewline) + 1
                proxy.adjustTextPosition(byCharacterOffset: offset)
            }
        case .wordLeft:
            let offset = computeWordLeftOffset(in: before)
            proxy.adjustTextPosition(byCharacterOffset: -offset)
        case .wordRight:
            let offset = computeWordRightOffset(in: after)
            proxy.adjustTextPosition(byCharacterOffset: offset)
        case .lineStart:
            if let nl = before.lastIndex(of: "\n") {
                let offset = before.distance(from: before.index(after: nl), to: before.endIndex)
                proxy.adjustTextPosition(byCharacterOffset: -offset)
            } else {
                proxy.adjustTextPosition(byCharacterOffset: -before.count)
            }
        case .lineEnd:
            if let nl = after.firstIndex(of: "\n") {
                let offset = after.distance(from: after.startIndex, to: nl)
                proxy.adjustTextPosition(byCharacterOffset: offset)
            } else {
                proxy.adjustTextPosition(byCharacterOffset: after.count)
            }
        case .deleteWordBackward:
            let count = computeWordLeftOffset(in: before)
            for _ in 0..<count {
                proxy.deleteBackward()
            }
        case .paste:
            if let text = UIPasteboard.general.string {
                proxy.insertText(text)
                recordEdit(before: "", after: text)
            }
        }
    }

    private func computeWordLeftOffset(in before: String) -> Int {
        var chars = Array(before)
        var count = 0
        while let last = chars.last, last.isWhitespace {
            chars.removeLast()
            count += 1
        }
        while let last = chars.last, !last.isWhitespace {
            chars.removeLast()
            count += 1
        }
        return count
    }

    private func computeWordRightOffset(in after: String) -> Int {
        var chars = Array(after)[...]
        var count = 0
        while let first = chars.first, first.isWhitespace {
            chars = chars.dropFirst()
            count += 1
        }
        while let first = chars.first, !first.isWhitespace {
            chars = chars.dropFirst()
            count += 1
        }
        return count
    }

    private func syncFlags() {
        canUndo = !undoStack.isEmpty
        canRedo = !redoStack.isEmpty
    }
}
