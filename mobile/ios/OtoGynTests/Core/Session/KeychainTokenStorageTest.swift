import Foundation
import Testing

@testable import OtoGyn

struct KeychainTokenStorageTest {
    // A unique service per test keeps the app's real item untouched.
    private let service = "com.tamayoclinic.otogyn.tests.\(UUID().uuidString)"

    @Test
    func savesReadsReplacesAndClears() {
        let storage = KeychainTokenStorage(service: service)
        defer { storage.clear() }

        #expect(storage.read() == nil)

        storage.save("t1")
        #expect(storage.read() == "t1")
        #expect(KeychainTokenStorage(service: service).read() == "t1")

        storage.save("t2")
        #expect(storage.read() == "t2")

        storage.clear()
        #expect(storage.read() == nil)
    }
}
