import SwiftUI

@main
struct SwipeGalleryApp: App {
    @StateObject private var root: RootViewModel
    private let container: AppContainer

    init() {
        #if DEBUG
        let container = DemoEnvironment.fromLaunchArguments()?.makeContainer() ?? AppContainer()
        #else
        let container = AppContainer()
        #endif
        self.container = container
        _root = StateObject(wrappedValue: container.makeRootViewModel())
    }

    var body: some Scene {
        WindowGroup {
            RootView(viewModel: root, makeMain: container.makeMainViewModel, makeReview: container.makeReviewViewModel)
            #if DEBUG
                .preferredColorScheme(DemoEnvironment.colorScheme())
            #endif
        }
    }
}
