import SwiftUI

struct DashboardScreen: View {
    @State private var viewModel: DashboardViewModel
    private let onOpenDetail: (String) -> Void
    private let onOpenAll: () -> Void
    private let onOpenCreate: () -> Void

    init(
        viewModel: DashboardViewModel,
        onOpenDetail: @escaping (String) -> Void = { _ in },
        onOpenAll: @escaping () -> Void = {},
        onOpenCreate: @escaping () -> Void = {}
    ) {
        _viewModel = State(initialValue: viewModel)
        self.onOpenDetail = onOpenDetail
        self.onOpenAll = onOpenAll
        self.onOpenCreate = onOpenCreate
    }

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            Group {
                if viewModel.state.showSkeleton {
                    ScrollView {
                        LoadingSkeleton(variant: .dashboard)
                            .padding(.horizontal, 16)
                            .padding(.top, 8)
                            .padding(.bottom, 96)
                    }
                } else {
                    content
                }
            }
            newAppointmentButton
                .padding(16)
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
                case .openAppointments:
                    onOpenAll()
                case .openCreate:
                    onOpenCreate()
                }
            }
        }
    }

    private var content: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 8) {
                if let summary = viewModel.state.summary {
                    if let error = viewModel.state.error {
                        ErrorView(message: error) {
                            viewModel.onIntent(.refresh)
                        }
                    }
                    if let active = DashboardFormatting.activeConsultation(
                        summary: summary,
                        appointments: viewModel.state.appointments
                    ) {
                        ActiveConsultationHero(consultation: active) { id in
                            viewModel.onIntent(.appointmentClicked(id))
                        }
                    }
                    metrics(summary)
                    agendaHeader
                    if viewModel.state.appointments.isEmpty {
                        Text("No hay citas para hoy")
                            .font(.body)
                            .foregroundStyle(OtoGynTheme.textSecondary)
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 24)
                    } else {
                        agendaRows
                    }
                } else if viewModel.state.isLoading {
                    LoadingView()
                        .frame(maxWidth: .infinity)
                } else if let error = viewModel.state.error {
                    ErrorView(message: error) {
                        viewModel.onIntent(.load)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .padding(.bottom, 96)
        }
        .refreshable {
            viewModel.onIntent(.refresh)
            await viewModel.loadTask?.value
        }
    }

    private var agendaHeader: some View {
        HStack(alignment: .center, spacing: 8) {
            Text("Agenda de hoy")
                .font(.title2.weight(.bold))
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityAddTraits(.isHeader)
            Spacer(minLength: 8)
            Button {
                viewModel.onIntent(.allAppointmentsClicked)
            } label: {
                Text("Ver todas")
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(OtoGynTheme.primary)
                    .frame(minHeight: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
        }
    }

    private var agendaRows: some View {
        let appointments = viewModel.state.appointments
        return VStack(spacing: 3) {
            ForEach(Array(appointments.enumerated()), id: \.element.id) { pair in
                let corners = DashboardFormatting.agendaRowCorners(
                    index: pair.offset,
                    count: appointments.count
                )
                AppointmentRow(
                    appointment: pair.element,
                    corners: corners
                ) {
                    viewModel.onIntent(.appointmentClicked(pair.element.id))
                }
            }
        }
    }

    private func metrics(_ summary: DashboardSummary) -> some View {
        // One column with accessibility text sizes, so long words are not cut.
        let columns = Array(
            repeating: GridItem(.flexible(), spacing: 8),
            count: dynamicTypeSize.isAccessibilitySize ? 1 : 2
        )
        return LazyVGrid(columns: columns, spacing: 8) {
            MetricTile(
                label: "Hoy",
                value: summary.totalToday,
                background: OtoGynTheme.primarySoft,
                foreground: OtoGynTheme.onPrimaryContainer,
                corner: .topLeading
            )
            MetricTile(
                label: "Completadas",
                value: summary.completedToday,
                background: OtoGynTheme.completedTile,
                foreground: OtoGynTheme.textPrimary,
                corner: .topTrailing
            )
            MetricTile(
                label: "Pendientes",
                value: summary.pendingToday,
                background: OtoGynTheme.pendingTile,
                foreground: OtoGynTheme.onPendingTile,
                corner: .bottomLeading
            )
            MetricTile(
                label: "Urgentes",
                value: summary.urgentToday,
                background: OtoGynTheme.urgentTile,
                foreground: OtoGynTheme.onUrgentTile,
                corner: .bottomTrailing
            )
        }
    }

    private var newAppointmentButton: some View {
        Button {
            viewModel.onIntent(.newAppointmentClicked)
        } label: {
            HStack(spacing: 10) {
                Image(systemName: "plus")
                    .font(.system(size: 20, weight: .semibold))
                    .accessibilityHidden(true)
                Text("Nueva cita")
                    .font(.body.weight(.bold))
            }
            .foregroundStyle(.white)
            .padding(.horizontal, 22)
            .padding(.vertical, 16)
            .frame(minHeight: 56)
            .background(OtoGynTheme.primary)
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
            .shadow(color: Color.black.opacity(0.18), radius: 10, x: 0, y: 4)
        }
        .buttonStyle(.plain)
    }
}

private enum MetricCorner {
    case topLeading
    case topTrailing
    case bottomLeading
    case bottomTrailing
}

private struct MetricTile: View {
    let label: String
    let value: Int
    let background: Color
    let foreground: Color
    let corner: MetricCorner

    @ScaledMetric(relativeTo: .largeTitle) private var numberSize: CGFloat = 32

    private var shape: UnevenRoundedRectangle {
        let large: CGFloat = 28
        let small: CGFloat = 10
        return UnevenRoundedRectangle(
            topLeadingRadius: corner == .topLeading ? large : small,
            bottomLeadingRadius: corner == .bottomLeading ? large : small,
            bottomTrailingRadius: corner == .bottomTrailing ? large : small,
            topTrailingRadius: corner == .topTrailing ? large : small,
            style: .continuous
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text("\(value)")
                .font(.system(size: numberSize, weight: .heavy))
                .foregroundStyle(foreground)
            Text(label)
                .font(.footnote.weight(.medium))
                .foregroundStyle(foreground)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, 12)
        .padding(.horizontal, 16)
        .background(background)
        .clipShape(shape)
        .accessibilityElement(children: .combine)
    }
}

private struct ActiveConsultationHero: View {
    let consultation: ActiveConsultation
    let onViewAppointment: (String) -> Void

    @ScaledMetric(relativeTo: .largeTitle) private var nameSize: CGFloat = 32

    private let shape = UnevenRoundedRectangle(
        topLeadingRadius: 44,
        bottomLeadingRadius: 12,
        bottomTrailingRadius: 44,
        topTrailingRadius: 44,
        style: .continuous
    )

    var body: some View {
        ZStack(alignment: .topTrailing) {
            OtoGynTheme.primary
            SoftStarShape()
                .fill(Color.white.opacity(0.12))
                .frame(width: 130, height: 130)
                .offset(x: 16, y: -18)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 14) {
                ActiveChip()
                Text(consultation.title)
                    .font(.system(size: nameSize, weight: .heavy))
                    .foregroundStyle(.white)
                    .fixedSize(horizontal: false, vertical: true)
                if let subtitle = consultation.subtitle {
                    Text(subtitle)
                        .font(.callout)
                        .foregroundStyle(OtoGynTheme.primarySoft)
                        .fixedSize(horizontal: false, vertical: true)
                }
                if let id = consultation.appointmentId {
                    Button {
                        onViewAppointment(id)
                    } label: {
                        Text("Ver cita")
                            .font(.headline.weight(.bold))
                            .foregroundStyle(OtoGynTheme.primary)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .background(OtoGynTheme.card)
                            .clipShape(Capsule())
                            .contentShape(Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.vertical, 22)
            .padding(.horizontal, 24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .clipShape(shape)
    }
}

private struct ActiveChip: View {
    var body: some View {
        HStack(spacing: 6) {
            Circle()
                .fill(OtoGynTheme.primary)
                .frame(width: 6, height: 6)
                .accessibilityHidden(true)
            Text("Consulta activa")
                .font(.footnote.weight(.bold))
                .foregroundStyle(OtoGynTheme.onPrimaryContainer)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
        .background(OtoGynTheme.primarySoft)
        .clipShape(Capsule())
    }
}

private struct AppointmentRow: View {
    let appointment: TodayAppointment
    let corners: AgendaRowCorners
    let action: () -> Void

    private var shape: UnevenRoundedRectangle {
        UnevenRoundedRectangle(
            topLeadingRadius: CGFloat(corners.top),
            bottomLeadingRadius: CGFloat(corners.bottom),
            bottomTrailingRadius: CGFloat(corners.bottom),
            topTrailingRadius: CGFloat(corners.top),
            style: .continuous
        )
    }

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Text(DashboardFormatting.appointmentStartTime(appointment.timeLabel))
                    .font(.subheadline.weight(.bold))
                    .foregroundStyle(OtoGynTheme.primary)
                    .lineLimit(1)
                    .padding(.horizontal, 6)
                    .padding(.vertical, 6)
                    .frame(minWidth: 56, minHeight: 48)
                    .background(OtoGynTheme.tonalSurface)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                VStack(alignment: .leading, spacing: 2) {
                    Text(appointment.patientName)
                        .font(.callout.weight(.medium))
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Text(appointment.serviceName)
                        .font(.footnote)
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
            .clipShape(shape)
            .contentShape(shape)
        }
        .buttonStyle(.plain)
    }
}

private struct UrgentBadge: View {
    var body: some View {
        Text("Urgente")
            .font(.caption.weight(.semibold))
            .foregroundStyle(.white)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(OtoGynTheme.urgentBadge)
            .clipShape(Capsule())
    }
}

/// A nine-point soft star used as the hero decoration.
private struct SoftStarShape: Shape {
    var points = 9
    var innerRatio: CGFloat = 0.72

    func path(in rect: CGRect) -> Path {
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let outerRadius = min(rect.width, rect.height) / 2
        let innerRadius = outerRadius * innerRatio
        let count = points * 2
        let vertices = (0..<count).map { index -> CGPoint in
            let radius = index % 2 == 0 ? outerRadius : innerRadius
            let angle = -CGFloat.pi / 2 + CGFloat(index) * .pi / CGFloat(points)
            return CGPoint(
                x: center.x + radius * cos(angle),
                y: center.y + radius * sin(angle)
            )
        }
        let midpoints = (0..<count).map { index -> CGPoint in
            let current = vertices[index]
            let next = vertices[(index + 1) % count]
            return CGPoint(x: (current.x + next.x) / 2, y: (current.y + next.y) / 2)
        }
        var path = Path()
        path.move(to: midpoints[count - 1])
        for index in 0..<count {
            path.addQuadCurve(to: midpoints[index], control: vertices[index])
        }
        path.closeSubpath()
        return path
    }
}
