import SwiftUI
import UIKit
import Security
import UserNotifications
import ComposeApp

/// Stores sensitive auth session tokens in iOS Keychain instead of NSUserDefaults (#46).
enum SkillCircleKeychain {
    static let sessionKey = "sb_auth_session_v1"
    static let service = "com.supreeththakur.skillcircle.auth"

    private static func baseQuery(key: String) -> [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: key,
            kSecAttrSynchronizable as String: false
        ]
    }

    @discardableResult
    static func save(key: String, value: String) -> Bool {
        guard let data = value.data(using: .utf8) else { return false }
        let query = baseQuery(key: key)
        var attributes = query
        attributes[kSecValueData as String] = data
        attributes[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly

        let addStatus = SecItemAdd(attributes as CFDictionary, nil)
        if addStatus == errSecSuccess {
            return true
        }
        if addStatus == errSecDuplicateItem {
            let updates: [String: Any] = [
                kSecValueData as String: data,
                kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            ]
            let updateStatus = SecItemUpdate(query as CFDictionary, updates as CFDictionary)
            if updateStatus == errSecSuccess {
                return true
            }
            if updateStatus == errSecItemNotFound {
                return SecItemAdd(attributes as CFDictionary, nil) == errSecSuccess
            }
            return false
        }
        return false
    }

    static func load(key: String) -> String? {
        var query = baseQuery(key: key)
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne

        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        guard status == errSecSuccess, let data = item as? Data else { return nil }
        return String(data: data, encoding: .utf8)
    }

    @discardableResult
    static func delete(key: String) -> Bool {
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: key,
            kSecAttrSynchronizable as String: kSecAttrSynchronizableAny
        ]
        let status = SecItemDelete(query as CFDictionary)
        return status == errSecSuccess || status == errSecItemNotFound
    }

    /// Migrates a legacy plaintext session value from UserDefaults into Keychain once
    /// and removes the UserDefaults copy only after confirming Keychain storage succeeded (#46).
    @discardableResult
    static func migrateLegacyValueIfNeeded(
        key: String = sessionKey,
        defaults: UserDefaults = .standard
    ) -> String? {
        if let existing = load(key: key),
           !existing.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            if defaults.object(forKey: key) != nil {
                defaults.removeObject(forKey: key)
                defaults.synchronize()
            }
            return existing
        }
        guard defaults.object(forKey: key) != nil else { return nil }
        guard let legacy = defaults.string(forKey: key),
              !legacy.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            defaults.removeObject(forKey: key)
            defaults.synchronize()
            return nil
        }
        if save(key: key, value: legacy) {
            defaults.removeObject(forKey: key)
            defaults.synchronize()
            return legacy
        }
        return nil
    }

    static func bindBridge() {
        AppleKeychainBridge.shared.onSave = { key, value in
            save(key: key, value: value)
        }
        AppleKeychainBridge.shared.onLoad = { key in
            load(key: key)
        }
        AppleKeychainBridge.shared.onDelete = { key in
            delete(key: key)
        }
    }
}

/// Helpers for APNs token formatting, authorization policy, and notification payload routing (#47).
enum SkillCirclePushPayload {
    enum Target: Equatable {
        case thread(String)
        case swap(String)
    }

    static func formatDeviceToken(_ data: Data) -> String {
        guard !data.isEmpty else { return "" }
        return data.map { String(format: "%02x", $0) }.joined()
    }

    static func shouldPromptForPermission(status: UNAuthorizationStatus) -> Bool {
        status == .notDetermined
    }

    static func shouldRegisterForRemoteNotifications(status: UNAuthorizationStatus) -> Bool {
        if #available(iOS 14.0, *), status == .ephemeral {
            return true
        }
        return status == .authorized || status == .provisional
    }

    private static func nonEmptyString(_ value: Any?) -> String? {
        guard let raw = value as? String else { return nil }
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? nil : trimmed
    }

    static func extractTarget(from userInfo: [AnyHashable: Any]) -> Target? {
        let nested = userInfo["data"] as? [AnyHashable: Any]
        func lookup(_ keys: [String]) -> String? {
            for key in keys {
                if let direct = nonEmptyString(userInfo[key]) {
                    return direct
                }
            }
            if let nested = nested {
                for key in keys {
                    if let inner = nonEmptyString(nested[key]) {
                        return inner
                    }
                }
            }
            return nil
        }

        if let threadId = lookup(["thread_id", "threadId"]) {
            return .thread(threadId)
        }
        if let swapTab = lookup(["swap_tab", "swapTab"]) {
            return .swap(swapTab.uppercased())
        }
        if let kind = lookup(["type", "kind"])?.lowercased() {
            switch kind {
            case "message", "chat":
                if let relatedId = lookup(["related_id", "relatedId"]) {
                    return .thread(relatedId)
                }
            case "swap":
                return .swap("RECEIVED")
            case "accept", "swap_accepted", "swap_declined":
                return .swap("SEND")
            default:
                break
            }
        }
        return nil
    }
}

final class SkillCircleAppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    static func refreshRemoteRegistrationIfAuthorized(_ application: UIApplication) {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            guard SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: settings.authorizationStatus) else {
                return
            }
            DispatchQueue.main.async {
                application.registerForRemoteNotifications()
            }
        }
    }

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        SkillCircleKeychain.bindBridge()
        SkillCircleKeychain.migrateLegacyValueIfNeeded()

        let center = UNUserNotificationCenter.current()
        center.delegate = self

        AppleNotificationBridge.shared.onRequestPermission = {
            center.getNotificationSettings { settings in
                if SkillCirclePushPayload.shouldPromptForPermission(status: settings.authorizationStatus) {
                    center.requestAuthorization(options: [.alert, .sound, .badge]) { granted, _ in
                        if granted {
                            DispatchQueue.main.async {
                                application.registerForRemoteNotifications()
                            }
                        }
                    }
                } else if SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: settings.authorizationStatus) {
                    DispatchQueue.main.async {
                        application.registerForRemoteNotifications()
                    }
                }
            }
        }

        // Register automatically if permission was already granted previously (#47).
        SkillCircleAppDelegate.refreshRemoteRegistrationIfAuthorized(application)

        AppleNotificationBridge.shared.onShowNotification = { id, title, body, threadId, swapTab in
            let content = UNMutableNotificationContent()
            content.title = title.isEmpty ? "SkillCircle" : title
            content.body = body
            content.sound = .default
            let identifier: String
            if let threadId = threadId, !threadId.isEmpty {
                content.threadIdentifier = threadId
                content.userInfo = ["thread_id": threadId]
                identifier = "msg_\(threadId)_\(id)"
            } else if let swapTab = swapTab, !swapTab.isEmpty {
                content.threadIdentifier = "swaps"
                content.userInfo = ["swap_tab": swapTab]
                identifier = "swap_\(id)"
            } else {
                identifier = "notif_\(id)"
            }
            let request = UNNotificationRequest(identifier: identifier, content: content, trigger: nil)
            center.add(request, withCompletionHandler: nil)
        }

        AppleNotificationBridge.shared.onScheduleReminder = { id, title, body, triggerEpochMs in
            let triggerDate = Date(timeIntervalSince1970: Double(truncating: triggerEpochMs) / 1000.0)
            let interval = triggerDate.timeIntervalSinceNow
            guard interval > 1 else { return }
            let content = UNMutableNotificationContent()
            content.title = title.isEmpty ? "Upcoming class" : title
            content.body = body
            content.sound = .default
            let trigger = UNTimeIntervalNotificationTrigger(timeInterval: interval, repeats: false)
            let request = UNNotificationRequest(identifier: "reminder_\(id)", content: content, trigger: trigger)
            center.add(request, withCompletionHandler: nil)
        }

        AppleNotificationBridge.shared.onCancelReminder = { id in
            center.removePendingNotificationRequests(withIdentifiers: ["reminder_\(id)"])
        }

        AppleNotificationBridge.shared.onCancelThreadNotifications = { threadId in
            center.getDeliveredNotifications { notifications in
                let matchingIds = notifications
                    .filter { ($0.request.content.userInfo["thread_id"] as? String) == threadId }
                    .map { $0.request.identifier }
                if !matchingIds.isEmpty {
                    center.removeDeliveredNotifications(withIdentifiers: matchingIds)
                }
            }
        }

        AppleNotificationBridge.shared.onCancelSwapNotifications = {
            center.getDeliveredNotifications { notifications in
                let matchingIds = notifications
                    .filter { ($0.request.content.userInfo["swap_tab"] as? String) != nil }
                    .map { $0.request.identifier }
                if !matchingIds.isEmpty {
                    center.removeDeliveredNotifications(withIdentifiers: matchingIds)
                }
            }
        }

        AppleNotificationBridge.shared.onUpdateBadge = { count in
            let badgeValue = max(0, count.intValue)
            DispatchQueue.main.async {
                if #available(iOS 16.0, *) {
                    center.setBadgeCount(badgeValue, withCompletionHandler: nil)
                } else {
                    UIApplication.shared.applicationIconBadgeNumber = badgeValue
                }
            }
        }

        return true
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        let hexToken = SkillCirclePushPayload.formatDeviceToken(deviceToken)
        guard !hexToken.isEmpty else { return }
        AppleNotificationBridge.shared.handleDeviceTokenFromSwift(hexToken: hexToken)
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        // Gracefully ignore APNs registration failure (e.g. simulator or denied permission).
    }

    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        let hasTarget = SkillCirclePushPayload.extractTarget(from: userInfo) != nil
        completionHandler(hasTarget ? .newData : .noData)
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        if #available(iOS 14.0, *) {
            completionHandler([.banner, .list, .sound, .badge])
        } else {
            completionHandler([.alert, .sound, .badge])
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        guard response.actionIdentifier == UNNotificationDefaultActionIdentifier else {
            completionHandler()
            return
        }
        if let target = SkillCirclePushPayload.extractTarget(from: response.notification.request.content.userInfo) {
            switch target {
            case .thread(let threadId):
                DispatchQueue.main.async {
                    AppleNotificationBridge.shared.handleOpenThreadFromSwift(threadId: threadId)
                }
            case .swap(let swapTab):
                DispatchQueue.main.async {
                    AppleNotificationBridge.shared.handleOpenSwapFromSwift(swapTab: swapTab)
                }
            }
        }
        completionHandler()
    }
}

/// Filters incoming iOS URLs to Supabase auth callback return links (#44).
enum SkillCircleAuthLinks {
    static let scheme = "skillcircle"
    static let host = "auth"
    static let path = "/callback"
    static let urlName = "com.supreeththakur.skillcircle.auth"

    static func isAuthCallback(_ url: URL) -> Bool {
        guard let components = URLComponents(url: url, resolvingAgainstBaseURL: false) else {
            return false
        }
        guard components.scheme?.lowercased() == scheme,
              components.host?.lowercased() == host,
              components.user == nil,
              components.password == nil else {
            return false
        }
        return components.path == path || components.path.hasPrefix("\(path)/")
    }
}

@main
struct SkillCircleApp: App {
    @UIApplicationDelegateAdaptor(SkillCircleAppDelegate.self) var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    init() {
        SkillCircleKeychain.bindBridge()
        SkillCircleKeychain.migrateLegacyValueIfNeeded()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    guard SkillCircleAuthLinks.isAuthCallback(url) else { return }
                    AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: url.absoluteString)
                }
                .onChange(of: scenePhase) { phase in
                    let isActive = phase == .active
                    AppleNotificationBridge.shared.setForegroundFromSwift(foreground: isActive)
                    if isActive {
                        SkillCircleAppDelegate.refreshRemoteRegistrationIfAuthorized(UIApplication.shared)
                    }
                }
        }
    }
}
