import Foundation

/// The Keychain outlives the app. `UserDefaults` does not, so a missing flag means a new install.
enum FirstLaunchTokenCleanup {
    private static let key = "hasLaunched"

    static func run(defaults: UserDefaults, tokenStorage: TokenStorage) {
        guard !defaults.bool(forKey: key) else { return }
        tokenStorage.clear()
        defaults.set(true, forKey: key)
    }
}
