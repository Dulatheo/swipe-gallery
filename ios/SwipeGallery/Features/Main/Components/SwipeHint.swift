import SwiftUI

/// One moment of the first-launch hint: the card swings right (keep), then left (delete),
/// a finger shows the gesture, then the confirm button pulses twice with a glow ring.
/// Values follow the keyframes of the design (`E-Swipe.dc.html`, one 7 s loop).
struct HintFrame: Equatable {
    var cardOffset: CGFloat = 0
    var cardRotation: Double = 0
    var behindScale: CGFloat = SGMotion.nextCardScaleIdle
    var keepAmount: Double = 0
    var deleteAmount: Double = 0
    var fingerOffset: CGFloat = 0
    var fingerScale: CGFloat = 1
    var fingerOpacity: Double = 0
    var buttonScale: CGFloat = 1
    var glowScale: CGFloat = 1
    var glowOpacity: Double = 0

    static let loops = 2
    static var totalSeconds: Double { Double(SGMotion.hintLoopSeconds) * Double(loops) }

    /// `elapsed` seconds since the hint started.
    static func at(_ elapsed: Double) -> HintFrame {
        let loop = Double(SGMotion.hintLoopSeconds)
        let phase = elapsed.truncatingRemainder(dividingBy: loop) / loop
        let swing = Double(SGMotion.hintSwipeOffset)
        let tilt = Double(SGMotion.hintSwipeRotationDegrees)
        let finger = Double(SGMotion.hintFingerTravel)
        let pulse = Double(SGMotion.confirmPulseScale)
        let glow = Double(SGMotion.ringGlowMaxScale)
        let idle = Double(SGMotion.nextCardScaleIdle)
        let swiping = Double(SGMotion.nextCardScaleSwiping)

        let card: [Stop] = [(0, 0), (0.08, 0), (0.20, 1), (0.24, 1), (0.34, 0), (0.44, -1), (0.48, -1), (0.58, 0), (1, 0)]
        let cardSwing = track(card, phase)
        return HintFrame(
            cardOffset: CGFloat(cardSwing * swing),
            cardRotation: cardSwing * tilt,
            behindScale: CGFloat(idle + (swiping - idle) * abs(cardSwing)),
            keepAmount: track([(0, 0), (0.08, 0), (0.20, 1), (0.24, 1), (0.34, 0), (1, 0)], phase),
            deleteAmount: track([(0, 0), (0.34, 0), (0.44, 1), (0.48, 1), (0.58, 0), (1, 0)], phase),
            fingerOffset: CGFloat(track(
                [(0, 0), (0.06, 0), (0.20, finger), (0.26, finger), (0.30, 0), (0.34, 0), (0.46, -finger), (1, -finger)],
                phase
            )),
            fingerScale: CGFloat(track([(0, 1.25), (0.06, 1), (0.26, 1), (0.30, 1.25), (0.34, 1), (1, 1)], phase)),
            fingerOpacity: track([(0, 0), (0.06, 1), (0.20, 1), (0.26, 0), (0.30, 0), (0.34, 1), (0.46, 1), (0.52, 0), (1, 0)], phase),
            buttonScale: CGFloat(track([(0, 1), (0.60, 1), (0.66, pulse), (0.72, 1.06), (0.78, pulse), (0.86, 1), (1, 1)], phase)),
            glowScale: CGFloat(track([(0, 1), (0.63, 1), (0.72, glow), (0.72, 1), (0.74, 1), (0.84, glow), (0.84, 1), (1, 1)], phase)),
            glowOpacity: track([(0, 0), (0.60, 0), (0.63, 1), (0.72, 0), (0.74, 1), (0.84, 0), (1, 0)], phase)
        )
    }

    private typealias Stop = (at: Double, value: Double)

    /// Eased (ease-in-out) interpolation between keyframe stops, like CSS keyframes.
    private static func track(_ stops: [Stop], _ phase: Double) -> Double {
        guard let next = stops.firstIndex(where: { $0.at > phase }), next > 0 else { return stops.last?.value ?? 0 }
        let start = stops[next - 1]
        let end = stops[next]
        let x = (phase - start.at) / (end.at - start.at)
        let eased = x * x * (3 - 2 * x)
        return start.value + (end.value - start.value) * eased
    }
}

/// The translucent "finger" circle of the hint. Its soft shadow is the one allowed exception
/// to hard shadows (as in the design).
struct HintFinger: View {
    let frame: HintFrame

    var body: some View {
        Circle()
            .fill(SGColor.hintFingerFill)
            .overlay(Circle().strokeBorder(SGColor.hintFingerBorder, lineWidth: SGBorder.circleButton))
            .frame(width: SGSize.hintFinger, height: SGSize.hintFinger)
            .shadow(color: SGColor.hintFingerShadow, radius: SGSize.hintFingerShadowBlur, y: SGSize.hintFingerShadowY)
            .scaleEffect(frame.fingerScale)
            .offset(x: frame.fingerOffset)
            .opacity(frame.fingerOpacity)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }
}
