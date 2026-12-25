import XCTest
@testable import SkillCircle
import ComposeApp

final class SkillCircleTests: XCTestCase {
    func testChromeBridgeInitialState() {
        let state = AppleChromeBridge.shared.lastState
        XCTAssertNotNil(state)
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
        SkillCircleKeychain.save(key: key, value: "sample-token-value")
        XCTAssertEqual(SkillCircleKeychain.load(key: key), "sample-token-value")
        SkillCircleKeychain.delete(key: key)
        XCTAssertNil(SkillCircleKeychain.load(key: key))
    }
}
