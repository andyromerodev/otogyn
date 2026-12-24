import SwiftUI

struct DashboardScreen: View {
    @State private var viewModel: DashboardViewModel
    private let onOpenDetail: (String) -> Void

    init(viewModel: DashboardViewModel, onOpenDetail: @escaping (String) -> Void = { _ in }) {
        _viewModel = State(initialValue: viewModel)
        self.onOpenDetail = onOpenDetail
    }

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        Group {
            if viewModel.state.showSkeleton {
                ScrollView {
                    LoadingSkeleton(variant: .dashboard)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                }
            } else {
                content
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(OtoGynTheme.background)
        .navigationTitle("Inicio")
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
        List {
            if let summary = viewModel.state.summary {
                if let error = viewModel.state.error {
                    ErrorView(message: error) {
                        viewModel.onIntent(.refresh)
                    }
                    .listRowBackground(Color.clear)
                }
                metrics(summary)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                if let label = summary.activeConsultationLabel {
                    activeConsultation(label)
                        .listRowBackground(Color.clear)
                        .listRowSeparator(.hidden)
                }
                Text("Agenda de hoy")
                    .font(.headline)
                    .accessibilityAddTraits(.isHeader)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
                if viewModel.state.appointments.isEmpty {
                    Text("No hay citas para hoy")
                        .font(.body)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 24)
                        .listRowBackground(Color.clear)
                        .listRowSeparator(.hidden)
                } else {
                    ForEach(viewModel.state.appointments) { appointment in
                        row(for: appointment)
                    }
                }
            } else if viewModel.state.isLoading {
                LoadingView()
                    .frame(maxWidth: .infinity)
                    .listRowBackground(Color.clear)
                    .listRowSeparator(.hidden)
            } else if let error = viewModel.state.error {
                ErrorView(message: error) {
                    viewModel.onIntent(.load)
                }
                .listRowBackground(Color.clear)
                .listRowSeparator(.hidden)
            }
        }
        .listStyle(.plain)
        .scrollContentBackground(.hidden)
        .refreshable {
            viewModel.onIntent(.refresh)
            await viewModel.loadTask?.value
        }
    }

    private func metrics(_ summary: DashboardSummary) -> some View {
        // One column with accessibility text sizes, so long words are not cut.
        let columns = Array(repeating: GridItem(.flexible()), count: dynamicTypeSize.isAccessibilitySize ? 1 : 2)
        return LazyVGrid(columns: columns, spacing: 12) {
            metric("Hoy", summary.totalToday)
            metric("Completadas", summary.completedToday)
            metric("Pendientes", summary.pendingToday)
            metric("Urgentes", summary.urgentToday)
        }
        .padding(.vertical, 4)
    }

    private func metric(_ label: String, _ value: Int) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.subheadline)
                .foregroundStyle(OtoGynTheme.textSecondary)
            Text("\(value)")
                .font(.title2.weight(.bold))
                .foregroundStyle(OtoGynTheme.textPrimary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(12)
        .background(OtoGynTheme.primarySoft)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .accessibilityElement(children: .combine)
    }

    private func activeConsultation(_ label: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Consulta activa")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(.white)
            Text(label)
                .font(.title2.weight(.bold))
                .foregroundStyle(.white)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(OtoGynTheme.primary)
        .clipShape(RoundedRectangle(cornerRadius: 12))
        .accessibilityElement(children: .combine)
    }

    private func row(for appointment: TodayAppointment) -> some View {
        Button {
            viewModel.onIntent(.appointmentClicked(appointment.id))
        } label: {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(appointment.patientName)
                        .font(.headline)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Text("\(appointment.serviceName) · \(appointment.timeLabel)")
                        .font(.subheadline)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                Spacer()
                if appointment.isUrgent {
                    badge("Urgente", foreground: .white, background: OtoGynTheme.error)
                }
                AppointmentStatusBadge(
                    label: AppointmentStatusFormatting.text(
                        for: appointment.status,
                        apiStatusLabel: appointment.statusLabel
                    ),
                    status: appointment.status
                )
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .listRowBackground(Color.clear)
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
