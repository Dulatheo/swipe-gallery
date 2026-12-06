import SwiftUI
import UIKit

// SwipeGallery · стиль «E · Яркий счёт». Значения см. в design-tokens.json. Минимум iOS 15.

extension Color {
    init(hex: UInt32, opacity: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: opacity
        )
    }

    /// Цвет, который сам меняется между светлой и тёмной темой.
    init(light: UInt32, dark: UInt32) {
        func ui(_ hex: UInt32) -> UIColor {
            UIColor(
                red: CGFloat((hex >> 16) & 0xFF) / 255,
                green: CGFloat((hex >> 8) & 0xFF) / 255,
                blue: CGFloat(hex & 0xFF) / 255,
                alpha: 1
            )
        }
        self = Color(UIColor { traits in
            traits.userInterfaceStyle == .dark ? ui(dark) : ui(light)
        })
    }
}

enum SGColor {
    // Акценты (одинаковые в обеих темах). Текст на них всегда onAccent.
    static let lime = Color(hex: 0xC6F432)
    static let delete = Color(hex: 0xFF7A45)
    static let keep = Color(hex: 0x22C55E)
    static let onAccent = Color(hex: 0x1A1A1A)

    // Зависят от темы
    static let background = Color(light: 0xFFF6E6, dark: 0x15131F)
    static let surface = Color(light: 0xFFFFFF, dark: 0x221F30)
    static let text = Color(light: 0x1A1A1A, dark: 0xF5F1E8)
    static let textSecondary = Color(light: 0x5C554A, dark: 0xBDB6C9)
    static let ink = Color(light: 0x1A1A1A, dark: 0xF5F1E8)
    static let ringGlow = Color(light: 0x65A30D, dark: 0xC6F432)
    static let sheetBackdrop = Color(light: 0x5E574C, dark: 0x07060B)
    static let sheetGrabber = Color(light: 0xB8AF9F, dark: 0x5A5470)

    // Одинаковые в обеих темах
    static let infoPanelBackground = Color(hex: 0xFFFFFF)
    static let infoPanelText = Color(hex: 0x1A1A1A)
    static let infoPanelTextSecondary = Color(hex: 0x4A453D)
    static let infoPanelTrack = Color(hex: 0xE5E0D6)
    static let favorite = Color(hex: 0xE11D48)
    static let swipeKeepOverlay = Color(hex: 0x22C55E, opacity: 0.38)
    static let swipeDeleteOverlay = Color(hex: 0xEF4444, opacity: 0.38)
    static let swipeDeleteStamp = Color(hex: 0xEF4444)
    static let alertScrim = Color(hex: 0x0A0814, opacity: 0.55)
    static let menuScrim = Color(hex: 0x0A0814, opacity: 0.28)
    static let confetti: [Color] = [0xC6F432, 0xFF7A45, 0x22C55E, 0x2A62F0, 0xFFFFFF, 0xFFD23F].map { Color(hex: $0) }
}

enum SGMetric {
    // Обводки
    static let borderCard: CGFloat = 2.5
    static let borderChip: CGFloat = 2
    static let borderCircleButton: CGFloat = 3
    // Жёсткие тени (без размытия): смещение вправо-вниз
    static let shadowLarge: CGFloat = 6
    static let shadowMedium: CGFloat = 4
    static let shadowCircle: CGFloat = 5
    // Радиусы
    static let radiusPill: CGFloat = 22
    static let radiusButton: CGFloat = 18
    static let radiusMediaCard: CGFloat = 24
    static let radiusInfoPanel: CGFloat = 16
    static let radiusSheetTop: CGFloat = 28
    static let radiusGridCell: CGFloat = 14
    static let radiusAlert: CGFloat = 24
    // Размеры
    static let touchMin: CGFloat = 44
    static let chipHeight: CGFloat = 44
    static let buttonHeight: CGFloat = 58
    static let confirmButton: CGFloat = 62
    static let progressHeight: CGFloat = 10
    // Отступы
    static let screenSide: CGFloat = 18
    static let gap: CGFloat = 12
    static let gridGap: CGFloat = 10
}

// Шрифты: Unbounded (display) и Rubik (body) нужно добавить в проект и в Info.plist (UIAppFonts).
enum SGFont {
    static func display(_ size: CGFloat) -> Font { .custom("Unbounded-ExtraBold", size: size) }
    static func body(_ size: CGFloat, weight: Font.Weight = .bold) -> Font {
        .custom("Rubik", size: size).weight(weight)
    }
}
