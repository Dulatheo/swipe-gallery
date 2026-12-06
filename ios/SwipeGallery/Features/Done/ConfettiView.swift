import SwiftUI

/// One burst of falling confetti (circles, squares, strips with an ink outline). Plays once.
struct ConfettiView: View {
    @State private var start = Date()
    @State private var finished = false

    private static let pieces: [ConfettiPiece] = (0..<Int(SGMotion.confettiCount)).map(ConfettiPiece.init(index:))
    private static let lastsSeconds = Double(SGMotion.confettiFallSeconds[1]) + 3

    var body: some View {
        // The timeline stops once the last piece has fallen.
        if !finished { timeline }
    }

    private var timeline: some View {
        TimelineView(.animation) { context in
            let elapsed = context.date.timeIntervalSince(start)
            Canvas { canvas, size in
                guard elapsed < Self.lastsSeconds else { return }
                for piece in Self.pieces { piece.draw(in: &canvas, size: size, elapsed: elapsed) }
            }
        }
        .allowsHitTesting(false)
        .task {
            try? await Task.sleep(nanoseconds: UInt64(Self.lastsSeconds * 1_000_000_000))
            finished = true
        }
    }
}

private struct ConfettiPiece {
    enum Shape { case circle, square, strip }

    let shape: Shape
    let size: CGFloat
    let x: CGFloat
    let color: Color
    let fall: Double
    let delay: Double

    init(index: Int) {
        let sizes = SGMotion.confettiFallSeconds
        shape = [Shape.circle, .square, .strip][index % 3]
        size = SGSpacing.medium + CGFloat((index * 7) % 9)
        x = CGFloat((index * 37 + 11) % 96) / 100
        color = SGColor.confetti[index % SGColor.confetti.count]
        fall = Double(sizes[0]) + Double(index % 5) * Double(sizes[1] - sizes[0]) / 4
        delay = Double((index * 27) % 300) / 100
    }

    func draw(in canvas: inout GraphicsContext, size canvasSize: CGSize, elapsed: Double) {
        let progress = (elapsed - delay) / fall
        guard progress > 0, progress < 1 else { return }
        let width = shape == .strip ? size + SGSpacing.smallPlus : size
        let height = shape == .strip ? SGSpacing.smallPlus : size
        let y = -SGSize.badgeIcon * 2 + (canvasSize.height + SGSize.badgeIcon * 2) * progress
        var context = canvas
        context.translateBy(x: canvasSize.width * x, y: y)
        context.rotate(by: .degrees(540 * progress))
        context.opacity = progress > 0.85 ? (1 - progress) / 0.15 : 1
        let rect = CGRect(x: -width / 2, y: -height / 2, width: width, height: height)
        let path = shape == .circle ? Path(ellipseIn: rect) : Path(roundedRect: rect, cornerRadius: SGRadius.tracker)
        context.fill(path, with: .color(color))
        context.stroke(path, with: .color(SGColor.onAccent), lineWidth: SGBorder.chip)
    }
}
