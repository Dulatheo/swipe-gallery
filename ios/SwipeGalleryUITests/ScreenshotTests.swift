import XCTest

/// Captures every screen in light and dark, Russian and English, and with large text.
/// Skipped unless `SG_SCREENSHOTS=1` (pass `TEST_RUNNER_SG_SCREENSHOTS=1` to xcodebuild).
/// Export: `xcrun xcresulttool export attachments --path <result>.xcresult --output-path <dir>`.
@MainActor
final class ScreenshotTests: XCTestCase {
    private struct Variant {
        let name: String
        let language: String
        let dark: Bool
        var largeText = false
    }

    private let variants = [
        Variant(name: "ru-light", language: "ru", dark: false),
        Variant(name: "ru-dark", language: "ru", dark: true),
        Variant(name: "en-light", language: "en", dark: false),
        Variant(name: "en-dark", language: "en", dark: true),
        Variant(name: "ru-largeText", language: "ru", dark: false, largeText: true)
    ]

    override func setUpWithError() throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["SG_SCREENSHOTS"] == "1", "screenshots run on demand")
        continueAfterFailure = true
    }

    func testScreens() {
        for variant in variants {
            captureMain(variant)
            captureReview(variant)
            captureEndStates(variant)
            captureAccess(variant)
        }
    }

    private func launch(_ variant: Variant, _ arguments: [String]) -> XCUIApplication {
        let app = XCUIApplication()
        let locale = variant.language == "ru" ? "ru_RU" : "en_US"
        app.launchArguments = ["-demo", "-AppleLanguages", "(\(variant.language))", "-AppleLocale", locale,
                               "-demoAppearance", variant.dark ? "dark" : "light"] + arguments
        if variant.largeText {
            app.launchArguments += ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityL"]
        }
        app.launch()
        return app
    }

    private func snap(_ app: XCUIApplication, _ variant: Variant, _ screen: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = "\(screen)_\(variant.name)"
        attachment.lifetime = .keepAlways
        add(attachment)
    }

    private func element(_ app: XCUIApplication, _ identifier: String) -> XCUIElement {
        app.descendants(matching: .any)[identifier].firstMatch
    }

    private func settle() { Thread.sleep(forTimeInterval: 1.2) }

    private func captureMain(_ variant: Variant) {
        let app = launch(variant, ["-demoPending", "3", "-demoAlbums", "-demoHint"])
        _ = element(app, "card").waitForExistence(timeout: 5)
        Thread.sleep(forTimeInterval: 1.6) // the hint during its first "keep" swing
        snap(app, variant, "01-hint")
        app.buttons["keepButton"].tap() // the touch stops the hint
        settle()
        snap(app, variant, "02-main")
        element(app, "albumButton").tap()
        settle()
        snap(app, variant, "03-albums")
        app.terminate()

        let video = launch(variant, ["-demoCount", "10"])
        _ = element(video, "card").waitForExistence(timeout: 5)
        for _ in 0..<4 { video.buttons["keepButton"].tap() }
        settle()
        snap(video, variant, "04-video")
        video.terminate()
    }

    private func captureReview(_ variant: Variant) {
        let app = launch(variant, ["-demoPending", "7"])
        element(app, "confirmButton").tap()
        settle()
        snap(app, variant, "05-review")
        element(app, "reviewKeep").tap()
        settle()
        snap(app, variant, "06-keepAlert")
        app.terminate()

        let select = launch(variant, ["-demoPending", "7"])
        element(select, "confirmButton").tap()
        settle()
        let toggle = select.buttons.matching(NSPredicate(format: "label IN %@", ["Select", "Выбрать"])).firstMatch
        toggle.tap()
        let cell = select.descendants(matching: .any)
            .matching(NSPredicate(format: "label ENDSWITH %@ OR label ENDSWITH %@", ", not selected", ", не выбрано")).firstMatch
        if cell.waitForExistence(timeout: 2) { cell.tap() }
        settle()
        snap(select, variant, "07-select")
        element(select, "reviewDelete").tap()
        Thread.sleep(forTimeInterval: 2)
        snap(select, variant, "08-done")
        select.terminate()
    }

    private func captureEndStates(_ variant: Variant) {
        let app = launch(variant, ["-demoCount", "2", "-demoPending", "1", "-demoAlbums"])
        _ = element(app, "card").waitForExistence(timeout: 5)
        app.buttons["keepButton"].tap()
        settle()
        snap(app, variant, "09-allSorted")
        app.terminate()

        let empty = launch(variant, ["-demoAlbums"])
        element(empty, "albumButton").tap()
        settle()
        empty.buttons.matching(NSPredicate(format: "label == 'Empty'")).firstMatch.tap()
        settle()
        snap(empty, variant, "10-emptyAlbum")
        empty.terminate()
    }

    private func captureAccess(_ variant: Variant) {
        for (index, access) in ["notDetermined", "denied", "limited"].enumerated() {
            let app = launch(variant, ["-demoAccess", access])
            settle()
            snap(app, variant, "1\(index + 1)-\(access)")
            app.terminate()
        }
    }
}
