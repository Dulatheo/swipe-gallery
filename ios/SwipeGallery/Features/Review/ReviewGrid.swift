import SwiftUI

/// Three-column grid of marked items; in select mode each cell toggles its selection.
struct ReviewGrid: View {
    let state: ReviewUiState
    let loadImage: (String, CGSize) async -> UIImage?
    let onToggle: (String) -> Void

    private let columns = Array(repeating: GridItem(.flexible(), spacing: SGSpacing.gridGap), count: 3)

    var body: some View {
        ScrollView {
            LazyVGrid(columns: columns, spacing: SGSpacing.gridGap) {
                ForEach(state.items) { item in
                    ReviewCell(
                        item: item,
                        selecting: state.selecting,
                        selected: state.selected.contains(item.id),
                        loadImage: loadImage,
                        onTap: { onToggle(item.id) }
                    )
                }
            }
            .padding(SGSpacing.xsmall)
        }
        .padding(.horizontal, -SGSpacing.xsmall)
        .overlay {
            if state.phase == .loading { ProgressView().tint(SGColor.text) }
        }
    }
}

private struct ReviewCell: View {
    let item: MediaItem
    let selecting: Bool
    let selected: Bool
    let loadImage: (String, CGSize) async -> UIImage?
    let onTap: () -> Void

    @Environment(\.displayScale) private var displayScale
    @State private var image: UIImage?

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: SGRadius.gridCell, style: .continuous)
        Button(action: onTap) {
            Color.clear
                .aspectRatio(1, contentMode: .fit)
                .overlay {
                    if let image {
                        // Fill overflows the square; it must not take taps meant for the cell above or below.
                        Image(uiImage: image).resizable().scaledToFill().allowsHitTesting(false)
                    } else {
                        SGColor.surface
                    }
                }
                .overlay(alignment: .bottomLeading) {
                    if item.kind == .video { SmallDurationPill(seconds: item.duration).padding(SGSpacing.small) }
                }
                .overlay {
                    if selecting { SelectionMark(selected: selected) }
                }
                .clipShape(shape)
                .overlay(shape.strokeBorder(SGColor.ink, lineWidth: SGBorder.chip))
                // clipShape only clips drawing: the tap area is limited to the cell itself.
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .allowsHitTesting(selecting)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(label)
        .accessibilityAddTraits(selecting ? [.isButton] : [])
        .accessibilityAddTraits(selecting && selected ? .isSelected : [])
        .background(GeometryReader { proxy in Color.clear.task(id: proxy.size) { await load(proxy.size) } })
    }

    private var title: String {
        switch item.kind {
        case .video: L10n.A11y.gridVideo(duration: Formatters.spokenDuration(item.duration))
        case .photo: L10n.A11y.gridPhoto(date: item.createdAt.map { Formatters.dateTime($0) } ?? "")
        }
    }

    private var label: String {
        guard selecting else { return title }
        return selected ? L10n.A11y.itemSelected(title: title) : L10n.A11y.itemNotSelected(title: title)
    }

    private func load(_ size: CGSize) async {
        guard size.width > 0 else { return }
        image = await loadImage(item.id, CGSize(width: size.width * displayScale, height: size.height * displayScale))
    }
}

/// Shade plus the ring in the middle of a cell: empty, or lime with a check.
private struct SelectionMark: View {
    let selected: Bool

    var body: some View {
        ZStack {
            selected ? SGColor.selectedCardShade : SGColor.unselectedCardShade
            Circle()
                .fill(selected ? SGColor.selectedRing : SGColor.unselectedRingFill)
                .overlay(Circle().strokeBorder(selected ? SGColor.onAccent : SGColor.unselectedRingBorder, lineWidth: SGBorder.card))
                .overlay {
                    if selected {
                        SGIcon.check.image.resizable()
                            .frame(width: SGSize.icon, height: SGSize.icon)
                            .foregroundStyle(SGColor.onAccent)
                    }
                }
                .frame(width: SGSize.selectRing, height: SGSize.selectRing)
        }
        .accessibilityHidden(true)
    }
}

private struct SmallDurationPill: View {
    let seconds: TimeInterval

    var body: some View {
        HStack(spacing: SGSpacing.tiny) {
            SGIcon.play.image.resizable().frame(width: SGSpacing.smallPlus, height: SGSpacing.smallPlus)
            Text(Formatters.duration(seconds)).sgFont(SGTextStyle.small)
        }
        .foregroundStyle(SGColor.infoPanelText)
        .padding(.horizontal, SGSpacing.small)
        .frame(height: SGSize.durationPillSmall)
        .sgSurface(Capsule(), fill: SGColor.infoPanelBackground, border: SGBorder.thin, borderColor: SGColor.onAccent)
        .dynamicTypeSize(...DynamicTypeSize.large)
        .accessibilityHidden(true)
    }
}
