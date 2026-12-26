import Testing

@testable import OtoGyn

struct InitialsAvatarTest {
    @Test
    func initialsUseFirstAndLastWords() {
        #expect(initialsOf("Carlos Ejemplo") == "CE")
        #expect(initialsOf("Dra. Demo") == "DD")
        #expect(initialsOf("  ana   maria  lopez ") == "AL")
    }

    @Test
    func singleWordUsesItsFirstLetter() {
        #expect(initialsOf("ana") == "A")
    }

    @Test
    func emptyNameHasNoInitials() {
        #expect(initialsOf("   ") == "")
    }

    @Test
    func toneIsStableForTheSameName() {
        #expect(initialsToneFor("Carlos Ejemplo") == initialsToneFor("Carlos Ejemplo"))
    }
}
