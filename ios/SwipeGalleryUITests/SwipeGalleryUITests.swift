import XCTest

/// End-to-end flows on the generated demo library (see `DemoEnvironment`), in English.
@MainActor
final class SwipeGalleryUITests: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() {
        continueAfterFailure = false
    }

    private func launch(_ arguments: [String] = []) {
        app.launchArguments = ["-demo", "-AppleLanguages", "(en)", "-AppleLocale", "en_US"] + arguments
        app.launch()
    }

    private func element(_ identifier: String) -> XCUIElement {
        app.descendants(matching: .any)[identifier].firstMatch
    }

    /// CI simulators launch the app cold and slowly; 5 s was not always enough there.
    private static let timeout: TimeInterval = 15

    private var card: XCUIElement { element("card") }
    private var confirm: XCUIElement { element("confirmButton") }

    private func waitForProgress(_ text: String, file: StaticString = #filePath, line: UInt = #line) {
        let progress = element("progress")
        let predicate = NSPredicate(format: "label == %@", text)
        let found = XCTNSPredicateExpectation(predicate: predicate, object: progress)
        XCTAssertEqual(XCTWaiter.wait(for: [found], timeout: Self.timeout), .completed, "progress is “\(progress.label)”", file: file, line: line)
    }

    private func waitFor(_ element: XCUIElement, file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertTrue(element.waitForExistence(timeout: Self.timeout), "\(element) did not appear", file: file, line: line)
    }

    // MARK: - Sorting

    func testSwipesDecideAndUndoButtonUndoes() {
        launch(["-demoCount", "10"])
        waitFor(card)
        waitForProgress("Sorted 0 of 10")

        card.swipeRight()
        waitForProgress("Sorted 1 of 10")
        card.swipeLeft()
        waitForProgress("Sorted 2 of 10")
        XCTAssertEqual(confirm.label, "Review and delete marked items: 1")

        app.buttons["undoButton"].tap()
        waitForProgress("Sorted 1 of 10")
        XCTAssertEqual(confirm.label, "Review marked items and delete")
    }

    func testButtonsDecide() {
        launch(["-demoCount", "10"])
        waitFor(card)
        app.buttons["deleteButton"].tap()
        app.buttons["deleteButton"].tap()
        app.buttons["keepButton"].tap()
        waitForProgress("Sorted 3 of 10")
        XCTAssertEqual(confirm.label, "Review and delete marked items: 2")
    }

    func testLastCardShowsAllSorted() {
        launch(["-demoCount", "2"])
        waitFor(card)
        app.buttons["keepButton"].tap()
        app.buttons["keepButton"].tap()
        waitFor(app.staticTexts["All sorted!"])
        XCTAssertFalse(card.exists)
    }

    // MARK: - Review sheet

    func testDeleteAllShowsDoneAndRemovesItems() {
        launch(["-demoPending", "3"])
        waitForProgress("Sorted 3 of 24")
        confirm.tap()
        let delete = app.buttons["reviewDelete"]
        waitFor(delete)
        XCTAssertEqual(delete.label, "Delete all")
        delete.tap()

        waitFor(app.staticTexts["Done!"])
        app.buttons["Keep sorting"].tap()
        waitForProgress("Sorted 0 of 21")
    }

    func testKeepAllAsksAndReturnsItemsToSorting() {
        launch(["-demoPending", "2"])
        waitForProgress("Sorted 2 of 24")
        confirm.tap()
        let keep = app.buttons["reviewKeep"]
        waitFor(keep)
        XCTAssertEqual(keep.label, "Keep")
        keep.tap()
        waitFor(app.buttons["Yes, keep all"])
        app.buttons["Yes, keep all"].tap()

        waitForProgress("Sorted 0 of 24")
        XCTAssertEqual(confirm.label, "Review marked items and delete")
    }

    func testDeleteSelectedOnly() {
        launch(["-demoPending", "3"])
        waitForProgress("Sorted 3 of 24")
        confirm.tap()
        waitFor(app.buttons["Select"])
        app.buttons["Select"].tap()
        let firstItem = app.descendants(matching: .any).matching(NSPredicate(format: "label ENDSWITH ', not selected'")).firstMatch
        waitFor(firstItem)
        firstItem.tap()
        let delete = app.buttons["reviewDelete"]
        XCTAssertEqual(delete.label, "Delete (1)")
        delete.tap()

        waitFor(app.staticTexts["Done!"])
        app.buttons["Keep sorting"].tap()
        waitForProgress("Sorted 2 of 23")
    }

    // MARK: - Albums

    func testAlbumMenuSwitchesAlbumsAndShowsEmptyAlbum() {
        launch(["-demoAlbums"])
        waitFor(card)
        app.buttons["albumButton"].tap()
        waitFor(app.buttons["Trips"])
        app.buttons["Trips"].tap()
        waitForProgress("Sorted 0 of 6")

        app.buttons["albumButton"].tap()
        waitFor(app.buttons["Empty"])
        app.buttons["Empty"].tap()
        waitFor(app.staticTexts["Nothing here"])

        app.buttons["Another album"].tap()
        waitFor(app.buttons["All photos"])
        app.buttons["All photos"].tap()
        waitForProgress("Sorted 0 of 24")
    }

    // MARK: - Access

    func testOnboardingAsksForAccess() {
        launch(["-demoAccess", "notDetermined"])
        waitFor(app.staticTexts["Sort your gallery with swipes"])
        app.buttons["Allow photo access"].tap()
        waitFor(card)
    }

    func testDeniedAccessExplainsAndOffersSettings() {
        launch(["-demoAccess", "denied"])
        waitFor(app.staticTexts["No access to photos"])
        XCTAssertTrue(app.buttons["Open Settings"].exists)
    }
}
