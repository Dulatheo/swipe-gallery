import SwiftUI

/// The top card: follows the finger, tilts, shows the keep / delete layer and stamp,
/// and flies out past the threshold. Also driven by the bottom buttons via `command`.
struct SwipeableCard<Content: View>: View {
    @Binding var command: SwipeDirection?
    /// 0…1 drag progress towards the threshold, for the card underneath.
    @Binding var progress: CGFloat
    let onSwiped: (SwipeDirection) -> Void
    /// Set when the card was brought back by undo: it slides in from that side.
    let enterFrom: SwipeDirection?
    /// While the first-launch hint plays, it moves the card instead of the finger.
    var hint: HintFrame?
    @ViewBuilder let content: Content

    @State private var offset: CGFloat = 0
    /// Extra offset in card widths while the card slides back in after an undo.
    @State private var enterFraction: CGFloat
    @State private var flying = false
    /// Past the threshold: releasing now commits. Drives the threshold haptic.
    @State private var armed = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(
        command: Binding<SwipeDirection?>,
        progress: Binding<CGFloat>,
        onSwiped: @escaping (SwipeDirection) -> Void,
        enterFrom: SwipeDirection? = nil,
        hint: HintFrame? = nil,
        @ViewBuilder content: () -> Content
    ) {
        _command = command
        _progress = progress
        self.onSwiped = onSwiped
        self.enterFrom = enterFrom
        self.hint = hint
        self.content = content()
        _enterFraction = State(initialValue: enterFrom.map { $0 == .right ? Self.flyOutDistance : -Self.flyOutDistance } ?? 0)
    }

    private static var flyOutDistance: CGFloat { 1.5 }

    var body: some View {
        GeometryReader { proxy in
            let width = proxy.size.width
            content
                .overlay { feedback(width: width) }
                .sgCardFrame()
                .rotationEffect(rotation(width: width), anchor: UnitPoint(x: 0.5, y: 1.1))
                .offset(x: hint?.cardOffset ?? position(width: width))
                .gesture(drag(width: width))
                .onAppear(perform: slideIn)
                .onChange(of: command) { direction in
                    guard let direction else { return }
                    command = nil
                    guard !flying else { return }
                    finish(direction, width: width)
                }
        }
    }

    /// Where the card is: the finger's offset plus what is left of the undo slide-in.
    private func position(width: CGFloat) -> CGFloat { offset + enterFraction * width }

    private func slideIn() {
        guard enterFraction != 0 else { return }
        guard !reduceMotion else {
            enterFraction = 0
            return
        }
        withAnimation(.spring(response: 0.4, dampingFraction: 0.82)) { enterFraction = 0 }
    }

    private func feedback(width: CGFloat) -> SwipeFeedback {
        if let hint { return SwipeFeedback(keep: hint.keepAmount, delete: hint.deleteAmount) }
        guard width > 0 else { return SwipeFeedback(keep: 0, delete: 0) }
        let x = position(width: width)
        let amount = min(1, Double(abs(x) / (width * SGMotion.swipeThresholdFraction)))
        return SwipeFeedback(keep: x > 0 ? amount : 0, delete: x < 0 ? amount : 0)
    }

    private func rotation(width: CGFloat) -> Angle {
        if let hint { return .degrees(hint.cardRotation) }
        guard width > 0, !reduceMotion else { return .zero }
        return .degrees(Double(position(width: width) / width) * SGMotion.swipeMaxRotationDegrees)
    }

    private func drag(width: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: SGSpacing.medium)
            .onChanged { value in
                guard !flying else { return }
                if offset == 0 { SGHaptics.prepare() }
                offset = value.translation.width
                progress = min(1, abs(offset) / max(1, width * SGMotion.swipeThresholdFraction))
                let pastThreshold = abs(offset) > width * SGMotion.swipeThresholdFraction
                if pastThreshold != armed {
                    armed = pastThreshold
                    SGHaptics.thresholdCrossed()
                }
            }
            .onEnded { value in
                guard !flying else { return }
                let threshold = width * SGMotion.swipeThresholdFraction
                let velocity = value.predictedEndTranslation.width - value.translation.width
                if abs(offset) > threshold || abs(velocity) > SGMotion.swipeVelocityThreshold / 4 {
                    finish(offset + velocity >= 0 ? .right : .left, width: width)
                } else {
                    armed = false
                    withAnimation(reduceMotion ? nil : .spring(response: 0.3, dampingFraction: 0.7)) {
                        offset = 0
                        progress = 0
                    }
                }
            }
    }

    private func finish(_ direction: SwipeDirection, width: CGFloat) {
        flying = true
        SGHaptics.committed(delete: direction == .left)
        guard !reduceMotion else {
            onSwiped(direction)
            return
        }
        let target = (direction == .right ? Self.flyOutDistance : -Self.flyOutDistance) * max(width, 1)
        withAnimation(.easeIn(duration: 0.22)) {
            offset = target
            progress = 1
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.22) {
            onSwiped(direction)
        }
    }
}

/// Colored layer and stamp shown while dragging; `keep` and `delete` are 0…1.
private struct SwipeFeedback: View {
    let keep: Double
    let delete: Double

    var body: some View {
        ZStack {
            if keep > 0 {
                layer(SGColor.swipeKeepOverlay, L10n.Swipe.stampKeep, SGColor.swipeKeepStamp, angle: -10, alignment: .topLeading)
                    .opacity(keep)
            }
            if delete > 0 {
                layer(SGColor.swipeDeleteOverlay, L10n.Swipe.stampDelete, SGColor.swipeDeleteStamp, angle: 10, alignment: .topTrailing)
                    .opacity(delete)
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private func layer(_ overlay: Color, _ stamp: String, _ fill: Color, angle: Double, alignment: Alignment) -> some View {
        ZStack {
            overlay
            SwipeStamp(text: stamp, fill: fill, angle: angle)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: alignment)
        }
    }
}

struct SwipeStamp: View {
    let text: String
    let fill: Color
    let angle: Double

    var body: some View {
        Text(text)
            .sgFont(SGTextStyle.stamp)
            .foregroundStyle(SGColor.onAccent)
            .lineLimit(1)
            .minimumScaleFactor(0.6)
            .padding(.vertical, SGSpacing.small)
            .padding(.horizontal, SGSpacing.inner)
            .sgSurface(
                RoundedRectangle(cornerRadius: SGRadius.stamp, style: .continuous),
                fill: fill,
                border: SGBorder.card,
                borderColor: SGColor.onAccent
            )
            .rotationEffect(.degrees(angle))
            .padding(.vertical, SGSpacing.stampInset)
            .padding(.horizontal, SGSpacing.screenSide)
            .dynamicTypeSize(...DynamicTypeSize.xLarge)
    }
}

extension View {
    /// Media card frame: clipped corners, ink border and the large hard shadow.
    func sgCardFrame() -> some View {
        let shape = RoundedRectangle(cornerRadius: SGRadius.mediaCard, style: .continuous)
        return clipShape(shape)
            .overlay(shape.strokeBorder(SGColor.ink, lineWidth: SGBorder.card))
            .background(shape.fill(SGColor.ink).offset(x: SGShadow.large.x, y: SGShadow.large.y))
    }
}
