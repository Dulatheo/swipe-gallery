import XCTest
@testable import SwipeGallery

final class FormattersTests: XCTestCase {
    private let ru = Locale(identifier: "ru_RU")
    private let en = Locale(identifier: "en_US")

    func testSizes() {
        XCTAssertEqual(Formatters.size(0, locale: ru, megabytes: "МБ", gigabytes: "ГБ"), "0\u{00A0}МБ")
        XCTAssertEqual(Formatters.size(3_200_000, locale: ru, megabytes: "МБ", gigabytes: "ГБ"), "3,2\u{00A0}МБ")
        XCTAssertEqual(Formatters.size(186_000_000, locale: ru, megabytes: "МБ", gigabytes: "ГБ"), "186\u{00A0}МБ")
        XCTAssertEqual(Formatters.size(2_400_000_000, locale: ru, megabytes: "МБ", gigabytes: "ГБ"), "2,4\u{00A0}ГБ")
        XCTAssertEqual(Formatters.size(2_400_000_000, locale: en, megabytes: "MB", gigabytes: "GB"), "2.4\u{00A0}GB")
    }

    func testCountUsesGrouping() {
        XCTAssertEqual(Formatters.count(2652, locale: en), "2,652")
        XCTAssertEqual(Formatters.count(2652, locale: ru).filter(\.isNumber), "2652")
    }

    func testDuration() {
        XCTAssertEqual(Formatters.duration(24), "0:24")
        XCTAssertEqual(Formatters.duration(72.4), "1:12")
    }
}
