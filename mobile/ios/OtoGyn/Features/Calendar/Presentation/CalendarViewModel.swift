import Foundation

@MainActor
final class CalendarViewModel: MviViewModel<CalendarState, CalendarIntent, CalendarEffect> {
    private let getCalendarMonth: GetCalendarMonthUseCase
    private let getCalendarDay: GetCalendarDayUseCase
    private(set) var loadTask: Task<Void, Never>?
    private(set) var dayTask: Task<Void, Never>?

    init(
        getCalendarMonth: GetCalendarMonthUseCase,
        getCalendarDay: GetCalendarDayUseCase,
        initialDate: String = CalendarFormatting.todayInLima()
    ) {
        self.getCalendarMonth = getCalendarMonth
        self.getCalendarDay = getCalendarDay
        super.init(initialState: CalendarState(selectedDate: initialDate))
    }

    override func onIntent(_ intent: CalendarIntent) {
        switch intent {
        case .load:
            load()
        case .refresh:
            refresh()
        case .tabShown, .foregrounded:
            refreshInBackground()
        case let .daySelected(date):
            selectDay(date)
        case .previousMonth:
            moveMonth(-1)
        case .nextMonth:
            moveMonth(1)
        case let .appointmentClicked(id):
            sendEffect(.openDetail(id))
        case .appointmentChanged:
            refreshAfterChange()
        }
    }

    private func load() {
        let current = state
        guard !current.isLoadingMonth, !current.isLoadingDay else { return }
        guard current.month == nil || current.day == nil || current.error != nil else { return }
        loadMonthAndDay(date: current.selectedDate, showSkeleton: current.month == nil)
    }

    /// User pull: keeps content and shows the pull-to-refresh indicator.
    private func refresh() {
        loadMonthAndDay(
            date: state.selectedDate,
            showSkeleton: false,
            showRefreshIndicator: true
        )
    }

    /// Silent refresh when content is on screen; a coalesced load never repeats a running one.
    private func refreshInBackground() {
        let current = state
        guard !current.isLoadingMonth, !current.isLoadingDay else { return }
        if current.month != nil {
            loadMonthAndDay(date: current.selectedDate, showSkeleton: false)
        } else {
            load()
        }
    }

    private func selectDay(_ date: String) {
        guard !date.isEmpty else { return }
        let current = state
        if date == current.selectedDate && (current.day != nil || current.isLoadingDay) { return }
        let monthChanged = current.month == nil ||
            String(date.prefix(7)) != String(current.selectedDate.prefix(7))
        // A pending month refresh must not be cancelled, or the grid would keep stale counts.
        if monthChanged || current.isLoadingMonth {
            loadMonthAndDay(date: date, showSkeleton: monthChanged, clearDay: true)
        } else {
            loadDay(date)
        }
    }

    private func moveMonth(_ months: Int) {
        guard let target = CalendarFormatting.shiftMonth(state.selectedDate, by: months) else { return }
        loadMonthAndDay(date: target, showSkeleton: true)
    }

    /// Loads the month grid and the selected day together.
    private func loadMonthAndDay(
        date: String,
        showSkeleton: Bool,
        showRefreshIndicator: Bool = false,
        clearDay: Bool = false
    ) {
        loadTask?.cancel()
        dayTask?.cancel()
        dayTask = nil
        setState {
            $0.selectedDate = date
            if showSkeleton {
                $0.month = nil
                $0.day = nil
            } else if clearDay {
                $0.day = nil
            }
            $0.isLoadingMonth = true
            $0.isLoadingDay = true
            $0.isRefreshing = showRefreshIndicator
            $0.error = nil
        }
        loadTask = Task { [weak self, getCalendarMonth, getCalendarDay] in
            do {
                async let monthRequest = getCalendarMonth(date: date)
                async let dayRequest = getCalendarDay(date: date)
                let (month, day) = try await (monthRequest, dayRequest)
                // A replaced load must not show, even if its request could not be cancelled.
                guard !Task.isCancelled else { return }
                guard let self, self.state.selectedDate == date else { return }
                self.setState {
                    $0.month = month
                    $0.day = day
                    $0.isLoadingMonth = false
                    $0.isLoadingDay = false
                    $0.isRefreshing = false
                    $0.error = nil
                }
            } catch {
                guard !Task.isCancelled else { return }
                guard let self, self.state.selectedDate == date else { return }
                self.setState {
                    $0.isLoadingMonth = false
                    $0.isLoadingDay = false
                    $0.isRefreshing = false
                    $0.error = CalendarErrorMessage.of(error)
                }
            }
        }
    }

    /// Loads only the agenda of a day that belongs to the month already on screen.
    private func loadDay(_ date: String) {
        loadTask?.cancel()
        loadTask = nil
        dayTask?.cancel()
        setState {
            $0.selectedDate = date
            $0.day = nil
            $0.isLoadingMonth = false
            $0.isLoadingDay = true
            $0.isRefreshing = false
            $0.error = nil
        }
        dayTask = Task { [weak self, getCalendarDay] in
            do {
                let day = try await getCalendarDay(date: date)
                guard !Task.isCancelled else { return }
                guard let self, self.state.selectedDate == date else { return }
                self.setState {
                    $0.day = day
                    $0.isLoadingDay = false
                    $0.isRefreshing = false
                    $0.error = nil
                }
            } catch {
                guard !Task.isCancelled else { return }
                guard let self, self.state.selectedDate == date else { return }
                self.setState {
                    $0.isLoadingDay = false
                    $0.isRefreshing = false
                    $0.error = CalendarErrorMessage.of(error)
                }
            }
        }
    }

    /// Loaded or in flight: cancels the pending load and reloads silently for the selected date.
    private func refreshAfterChange() {
        let current = state
        guard current.month != nil || current.day != nil ||
            current.isLoadingMonth || current.isLoadingDay
        else { return }
        loadMonthAndDay(date: current.selectedDate, showSkeleton: false)
    }
}
