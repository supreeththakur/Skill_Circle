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

    func testAuthLinkBridgeBuffersAndConsumesPendingUrl() {
        AppleAuthLinkBridge.shared.onDeepLinkCallback = nil
        let sample = "skillcircle://auth/callback?type=recovery&access_token=abc"
        AppleAuthLinkBridge.shared.handleOpenUrlFromSwift(rawUrl: sample)
        XCTAssertEqual(AppleAuthLinkBridge.shared.consumePending(), sample)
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
