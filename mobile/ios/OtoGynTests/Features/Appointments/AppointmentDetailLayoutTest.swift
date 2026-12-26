import SwiftUI
import Testing

@testable import OtoGyn

struct AppointmentDetailLayoutTest {
    @Test
    func actionsStackOnlyAtAccessibilitySizes() {
        #expect(AppointmentDetailLayout.actionColumns(for: .large) == 2)
        #expect(AppointmentDetailLayout.actionColumns(for: .xxxLarge) == 2)
        #expect(AppointmentDetailLayout.actionColumns(for: .accessibility1) == 1)
        #expect(AppointmentDetailLayout.actionColumns(for: .accessibility5) == 1)
    }
}
