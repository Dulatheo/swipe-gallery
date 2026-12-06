import SwiftUI

struct RootView: View {
    @ObservedObject var viewModel: RootViewModel
    let makeMain: @MainActor () -> MainViewModel
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        content
            .task { await viewModel.onAction(.appeared) }
            .onChange(of: scenePhase) { phase in
                guard phase == .active else { return }
                Task { await viewModel.onAction(.becameActive) }
            }
    }

    @ViewBuilder private var content: some View {
        switch viewModel.screen {
        case .onboarding:
            OnboardingView { Task { await viewModel.onAction(.requestAccess) } }
        case .denied:
            PermissionView(kind: .denied, send: send)
        case .limited:
            PermissionView(kind: .limited, send: send)
        case .main:
            MainRoute(make: makeMain)
        }
    }

    private func send(_ action: RootViewModel.Action) {
        Task { await viewModel.onAction(action) }
    }
}

/// Owns the main view model for as long as the main screen is shown.
private struct MainRoute: View {
    @StateObject private var viewModel: MainViewModel

    init(make: @escaping @MainActor () -> MainViewModel) {
        _viewModel = StateObject(wrappedValue: make())
    }

    var body: some View { MainView(viewModel: viewModel) }
}
