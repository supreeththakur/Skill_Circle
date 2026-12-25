import SwiftUI
import UIKit
import UserNotifications
import ComposeApp

final class SkillCircleAppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        let center = UNUserNotificationCenter.current()
        center.delegate = self

        AppleNotificationBridge.shared.onRequestPermission = {
            center.requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
        }

        AppleNotificationBridge.shared.onShowNotification = { id, title, body, threadId in
            let content = UNMutableNotificationContent()
            content.title = title.isEmpty ? "SkillCircle" : title
            content.body = body
            content.sound = .default
            let identifier: String
            if let threadId = threadId, !threadId.isEmpty {
                content.threadIdentifier = threadId
                content.userInfo = ["thread_id": threadId]
                identifier = "msg_\(threadId)_\(id)"
            } else {
                identifier = "notif_\(id)"
            }
            let request = UNNotificationRequest(identifier: identifier, content: content, trigger: nil)
            center.add(request, withCompletionHandler: nil)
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
        if let threadId = response.notification.request.content.userInfo["thread_id"] as? String,
           !threadId.isEmpty {
            DispatchQueue.main.async {
                AppleNotificationBridge.shared.handleOpenThreadFromSwift(threadId: threadId)
            }
        }
        completionHandler()
    }
}

@main
struct SkillCircleApp: App {
    @UIApplicationDelegateAdaptor(SkillCircleAppDelegate.self) var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onChange(of: scenePhase) { phase in
                    AppleNotificationBridge.shared.setForegroundFromSwift(foreground: phase == .active)
                }
        }
    }
}
