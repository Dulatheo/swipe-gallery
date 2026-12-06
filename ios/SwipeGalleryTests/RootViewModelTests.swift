import XCTest
@testable import SwipeGallery

@MainActor
final class RootViewModelTests: XCTestCase {
    func testNotDeterminedShowsOnboarding() {
        let vm = RootViewModel(permission: FakePermission(access: .notDetermined), navigator: FakeNavigator())
        XCTAssertEqual(vm.screen, .onboarding)
    }

    func testRequestGrantedShowsMain() async {
        let permission = FakePermission(access: .notDetermined, afterRequest: .full)
        let vm = RootViewModel(permission: permission, navigator: FakeNavigator())
        await vm.onAction(.requestAccess)
        XCTAssertEqual(vm.screen, .main)
    }

    func testRequestDeniedShowsDenied() async {
        let permission = FakePermission(access: .notDetermined, afterRequest: .denied)
        let vm = RootViewModel(permission: permission, navigator: FakeNavigator())
        await vm.onAction(.requestAccess)
        XCTAssertEqual(vm.screen, .denied)
    }

    func testLimitedShowsExplanationUntilAccepted() async {
        let vm = RootViewModel(permission: FakePermission(access: .limited), navigator: FakeNavigator())
        XCTAssertEqual(vm.screen, .limited)
        await vm.onAction(.continueWithLimited)
        XCTAssertEqual(vm.screen, .main)
    }

    func testSettingsAndPickerAreForwarded() async {
        let navigator = FakeNavigator()
        let vm = RootViewModel(permission: FakePermission(access: .denied), navigator: navigator)
        await vm.onAction(.openSettings)
        await vm.onAction(.selectMorePhotos)
        XCTAssertEqual(navigator.calls, ["settings", "picker"])
    }

    func testAccessGrantedInSettingsIsPickedUpOnReturn() async {
        let permission = FakePermission(access: .denied)
        let vm = RootViewModel(permission: permission, navigator: FakeNavigator())
        permission.access = .full
        await vm.onAction(.becameActive)
        XCTAssertEqual(vm.screen, .main)
    }
}

final class FakePermission: LibraryPermissionProviding, @unchecked Sendable {
    var access: LibraryAccess
    let afterRequest: LibraryAccess?

    init(access: LibraryAccess, afterRequest: LibraryAccess? = nil) {
        self.access = access
        self.afterRequest = afterRequest
    }

    func currentAccess() -> LibraryAccess { access }

    func requestAccess() async -> LibraryAccess {
        if let afterRequest { access = afterRequest }
        return access
    }
}

@MainActor
final class FakeNavigator: SystemNavigating {
    private(set) var calls: [String] = []
    func openAppSettings() { calls.append("settings") }
    func presentLimitedLibraryPicker() { calls.append("picker") }
}
