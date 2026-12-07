import SwiftUI

/// Owns the review view model for as long as the sheet is shown.
struct ReviewRoute: View {
    @StateObject private var viewModel: ReviewViewModel

    init(make: @escaping @MainActor () -> ReviewViewModel) {
        _viewModel = StateObject(wrappedValue: make())
    }

    var body: some View { ReviewSheetView(viewModel: viewModel) }
}

/// "To delete" sheet: grid of marked items, select mode, keep / delete and the keep-all alert.
struct ReviewSheetView: View {
    @ObservedObject var viewModel: ReviewViewModel
    @State private var dragOffset: CGFloat = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var state: ReviewUiState { viewModel.state }

    var body: some View {
        ZStack(alignment: .bottom) {
            panel
                .offset(y: max(0, dragOffset))
                .accessibilityElement(children: .contain)
                .accessibilityLabel(L10n.A11y.sheetLabel)
                .accessibilityAddTraits(.isModal)
                .accessibilityAction(.escape) { send(.close) }
            if state.showKeepAlert {
                KeepAllAlert(
                    count: state.items.count,
                    onConfirm: { send(.confirmKeepAll) },
                    onCancel: { send(.cancelKeepAll) }
                )
                .transition(.opacity)
            }
        }
        .animation(reduceMotion ? nil : .easeOut(duration: 0.2), value: state.showKeepAlert)
        .task { await viewModel.onAction(.appeared) }
        .alert(L10n.Review.deleteFailed, isPresented: Binding(get: { state.showError }, set: { if !$0 { send(.dismissError) } })) {
            Button(L10n.KeepAlert.cancel, role: .cancel) {}
        }
    }

    private var panel: some View {
        VStack(spacing: SGSpacing.sheetGap) {
            VStack(spacing: SGSpacing.small) {
                Capsule()
                    .fill(SGColor.sheetGrabber)
                    .frame(width: SGSize.grabberWidth, height: SGSize.grabberHeight)
                    .accessibilityHidden(true)
                ReviewHeader(
                    state: state,
                    onToggleSelecting: { send(.toggleSelecting) },
                    onClose: { send(.close) }
                )
            }
            .contentShape(Rectangle())
            .gesture(dismissDrag)
            ReviewGrid(state: state, loadImage: viewModel.image(for:targetSize:)) { send(.toggle($0)) }
            ReviewFooter(
                state: state,
                onDelete: { send(.deleteTapped) },
                onKeep: { send(.keepTapped) }
            )
        }
        .padding(.top, SGSpacing.medium)
        .padding(.horizontal, SGSpacing.screenSide)
        .padding(.bottom, SGSpacing.screenBottom)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(
            // The bottom edge sits below the screen so only the top and sides show the border.
            SGTopRoundedRectangle(radius: SGRadius.sheetTop)
                .fill(SGColor.background)
                .overlay(SGTopRoundedRectangle(radius: SGRadius.sheetTop).strokeBorder(SGColor.ink, lineWidth: SGBorder.card))
                .padding(.bottom, -SGSize.sheetTopInset)
                .ignoresSafeArea(edges: .bottom)
        )
        .padding(.top, SGSpacing.small)
    }

    /// Pull the header down to close.
    private var dismissDrag: some Gesture {
        DragGesture()
            .onChanged { dragOffset = $0.translation.height }
            .onEnded { value in
                let distance = value.translation.height
                let flung = value.predictedEndTranslation.height > SGMotion.swipeVelocityThreshold / 4
                // While the system deletion dialog is up the sheet stays: its result must be shown.
                if distance > SGSize.sheetTopInset * 3 || flung, state.phase != .working {
                    send(.close)
                } else {
                    withAnimation(reduceMotion ? nil : .spring(response: 0.3, dampingFraction: 0.8)) { dragOffset = 0 }
                }
            }
    }

    private func send(_ action: ReviewViewModel.Action) {
        Task { await viewModel.onAction(action) }
    }
}

/// Grabber row: title with counter, summary, Select / Cancel and ✕.
private struct ReviewHeader: View {
    let state: ReviewUiState
    let onToggleSelecting: () -> Void
    let onClose: () -> Void

    var body: some View {
        HStack(alignment: .top, spacing: SGSpacing.gap) {
            VStack(alignment: .leading, spacing: SGSpacing.xsmall) {
                HStack(spacing: SGSpacing.medium) {
                    Text(L10n.Review.title)
                        .sgFont(SGTextStyle.sheetTitle)
                        .foregroundStyle(SGColor.text)
                        // One line: "К удалению" next to «Выбрать» and ✕ shrinks instead of breaking mid-word.
                        .lineLimit(1)
                        .minimumScaleFactor(0.6)
                        .accessibilityAddTraits(.isHeader)
                    if !state.selecting, !state.items.isEmpty {
                        Text(Formatters.count(state.items.count))
                            .sgFont(SGTextStyle.pill)
                            .foregroundStyle(SGColor.onAccent)
                            .padding(.horizontal, SGSpacing.medium)
                            .frame(minHeight: SGSize.countPill)
                            .sgSurface(Capsule(), fill: SGColor.delete, border: SGBorder.chip, borderColor: SGColor.onAccent)
                    }
                }
                if !state.selecting, !state.items.isEmpty {
                    Text(summary)
                        .sgFont(SGTextStyle.caption)
                        .foregroundStyle(SGColor.textSecondary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .avoidingWindowControls()
            Button(action: onToggleSelecting) {
                Text(state.selecting ? L10n.Review.cancelSelect : L10n.Review.select)
                    .sgFont(SGTextStyle.button)
                    .lineLimit(1)
                    .foregroundStyle(state.selecting ? SGColor.onAccent : SGColor.text)
                    .padding(.horizontal, SGSpacing.inner)
                    .frame(minHeight: SGSize.chipHeight)
                    .sgSurface(
                        Capsule(),
                        fill: state.selecting ? SGColor.lime : SGColor.surface,
                        border: SGBorder.chip,
                        borderColor: state.selecting ? SGColor.onAccent : SGColor.ink
                    )
            }
            .buttonStyle(.plain)
            .disabled(state.phase != .ready)
            .accessibilityAddTraits(state.selecting ? .isSelected : [])
            SGIconButton(icon: .close, accessibilityLabel: L10n.A11y.close, action: onClose)
                .disabled(state.phase == .working)
        }
        .dynamicTypeSize(...DynamicTypeSize.xxLarge)
    }

    private var summary: String {
        let size = state.totalBytes.map { Formatters.size($0) } ?? "…"
        switch (state.photoCount, state.videoCount) {
        case (_, 0): return L10n.Review.summarySingle(items: L10n.Count.photos(state.photoCount), size: size)
        case (0, _): return L10n.Review.summarySingle(items: L10n.Count.videos(state.videoCount), size: size)
        default:
            return L10n.Review.summary(
                photos: L10n.Count.photos(state.photoCount),
                videos: L10n.Count.videos(state.videoCount),
                size: size
            )
        }
    }
}

/// Delete / Keep and the hint under them.
private struct ReviewFooter: View {
    let state: ReviewUiState
    let onDelete: () -> Void
    let onKeep: () -> Void

    var body: some View {
        VStack(spacing: SGSpacing.medium) {
            HStack(spacing: SGSpacing.gap) {
                SGButton(title: deleteTitle, kind: .delete, icon: .trash, action: onDelete)
                    .accessibilityIdentifier("reviewDelete")
                SGButton(title: keepTitle, kind: .keep, icon: .undo, action: onKeep)
                    .accessibilityIdentifier("reviewKeep")
            }
            .disabled(!state.actionsEnabled)
            .padding(.trailing, SGShadow.medium.x)
            Text(state.selecting ? L10n.Review.footerSelecting : L10n.Review.footerDefault)
                .sgFont(SGTextStyle.small)
                .foregroundStyle(SGColor.textSecondary)
                .multilineTextAlignment(.center)
        }
        .overlay {
            if state.phase == .working { ProgressView().tint(SGColor.text) }
        }
        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
    }

    private var deleteTitle: String {
        state.selecting ? L10n.Review.deleteSelected(n: Formatters.count(state.selected.count)) : L10n.Review.deleteAll
    }

    private var keepTitle: String {
        state.selecting ? L10n.Review.keepSelected(n: Formatters.count(state.selected.count)) : L10n.Review.keepAll
    }
}

/// Dimmed backdrop behind the sheet with the edge of the main screen peeking out above it.
struct ReviewBackdrop: View {
    var body: some View {
        GeometryReader { proxy in
            let peekTop = max(0, proxy.safeAreaInsets.top - SGSize.sheetTopInset + SGSpacing.sheetGap)
            ZStack(alignment: .top) {
                SGColor.sheetBackdrop
                SGTopRoundedRectangle(radius: SGRadius.mediaCard)
                    .fill(SGColor.background)
                    .overlay(SGTopRoundedRectangle(radius: SGRadius.mediaCard).strokeBorder(SGColor.ink, lineWidth: SGBorder.card))
                    .frame(height: SGSize.sheetTopInset * 2)
                    .opacity(0.6)
                    .padding(.horizontal, SGSpacing.screenSide)
                    .padding(.top, peekTop)
            }
            .ignoresSafeArea()
        }
        .accessibilityHidden(true)
    }
}
