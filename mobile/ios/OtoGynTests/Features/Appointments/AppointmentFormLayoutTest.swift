import SwiftUI
import Testing

@testable import OtoGyn

struct AppointmentFormLayoutTest {
    @Test
    func slotGridUsesFourColumnsAtStandardSizes() {
        #expect(AppointmentFormLayout.slotColumns(for: .large) == 4)
        #expect(AppointmentFormLayout.slotColumns(for: .xxxLarge) == 4)
    }

    @Test
    func slotGridUsesTwoColumnsAtAccessibilitySizes() {
        #expect(AppointmentFormLayout.slotColumns(for: .accessibility1) == 2)
        #expect(AppointmentFormLayout.slotColumns(for: .accessibility5) == 2)
    }
}
