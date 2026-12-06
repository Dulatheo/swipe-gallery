import SwiftUI

struct RootView: View {
    @ObservedObject var viewModel: RootViewModel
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
            MainPlaceholderView()
        }
    }

    private func send(_ action: RootViewModel.Action) {
        Task { await viewModel.onAction(action) }
    }
}
