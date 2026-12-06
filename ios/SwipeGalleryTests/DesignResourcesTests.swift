import XCTest
@testable import SwipeGallery

final class DesignResourcesTests: XCTestCase {
    func testFontsAreRegistered() {
        XCTAssertTrue(SGFontFactory.isRegistered(.display), "Unbounded is missing from UIAppFonts")
        XCTAssertTrue(SGFontFactory.isRegistered(.body), "Rubik is missing from UIAppFonts")
    }

    func testVariableWeightIsApplied() {
        let bold = SGFontFactory.uiFont(SGTextStyle.button)
        let medium = SGFontFactory.uiFont(SGTextStyle.button.with(weight: 500))
        XCTAssertEqual(bold.familyName, "Rubik")
        XCTAssertNotEqual(bold.fontDescriptor, medium.fontDescriptor)
    }

    func testAllIconsExistInAssetCatalog() {
        for icon in SGIcon.allCases {
            XCTAssertNotNil(UIImage(named: icon.rawValue), "Missing icon \(icon.rawValue)")
        }
    }

    func testRussianAndEnglishLocalizationsShip() throws {
        let localizations = Bundle.main.localizations
        XCTAssertTrue(localizations.contains("ru"))
        XCTAssertTrue(localizations.contains("en"))
        let ruPath = try XCTUnwrap(Bundle.main.path(forResource: "ru", ofType: "lproj"))
        let ru = try XCTUnwrap(Bundle(path: ruPath))
        XCTAssertEqual(ru.localizedString(forKey: "main.delete", value: nil, table: nil), "Удалить")
    }

    func testFormatStringsFillPlaceholders() {
        let text = L10n.Main.progress(done: "2", total: "9")
        XCTAssertTrue(text.contains("2") && text.contains("9"))
        XCTAssertFalse(text.contains("%"))
    }
}
