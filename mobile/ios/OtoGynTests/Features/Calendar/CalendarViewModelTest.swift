import Foundation
import Testing

@testable import OtoGyn

private let offlineMessage = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

@MainActor
struct CalendarViewModelTest {
    private let repository = FakeCalendarRepository()

    private func makeViewModel(initialDate: String = "2026-06-19") -> CalendarViewModel {
        CalendarViewModel(
            getCalendarMonth: GetCalendarMonthUseCase(repository: repository),
            getCalendarDay: GetCalendarDayUseCase(repository: repository),
            initialDate: initialDate
        )
    }

    private func settle(_ viewModel: CalendarViewModel) async {
        await viewModel.loadTask?.value
        await viewModel.dayTask?.value
    }

    private func load(_ viewModel: CalendarViewModel) async {
        viewModel.onIntent(.load)
        await settle(viewModel)
    }

    @Test
    func opensOnToday() async {
        let month = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let day = FakeCalendarRepository.day(date: "2026-06-19")
        repository.onMonth = { _ in month }
        repository.onDay = { _ in day }
        let viewModel = makeViewModel()

        viewModel.onIntent(.load)
        #expect(viewModel.state.showMonthSkeleton)
        #expect(viewModel.state.showDaySkeleton)
        await viewModel.loadTask?.value

        #expect(viewModel.state.selectedDate == "2026-06-19")
        #expect(repository.monthCalls == ["2026-06-19"])
        #expect(repository.dayCalls == ["2026-06-19"])
        #expect(viewModel.state.month == month)
        #expect(viewModel.state.day == day)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
        #expect(viewModel.state.error == nil)
    }

    @Test
    func selectingDayLoadsItsAgenda() async {
        let viewModel = makeViewModel()
        await load(viewModel)
        let nextDay = FakeCalendarRepository.day(
            date: "2026-06-20",
            appointments: [FakeCalendarRepository.appointment(id: "a9")]
        )
        repository.onDay = { _ in nextDay }

        viewModel.onIntent(.daySelected("2026-06-20"))
        #expect(viewModel.state.showDaySkeleton)
        #expect(viewModel.state.selectedDate == "2026-06-20")
        await viewModel.dayTask?.value

        #expect(repository.monthCalls == ["2026-06-19"])
        #expect(repository.dayCalls == ["2026-06-19", "2026-06-20"])
        #expect(viewModel.state.day == nextDay)
        #expect(!viewModel.state.showDaySkeleton)
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func changingMonthKeepsDaySelectionValid() async {
        let viewModel = makeViewModel(initialDate: "2026-01-31")
        await load(viewModel)

        viewModel.onIntent(.nextMonth)
        await settle(viewModel)

        #expect(viewModel.state.selectedDate == "2026-02-28")
        #expect(repository.monthCalls == ["2026-01-31", "2026-02-28"])
        #expect(repository.dayCalls == ["2026-01-31", "2026-02-28"])
        #expect(viewModel.state.month?.selectedDate == "2026-02-28")
        #expect(viewModel.state.day?.date == "2026-02-28")
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
    }

    @Test
    func staleDayResponseIsIgnored() async {
        let viewModel = makeViewModel()
        await load(viewModel)
        let staleDay = FakeCalendarRepository.day(
            date: "2026-06-20",
            appointments: [FakeCalendarRepository.appointment(id: "stale")]
        )
        let freshDay = FakeCalendarRepository.day(
            date: "2026-06-21",
            appointments: [FakeCalendarRepository.appointment(id: "fresh")]
        )
        let held = HeldCalendarDay()
        repository.onDay = { date in
            if date == "2026-06-20" {
                return try await held.hold()
            }
            return freshDay
        }

        viewModel.onIntent(.daySelected("2026-06-20"))
        await eventually { held.continuation != nil }
        let staleTask = viewModel.dayTask
        viewModel.onIntent(.daySelected("2026-06-21"))
        await viewModel.dayTask?.value
        #expect(repository.dayCalls == ["2026-06-19", "2026-06-20", "2026-06-21"])
        #expect(viewModel.state.day?.date == "2026-06-21")

        held.answer(staleDay)
        await staleTask?.value

        #expect(viewModel.state.day?.date == "2026-06-21")
        #expect(viewModel.state.selectedDate == "2026-06-21")
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func nonWorkdayShowsItsMessage() async {
        repository.onDay = { date in
            FakeCalendarRepository.day(date: date, isWorkday: false)
        }
        let viewModel = makeViewModel()

        await load(viewModel)

        let state = viewModel.state
        #expect(state.day?.isWorkday == false)
        #expect(state.emptyDayMessage == "No es día laborable.")
    }

    @Test
    func tabShownLoadsWhenEmpty() async {
        let month = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let day = FakeCalendarRepository.day(date: "2026-06-19")
        let heldMonth = HeldCalendarMonth()
        let heldDay = HeldCalendarDay()
        repository.onMonth = { _ in try await heldMonth.hold() }
        repository.onDay = { _ in try await heldDay.hold() }
        let viewModel = makeViewModel()

        viewModel.onIntent(.tabShown)
        #expect(viewModel.state.showMonthSkeleton)
        #expect(viewModel.state.showDaySkeleton)
        await eventually { heldMonth.continuation != nil && heldDay.continuation != nil }
        heldMonth.answer(month)
        heldDay.answer(day)
        await viewModel.loadTask?.value

        #expect(repository.monthCalls == ["2026-06-19"])
        #expect(repository.dayCalls == ["2026-06-19"])
        #expect(viewModel.state.month == month)
        #expect(viewModel.state.day == day)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
    }

    @Test
    func tabShownRefreshesSilently() async {
        let initialMonth = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let initialDay = FakeCalendarRepository.day(date: "2026-06-19")
        let updatedMonth = FakeCalendarRepository.month(
            selectedDate: "2026-06-19",
            days: [
                FakeCalendarRepository.monthDay(
                    date: "2026-06-19",
                    isToday: true,
                    hasAppointments: true,
                    appointmentsCount: 3
                ),
            ]
        )
        let updatedDay = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "a9", statusLabel: "Confirmada")]
        )
        repository.onMonth = { _ in initialMonth }
        repository.onDay = { _ in initialDay }
        let viewModel = makeViewModel()
        await load(viewModel)

        let heldMonth = HeldCalendarMonth()
        let heldDay = HeldCalendarDay()
        repository.onMonth = { _ in try await heldMonth.hold() }
        repository.onDay = { _ in try await heldDay.hold() }
        viewModel.onIntent(.tabShown)
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.isLoadingDay)
        #expect(viewModel.state.month == initialMonth)
        #expect(viewModel.state.day == initialDay)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
        await eventually { heldMonth.continuation != nil && heldDay.continuation != nil }
        heldMonth.answer(updatedMonth)
        heldDay.answer(updatedDay)
        await viewModel.loadTask?.value

        #expect(repository.monthCalls.count == 2)
        #expect(repository.dayCalls.count == 2)
        #expect(viewModel.state.month == updatedMonth)
        #expect(viewModel.state.day == updatedDay)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func foregroundRefreshesSilently() async {
        let initialMonth = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let initialDay = FakeCalendarRepository.day(date: "2026-06-19")
        let updatedMonth = FakeCalendarRepository.month(
            selectedDate: "2026-06-19",
            days: [
                FakeCalendarRepository.monthDay(
                    date: "2026-06-19",
                    isToday: true,
                    hasAppointments: true,
                    appointmentsCount: 2
                ),
            ]
        )
        let updatedDay = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "a8", statusLabel: "Completada")]
        )
        repository.onMonth = { _ in initialMonth }
        repository.onDay = { _ in initialDay }
        let viewModel = makeViewModel()
        await load(viewModel)

        let heldMonth = HeldCalendarMonth()
        let heldDay = HeldCalendarDay()
        repository.onMonth = { _ in try await heldMonth.hold() }
        repository.onDay = { _ in try await heldDay.hold() }
        viewModel.onIntent(.foregrounded)
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.isLoadingDay)
        #expect(viewModel.state.month == initialMonth)
        #expect(viewModel.state.day == initialDay)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
        await eventually { heldMonth.continuation != nil && heldDay.continuation != nil }
        heldMonth.answer(updatedMonth)
        heldDay.answer(updatedDay)
        await viewModel.loadTask?.value

        #expect(repository.monthCalls.count == 2)
        #expect(repository.dayCalls.count == 2)
        #expect(viewModel.state.month == updatedMonth)
        #expect(viewModel.state.day == updatedDay)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func pullToRefreshShowsIndicatorAndReloads() async {
        let initialMonth = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let initialDay = FakeCalendarRepository.day(date: "2026-06-19")
        let updatedMonth = FakeCalendarRepository.month(
            selectedDate: "2026-06-19",
            days: [
                FakeCalendarRepository.monthDay(
                    date: "2026-06-19",
                    isToday: true,
                    hasAppointments: true,
                    appointmentsCount: 4
                ),
            ]
        )
        let updatedDay = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "a7", statusLabel: "En sala")]
        )
        repository.onMonth = { _ in initialMonth }
        repository.onDay = { _ in initialDay }
        let viewModel = makeViewModel()
        await load(viewModel)

        let heldMonth = HeldCalendarMonth()
        let heldDay = HeldCalendarDay()
        repository.onMonth = { _ in try await heldMonth.hold() }
        repository.onDay = { _ in try await heldDay.hold() }
        viewModel.onIntent(.refresh)
        #expect(viewModel.state.isRefreshing)
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.isLoadingDay)
        #expect(viewModel.state.month == initialMonth)
        #expect(viewModel.state.day == initialDay)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
        await eventually { heldMonth.continuation != nil && heldDay.continuation != nil }
        heldMonth.answer(updatedMonth)
        heldDay.answer(updatedDay)
        await viewModel.loadTask?.value

        #expect(repository.monthCalls.count == 2)
        #expect(repository.dayCalls.count == 2)
        #expect(viewModel.state.month == updatedMonth)
        #expect(viewModel.state.day == updatedDay)
        #expect(!viewModel.state.isRefreshing)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func tappingAppointmentEmitsOpenDetail() {
        let viewModel = makeViewModel()

        viewModel.onIntent(.appointmentClicked("a7"))

        #expect(viewModel.consumeEffects() == [.openDetail("a7")])
    }

    @Test
    func initialLoadFailureShowsErrorAndRetryWorks() async {
        repository.onMonth = { _ in throw AppError.network }
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(viewModel.state.error == offlineMessage)
        #expect(viewModel.state.month == nil)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)

        repository.onMonth = { date in FakeCalendarRepository.month(selectedDate: date) }
        await load(viewModel)

        #expect(viewModel.state.month == FakeCalendarRepository.month(selectedDate: "2026-06-19"))
        #expect(viewModel.state.error == nil)
    }

    @Test
    func appointmentChangedRefreshesSilently() async {
        let initial = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "a1")]
        )
        let updated = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "a9", statusLabel: "Confirmada")]
        )
        repository.onDay = { _ in initial }
        let viewModel = makeViewModel()
        await load(viewModel)

        let held = HeldCalendarDay()
        repository.onDay = { _ in try await held.hold() }
        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.isLoadingDay)
        #expect(viewModel.state.day == initial)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(!viewModel.state.showDaySkeleton)
        await eventually { held.continuation != nil }
        held.answer(updated)
        await settle(viewModel)

        #expect(repository.monthCalls.count == 2)
        #expect(repository.dayCalls.count == 2)
        #expect(viewModel.state.day == updated)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)
    }

    @Test
    func selectingDayWhileMonthLoadsReloadsBothAndHidesPreviousAgenda() async {
        let initialMonth = FakeCalendarRepository.month(selectedDate: "2026-06-19")
        let initialDay = FakeCalendarRepository.day(
            date: "2026-06-19",
            appointments: [FakeCalendarRepository.appointment(id: "old")]
        )
        repository.onMonth = { _ in initialMonth }
        repository.onDay = { _ in initialDay }
        let viewModel = makeViewModel()
        await load(viewModel)

        let heldMonth = HeldCalendarMonth()
        let heldDay = HeldCalendarDay()
        repository.onMonth = { _ in try await heldMonth.hold() }
        repository.onDay = { _ in try await heldDay.hold() }
        viewModel.onIntent(.appointmentChanged)
        await eventually { heldMonth.continuation != nil && heldDay.continuation != nil }
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.day == initialDay)
        let staleLoadTask = viewModel.loadTask

        let refreshedMonth = FakeCalendarRepository.month(selectedDate: "2026-06-20")
        let freshDay = FakeCalendarRepository.day(
            date: "2026-06-20",
            appointments: [FakeCalendarRepository.appointment(id: "fresh")]
        )
        repository.onMonth = { _ in refreshedMonth }
        repository.onDay = { _ in freshDay }
        viewModel.onIntent(.daySelected("2026-06-20"))
        #expect(viewModel.state.day == nil)
        #expect(viewModel.state.showDaySkeleton)
        #expect(!viewModel.state.showMonthSkeleton)
        #expect(viewModel.state.selectedDate == "2026-06-20")
        await viewModel.loadTask?.value

        #expect(repository.monthCalls == ["2026-06-19", "2026-06-19", "2026-06-20"])
        #expect(repository.dayCalls == ["2026-06-19", "2026-06-19", "2026-06-20"])
        #expect(viewModel.state.month == refreshedMonth)
        #expect(viewModel.state.day == freshDay)
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)

        heldMonth.answer(initialMonth)
        heldDay.answer(initialDay)
        await staleLoadTask?.value
        #expect(viewModel.state.month == refreshedMonth)
        #expect(viewModel.state.day == freshDay)
    }

    @Test
    func appointmentChangedCancelsPendingLoad() async {
        let initial = FakeCalendarRepository.day(date: "2026-06-19")
        let stale = FakeCalendarRepository.day(
            date: "2026-06-20",
            appointments: [FakeCalendarRepository.appointment(id: "stale")]
        )
        let updated = FakeCalendarRepository.day(
            date: "2026-06-20",
            appointments: [FakeCalendarRepository.appointment(id: "a9", statusLabel: "Confirmada")]
        )
        repository.onDay = { _ in initial }
        let viewModel = makeViewModel()
        await load(viewModel)

        let held = HeldCalendarDay()
        held.shouldHold = true
        repository.onDay = { date in
            if held.shouldHold {
                return try await held.hold()
            }
            return date == "2026-06-20" ? updated : initial
        }
        viewModel.onIntent(.daySelected("2026-06-20"))
        await eventually { held.continuation != nil }
        let staleTask = viewModel.dayTask
        #expect(repository.dayCalls.count == 2)

        held.shouldHold = false
        viewModel.onIntent(.appointmentChanged)
        #expect(viewModel.state.isLoadingMonth)
        #expect(viewModel.state.isLoadingDay)
        await viewModel.loadTask?.value

        #expect(repository.monthCalls.count == 2)
        #expect(repository.dayCalls.count == 3)
        #expect(viewModel.state.day == updated)
        #expect(viewModel.state.selectedDate == "2026-06-20")
        #expect(!viewModel.state.isLoadingMonth)
        #expect(!viewModel.state.isLoadingDay)

        held.answer(stale)
        await staleTask?.value
        #expect(viewModel.state.day == updated)
    }
}

@MainActor
private final class HeldCalendarMonth {
    var continuation: CheckedContinuation<CalendarMonth, Error>?

    func hold() async throws -> CalendarMonth {
        try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
        }
    }

    func answer(_ month: CalendarMonth) {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume(returning: month)
    }
}

@MainActor
private final class HeldCalendarDay {
    var continuation: CheckedContinuation<CalendarDay, Error>?
    var shouldHold = false

    func hold() async throws -> CalendarDay {
        try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
        }
    }

    func answer(_ day: CalendarDay) {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume(returning: day)
    }
}

@MainActor
private func eventually(_ condition: () -> Bool) async {
    for _ in 0..<2000 where !condition() {
        try? await Task.sleep(for: .milliseconds(1))
    }
    #expect(condition())
}
