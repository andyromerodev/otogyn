@testable import OtoGyn

/// Answers with the preset result and can keep a load open until `release()`.
@MainActor
final class FakeDashboardRepository: DashboardRepository {
    var result: Result<DashboardData, Error> = .success(FakeDashboardRepository.data())
    var holdsLoad = false
    private(set) var calls = 0
    private var held: CheckedContinuation<Void, Never>?

    var isHolding: Bool { held != nil }

    func release() {
        held?.resume()
        held = nil
    }

    func load() async throws -> DashboardData {
        calls += 1
        // The answer a call will give is fixed when it starts, so a late response stays stale.
        let callResult = result
        if holdsLoad {
            await withCheckedContinuation { held = $0 }
        }
        return try callResult.get()
    }

    /// Invented data.
    static func summary(
        totalToday: Int = 4,
        completedToday: Int = 1,
        pendingToday: Int = 2,
        urgentToday: Int = 1,
        activeConsultationLabel: String? = "10:30"
    ) -> DashboardSummary {
        DashboardSummary(
            totalToday: totalToday,
            completedToday: completedToday,
            pendingToday: pendingToday,
            urgentToday: urgentToday,
            activeConsultationLabel: activeConsultationLabel
        )
    }

    static func appointment(
        id: String = "a1",
        patientName: String = "Paciente Ficticio",
        serviceName: String = "Consulta ORL",
        timeLabel: String = "09:00 - 09:30",
        status: String = "scheduled",
        statusLabel: String = "Programada",
        isUrgent: Bool = false
    ) -> TodayAppointment {
        TodayAppointment(
            id: id,
            patientName: patientName,
            serviceName: serviceName,
            timeLabel: timeLabel,
            status: status,
            statusLabel: statusLabel,
            isUrgent: isUrgent
        )
    }

    static func data() -> DashboardData {
        DashboardData(summary: summary(), appointments: [appointment()])
    }
}
