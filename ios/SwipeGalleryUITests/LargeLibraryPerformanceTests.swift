import XCTest

/// 50 000 generated items: launch to the first card, then a series of swipes.
/// Skipped unless `SG_PERF=1` (pass `TEST_RUNNER_SG_PERF=1` to xcodebuild); results are in the test report.
@MainActor
final class LargeLibraryPerformanceTests: XCTestCase {
    static let itemCount = 50_000
    static let swipes = 40

    override func setUpWithError() throws {
        try XCTSkipUnless(ProcessInfo.processInfo.environment["SG_PERF"] == "1", "performance runs on demand")
    }

    private func makeApp(count: Int = itemCount, pending: Int) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = [
            "-demo", "-demoCount", "\(count)", "-demoPending", "\(pending)",
            "-AppleLanguages", "(en)", "-AppleLocale", "en_US"
        ]
        return app
    }

    /// Half of the library already decided: the decided count is read before the first card.
    func testLaunchToFirstCard() {
        measureLaunch(count: Self.itemCount)
    }

    /// The same with 24 items: the difference is what 50 000 items cost.
    func testLaunchToFirstCardSmallLibrary() {
        measureLaunch(count: 24)
    }

    private func measureLaunch(count: Int) {
        let options = XCTMeasureOptions()
        options.iterationCount = 3
        measure(metrics: [XCTClockMetric()], options: options) {
            let app = makeApp(count: count, pending: count / 2)
            app.launch()
            XCTAssertTrue(app.descendants(matching: .any)["card"].firstMatch.waitForExistence(timeout: 20))
            app.terminate()
        }
    }

    func testSwipeSeries() {
        let app = makeApp(pending: 0)
        app.launch()
        let card = app.descendants(matching: .any)["card"].firstMatch
        XCTAssertTrue(card.waitForExistence(timeout: 20))
        let options = XCTMeasureOptions()
        options.iterationCount = 1
        var metrics: [XCTMetric] = [XCTClockMetric(), XCTMemoryMetric(application: app)]
        if #available(iOS 26, *) { metrics.append(XCTHitchMetric(application: app)) }
        measure(metrics: metrics, options: options) {
            for index in 0..<Self.swipes {
                if index.isMultiple(of: 2) { card.swipeLeft() } else { card.swipeRight() }
            }
        }
        // measure() runs the block more than once (a warm-up run first); every swipe must have landed.
        let progress = app.descendants(matching: .any)["progress"].firstMatch.label
        let decided = Int(progress.components(separatedBy: " ")[1]) ?? 0
        XCTAssertTrue(progress.hasSuffix("of 50,000"), progress)
        XCTAssertTrue(decided > 0 && decided.isMultiple(of: Self.swipes), progress)
    }
}
