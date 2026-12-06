import SwiftUI

@main
struct SwipeGalleryApp: App {
    @StateObject private var root: RootViewModel

    init() {
        let container = AppContainer()
        _root = StateObject(wrappedValue: container.makeRootViewModel())
    }

    var body: some Scene {
        WindowGroup {
            RootView(viewModel: root)
        }
    }
}
