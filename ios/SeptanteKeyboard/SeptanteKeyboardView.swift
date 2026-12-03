import SwiftUI
import UIKit

enum SeptantePanel {
    case ai, nav, clips, tools
}

enum SeptanteClipRetention: String, CaseIterable {
    case m15 = "15m"
    case h1 = "1h"
    case h24 = "24h"
    case forever = "Forever"

    var seconds: TimeInterval? {
        switch self {
        case .m15: return 15 * 60
        case .h1: return 60 * 60
        case .h24: return 24 * 60 * 60
        case .forever: return nil
        }
    }
}

struct SeptanteClipItem: Identifiable {
    let id = UUID()
    let text: String
    var isPinned: Bool = false
    let createdAt: Date = Date()
}

struct SeptanteKeyboardView: View {
    @ObservedObject var bridge: IosTextContextBridge
    let hasFullAccess: Bool
    let onInsertText: (String) -> Void
    let onBackspace: () -> Void
    let onNextKeyboard: () -> Void
    let onRunAiTask: (String, String?) -> Void
    let previewText: String?
    let isLoading: Bool
    let errorMessage: String?
    let onAcceptPreview: () -> Void
    let onCancelPreview: () -> Void

    @State private var isToolbarExpanded: Bool = false
    @State private var showFloatingAi: Bool = false
    @State private var activePanel: SeptantePanel = .ai
    @State private var isIncognito: Bool = false
    @State private var isShifted: Bool = false
    @State private var isSymbols: Bool = false
    @State private var customPrompt: String = ""
    @State private var lastTrackpadX: CGFloat = 0

    // Multi-clip vault with 1h default TTL
    @State private var clipRetention: SeptanteClipRetention = .h1
    @State private var clips: [SeptanteClipItem] = []
    @State private var selectedClipIds: Set<UUID> = []

    private let haptics = UIImpactFeedbackGenerator(style: .light)
    private let numberRow: [String] = ["1","2","3","4","5","6","7","8","9","0"]
    private let alphaRows: [[String]] = [
        ["q","w","e","r","t","y","u","i","o","p"],
        ["a","s","d","f","g","h","j","k","l"],
        ["z","x","c","v","b","n","m"],
    ]
    private let symbolRows: [[String]] = [
        ["!","@","#","$","%","^","&","*","(",")"],
        ["-","/",":",";","~","`","\"","'","\\","|"],
        [".",",","?","!","_","+","=","<",">"],
    ]

    var body: some View {
        VStack(spacing: 5) {
            if showFloatingAi {
                floatingAiWindow
                    .transition(.scale(scale: 0.95).combined(with: .opacity))
            }

            if isLoading {
                ProgressView()
                    .progressViewStyle(.linear)
                    .padding(.horizontal, 8)
            }
            if let errorMessage {
                Text(errorMessage)
                    .font(.caption2)
                    .foregroundColor(.red)
                    .lineLimit(2)
                    .padding(.horizontal, 8)
            }
            if let previewText {
                previewCard(previewText)
            } else if isToolbarExpanded {
                expandedDrawer
            }

            // 7-Icon Toolbar Directly Above Number Line & Alphabet (AI Assistant ✦ in the center)
            sevenIconToolbar

            // Number Line + Alphabet Grid
            numberLine
            keyGrid
        }
        .padding(.vertical, 6)
        .padding(.horizontal, 4)
        .background(Color(.secondarySystemBackground))
        .animation(.spring(response: 0.25, dampingFraction: 0.85), value: showFloatingAi)
    }

    private var sevenIconToolbar: some View {
        HStack {
            // 1. Expand / Collapse
            toolbarButton(isToolbarExpanded ? "▴" : "▾") {
                withAnimation(.easeInOut(duration: 0.18)) {
                    isToolbarExpanded.toggle()
                }
            }
            Spacer()
            // 2. Undo
            toolbarButton("↶", enabled: bridge.canUndo) {
                bridge.undo()
            }
            Spacer()
            // 3. Redo
            toolbarButton("↷", enabled: bridge.canRedo) {
                bridge.redo()
            }
            Spacer()
            // 4. Center Hero: AI Assistant (opens styled floating prompt window)
            Button {
                haptics.impactOccurred()
                showFloatingAi.toggle()
            } label: {
                Text("✦")
                    .font(.headline.weight(.bold))
                    .foregroundColor(.white)
                    .frame(width: 36, height: 36)
                    .background(
                        LinearGradient(
                            colors: [Color.accentColor, Color.purple],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .clipShape(Circle())
                    .shadow(color: Color.accentColor.opacity(0.35), radius: 5, y: 2)
            }
            Spacer()
            // 5. Navigation Arrows
            toolbarButton("◀▶") {
                activePanel = .nav
                isToolbarExpanded = true
            }
            Spacer()
            // 6. Multi-Clip Vault
            toolbarButton("📋") {
                captureSystemClipboardIfNeeded()
                activePanel = .clips
                isToolbarExpanded = true
            }
            Spacer()
            // 7. Incognito / Power Tools
            toolbarButton(isIncognito ? "🕶" : "⚡") {
                activePanel = .tools
                isToolbarExpanded = true
            }
        }
        .padding(.horizontal, 10)
    }

    private var floatingAiWindow: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("✦ Septante AI")
                    .font(.caption.weight(.bold))
                    .foregroundStyle(
                        LinearGradient(
                            colors: [Color.accentColor, Color.purple],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                Spacer()
                Button {
                    showFloatingAi = false
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundColor(.secondary)
                }
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    aiChip("Rewrite") { triggerAi("REWRITE", nil) }
                    aiChip("Fix") { triggerAi("FIX_GRAMMAR", nil) }
                    aiChip("Pro") { triggerAi("TONE_SHIFT", "PROFESSIONAL") }
                    aiChip("Concise") { triggerAi("TONE_SHIFT", "CONCISE") }
                    aiChip("Translate") { triggerAi("TRANSLATE", "English") }
                }
            }

            // Styled Prompt Input Bar with Mic on the right for voice input
            HStack(spacing: 6) {
                TextField("Ask Septante or tap mic...", text: $customPrompt)
                    .font(.callout)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 8)
                    .background(Color(.secondarySystemBackground))
                    .cornerRadius(12)

                Button {
                    haptics.impactOccurred()
                    triggerAi("VOICE_CLEANUP", nil)
                } label: {
                    Image(systemName: "mic.fill")
                        .font(.callout)
                        .foregroundColor(.primary)
                        .frame(width: 34, height: 34)
                        .background(Color(.tertiarySystemFill))
                        .clipShape(Circle())
                }

                Button {
                    guard !customPrompt.isEmpty else { return }
                    triggerAi("CUSTOM_PROMPT", customPrompt)
                    customPrompt = ""
                } label: {
                    Image(systemName: "arrow.up")
                        .font(.callout.weight(.bold))
                        .foregroundColor(.white)
                        .frame(width: 34, height: 34)
                        .background(customPrompt.isEmpty ? Color.gray.opacity(0.4) : Color.accentColor)
                        .clipShape(Circle())
                }
                .disabled(customPrompt.isEmpty)
            }
        }
        .padding(12)
        .background(.ultraThinMaterial)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(
                    LinearGradient(
                        colors: [Color.accentColor.opacity(0.5), Color.purple.opacity(0.4)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    ),
                    lineWidth: 1
                )
        )
        .cornerRadius(16)
        .shadow(color: .black.opacity(0.14), radius: 10, y: 4)
        .padding(.horizontal, 6)
    }

    private func toolbarButton(_ label: String, enabled: Bool = true, action: @escaping () -> Void) -> some View {
        Button {
            haptics.impactOccurred()
            action()
        } label: {
            Text(label)
                .font(.callout.weight(.medium))
                .frame(minWidth: 32, minHeight: 32)
        }
        .disabled(!enabled)
        .foregroundColor(enabled ? .primary : .secondary.opacity(0.4))
    }

    private var expandedDrawer: some View {
        VStack(spacing: 6) {
            HStack(spacing: 6) {
                panelTab("AI", panel: .ai)
                panelTab("Nav", panel: .nav)
                panelTab("Clips (\(clipRetention.rawValue))", panel: .clips)
                panelTab("Tools", panel: .tools)
                Spacer()
                Button(isIncognito ? "🕶 Private" : "🕶") {
                    isIncognito.toggle()
                }
                .font(.caption2)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(isIncognito ? Color.orange.opacity(0.25) : Color(.systemBackground))
                .cornerRadius(8)
            }
            .padding(.horizontal, 6)

            switch activePanel {
            case .ai:
                aiPanelView
            case .nav:
                navPanelView
            case .clips:
                clipsPanelView
            case .tools:
                toolsPanelView
            }
        }
    }

    private func panelTab(_ title: String, panel: SeptantePanel) -> some View {
        Button {
            activePanel = panel
        } label: {
            Text(title)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 9)
                .padding(.vertical, 4)
                .background(activePanel == panel ? Color.accentColor.opacity(0.22) : Color.clear)
                .cornerRadius(8)
        }
    }

    private var aiPanelView: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                aiChip("Rewrite") { triggerAi("REWRITE", nil) }
                aiChip("Fix") { triggerAi("FIX_GRAMMAR", nil) }
                aiChip("Pro") { triggerAi("TONE_SHIFT", "PROFESSIONAL") }
                aiChip("Casual") { triggerAi("TONE_SHIFT", "CASUAL") }
                aiChip("Concise") { triggerAi("TONE_SHIFT", "CONCISE") }
                aiChip("Translate") { triggerAi("TRANSLATE", "English") }
                aiChip("Reply") { triggerAi("SMART_REPLY", nil) }
            }
            .padding(.horizontal, 6)
        }
    }

    private var navPanelView: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                navButton("◀") { bridge.execute(.left) }
                navButton("▲") { bridge.execute(.up) }
                navButton("▼") { bridge.execute(.down) }
                navButton("▶") { bridge.execute(.right) }
                navButton("Word ◀") { bridge.execute(.wordLeft) }
                navButton("Word ▶") { bridge.execute(.wordRight) }
                navButton("⇤ Line") { bridge.execute(.lineStart) }
                navButton("Line ⇥") { bridge.execute(.lineEnd) }
                navButton("⌫ Word") { bridge.execute(.deleteWordBackward) }
                navButton("Paste") { bridge.execute(.paste) }
            }
            .padding(.horizontal, 6)
        }
    }

    private var clipsPanelView: some View {
        VStack(alignment: .leading, spacing: 6) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Text("TTL:").font(.caption2).foregroundColor(.secondary)
                    ForEach(SeptanteClipRetention.allCases, id: \.self) { ttl in
                        Button(ttl.rawValue) {
                            clipRetention = ttl
                            pruneExpiredClips()
                        }
                        .font(.caption2.weight(.semibold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(clipRetention == ttl ? Color.accentColor.opacity(0.22) : Color(.systemBackground))
                        .cornerRadius(8)
                    }
                    if !selectedClipIds.isEmpty {
                        Button("Paste (\(selectedClipIds.count))") {
                            let combined = clips
                                .filter { selectedClipIds.contains($0.id) }
                                .map { $0.text }
                                .joined(separator: "\n")
                            if !combined.isEmpty {
                                onInsertText(combined)
                                selectedClipIds.removeAll()
                            }
                        }
                        .font(.caption.weight(.semibold))
                        .buttonStyle(.borderedProminent)
                        .controlSize(.mini)
                    }
                }
                .padding(.horizontal, 6)
            }

            if clips.isEmpty {
                Text("Multi-clip vault empty (default TTL: 1h).")
                    .font(.caption2)
                    .foregroundColor(.secondary)
                    .padding(.horizontal, 8)
            } else {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 6) {
                        ForEach(clips) { item in
                            let selected = selectedClipIds.contains(item.id)
                            Button {
                                if selected { selectedClipIds.remove(item.id) }
                                else { selectedClipIds.insert(item.id) }
                            } label: {
                                Text("\(selected ? "✓ " : "")\(item.text)")
                                    .font(.caption)
                                    .lineLimit(1)
                                    .frame(maxWidth: 140)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 5)
                                    .background(selected ? Color.accentColor.opacity(0.22) : Color(.systemBackground))
                                    .cornerRadius(8)
                            }
                        }
                    }
                    .padding(.horizontal, 6)
                }
            }
        }
    }

    private var toolsPanelView: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 6) {
                aiChip("UPPER") { transformContext { $0.uppercased() } }
                aiChip("lower") { transformContext { $0.lowercased() } }
                aiChip("Title") { transformContext { $0.capitalized } }
                aiChip("**Bold**") { transformContext { "**\($0)**" } }
                aiChip("`Code`") { transformContext { "`\($0)`" } }
                aiChip("• Bullets") {
                    transformContext {
                        $0.components(separatedBy: .newlines)
                            .filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
                            .map { "- \($0)" }
                            .joined(separator: "\n")
                    }
                }
                aiChip("/shrug") { onInsertText("¯\\_(ツ)_/¯") }
                aiChip("/meet") { onInsertText("Let's sync on a quick call — what time works best for you?") }
            }
            .padding(.horizontal, 6)
        }
    }

    private var numberLine: some View {
        HStack(spacing: 4) {
            ForEach(numberRow, id: \.self) { digit in
                Button {
                    haptics.impactOccurred()
                    onInsertText(digit)
                } label: {
                    Text(digit)
                        .font(.callout)
                        .frame(maxWidth: .infinity, minHeight: 32)
                        .background(Color(.systemBackground))
                        .cornerRadius(6)
                }
                .foregroundColor(.primary)
            }
        }
    }

    private var keyGrid: some View {
        let rows = isSymbols ? symbolRows : alphaRows
        return VStack(spacing: 5) {
            ForEach(rows.indices, id: \.self) { rowIndex in
                HStack(spacing: 4) {
                    if rowIndex == 2 {
                        specialKey(isSymbols ? "#+=" : "⇧") {
                            if !isSymbols { isShifted.toggle() }
                        }
                    }
                    ForEach(rows[rowIndex], id: \.self) { key in
                        let label = (!isSymbols && isShifted) ? key.uppercased() : key
                        Button {
                            haptics.impactOccurred()
                            onInsertText(label)
                            if isShifted { isShifted = false }
                        } label: {
                            Text(label)
                                .font(.body)
                                .frame(maxWidth: .infinity, minHeight: 38)
                                .background(Color(.systemBackground))
                                .cornerRadius(6)
                                .shadow(color: .black.opacity(0.08), radius: 1, y: 1)
                        }
                        .foregroundColor(.primary)
                    }
                    if rowIndex == 2 {
                        specialKey("⌫") {
                            haptics.impactOccurred()
                            onBackspace()
                        }
                    }
                }
            }

            HStack(spacing: 4) {
                specialKey(isSymbols ? "ABC" : "123") { isSymbols.toggle() }
                specialKey("🌐") { onNextKeyboard() }
                Text("septante  ·  slide to move cursor")
                    .font(.caption2)
                    .foregroundColor(.secondary)
                    .frame(maxWidth: .infinity, minHeight: 38)
                    .background(Color(.systemBackground))
                    .cornerRadius(6)
                    .onTapGesture {
                        haptics.impactOccurred()
                        onInsertText(" ")
                    }
                    .gesture(
                        DragGesture(minimumDistance: 8)
                            .onChanged { value in
                                let delta = value.translation.width - lastTrackpadX
                                if abs(delta) >= 10 {
                                    bridge.moveCursor(characterOffset: delta > 0 ? 1 : -1)
                                    lastTrackpadX = value.translation.width
                                }
                            }
                            .onEnded { _ in lastTrackpadX = 0 }
                    )
                specialKey("↵") {
                    haptics.impactOccurred()
                    onInsertText("\n")
                }
            }
        }
    }

    private func previewCard(_ text: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(text).font(.callout).lineLimit(3)
            HStack {
                Button("Accept") { onAcceptPreview() }
                    .buttonStyle(.borderedProminent)
                    .controlSize(.small)
                Button("Cancel") { onCancelPreview() }
                    .buttonStyle(.bordered)
                    .controlSize(.small)
            }
        }
        .padding(8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color(.tertiarySystemBackground))
        .cornerRadius(10)
        .padding(.horizontal, 6)
    }

    private func triggerAi(_ task: String, _ arg: String?) {
        guard !isIncognito else { return }
        onRunAiTask(task, arg)
    }

    private func transformContext(_ transform: (String) -> String) {
        let ctx = bridge.captureContext()
        let hadSelection = !(ctx.selected ?? "").isEmpty
        let source = hadSelection ? (ctx.selected ?? "") : ctx.before
        guard !source.isEmpty else { return }
        bridge.commitGeneratedText(transform(source), replacingOriginal: source, replaceSelection: hadSelection)
    }

    private func captureSystemClipboardIfNeeded() {
        pruneExpiredClips()
        guard !isIncognito, let text = UIPasteboard.general.string?.trimmingCharacters(in: .whitespacesAndNewlines), !text.isEmpty else {
            return
        }
        if !clips.contains(where: { $0.text == text }) {
            clips.insert(SeptanteClipItem(text: text), at: 0)
        }
    }

    private func pruneExpiredClips() {
        guard let ttl = clipRetention.seconds else { return }
        let now = Date()
        clips.removeAll { !$0.isPinned && now.timeIntervalSince($0.createdAt) >= ttl }
    }

    private func aiChip(_ title: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.caption.weight(.medium))
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(Color(.systemBackground))
            .cornerRadius(14)
    }

    private func navButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button {
            haptics.impactOccurred()
            action()
        } label: {
            Text(title)
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 9)
                .padding(.vertical, 6)
                .background(Color(.systemBackground))
                .cornerRadius(8)
        }
    }

    private func specialKey(_ label: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .font(.callout.weight(.medium))
                .frame(width: 44, height: 38)
                .background(Color(.tertiarySystemFill))
                .cornerRadius(6)
        }
        .foregroundColor(.primary)
    }
}
