import SwiftUI

/// Number with a caption on a surface card (Done and All sorted screens).
struct SGStatCard: View {
    let value: String
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: SGSpacing.tiny) {
            Text(value).sgFont(SGTextStyle.statNumber).foregroundStyle(SGColor.text).lineLimit(1).minimumScaleFactor(0.6)
            Text(label).sgFont(SGTextStyle.small).foregroundStyle(SGColor.textSecondary)
        }
        // Half the screen wide: at accessibility sizes the label broke mid-word ("освобожден-о").
        .dynamicTypeSize(...DynamicTypeSize.xxxLarge)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(.vertical, SGSpacing.gap)
        .padding(.horizontal, SGSpacing.inner)
        .sgSurface(
            RoundedRectangle(cornerRadius: SGRadius.statCard, style: .continuous),
            fill: SGColor.surface,
            border: SGBorder.chip,
            shadow: SGShadow.medium
        )
        .accessibilityElement(children: .combine)
    }
}

/// Lime circle with a check that pops in, over slowly turning rays (Done and All sorted screens).
struct SGCelebrationBadge: View {
    let animate: Bool
    @State private var scale: CGFloat = 0
    @State private var angle: Double = 0

    var body: some View {
        ZStack {
            Rays()
                .stroke(SGColor.ink, style: StrokeStyle(lineWidth: SGBorder.circleButton, lineCap: .round))
                .rotationEffect(.degrees(angle))
            SGIcon.check.image.resizable()
                .frame(width: SGSize.doneCircle / 2, height: SGSize.doneCircle / 2)
                .foregroundStyle(SGColor.onAccent)
                .frame(width: SGSize.doneCircle, height: SGSize.doneCircle)
                .sgSurface(
                    Circle(),
                    fill: SGColor.lime,
                    border: SGBorder.circleButton,
                    borderColor: SGColor.onAccent,
                    shadow: SGShadow.circle
                )
                .scaleEffect(scale)
        }
        .frame(width: SGSize.doneRays, height: SGSize.doneRays)
        .accessibilityHidden(true)
        .onAppear(perform: start)
    }

    private func start() {
        guard animate else {
            scale = 1
            return
        }
        // 0 → 1.2 → 0.94 → 1 (SGMotion.doneCheckPop), spread over donePopSeconds.
        let pop = SGMotion.doneCheckPop
        let step = Double(SGMotion.donePopSeconds) / Double(pop.count - 1)
        for (index, value) in pop.enumerated().dropFirst() {
            withAnimation(.easeOut(duration: step).delay(step * Double(index - 1))) { scale = value }
        }
        withAnimation(.linear(duration: Double(SGMotion.doneRaysRotationSeconds)).repeatForever(autoreverses: false)) {
            angle = 360
        }
    }
}

/// Eight short rays around the circle.
private struct Rays: Shape {
    func path(in rect: CGRect) -> Path {
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let outer = min(rect.width, rect.height) / 2
        let length = outer * 0.18
        var path = Path()
        for index in 0..<8 {
            let angle = Double(index) * .pi / 4
            let direction = CGPoint(x: cos(angle), y: sin(angle))
            path.move(to: CGPoint(x: center.x + direction.x * (outer - length), y: center.y + direction.y * (outer - length)))
            path.addLine(to: CGPoint(x: center.x + direction.x * outer, y: center.y + direction.y * outer))
        }
        return path
    }
}
