import UIKit
import SwiftUI
import ComposeApp

private final class AppleChromeViewModel: ObservableObject {
    @Published var showTabBar: Bool = false
    @Published var isAdminBar: Bool = false
    @Published var selectedTabIndex: Int = 0
    @Published var hasUnreadMessages: Bool = false
    @Published var hasPendingSwaps: Bool = false
    @Published var toastMessage: String? = nil

    init() {
        apply(AppleChromeBridge.shared.lastState)
        AppleChromeBridge.shared.onStateChanged = { [weak self] state in
            DispatchQueue.main.async {
                self?.apply(state)
            }
        }
    }

    private func apply(_ state: AppleChromeState) {
        let nextIndex = Int(state.selectedTabIndex)
        if showTabBar != state.showTabBar || isAdminBar != state.isAdminBar {
            withAnimation(.spring(response: 0.30, dampingFraction: 0.86)) {
                showTabBar = state.showTabBar
                isAdminBar = state.isAdminBar
            }
        }
        if selectedTabIndex != nextIndex {
            withAnimation(.spring(response: 0.34, dampingFraction: 0.82)) {
                selectedTabIndex = nextIndex
            }
        }
        hasUnreadMessages = state.hasUnreadMessages
        hasPendingSwaps = state.hasPendingSwaps
        if toastMessage != state.toastMessage {
            withAnimation(.spring(response: 0.32, dampingFraction: 0.84)) {
                toastMessage = state.toastMessage
            }
        }
    }

    func selectTab(_ index: Int) {
        guard selectedTabIndex != index else { return }
        let haptic = UIImpactFeedbackGenerator(style: .light)
        haptic.impactOccurred()
        withAnimation(.spring(response: 0.34, dampingFraction: 0.82)) {
            selectedTabIndex = index
        }
        AppleChromeBridge.shared.selectTabFromSwift(index: Int32(index), isAdmin: isAdminBar)
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @StateObject private var chrome = AppleChromeViewModel()
    @Namespace private var activePillNamespace

    var body: some View {
        ZStack(alignment: .bottom) {
            ComposeView()
                .ignoresSafeArea()

            VStack(spacing: 10) {
                if let toast = chrome.toastMessage, !toast.isEmpty {
                    AppleGlassToast(text: toast)
                        .transition(.move(edge: .bottom).combined(with: .opacity).combined(with: .scale(scale: 0.94)))
                }

                if chrome.showTabBar {
                    AppleLiquidGlassTabBar(
                        selectedIndex: chrome.selectedTabIndex,
                        isAdminBar: chrome.isAdminBar,
                        hasUnreadMessages: chrome.hasUnreadMessages,
                        hasPendingSwaps: chrome.hasPendingSwaps,
                        pillNamespace: activePillNamespace,
                        onSelect: { chrome.selectTab($0) }
                    )
                    .transition(.move(edge: .bottom).combined(with: .opacity))
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 10)
            .allowsHitTesting(chrome.showTabBar)
        }
    }
}

private struct TabSpec {
    let title: String
    let symbol: String
    let showDot: Bool
}

private struct AppleLiquidGlassTabBar: View {
    let selectedIndex: Int
    let isAdminBar: Bool
    let hasUnreadMessages: Bool
    let hasPendingSwaps: Bool
    let pillNamespace: Namespace.ID
    let onSelect: (Int) -> Void

    @State private var scrubHoverIndex: Int? = nil

    private var tabs: [TabSpec] {
        if isAdminBar {
            return [
                TabSpec(title: "Overview", symbol: "chart.bar", showDot: false),
                TabSpec(title: "Users", symbol: "person.2", showDot: false),
                TabSpec(title: "Reports", symbol: "flag", showDot: false),
                TabSpec(title: "Skills", symbol: "book", showDot: false)
            ]
        } else {
            return [
                TabSpec(title: "Home", symbol: "house", showDot: false),
                TabSpec(title: "Explore", symbol: "magnifyingglass", showDot: false),
                TabSpec(title: "Swaps", symbol: "arrow.left.arrow.right", showDot: hasPendingSwaps),
                TabSpec(title: "Chats", symbol: "bubble.left", showDot: hasUnreadMessages),
                TabSpec(title: "Account", symbol: "person", showDot: false)
            ]
        }
    }

    var body: some View {
        let activeIdx = (scrubHoverIndex ?? selectedIndex).clamped(to: 0...(max(0, tabs.count - 1)))

        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: 8) {
                tabBarContent(activeIdx: activeIdx, useNativeGlass: true)
                    .glassEffect(.regular.interactive(), in: Capsule())
                    .shadow(color: Color.black.opacity(0.14), radius: 18, x: 0, y: 8)
            }
        } else {
            tabBarContent(activeIdx: activeIdx, useNativeGlass: false)
                .background(.ultraThinMaterial, in: Capsule())
                .overlay(
                    Capsule()
                        .strokeBorder(
                            LinearGradient(
                                colors: [Color.white.opacity(0.95), Color.white.opacity(0.35), Color.white.opacity(0.85)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            ),
                            lineWidth: 1
                        )
                )
                .shadow(color: Color.black.opacity(0.14), radius: 16, x: 0, y: 8)
        }
    }

    @ViewBuilder
    private func tabBarContent(activeIdx: Int, useNativeGlass: Bool) -> some View {
        GeometryReader { geo in
            let itemWidth = geo.size.width / CGFloat(max(1, tabs.count))
            HStack(spacing: 0) {
                ForEach(Array(tabs.enumerated()), id: \.offset) { idx, item in
                    let isSelected = idx == activeIdx
                    VStack(spacing: 3) {
                        ZStack(alignment: .topTrailing) {
                            Image(systemName: item.symbol)
                                .font(.system(size: 18, weight: isSelected ? .semibold : .regular))
                                .foregroundStyle(isSelected ? Color.white : Color(red: 0.043, green: 0.043, blue: 0.047))
                                .frame(height: 21)

                            if item.showDot {
                                Circle()
                                    .fill(Color(red: 0.91, green: 0.282, blue: 0.11))
                                    .frame(width: 7, height: 7)
                                    .offset(x: 6, y: -1)
                            }
                        }
                        Text(item.title)
                            .font(.system(size: 10, weight: isSelected ? .semibold : .medium))
                            .foregroundStyle(isSelected ? Color.white : Color(red: 0.369, green: 0.369, blue: 0.40))
                            .lineLimit(1)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background {
                        if isSelected {
                            if #available(iOS 26.0, *), useNativeGlass {
                                Capsule()
                                    .fill(Color(red: 0.043, green: 0.043, blue: 0.047).opacity(0.92))
                                    .glassEffect(.regular.tint(Color(red: 0.043, green: 0.043, blue: 0.047).opacity(0.85)).interactive(), in: Capsule())
                                    .glassEffectID("activeTabPill", in: pillNamespace)
                            } else {
                                Capsule()
                                    .fill(Color(red: 0.043, green: 0.043, blue: 0.047))
                                    .matchedGeometryEffect(id: "activeTabPill", in: pillNamespace)
                            }
                        }
                    }
                    .contentShape(Rectangle())
                }
            }
            .id(isAdminBar)
            .contentShape(Capsule())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { value in
                        let idx = Int(value.location.x / max(1, itemWidth)).clamped(to: 0...(max(0, tabs.count - 1)))
                        if scrubHoverIndex != idx {
                            withAnimation(.spring(response: 0.26, dampingFraction: 0.78)) {
                                scrubHoverIndex = idx
                            }
                            if idx != selectedIndex {
                                onSelect(idx)
                            }
                        }
                    }
                    .onEnded { value in
                        let idx = Int(value.location.x / max(1, itemWidth)).clamped(to: 0...(max(0, tabs.count - 1)))
                        scrubHoverIndex = nil
                        onSelect(idx)
                    }
            )
        }
        .frame(height: 58)
        .padding(4)
    }
}

private struct AppleGlassToast: View {
    let text: String

    var body: some View {
        let label = Text(text)
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(Color.white)
            .padding(.horizontal, 18)
            .padding(.vertical, 10)

        if #available(iOS 26.0, *) {
            label
                .glassEffect(.regular.tint(Color(red: 0.043, green: 0.043, blue: 0.047).opacity(0.84)), in: Capsule())
                .shadow(color: Color.black.opacity(0.18), radius: 12, x: 0, y: 4)
        } else {
            label
                .background(Color(red: 0.043, green: 0.043, blue: 0.047).opacity(0.90), in: Capsule())
                .shadow(color: Color.black.opacity(0.18), radius: 12, x: 0, y: 4)
        }
    }
}

private extension Comparable {
    func clamped(to limits: ClosedRange<Self>) -> Self {
        min(max(self, limits.lowerBound), limits.upperBound)
    }
}
