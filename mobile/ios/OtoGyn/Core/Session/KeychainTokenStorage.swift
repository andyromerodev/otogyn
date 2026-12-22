import Foundation
import Security

struct KeychainTokenStorage: TokenStorage {
    /// Shared by all instances: they can point to the same Keychain item.
    private static let lock = NSLock()

    private let service: String
    private let addItem: @Sendable (CFDictionary) -> OSStatus
    private let beforeDelete: @Sendable () -> Void

    /// `addItem` and `beforeDelete` are test seams.
    init(
        service: String = "com.tamayoclinic.otogyn.session",
        addItem: @escaping @Sendable (CFDictionary) -> OSStatus = { SecItemAdd($0, nil) },
        beforeDelete: @escaping @Sendable () -> Void = {}
    ) {
        self.service = service
        self.addItem = addItem
        self.beforeDelete = beforeDelete
    }

    private var query: [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: service,
            kSecAttrAccount as String: "token",
        ]
    }

    func read() -> String? {
        Self.lock.withLock { storedToken() }
    }

    func save(_ token: String) throws {
        let attributes: [String: Any] = [
            kSecValueData as String: Data(token.utf8),
            kSecAttrAccessible as String: kSecAttrAccessibleWhenUnlockedThisDeviceOnly,
        ]
        try Self.lock.withLock {
            guard SecItemUpdate(query as CFDictionary, attributes as CFDictionary) != errSecSuccess else { return }
            // Missing or not updatable: never leave a previous token behind.
            deleteItem()
            let status = addItem(query.merging(attributes) { $1 } as CFDictionary)
            guard status == errSecSuccess else { throw TokenStorageError.saveFailed(status) }
        }
    }

    func clear() {
        Self.lock.withLock { deleteItem() }
    }

    func clear(ifEquals token: String) -> Bool {
        Self.lock.withLock {
            guard storedToken() == token else { return false }
            beforeDelete()
            deleteItem()
            return true
        }
    }

    private func storedToken() -> String? {
        var query = query
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne
        var item: CFTypeRef?
        guard SecItemCopyMatching(query as CFDictionary, &item) == errSecSuccess, let data = item as? Data else {
            return nil
        }
        return String(data: data, encoding: .utf8)
    }

    private func deleteItem() {
        SecItemDelete(query as CFDictionary)
    }
}
