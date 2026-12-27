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
            withAnimation(.spring(response: 0.32, dampingFraction: 0.84)) {
                showTabBar = state.showTabBar
                isAdminBar = state.isAdminBar
            }
        }
        if selectedTabIndex != nextIndex {
            withAnimation(.spring(response: 0.38, dampingFraction: 0.74)) {
                selectedTabIndex = nextIndex
            }
        }
        hasUnreadMessages = state.hasUnreadMessages
        hasPendingSwaps = state.hasPendingSwaps
        if toastMessage != state.toastMessage {
            withAnimation(.spring(response: 0.30, dampingFraction: 0.84)) {
                toastMessage = state.toastMessage
            }
        }
    }

    func selectTab(_ index: Int, triggerHaptic: Bool = true) {
        let isSameTab = selectedTabIndex == index
        // Always forward user tab taps (especially Home) so sub-routes mapped to a tab
        // (e.g. Community, Timetable, filtered Explore/Swaps) reset cleanly to the tab root.
        if isSameTab && isAdminBar { return }
        if !isSameTab {
            if triggerHaptic {
                let haptic = UISelectionFeedbackGenerator()
                haptic.selectionChanged()
            }
            withAnimation(.spring(response: 0.36, dampingFraction: 0.74)) {
                selectedTabIndex = index
            }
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

    var body: some View {
        ZStack(alignment: .bottom) {
            ComposeView()
                .ignoresSafeArea()

            // Native window-level leading-edge back gesture for modals, dialogs, and drawer (#50).
            // Delegates to AppleBackHandlerBridge so IosNavigationStackHost owns smooth pushed-screen
            // swipe back (#13) and horizontal carousels / the tab bar drag are never interrupted.
            EdgeBackGestureInstaller(isTabBarVisible: chrome.showTabBar)
                .frame(width: 0, height: 0)
                .allowsHitTesting(false)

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
                        onSelect: { idx, haptic in
                            chrome.selectTab(idx, triggerHaptic: haptic)
                        }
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
    let activeSymbol: String
    let showDot: Bool
}

private struct AppleLiquidGlassTabBar: View {
    let selectedIndex: Int
    let isAdminBar: Bool
    let hasUnreadMessages: Bool
    let hasPendingSwaps: Bool
    let onSelect: (Int, Bool) -> Void

    @State private var dragCenterX: CGFloat? = nil
    @State private var isDraggingPill: Bool = false
    @State private var velocityStretchX: CGFloat = 0
    @State private var lastDragIdx: Int? = nil
    @State private var selectionHaptic = UISelectionFeedbackGenerator()
    @State private var impactHaptic = UIImpactFeedbackGenerator(style: .light)

    private var tabs: [TabSpec] {
        if isAdminBar {
            return [
                TabSpec(title: "Overview", symbol: "chart.bar", activeSymbol: "chart.bar.fill", showDot: false),
                TabSpec(title: "Users", symbol: "person.2", activeSymbol: "person.2.fill", showDot: false),
                TabSpec(title: "Reports", symbol: "flag", activeSymbol: "flag.fill", showDot: false),
                TabSpec(title: "Skills", symbol: "book", activeSymbol: "book.fill", showDot: false)
            ]
        } else {
            return [
                TabSpec(title: "Home", symbol: "house", activeSymbol: "house.fill", showDot: false),
                TabSpec(title: "Explore", symbol: "magnifyingglass", activeSymbol: "magnifyingglass", showDot: false),
                TabSpec(title: "Swaps", symbol: "arrow.left.arrow.right", activeSymbol: "arrow.left.arrow.right", showDot: hasPendingSwaps),
                TabSpec(title: "Chats", symbol: "bubble.left", activeSymbol: "bubble.left.fill", showDot: hasUnreadMessages),
                TabSpec(title: "Account", symbol: "person", activeSymbol: "person.fill", showDot: false)
            ]
        }
    }

    var body: some View {
        if #available(iOS 26.0, *) {
            GlassEffectContainer(spacing: 10) {
                tabBarBody(useNativeGlass: true)
                    .glassEffect(.regular.interactive(), in: Capsule())
                    .shadow(color: Color.black.opacity(0.12), radius: 18, x: 0, y: 8)
            }
        } else {
            tabBarBody(useNativeGlass: false)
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
                .shadow(color: Color.black.opacity(0.12), radius: 16, x: 0, y: 8)
        }
    }

    @ViewBuilder
    private func tabBarBody(useNativeGlass: Bool) -> some View {
        GeometryReader { geo in
            let count = max(1, tabs.count)
            let itemWidth = geo.size.width / CGFloat(count)
            let safeSelected = selectedIndex.clamped(to: 0...(count - 1))
            let restingCenter = (CGFloat(safeSelected) + 0.5) * itemWidth
            let pillCenter = dragCenterX ?? restingCenter

            let minCenter = itemWidth * 0.5
            let maxCenter = geo.size.width - itemWidth * 0.5
            let elasticScaleX = 1.0 + (isDraggingPill ? 0.05 : 0.0) + min(0.07, velocityStretchX)
            let elasticScaleY = 1.0 + (isDraggingPill ? 0.07 : 0.0)

            ZStack(alignment: .leading) {
                // Sliding Apple Liquid Glass Active Droplet Lens (translucent, never flat black)
                activeLiquidDroplet(
                    width: max(46, itemWidth - 4),
                    height: max(42, geo.size.height - 4),
                    useNativeGlass: useNativeGlass
                )
                .scaleEffect(x: elasticScaleX, y: elasticScaleY)
                .position(x: pillCenter, y: geo.size.height * 0.5)
                .animation(.spring(response: 0.34, dampingFraction: 0.74), value: safeSelected)
                .animation(.spring(response: 0.24, dampingFraction: 0.72), value: isDraggingPill)

                HStack(spacing: 0) {
                    ForEach(Array(tabs.enumerated()), id: \.offset) { idx, item in
                        let tabCenter = (CGFloat(idx) + 0.5) * itemWidth
                        let distance = abs(pillCenter - tabCenter)
                        let proximity = isDraggingPill
                            ? max(0.0, min(1.0, 1.0 - (distance / max(1, itemWidth))))
                            : (idx == safeSelected ? 1.0 : 0.0)
                        let isHighlighted = proximity > 0.52

                        VStack(spacing: 2.5) {
                            ZStack(alignment: .topTrailing) {
                                Image(systemName: isHighlighted ? item.activeSymbol : item.symbol)
                                    .font(.system(size: 18, weight: isHighlighted ? .semibold : .medium))
                                    .foregroundStyle(
                                        isHighlighted
                                            ? Color(red: 0.91, green: 0.282, blue: 0.11) // SkillCircle Apple Accent
                                            : Color(red: 0.11, green: 0.11, blue: 0.13).opacity(0.84)
                                    )
                                    .frame(height: 21)

                                if item.showDot {
                                    Circle()
                                        .fill(Color(red: 0.91, green: 0.282, blue: 0.11))
                                        .frame(width: 7, height: 7)
                                        .offset(x: 6, y: -1)
                                }
                            }
                            Text(item.title)
                                .font(.system(size: 10, weight: isHighlighted ? .semibold : .medium))
                                .foregroundStyle(
                                    isHighlighted
                                        ? Color(red: 0.91, green: 0.282, blue: 0.11)
                                        : Color(red: 0.26, green: 0.26, blue: 0.29)
                                )
                                .lineLimit(1)
                        }
                        .scaleEffect(1.0 + 0.10 * proximity)
                        .offset(y: -1.0 * proximity)
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                        .contentShape(Rectangle())
                    }
                }
                .id(isAdminBar)
            }
            .contentShape(Capsule())
            .gesture(
                DragGesture(minimumDistance: 0, coordinateSpace: .local)
                    .onChanged { value in
                        if !isDraggingPill {
                            selectionHaptic.prepare()
                            impactHaptic.prepare()
                            impactHaptic.impactOccurred()
                            isDraggingPill = true
                            lastDragIdx = safeSelected
                        }

                        let rawX = value.location.x
                        let dampedX: CGFloat
                        if rawX < minCenter {
                            let over = minCenter - rawX
                            dampedX = minCenter - (over / (1.0 + over / 28.0)) * 0.35
                        } else if rawX > maxCenter {
                            let over = rawX - maxCenter
                            dampedX = maxCenter + (over / (1.0 + over / 28.0)) * 0.35
                        } else {
                            dampedX = rawX
                        }

                        let speed = abs(value.velocity.width)
                        let nextStretch = min(0.14, speed / 4200.0)
                        dragCenterX = dampedX
                        velocityStretchX = nextStretch

                        let hoverIdx = Int(rawX / max(1, itemWidth)).clamped(to: 0...(count - 1))
                        if lastDragIdx != hoverIdx {
                            lastDragIdx = hoverIdx
                            selectionHaptic.selectionChanged()
                            selectionHaptic.prepare()
                            onSelect(hoverIdx, false)
                        }
                    }
                    .onEnded { value in
                        let finalIdx = Int(value.location.x / max(1, itemWidth)).clamped(to: 0...(count - 1))
                        withAnimation(.spring(response: 0.34, dampingFraction: 0.72)) {
                            dragCenterX = nil
                            isDraggingPill = false
                            velocityStretchX = 0
                        }
                        if lastDragIdx != finalIdx || selectedIndex != finalIdx || !isAdminBar {
                            onSelect(finalIdx, true)
                        }
                        lastDragIdx = nil
                    }
            )
        }
        .frame(height: 58)
        .padding(4)
    }

    @ViewBuilder
    private func activeLiquidDroplet(width: CGFloat, height: CGFloat, useNativeGlass: Bool) -> some View {
        let baseCapsule = Capsule()
            .fill(
                LinearGradient(
                    colors: [
                        Color.white.opacity(isDraggingPill ? 0.56 : 0.76),
                        Color.white.opacity(isDraggingPill ? 0.28 : 0.44)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
            )
            .overlay(
                Capsule()
                    .fill(Color.black.opacity(isDraggingPill ? 0.03 : 0.055))
            )
            .overlay(
                Capsule()
                    .strokeBorder(
                        LinearGradient(
                            colors: [
                                Color.white.opacity(0.95),
                                Color.white.opacity(0.28),
                                Color.white.opacity(0.75)
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: isDraggingPill ? 1.2 : 0.9
                    )
            )
            .frame(width: width, height: height)

        if #available(iOS 26.0, *), useNativeGlass {
            baseCapsule
                .glassEffect(
                    isDraggingPill
                        ? .clear.interactive()
                        : .regular.tint(Color.white.opacity(0.30)).interactive(),
                    in: Capsule()
                )
                .shadow(color: Color.black.opacity(isDraggingPill ? 0.14 : 0.07), radius: isDraggingPill ? 12 : 6, x: 0, y: isDraggingPill ? 4 : 2)
        } else {
            baseCapsule
                .shadow(color: Color.black.opacity(0.08), radius: 6, x: 0, y: 2)
        }
    }
}

private struct AppleGlassToast: View {
    let text: String

    var body: some View {
        let label = Text(text)
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(Color(red: 0.043, green: 0.043, blue: 0.047))
            .padding(.horizontal, 18)
            .padding(.vertical, 10)

        if #available(iOS 26.0, *) {
            label
                .glassEffect(.regular.tint(Color.white.opacity(0.60)), in: Capsule())
                .shadow(color: Color.black.opacity(0.12), radius: 12, x: 0, y: 4)
        } else {
            label
                .background(.ultraThinMaterial, in: Capsule())
                .shadow(color: Color.black.opacity(0.12), radius: 12, x: 0, y: 4)
        }
    }
}

enum EdgeBackGestureLogic {
    static let tabBarExclusionHeight: CGFloat = 84
    static let minSwipeDistance: CGFloat = 64
    static let minFlickDistance: CGFloat = 36
    static let minFlickVelocity: CGFloat = 400
    static let maxVerticalDrift: CGFloat = 72
    static let horizontalDominanceRatio: CGFloat = 1.5

    static func isInsideTabBarZone(
        locationY: CGFloat,
        windowHeight: CGFloat,
        bottomSafeArea: CGFloat,
        isTabBarVisible: Bool
    ) -> Bool {
        guard isTabBarVisible else { return false }
        return locationY >= windowHeight - (bottomSafeArea + tabBarExclusionHeight)
    }

    static func shouldTrigger(translation: CGPoint, velocity: CGPoint) -> Bool {
        guard translation.x > 0 else { return false }
        let absY = abs(translation.y)
        guard absY < maxVerticalDrift && translation.x > absY * horizontalDominanceRatio else {
            return false
        }
        return translation.x > minSwipeDistance ||
            (velocity.x > minFlickVelocity && translation.x > minFlickDistance)
    }
}

private final class EdgeBackInstallerView: UIView {
    var onWindowChanged: ((UIWindow?) -> Void)?

    override init(frame: CGRect) {
        super.init(frame: frame)
        backgroundColor = .clear
        isUserInteractionEnabled = false
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func didMoveToWindow() {
        super.didMoveToWindow()
        onWindowChanged?(window)
    }
}

private struct EdgeBackGestureInstaller: UIViewRepresentable {
    let isTabBarVisible: Bool

    func makeCoordinator() -> Coordinator {
        Coordinator(isTabBarVisible: isTabBarVisible)
    }

    func makeUIView(context: Context) -> EdgeBackInstallerView {
        let view = EdgeBackInstallerView()
        let coordinator = context.coordinator
        view.onWindowChanged = { [weak coordinator] window in
            coordinator?.attach(to: window)
        }
        return view
    }

    func updateUIView(_ uiView: EdgeBackInstallerView, context: Context) {
        context.coordinator.isTabBarVisible = isTabBarVisible
        if context.coordinator.attachedWindow !== uiView.window {
            context.coordinator.attach(to: uiView.window)
        }
    }

    static func dismantleUIView(_ uiView: EdgeBackInstallerView, coordinator: Coordinator) {
        uiView.onWindowChanged = nil
        coordinator.detach()
    }

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var isTabBarVisible: Bool
        private(set) weak var attachedWindow: UIWindow?
        private var edgeRecognizer: UIScreenEdgePanGestureRecognizer?

        init(isTabBarVisible: Bool) {
            self.isTabBarVisible = isTabBarVisible
            super.init()
        }

        func attach(to window: UIWindow?) {
            if attachedWindow === window { return }
            detach()
            guard let window else { return }
            let recognizer = UIScreenEdgePanGestureRecognizer(
                target: self,
                action: #selector(handleEdgePan(_:))
            )
            recognizer.edges = .left
            recognizer.cancelsTouchesInView = true
            recognizer.delaysTouchesBegan = false
            recognizer.delaysTouchesEnded = false
            recognizer.delegate = self
            window.addGestureRecognizer(recognizer)
            edgeRecognizer = recognizer
            attachedWindow = window
        }

        func detach() {
            if let recognizer = edgeRecognizer, let window = attachedWindow {
                window.removeGestureRecognizer(recognizer)
            }
            edgeRecognizer = nil
            attachedWindow = nil
        }

        func gestureRecognizerShouldBegin(_ gestureRecognizer: UIGestureRecognizer) -> Bool {
            guard let pan = gestureRecognizer as? UIScreenEdgePanGestureRecognizer,
                  let window = attachedWindow,
                  AppleBackHandlerBridge.shared.shouldHandleEdgeBackFromSwift() else {
                return false
            }
            let location = pan.location(in: window)
            if EdgeBackGestureLogic.isInsideTabBarZone(
                locationY: location.y,
                windowHeight: window.bounds.height,
                bottomSafeArea: window.safeAreaInsets.bottom,
                isTabBarVisible: isTabBarVisible
            ) {
                return false
            }
            let velocity = pan.velocity(in: window)
            if velocity.x < 0 { return false }
            if abs(velocity.y) > 0 && velocity.x < abs(velocity.y) * 1.2 {
                return false
            }
            return true
        }

        func gestureRecognizer(
            _ gestureRecognizer: UIGestureRecognizer,
            shouldRecognizeSimultaneouslyWith otherGestureRecognizer: UIGestureRecognizer
        ) -> Bool {
            true
        }

        @objc private func handleEdgePan(_ recognizer: UIScreenEdgePanGestureRecognizer) {
            guard recognizer.state == .ended else { return }
            let view = attachedWindow ?? recognizer.view
            let translation = recognizer.translation(in: view)
            let velocity = recognizer.velocity(in: view)
            guard EdgeBackGestureLogic.shouldTrigger(translation: translation, velocity: velocity) else {
                return
            }
            if AppleBackHandlerBridge.shared.handleEdgeBackFromSwift() {
                let haptic = UISelectionFeedbackGenerator()
                haptic.selectionChanged()
            }
        }
    }
}

private extension Comparable {
    func clamped(to limits: ClosedRange<Self>) -> Self {
        min(max(self, limits.lowerBound), limits.upperBound)
    }
}
