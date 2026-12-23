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
            VStack(alignment: .leading, spacing: 16) {
                monthHeader
                if let month = viewModel.state.month {
                    monthGrid(month)
                }
                daySection
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .refreshable {
            viewModel.onIntent(.refresh)
            await viewModel.loadTask?.value
        }
    }

    private var monthHeader: some View {
        HStack {
            Button("Anterior") {
                viewModel.onIntent(.previousMonth)
            }
            .frame(minHeight: 44)

            Spacer()

            Text(CalendarFormatting.monthTitle(viewModel.state.selectedDate))
                .font(.headline)
                .accessibilityAddTraits(.isHeader)

            Spacer()

            Button("Siguiente") {
                viewModel.onIntent(.nextMonth)
            }
            .frame(minHeight: 44)
        }
    }

    private func monthGrid(_ month: CalendarMonth) -> some View {
        let columns = Array(repeating: GridItem(.flexible(), spacing: 4), count: 7)
        return LazyVGrid(columns: columns, spacing: 4) {
            ForEach(calendarWeekDays, id: \.self) { label in
                Text(label)
                    .font(.caption.weight(.semibold))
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
                    .font(.subheadline.weight(isSelected ? .bold : .semibold))
                if day.appointmentsCount > 0 {
                    Text("\(day.appointmentsCount)")
                        .font(.caption2.weight(.semibold))
                }
            }
            .frame(maxWidth: .infinity, minHeight: 48)
            .foregroundStyle(dayForeground(day, isSelected: isSelected))
            .background(isSelected ? OtoGynTheme.primary : Color.clear)
            .overlay {
                if day.isToday && !isSelected {
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(OtoGynTheme.primary, lineWidth: 1)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 10))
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

    @ViewBuilder
    private var daySection: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(CalendarFormatting.dateDisplay(viewModel.state.selectedDate))
                .font(.title3.weight(.bold))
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
                    VStack(spacing: 8) {
                        ForEach(day.appointments) { appointment in
                            appointmentRow(appointment)
                        }
                    }
                }
                if !day.blockedSlots.isEmpty {
                    Text("Horarios bloqueados")
                        .font(.headline)
                        .accessibilityAddTraits(.isHeader)
                    VStack(spacing: 8) {
                        ForEach(day.blockedSlots) { slot in
                            blockedSlotRow(slot)
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func appointmentRow(_ appointment: CalendarAppointment) -> some View {
        Button {
            viewModel.onIntent(.appointmentClicked(appointment.id))
        } label: {
            VStack(alignment: .leading, spacing: 4) {
                HStack(spacing: 8) {
                    Text(CalendarFormatting.timeRangeLabel(appointment.startAt, appointment.endAt))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Spacer()
                    if appointment.isUrgent {
                        badge("Urgente", foreground: .white, background: OtoGynTheme.error)
                    }
                    badge(
                        AppointmentStatusFormatting.text(
                            for: appointment.status,
                            apiStatusLabel: appointment.statusLabel
                        ),
                        foreground: OtoGynTheme.primary,
                        background: OtoGynTheme.primarySoft
                    )
                }
                Text(appointment.patientName)
                    .font(.headline)
                    .foregroundStyle(OtoGynTheme.textPrimary)
                Text("\(appointment.serviceName) · \(appointment.durationMinutes) min")
                    .font(.subheadline)
                    .foregroundStyle(OtoGynTheme.textSecondary)
            }
            .padding(.vertical, 8)
            .frame(minHeight: 44, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private func blockedSlotRow(_ slot: CalendarBlockedSlot) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(CalendarFormatting.timeRangeLabel(slot.startsAt, slot.endsAt))
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)
            Text(slot.reason ?? "Bloqueado")
                .font(.subheadline)
                .foregroundStyle(OtoGynTheme.textSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(OtoGynTheme.primarySoft)
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .accessibilityElement(children: .combine)
    }

    private func badge(_ text: String, foreground: Color, background: Color) -> some View {
        Text(text)
            .font(.caption.weight(.semibold))
            .padding(.horizontal, 8)
            .padding(.vertical, 4)
            .foregroundStyle(foreground)
            .background(background)
            .clipShape(Capsule())
    }
}
