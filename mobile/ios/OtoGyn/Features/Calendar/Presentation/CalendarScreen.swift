import SwiftUI

private let calendarWeekDays = ["L", "M", "X", "J", "V", "S", "D"]

struct CalendarScreen: View {
    @State private var viewModel: CalendarViewModel
    private let onOpenDetail: (String) -> Void

    init(viewModel: CalendarViewModel, onOpenDetail: @escaping (String) -> Void = { _ in }) {
        _viewModel = State(initialValue: viewModel)
        self.onOpenDetail = onOpenDetail
    }

    var body: some View {
        Group {
            if viewModel.state.showMonthSkeleton {
                ScrollView {
                    LoadingSkeleton(variant: .calendar)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                }
            } else if viewModel.state.month == nil {
                if let error = viewModel.state.error {
                    ErrorView(message: error) {
                        viewModel.onIntent(.load)
                    }
                } else {
                    LoadingView()
                }
            } else {
                content
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(OtoGynTheme.background)
        .navigationTitle("Calendario")
        .hidesTabRootTitle()
        .task {
            // First entry loads with a skeleton; returning to the tab refreshes silently.
            viewModel.onIntent(.tabShown)
        }
        .onChange(of: viewModel.state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case let .openDetail(id):
                    onOpenDetail(id)
                }
            }
        }
    }

    private var content: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                monthCard
                daySection
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .refreshable {
            viewModel.onIntent(.refresh)
            await viewModel.loadTask?.value
        }
    }

    private var monthCard: some View {
        VStack(spacing: 10) {
            monthHeader
            if let month = viewModel.state.month {
                monthGrid(month)
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(OtoGynTheme.card)
        .clipShape(RoundedRectangle(cornerRadius: 32, style: .continuous))
    }

    private var monthHeader: some View {
        HStack(spacing: 8) {
            monthNavButton(systemName: "chevron.left", label: "Anterior") {
                viewModel.onIntent(.previousMonth)
            }

            Text(CalendarFormatting.monthTitle(viewModel.state.selectedDate))
                .font(OtoGynTypography.sectionTitle)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .frame(maxWidth: .infinity)
                .accessibilityAddTraits(.isHeader)

            monthNavButton(systemName: "chevron.right", label: "Siguiente") {
                viewModel.onIntent(.nextMonth)
            }
        }
    }

    private func monthNavButton(
        systemName: String,
        label: String,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Image(systemName: systemName)
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(OtoGynTheme.primary)
                .frame(width: 48, height: 38)
                .background(OtoGynTheme.tonalSurface)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .frame(width: 48, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }

    private func monthGrid(_ month: CalendarMonth) -> some View {
        let columns = Array(repeating: GridItem(.flexible(), spacing: 4), count: 7)
        return LazyVGrid(columns: columns, spacing: 4) {
            ForEach(calendarWeekDays, id: \.self) { label in
                Text(label)
                    .font(OtoGynTypography.weekday)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                    .frame(maxWidth: .infinity)
            }
            ForEach(month.days, id: \.date) { day in
                dayButton(day)
            }
        }
    }

    private func dayButton(_ day: CalendarMonthDay) -> some View {
        let isSelected = viewModel.state.selectedDate == day.date
        return Button {
            viewModel.onIntent(.daySelected(day.date))
        } label: {
            VStack(spacing: 2) {
                Text("\(day.dayOfMonth)")
                    .font(isSelected ? OtoGynTypography.dayNumberSelected : OtoGynTypography.dayNumber)
                Circle()
                    .fill(
                        day.appointmentsCount > 0
                            ? (isSelected ? Color.white : OtoGynTheme.primary)
                            : Color.clear
                    )
                    .frame(width: 4, height: 4)
            }
            .frame(maxWidth: .infinity, minHeight: 44)
            .foregroundStyle(dayForeground(day, isSelected: isSelected))
            .background(isSelected ? OtoGynTheme.primary : Color.clear)
            .overlay {
                if day.isToday && !isSelected {
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(OtoGynTheme.primary, lineWidth: 1)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(CalendarFormatting.dayAccessibilityLabel(day))
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func dayForeground(_ day: CalendarMonthDay, isSelected: Bool) -> Color {
        if isSelected { return .white }
        return day.isCurrentMonth ? OtoGynTheme.textPrimary : OtoGynTheme.textSecondary
    }

    private var daySection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(CalendarFormatting.dateHeading(viewModel.state.selectedDate))
                .font(OtoGynTypography.dayHeading)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityAddTraits(.isHeader)
            if let error = viewModel.state.error {
                ErrorView(message: error) {
                    viewModel.onIntent(.load)
                }
            }
            if viewModel.state.showDaySkeleton {
                LoadingSkeleton(variant: .calendarDay)
            } else if let day = viewModel.state.day {
                if let message = viewModel.state.emptyDayMessage {
                    Text(message)
                        .font(.body)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                if !day.appointments.isEmpty {
                    VStack(spacing: 3) {
                        ForEach(Array(day.appointments.enumerated()), id: \.element.id) { pair in
                            appointmentRow(
                                pair.element,
                                corners: GroupedRowLayout.corners(
                                    index: pair.offset,
                                    count: day.appointments.count
                                )
                            )
                        }
                    }
                }
                if !day.blockedSlots.isEmpty {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Horarios bloqueados")
                            .font(OtoGynTypography.dayHeading)
                            .foregroundStyle(OtoGynTheme.textPrimary)
                            .accessibilityAddTraits(.isHeader)
                        VStack(spacing: 3) {
                            ForEach(day.blockedSlots, id: \.id) { slot in
                                blockedSlotRow(slot)
                            }
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func appointmentRow(
        _ appointment: CalendarAppointment,
        corners: GroupedRowCorners
    ) -> some View {
        Button {
            viewModel.onIntent(.appointmentClicked(appointment.id))
        } label: {
            HStack(spacing: 12) {
                ScheduleBox {
                    Text(CalendarFormatting.timeLabel(appointment.startAt))
                        .font(OtoGynTypography.timeBox)
                        .foregroundStyle(OtoGynTheme.primary)
                        .lineLimit(1)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(appointment.patientName)
                        .font(OtoGynTypography.rowTitle)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Text("\(appointment.serviceName) · \(appointment.durationMinutes) min")
                        .font(OtoGynTypography.rowSecondary)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if appointment.isUrgent {
                    UrgentBadge()
                } else {
                    AppointmentStatusBadge(
                        label: AppointmentStatusFormatting.text(
                            for: appointment.status,
                            apiStatusLabel: appointment.statusLabel
                        ),
                        status: appointment.status
                    )
                }
            }
            .padding(.vertical, 12)
            .padding(.horizontal, 14)
            .background(OtoGynTheme.card)
            .clipShape(corners.shape)
            .contentShape(corners.shape)
        }
        .buttonStyle(.plain)
    }

    private func blockedSlotRow(_ slot: CalendarBlockedSlot) -> some View {
        HStack(spacing: 10) {
            Image(systemName: "nosign")
                .font(.system(size: 18, weight: .regular))
                .foregroundStyle(OtoGynTheme.onPendingTile)
                .accessibilityHidden(true)
            Text(CalendarFormatting.timeRangeLabel(slot.startsAt, slot.endsAt))
                .font(OtoGynTypography.timeBox)
                .foregroundStyle(OtoGynTheme.onPendingTile)
                .lineLimit(1)
            Text(slot.reason ?? "Bloqueado")
                .font(OtoGynTypography.body)
                .foregroundStyle(OtoGynTheme.onPendingTile)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frame(minHeight: 48)
        .background(OtoGynTheme.pendingTile)
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
        .accessibilityElement(children: .combine)
    }
}
