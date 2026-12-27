import XCTest
import CoreGraphics
import PhotosUI
import Security
import UIKit
import UserNotifications
@testable import SkillCircle
import ComposeApp

final class SkillCircleTests: XCTestCase {
    func testAppLaunchInitializesBridgesAndRootViewController() {
        XCTAssertEqual(Bundle.main.bundleIdentifier, "com.supreeththakur.skillcircle")
        XCTAssertNotNil(AppleKeychainBridge.shared.onSave, "Keychain save bridge must be bound on app launch")
        XCTAssertNotNil(AppleKeychainBridge.shared.onLoad, "Keychain load bridge must be bound on app launch")
        XCTAssertNotNil(AppleKeychainBridge.shared.onDelete, "Keychain delete bridge must be bound on app launch")
        XCTAssertNotNil(AppleNotificationBridge.shared.onRequestPermission, "Notification permission bridge must be bound on app launch")
        XCTAssertNotNil(AppleNotificationBridge.shared.onShowNotification, "Notification display bridge must be bound on app launch")
        XCTAssertNotNil(AppleNotificationBridge.shared.onScheduleReminder, "Reminder scheduling bridge must be bound on app launch")
        XCTAssertNotNil(AppleNotificationBridge.shared.onCancelReminder, "Reminder cancellation bridge must be bound on app launch")
        XCTAssertNotNil(AppleNotificationBridge.shared.onUpdateBadge, "Badge update bridge must be bound on app launch")

        let composeController = MainViewControllerKt.MainViewController()
        XCTAssertNotNil(composeController, "MainViewController() must construct a UIViewController host")

        let windows = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
        if let rootController = windows.first(where: { $0.isKeyWindow })?.rootViewController ?? windows.first?.rootViewController {
            XCTAssertNotNil(rootController.view, "Hosted root view controller must load a view")
        }
    }

    func testChromeBridgeInitialState() {
        let state = AppleChromeBridge.shared.lastState
        XCTAssertNotNil(state)
    }

    func testChromeBridgeSyncsTabStateAndDeduplicatesUnchangedState() {
        let bridge = AppleChromeBridge.shared
        let prevOnStateChanged = bridge.onStateChanged
        let prevState = bridge.lastState
        defer {
            bridge.onStateChanged = prevOnStateChanged
            bridge.lastState = prevState
        }

        bridge.onStateChanged = nil
        XCTAssertFalse(bridge.isNativeChromeActive)

        var received: [AppleChromeState] = []
        bridge.onStateChanged = { state in
            received.append(state)
        }
        XCTAssertTrue(bridge.isNativeChromeActive)

        bridge.syncState(
            showTabBar: true,
            isAdminBar: false,
            selectedTabIndex: 2,
            hasUnreadMessages: true,
            hasPendingSwaps: true,
            toastMessage: "Saved"
        )
        XCTAssertEqual(received.count, 1)
        XCTAssertTrue(bridge.lastState.showTabBar)
        XCTAssertFalse(bridge.lastState.isAdminBar)
        XCTAssertEqual(bridge.lastState.selectedTabIndex, 2)
        XCTAssertTrue(bridge.lastState.hasUnreadMessages)
        XCTAssertTrue(bridge.lastState.hasPendingSwaps)
        XCTAssertEqual(bridge.lastState.toastMessage, "Saved")

        // Identical consecutive state must be deduplicated and not re-emitted.
        bridge.syncState(
            showTabBar: true,
            isAdminBar: false,
            selectedTabIndex: 2,
            hasUnreadMessages: true,
            hasPendingSwaps: true,
            toastMessage: "Saved"
        )
        XCTAssertEqual(received.count, 1)

        bridge.syncState(
            showTabBar: true,
            isAdminBar: true,
            selectedTabIndex: 1,
            hasUnreadMessages: false,
            hasPendingSwaps: false,
            toastMessage: nil
        )
        XCTAssertEqual(received.count, 2)
        XCTAssertTrue(bridge.lastState.isAdminBar)
        XCTAssertEqual(bridge.lastState.selectedTabIndex, 1)
        XCTAssertFalse(bridge.lastState.hasUnreadMessages)
        XCTAssertFalse(bridge.lastState.hasPendingSwaps)
        XCTAssertNil(bridge.lastState.toastMessage)
    }

    func testChromeBridgeRoutesUserAndAdminTabSelections() {
        let bridge = AppleChromeBridge.shared
        let prevUserHandler = bridge.onUserTabSelected
        let prevAdminHandler = bridge.onAdminTabSelected
        defer {
            bridge.onUserTabSelected = prevUserHandler
            bridge.onAdminTabSelected = prevAdminHandler
        }

        var userTabs: [Int] = []
        var adminTabs: [Int] = []
        bridge.bindTabCallbacks(
            onSelectUserTab: { idx in
                userTabs.append(idx.intValue)
            },
            onSelectAdminTab: { idx in
                adminTabs.append(idx.intValue)
            }
        )

        bridge.selectTabFromSwift(index: 0, isAdmin: false)
        bridge.selectTabFromSwift(index: 2, isAdmin: false)
        // Re-tapping Home (0) must still forward so nested sub-routes reset to the tab root.
        bridge.selectTabFromSwift(index: 0, isAdmin: false)
        XCTAssertEqual(userTabs, [0, 2, 0])
        XCTAssertTrue(adminTabs.isEmpty)

        bridge.selectTabFromSwift(index: 1, isAdmin: true)
        bridge.selectTabFromSwift(index: 3, isAdmin: true)
        XCTAssertEqual(adminTabs, [1, 3])
        XCTAssertEqual(userTabs, [0, 2, 0])
    }

    func testApplePhotoPickerBridgePresentsConfiguresAndCleansUp() throws {
        var errors: [String] = []
        let missingPresenterResult = ApplePhotoPickerBridge.shared.presentFromSwift(
            presenter: nil,
            animated: false,
            onError: { message in
                errors.append(message)
            }
        )
        XCTAssertFalse(missingPresenterResult)
        XCTAssertFalse(errors.isEmpty, "Missing presenter must report an error instead of failing silently")
        XCTAssertFalse(ApplePhotoPickerBridge.shared.hasActiveDelegate)

        errors.removeAll()
        let activeScene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first(where: { $0.activationState == .foregroundActive })
            ?? UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first
        let prevKeyWindow = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap { $0.windows }
            .first(where: { $0.isKeyWindow })

        let window: UIWindow
        if let scene = activeScene {
            window = UIWindow(windowScene: scene)
        } else {
            window = UIWindow(frame: UIScreen.main.bounds)
        }
        let hostVC = UIViewController()
        window.rootViewController = hostVC
        window.makeKeyAndVisible()
        hostVC.loadViewIfNeeded()
        window.layoutIfNeeded()
        RunLoop.main.run(until: Date().addingTimeInterval(0.05))
        defer {
            hostVC.dismiss(animated: false)
            window.isHidden = true
            window.rootViewController = nil
            prevKeyWindow?.makeKeyAndVisible()
        }

        let presented = ApplePhotoPickerBridge.shared.presentFromSwift(
            presenter: hostVC,
            animated: false,
            onError: { message in
                errors.append(message)
            }
        )
        XCTAssertTrue(presented)
        XCTAssertTrue(errors.isEmpty)
        XCTAssertTrue(ApplePhotoPickerBridge.shared.hasActiveDelegate)

        let presentedPredicate = NSPredicate(block: { _, _ in
            hostVC.presentedViewController != nil
        })
        let presentedExpectation = XCTNSPredicateExpectation(predicate: presentedPredicate, object: nil)
        wait(for: [presentedExpectation], timeout: 3.0)
        let picker = try XCTUnwrap(
            hostVC.presentedViewController as? PHPickerViewController,
            "Expected PHPickerViewController, got \(String(describing: hostVC.presentedViewController))"
        )
        XCTAssertEqual(picker.configuration.selectionLimit, 1)
        XCTAssertEqual(picker.configuration.filter, .images)
        XCTAssertNotNil(picker.delegate)
        XCTAssertNotNil(picker.presentationController?.delegate)

        // Duplicate presentation while picker is already visible must be ignored.
        let duplicateResult = ApplePhotoPickerBridge.shared.presentFromSwift(
            presenter: picker,
            animated: false,
            onError: { message in
                errors.append(message)
            }
        )
        XCTAssertFalse(duplicateResult)
        XCTAssertTrue(errors.isEmpty)

        // Cancelling the picker must dismiss it and clear activePickerDelegate (#49).
        picker.delegate?.picker(picker, didFinishPicking: [])
        let clearedPredicate = NSPredicate(block: { _, _ in
            !ApplePhotoPickerBridge.shared.hasActiveDelegate && hostVC.presentedViewController == nil
        })
        let clearedExpectation = XCTNSPredicateExpectation(predicate: clearedPredicate, object: nil)
        wait(for: [clearedExpectation], timeout: 6.0)
        XCTAssertFalse(ApplePhotoPickerBridge.shared.hasActiveDelegate)
        XCTAssertNil(hostVC.presentedViewController)

        // Interactive swipe-down dismissal must also clear activePickerDelegate (#49).
        let presentedSecond = ApplePhotoPickerBridge.shared.presentFromSwift(
            presenter: hostVC,
            animated: false,
            onError: { message in
                errors.append(message)
            }
        )
        XCTAssertTrue(presentedSecond)
        XCTAssertTrue(ApplePhotoPickerBridge.shared.hasActiveDelegate)
        let secondPresentedPredicate = NSPredicate(block: { _, _ in
            hostVC.presentedViewController != nil
        })
        let secondPresentedExpectation = XCTNSPredicateExpectation(predicate: secondPresentedPredicate, object: nil)
        wait(for: [secondPresentedExpectation], timeout: 3.0)
        let secondPicker = try XCTUnwrap(
            hostVC.presentedViewController as? PHPickerViewController,
            "Expected PHPickerViewController, got \(String(describing: hostVC.presentedViewController))"
        )
        let presentationController = try XCTUnwrap(secondPicker.presentationController)
        secondPicker.presentationController?.delegate?.presentationControllerDidDismiss?(presentationController)
        XCTAssertFalse(ApplePhotoPickerBridge.shared.hasActiveDelegate)
    }

    func testBackHandlerBridgeRespectsEnabledFlag() {
        var triggered = false
        AppleBackHandlerBridge.shared.isEnabled = false
        AppleBackHandlerBridge.shared.onBackAction = { triggered = true }
        XCTAssertFalse(AppleBackHandlerBridge.shared.triggerBackFromSwift())
        XCTAssertFalse(triggered)

        AppleBackHandlerBridge.shared.isEnabled = true
        XCTAssertTrue(AppleBackHandlerBridge.shared.triggerBackFromSwift())
        XCTAssertTrue(triggered)

        AppleBackHandlerBridge.shared.isEnabled = false
        AppleBackHandlerBridge.shared.onBackAction = nil
    }

    func testBackHandlerBridgeStackPrefersNestedDialogAndMatchesDismissalOrder() {
        let bridge = AppleBackHandlerBridge.shared
        let prevModal = bridge.hasGlobalModalOrDialog
        let prevDrawer = bridge.hasGlobalDrawer
        var events: [String] = []
        let rootId = bridge.registerHandler(isEnabled: true) { events.append("root") }
        let localDialogId = bridge.registerHandler(isEnabled: true) { events.append("local_dialog") }
        defer {
            bridge.unregisterHandler(id: localDialogId)
            bridge.unregisterHandler(id: rootId)
            bridge.hasGlobalModalOrDialog = prevModal
            bridge.hasGlobalDrawer = prevDrawer
        }

        // Wait: if the host app already mounted a root handler at index 0, verify nested behavior relative to it.
        bridge.hasGlobalModalOrDialog = false
        bridge.hasGlobalDrawer = true
        XCTAssertTrue(bridge.hasNestedEnabledHandler())
        XCTAssertTrue(bridge.hasOverlayBackTarget())
        XCTAssertTrue(bridge.shouldHandleEdgeBackFromSwift())

        // Local dialog intercepts before drawer (matches Android ComponentDialog).
        XCTAssertTrue(bridge.triggerOverlayBackFromSwift())
        XCTAssertEqual(events, ["local_dialog"])

        // Disposing the local dialog must not wipe the parent handler.
        bridge.unregisterHandler(id: localDialogId)
        XCTAssertTrue(bridge.handleEdgeBackFromSwift())
        XCTAssertEqual(events, ["local_dialog", "root"])
    }

    func testBackHandlerBridgeSkipsNonOverlayEdgeBackWhenNativeChromeActive() {
        let bridge = AppleBackHandlerBridge.shared
        let prevModal = bridge.hasGlobalModalOrDialog
        let prevDrawer = bridge.hasGlobalDrawer
        let prevChrome = AppleChromeBridge.shared.onStateChanged
        let prevEnabled = bridge.isEnabled
        defer {
            bridge.hasGlobalModalOrDialog = prevModal
            bridge.hasGlobalDrawer = prevDrawer
            AppleChromeBridge.shared.onStateChanged = prevChrome
            bridge.isEnabled = prevEnabled
        }

        AppleChromeBridge.shared.onStateChanged = { _ in }
        bridge.hasGlobalModalOrDialog = false
        bridge.hasGlobalDrawer = false
        bridge.isEnabled = true

        if !bridge.hasNestedEnabledHandler() {
            XCTAssertFalse(bridge.shouldHandleEdgeBackFromSwift())
            XCTAssertFalse(bridge.handleEdgeBackFromSwift())
        }

        bridge.hasGlobalModalOrDialog = true
        XCTAssertTrue(bridge.shouldHandleEdgeBackFromSwift())
    }

    func testEdgeBackGestureLogicExcludesTabBarAndVerticalSwipes() {
        XCTAssertTrue(
            EdgeBackGestureLogic.isInsideTabBarZone(
                locationY: 800,
                windowHeight: 852,
                bottomSafeArea: 34,
                isTabBarVisible: true
            )
        )
        XCTAssertFalse(
            EdgeBackGestureLogic.isInsideTabBarZone(
                locationY: 700,
                windowHeight: 852,
                bottomSafeArea: 34,
                isTabBarVisible: true
            )
        )
        XCTAssertFalse(
            EdgeBackGestureLogic.isInsideTabBarZone(
                locationY: 820,
                windowHeight: 852,
                bottomSafeArea: 34,
                isTabBarVisible: false
            )
        )

        // Valid distance swipe and fast flick.
        XCTAssertTrue(EdgeBackGestureLogic.shouldTrigger(translation: CGPoint(x: 90, y: 12), velocity: CGPoint(x: 150, y: 0)))
        XCTAssertTrue(EdgeBackGestureLogic.shouldTrigger(translation: CGPoint(x: 42, y: 8), velocity: CGPoint(x: 520, y: 10)))
        // Reject vertical, short, or leftward drags.
        XCTAssertFalse(EdgeBackGestureLogic.shouldTrigger(translation: CGPoint(x: 90, y: 80), velocity: CGPoint(x: 300, y: 300)))
        XCTAssertFalse(EdgeBackGestureLogic.shouldTrigger(translation: CGPoint(x: 30, y: 0), velocity: CGPoint(x: 600, y: 0)))
        XCTAssertFalse(EdgeBackGestureLogic.shouldTrigger(translation: CGPoint(x: -90, y: 0), velocity: CGPoint(x: -500, y: 0)))
    }

    func testAppBundlePinsMinimumOSVersionTo15() {
        XCTAssertEqual(
            Bundle.main.object(forInfoDictionaryKey: "MinimumOSVersion") as? String,
            "15.0",
            "SkillCircle deployment target must stay pinned to iOS 15.0"
        )
    }

    func testAppBundleVersionMatchesReleaseAndBuildSettings() {
        let shortVersion = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String
        let buildNumber = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String

        XCTAssertEqual(
            shortVersion,
            "2.0.0",
            "CFBundleShortVersionString must resolve from MARKETING_VERSION and match the current release"
        )
        XCTAssertEqual(
            buildNumber,
            "2",
            "CFBundleVersion must resolve from CURRENT_PROJECT_VERSION"
        )
        XCTAssertFalse(
            shortVersion?.contains("$(") ?? true,
            "CFBundleShortVersionString must not contain an unexpanded build variable"
        )
        XCTAssertFalse(
            buildNumber?.contains("$(") ?? true,
            "CFBundleVersion must not contain an unexpanded build variable"
        )
        if let build = buildNumber, let parsedBuild = Int(build) {
            XCTAssertGreaterThan(parsedBuild, 0, "CFBundleVersion must be a positive integer")
        } else {
            XCTFail("CFBundleVersion must be a positive integer for TestFlight/App Store uploads")
        }
    }

    func testInfoPlistRegistersSupabaseAuthUrlScheme() {
        let urlTypes = Bundle.main.infoDictionary?["CFBundleURLTypes"] as? [[String: Any]]
        XCTAssertNotNil(urlTypes, "CFBundleURLTypes must be configured in Info.plist")
        let matching = urlTypes?.first { entry in
            (entry["CFBundleURLName"] as? String) == SkillCircleAuthLinks.urlName
        }
        XCTAssertNotNil(matching, "Expected URL type entry for \(SkillCircleAuthLinks.urlName)")
        XCTAssertEqual(matching?["CFBundleTypeRole"] as? String, "Editor")
        let schemes = matching?["CFBundleURLSchemes"] as? [String] ?? []
        XCTAssertTrue(schemes.contains(SkillCircleAuthLinks.scheme))
    }

    func testAuthLinkFilterAcceptsCallbackAndRejectsUnrelatedUrls() throws {
        let validUrls = [
            "skillcircle://auth/callback",
            "skillcircle://auth/callback?type=recovery&code=pkce_123",
            "skillcircle://auth/callback#type=signup&access_token=at&refresh_token=rt",
            "skillcircle://auth/callback?error=access_denied&error_code=otp_expired",
            "SKILLCIRCLE://AUTH/callback/"
        ]
        for raw in validUrls {
            let url = try XCTUnwrap(URL(string: raw))
            XCTAssertTrue(SkillCircleAuthLinks.isAuthCallback(url), "Expected valid auth callback: \(raw)")
        }

        let invalidUrls = [
            "skillcircle://other/callback",
            "skillcircle://auth/callbackevil",
            "skillcircle://auth@evil.example/callback",
            "https://evil.example/auth/callback"
        ]
        for raw in invalidUrls {
            let url = try XCTUnwrap(URL(string: raw))
            XCTAssertFalse(SkillCircleAuthLinks.isAuthCallback(url), "Expected rejected URL: \(raw)")
        }
    }

    func testAuthLinkBridgeBuffersAndConsumesPendingUrl() {
        AppleAuthLinkBridge.shared.onDeepLinkCallback = nil
        _ = AppleAuthLinkBridge.shared.consumePending()
        AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: "https://evil.example/auth/callback?code=bad")
        XCTAssertNil(AppleAuthLinkBridge.shared.consumePending())

        let sample = "skillcircle://auth/callback?type=recovery&access_token=abc"
        AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: sample)
        XCTAssertEqual(AppleAuthLinkBridge.shared.consumePending(), sample)
        XCTAssertNil(AppleAuthLinkBridge.shared.consumePending())
    }

    func testAuthLinkBridgeDeliversWarmStartCallbackImmediately() {
        var received: [String] = []
        AppleAuthLinkBridge.shared.onDeepLinkCallback = { raw in
            received.append(raw)
        }
        defer {
            AppleAuthLinkBridge.shared.onDeepLinkCallback = nil
            _ = AppleAuthLinkBridge.shared.consumePending()
        }

        let expired = "skillcircle://auth/callback?error=access_denied&error_code=otp_expired"
        AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: "skillcircle://other/path")
        AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: expired)

        XCTAssertEqual(received, [expired])
        XCTAssertNil(AppleAuthLinkBridge.shared.consumePending())
    }

    func testKeychainRoundTrip() {
        let key = "unit_test_session_key"
        SkillCircleKeychain.delete(key: key)
        XCTAssertNil(SkillCircleKeychain.load(key: key))
        XCTAssertTrue(SkillCircleKeychain.save(key: key, value: "sample-token-value"))
        XCTAssertEqual(SkillCircleKeychain.load(key: key), "sample-token-value")
        XCTAssertTrue(SkillCircleKeychain.save(key: key, value: "updated-token-value"))
        XCTAssertEqual(SkillCircleKeychain.load(key: key), "updated-token-value")
        XCTAssertTrue(SkillCircleKeychain.delete(key: key))
        XCTAssertNil(SkillCircleKeychain.load(key: key))
    }

    func testKeychainUsesDeviceOnlyAccessibilityAndDisablesSync() {
        let key = "unit_test_keychain_attributes"
        defer { SkillCircleKeychain.delete(key: key) }

        XCTAssertTrue(SkillCircleKeychain.save(key: key, value: "secret-session-json"))
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: SkillCircleKeychain.service,
            kSecAttrAccount as String: key,
            kSecReturnAttributes as String: true,
            kSecMatchLimit as String: kSecMatchLimitOne
        ]
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        XCTAssertEqual(status, errSecSuccess)
        let attrs = item as? [String: Any]
        XCTAssertEqual(
            attrs?[kSecAttrAccessible as String] as? String,
            kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly as String
        )
        let syncFlag = (attrs?[kSecAttrSynchronizable as String] as? Bool) ?? false
        XCTAssertFalse(syncFlag)
    }

    func testKeychainMigratesLegacyUserDefaultsOnceAndRemovesPlaintext() throws {
        let key = "unit_test_migration_session_key"
        let suiteName = "com.supreeththakur.skillcircle.test.migration"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suiteName))
        defer {
            defaults.removePersistentDomain(forName: suiteName)
            SkillCircleKeychain.delete(key: key)
        }

        SkillCircleKeychain.delete(key: key)
        defaults.set("legacy-session-json", forKey: key)

        let migrated = SkillCircleKeychain.migrateLegacyValueIfNeeded(key: key, defaults: defaults)
        XCTAssertEqual(migrated, "legacy-session-json")
        XCTAssertEqual(SkillCircleKeychain.load(key: key), "legacy-session-json")
        XCTAssertNil(defaults.object(forKey: key))

        // If a stale legacy copy reappears while Keychain holds a newer session, prefer Keychain and delete legacy copy.
        defaults.set("stale-backup-session", forKey: key)
        let resolved = SkillCircleKeychain.migrateLegacyValueIfNeeded(key: key, defaults: defaults)
        XCTAssertEqual(resolved, "legacy-session-json")
        XCTAssertEqual(SkillCircleKeychain.load(key: key), "legacy-session-json")
        XCTAssertNil(defaults.object(forKey: key))
    }

    func testAppStorageClearAllRemovesOnlySkillCircleKeys() {
        let defaults = UserDefaults.standard
        let thirdPartyKey = "unrelated_host_preference_test_key"
        let skillCircleKey = "sb_test_clear_all_key"
        let cachedUsernameKey = "cached_username_test_user"
        defer {
            defaults.removeObject(forKey: thirdPartyKey)
            defaults.removeObject(forKey: skillCircleKey)
            defaults.removeObject(forKey: cachedUsernameKey)
        }

        defaults.set("keep-me", forKey: thirdPartyKey)
        defaults.set("remove-me", forKey: skillCircleKey)
        defaults.set("remove-me-too", forKey: cachedUsernameKey)

        AppStorage.shared.clearAll()

        XCTAssertEqual(defaults.string(forKey: thirdPartyKey), "keep-me")
        XCTAssertNil(defaults.object(forKey: skillCircleKey))
        XCTAssertNil(defaults.object(forKey: cachedUsernameKey))
    }

    func testInfoPlistIncludesRemoteNotificationBackgroundMode() {
        let modes = Bundle.main.infoDictionary?["UIBackgroundModes"] as? [String] ?? []
        XCTAssertTrue(modes.contains("remote-notification"))
    }

    func testInfoPlistOmitsFullPhotoLibraryUsageDescription() {
        XCTAssertNil(
            Bundle.main.object(forInfoDictionaryKey: "NSPhotoLibraryUsageDescription"),
            "PHPickerViewController does not require full photo library permission"
        )
        XCTAssertNil(
            Bundle.main.object(forInfoDictionaryKey: "NSPhotoLibraryAddUsageDescription"),
            "Profile photo picking does not write to the photo library"
        )
    }

    func testPushTokenFormattingAndBridgeForwarding() {
        XCTAssertEqual(SkillCirclePushPayload.formatDeviceToken(Data()), "")
        let sampleData = Data([0x0a, 0x1b, 0xff, 0x00, 0x7c])
        XCTAssertEqual(SkillCirclePushPayload.formatDeviceToken(sampleData), "0a1bff007c")

        var received: [String] = []
        let previousCallback = AppleNotificationBridge.shared.onDeviceTokenReceived
        AppleNotificationBridge.shared.onDeviceTokenReceived = { token in
            received.append(token)
        }
        defer {
            AppleNotificationBridge.shared.onDeviceTokenReceived = previousCallback
        }

        AppleNotificationBridge.shared.handleDeviceTokenFromSwift(hexToken: "   ")
        XCTAssertTrue(received.isEmpty)

        AppleNotificationBridge.shared.handleDeviceTokenFromSwift(hexToken: " 0a1bff007c ")
        XCTAssertEqual(received, ["0a1bff007c"])
        XCTAssertEqual(AppleNotificationBridge.shared.currentDeviceToken(), "0a1bff007c")
    }

    func testPushPermissionPolicyNeverRepromptsWhenDenied() {
        XCTAssertTrue(SkillCirclePushPayload.shouldPromptForPermission(status: .notDetermined))
        XCTAssertFalse(SkillCirclePushPayload.shouldPromptForPermission(status: .denied))
        XCTAssertFalse(SkillCirclePushPayload.shouldPromptForPermission(status: .authorized))
        XCTAssertFalse(SkillCirclePushPayload.shouldPromptForPermission(status: .provisional))

        XCTAssertFalse(SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: .notDetermined))
        XCTAssertFalse(SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: .denied))
        XCTAssertTrue(SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: .authorized))
        XCTAssertTrue(SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: .provisional))
        if #available(iOS 14.0, *) {
            XCTAssertFalse(SkillCirclePushPayload.shouldPromptForPermission(status: .ephemeral))
            XCTAssertTrue(SkillCirclePushPayload.shouldRegisterForRemoteNotifications(status: .ephemeral))
        }
    }

    func testPushPayloadExtractionSupportsChatAndSwapNotifications() {
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["thread_id": "thr_123"]),
            .thread("thr_123")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["data": ["threadId": " thr_456 "]]),
            .thread("thr_456")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["swap_tab": "received"]),
            .swap("RECEIVED")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["data": ["swapTab": "send"]]),
            .swap("SEND")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["type": "message", "related_id": "thr_789"]),
            .thread("thr_789")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["kind": "swap"]),
            .swap("RECEIVED")
        )
        XCTAssertEqual(
            SkillCirclePushPayload.extractTarget(from: ["type": "accept"]),
            .swap("SEND")
        )
        XCTAssertNil(SkillCirclePushPayload.extractTarget(from: ["thread_id": "   "]))
        XCTAssertNil(SkillCirclePushPayload.extractTarget(from: ["type": "announcement"]))
        XCTAssertNil(SkillCirclePushPayload.extractTarget(from: [:]))
    }

    func testPrivacyManifestBundledAndValid() throws {
        let url = try XCTUnwrap(
            Bundle.main.url(forResource: "PrivacyInfo", withExtension: "xcprivacy"),
            "PrivacyInfo.xcprivacy must be copied into the SkillCircle app bundle"
        )
        let data = try Data(contentsOf: url)
        let raw = try PropertyListSerialization.propertyList(from: data, options: [], format: nil)
        let manifest = try XCTUnwrap(raw as? [String: Any])

        XCTAssertEqual(manifest["NSPrivacyTracking"] as? Bool, false)
        let trackingDomains = manifest["NSPrivacyTrackingDomains"] as? [String]
        XCTAssertEqual(trackingDomains, [])

        let accessedApis = try XCTUnwrap(manifest["NSPrivacyAccessedAPITypes"] as? [[String: Any]])
        let userDefaultsEntry = accessedApis.first {
            ($0["NSPrivacyAccessedAPIType"] as? String) == "NSPrivacyAccessedAPICategoryUserDefaults"
        }
        XCTAssertNotNil(userDefaultsEntry, "NSPrivacyAccessedAPICategoryUserDefaults must be declared")
        let userDefaultsReasons = userDefaultsEntry?["NSPrivacyAccessedAPITypeReasons"] as? [String] ?? []
        XCTAssertTrue(userDefaultsReasons.contains("CA92.1"), "UserDefaults must declare reason CA92.1")

        let collected = try XCTUnwrap(manifest["NSPrivacyCollectedDataTypes"] as? [[String: Any]])
        let declaredTypes = Set(collected.compactMap { $0["NSPrivacyCollectedDataType"] as? String })
        let expectedTypes: Set<String> = [
            "NSPrivacyCollectedDataTypeEmailAddress",
            "NSPrivacyCollectedDataTypeName",
            "NSPrivacyCollectedDataTypePhoneNumber",
            "NSPrivacyCollectedDataTypeUserID",
            "NSPrivacyCollectedDataTypeDeviceID",
            "NSPrivacyCollectedDataTypeCoarseLocation",
            "NSPrivacyCollectedDataTypePhotosorVideos",
            "NSPrivacyCollectedDataTypeEmailsOrTextMessages",
            "NSPrivacyCollectedDataTypeCustomerSupport",
            "NSPrivacyCollectedDataTypeOtherUserContent",
            "NSPrivacyCollectedDataTypeOtherDataTypes"
        ]
        XCTAssertEqual(declaredTypes, expectedTypes)

        for entry in collected {
            let dataType = entry["NSPrivacyCollectedDataType"] as? String ?? "<unknown>"
            XCTAssertEqual(entry["NSPrivacyCollectedDataTypeLinked"] as? Bool, true, "Expected Linked=true for \(dataType)")
            XCTAssertEqual(entry["NSPrivacyCollectedDataTypeTracking"] as? Bool, false, "Expected Tracking=false for \(dataType)")
            XCTAssertEqual(
                entry["NSPrivacyCollectedDataTypePurposes"] as? [String],
                ["NSPrivacyCollectedDataTypePurposeAppFunctionality"],
                "Expected AppFunctionality purpose for \(dataType)"
            )
        }
    }

    func testLegalPolicyUrlsMatchAppStoreListingAndAreValidHttps() throws {
        let privacyRaw = AppLinks.shared.PRIVACY_POLICY_URL
        let termsRaw = AppLinks.shared.TERMS_OF_SERVICE_URL
        XCTAssertEqual(privacyRaw, "https://skillcircle.app/privacy")
        XCTAssertEqual(termsRaw, "https://skillcircle.app/terms")

        let privacyUrl = try XCTUnwrap(URL(string: privacyRaw))
        let termsUrl = try XCTUnwrap(URL(string: termsRaw))
        XCTAssertEqual(privacyUrl.scheme?.lowercased(), "https")
        XCTAssertEqual(termsUrl.scheme?.lowercased(), "https")
        XCTAssertFalse((privacyUrl.host ?? "").isEmpty)
        XCTAssertFalse((termsUrl.host ?? "").isEmpty)
    }
}
