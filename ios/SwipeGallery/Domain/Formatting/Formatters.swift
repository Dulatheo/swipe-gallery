import Foundation

/// All user-visible number, size and date formatting in one place.
enum Formatters {
    private static let bytesPerMB: Double = 1_000_000
    private static let bytesPerGB: Double = 1_000_000_000

    /// "0 МБ", "3,2 МБ", "186 МБ", "2,4 ГБ" (decimal units, like the system).
    static func size(
        _ bytes: Int64,
        locale: Locale = .current,
        megabytes mbUnit: String = L10n.Units.mb,
        gigabytes gbUnit: String = L10n.Units.gb
    ) -> String {
        let value = Double(max(0, bytes))
        if value >= bytesPerGB {
            return "\(number(value / bytesPerGB, fractionDigits: 1, locale: locale))\u{00A0}\(gbUnit)"
        }
        let megabytes = value / bytesPerMB
        let digits = megabytes > 0 && megabytes < 10 ? 1 : 0
        return "\(number(megabytes, fractionDigits: digits, locale: locale))\u{00A0}\(mbUnit)"
    }

    /// "2 652" with the locale's grouping.
    static func count(_ value: Int, locale: Locale = .current) -> String {
        number(Double(value), fractionDigits: 0, locale: locale)
    }

    /// "9 ноября 2026, 18:42" / "November 9, 2026, 18:42".
    static func dateTime(_ date: Date, locale: Locale = .current) -> String {
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.setLocalizedDateFormatFromTemplate("dMMMMyHHmm")
        return formatter.string(from: date)
    }

    /// "0:24", "1:12".
    static func duration(_ seconds: TimeInterval) -> String {
        let total = Int(seconds.rounded())
        return String(format: "%d:%02d", total / 60, total % 60)
    }

    /// Spoken duration for VoiceOver, e.g. "24 секунды".
    static func spokenDuration(_ seconds: TimeInterval) -> String {
        let formatter = DateComponentsFormatter()
        formatter.unitsStyle = .full
        formatter.allowedUnits = seconds >= 60 ? [.minute, .second] : [.second]
        return formatter.string(from: seconds.rounded()) ?? duration(seconds)
    }

    private static func number(_ value: Double, fractionDigits: Int, locale: Locale) -> String {
        let formatter = NumberFormatter()
        formatter.locale = locale
        formatter.numberStyle = .decimal
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = fractionDigits
        formatter.usesGroupingSeparator = true
        return formatter.string(from: NSNumber(value: value)) ?? "\(value)"
    }
}
