import Foundation

@MainActor
final class UserDefaultsPreferences: PreferencesStoring {
    private enum Key {
        static let hintShown = "hintShown"
    }

    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    var hintShown: Bool {
        get { defaults.bool(forKey: Key.hintShown) }
        set { defaults.set(newValue, forKey: Key.hintShown) }
    }
}
