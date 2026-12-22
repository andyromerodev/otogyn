import Foundation
import Security
import Testing

@testable import OtoGyn

struct KeychainTokenStorageTest {
    // A unique service per test keeps the app's real item untouched.
    private let service = "com.tamayoclinic.otogyn.tests.\(UUID().uuidString)"

    @Test
    func savesReadsReplacesAndClears() throws {
        let storage = KeychainTokenStorage(service: service)
        defer { storage.clear() }

        #expect(storage.read() == nil)

        try storage.save("t1")
        #expect(storage.read() == "t1")
        #expect(KeychainTokenStorage(service: service).read() == "t1")

        try storage.save("t2")
        #expect(storage.read() == "t2")

        storage.clear()
        #expect(storage.read() == nil)
    }

    @Test
    func clearIfEquals_onlyDeletesTheMatchingToken() throws {
        let storage = KeychainTokenStorage(service: service)
        defer { storage.clear() }
        try storage.save("t2")

        #expect(!storage.clear(ifEquals: "t1"))
        #expect(storage.read() == "t2")
        #expect(storage.clear(ifEquals: "t2"))
        #expect(storage.read() == nil)
        #expect(!storage.clear(ifEquals: "t2"))
    }

    @Test
    func clearIfEquals_keepsATokenSavedMeanwhile() throws {
        let other = KeychainTokenStorage(service: service)
        defer { other.clear() }
        let saving = DispatchGroup()
        // Saves "t2" from another thread between the comparison and the delete.
        let storage = KeychainTokenStorage(service: service, beforeDelete: {
            DispatchQueue.global().async(group: saving) { try? other.save("t2") }
            _ = saving.wait(timeout: .now() + 0.5)
        })
        try storage.save("t1")

        #expect(storage.clear(ifEquals: "t1"))
        saving.wait()

        #expect(other.read() == "t2")
    }

    @Test
    func save_throwsWhenTheTokenCannotBeStored() {
        let storage = KeychainTokenStorage(service: service, addItem: { _ in errSecNotAvailable })

        #expect(throws: TokenStorageError.saveFailed(errSecNotAvailable)) {
            try storage.save("t1")
        }
        #expect(storage.read() == nil)
    }
}
