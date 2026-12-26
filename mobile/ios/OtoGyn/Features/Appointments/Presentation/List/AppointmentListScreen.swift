import SwiftUI

enum AppointmentRoute: Hashable {
    case detail(id: String)
}

struct AppointmentListScreen: View {
    @State private var viewModel: AppointmentListViewModel
    @State private var path: [AppointmentRoute] = []
    @State private var isCreating = false
    /// Grows with Dynamic Type so the status chip stays on one line.
    @ScaledMetric(relativeTo: .caption2) private var statusColumnWidth: CGFloat = 96
    private let makeDetailViewModel: (String) -> AppointmentDetailViewModel
    private let makeFormViewModel: (String?) -> AppointmentFormViewModel
    private let onAppointmentChanged: () -> Void

    init(
        viewModel: AppointmentListViewModel,
        makeDetailViewModel: @escaping (String) -> AppointmentDetailViewModel,
        makeFormViewModel: @escaping (String?) -> AppointmentFormViewModel,
        onAppointmentChanged: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.makeDetailViewModel = makeDetailViewModel
        self.makeFormViewModel = makeFormViewModel
        self.onAppointmentChanged = onAppointmentChanged
    }

    /// Only from the list: a second quick tap does not stack another screen.
    static func push(_ route: AppointmentRoute, onto path: inout [AppointmentRoute]) {
        guard path.isEmpty else { return }
        path.append(route)
    }

    var body: some View {
        NavigationStack(path: $path) {
            ZStack(alignment: .bottomTrailing) {
                VStack(spacing: 0) {
                    SearchField(prompt: "Buscar por paciente, servicio, motivo o notas", text: search)
                        .padding(.horizontal, 16)
                        .padding(.top, 8)
                    filters
                    list
                }
                PrimaryExtendedFab(title: "Nueva cita") {
                    viewModel.onIntent(.createClicked)
                }
                .padding(16)
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Citas")
            .hidesTabRootTitle()
            .navigationDestination(for: AppointmentRoute.self) { route in
                switch route {
                case let .detail(id):
                    AppointmentDetailScreen(
                        viewModel: makeDetailViewModel(id),
                        makeFormViewModel: { makeFormViewModel(id) },
                        onAppointmentChanged: onAppointmentChanged
                    )
                }
            }
        }
        .fullScreenCover(isPresented: $isCreating) {
            AppointmentFormScreen(viewModel: makeFormViewModel(nil)) {
                onAppointmentChanged()
            }
        }
        .task {
            viewModel.onIntent(.load)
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
                    Self.push(.detail(id: id), onto: &path)
                case .openCreate:
                    if path.isEmpty {
                        isCreating = true
                    }
                }
            }
        }
    }

    private var filters: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(AppointmentFilter.allCases, id: \.self) { filter in
                    OtoGynFilterChip(
                        label: title(of: filter),
                        isSelected: viewModel.state.filter == filter
                    ) {
                        viewModel.onIntent(.filterSelected(filter))
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 4)
        }
    }

    private var list: some View {
        ScrollViewReader { proxy in
            if viewModel.state.showSkeleton {
                ScrollView {
                    LoadingSkeleton(variant: .appointmentList)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                ScrollView {
                    LazyVStack(spacing: 0) {
                        if viewModel.state.appointments.isEmpty {
                            emptyContent
                                .padding(.vertical, 24)
                                .frame(maxWidth: .infinity)
                        } else {
                            if let error = viewModel.state.error {
                                ErrorView(message: error) {
                                    viewModel.onIntent(.refresh)
                                }
                                .padding(.bottom, 8)
                            }

                            ForEach(
                                Array(viewModel.state.appointments.enumerated()),
                                id: \.element.id
                            ) { pair in
                                row(for: pair.element)
                                    .padding(.bottom, pair.offset == viewModel.state.appointments.count - 1 ? 0 : 10)
                                .id(pair.element.id)
                            }

                            if viewModel.state.canLoadMore {
                                nextPage
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                    .padding(.bottom, 104)
                }
                .scrollDismissesKeyboard(.immediately)
                .refreshable {
                    viewModel.onIntent(.refresh)
                    await viewModel.loadTask?.value
                }
                .onChange(of: viewModel.state.search) { scrollToTop(proxy) }
                .onChange(of: viewModel.state.filter) { scrollToTop(proxy) }
            }
        }
    }

    @ViewBuilder
    private var emptyContent: some View {
        if viewModel.state.isLoading {
            LoadingView()
                .frame(maxWidth: .infinity)
        } else if let error = viewModel.state.error {
            ErrorView(message: error) {
                viewModel.onIntent(.load)
            }
        } else {
            Text(
                viewModel.state.allTotal == 0
                    ? "Aún no hay citas registradas."
                    : "No se encontraron citas con estos filtros."
            )
            .font(OtoGynTypography.emptyState)
            .foregroundStyle(OtoGynTheme.textSecondary)
            .frame(maxWidth: .infinity)
        }
    }

    /// Loads by itself when reached. After a failure it waits for a tap.
    @ViewBuilder
    private var nextPage: some View {
        if viewModel.state.error == nil {
            ProgressView()
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                // A new identity makes it ask again if it is still visible after a load.
                .id("\(viewModel.state.appointments.count)-\(viewModel.state.isLoading)")
                .onAppear {
                    viewModel.onIntent(.loadMore)
                }
        } else {
            Button("Cargar más") {
                viewModel.onIntent(.loadMore)
            }
            .frame(maxWidth: .infinity, minHeight: 44)
            .padding(.vertical, 12)
        }
    }

    private func row(for appointment: Appointment) -> some View {
        let shape = RoundedRectangle(cornerRadius: 16, style: .continuous)
        let date = AppointmentFormatting.dateBox(appointment.startAt)
        return Button {
            viewModel.onIntent(.appointmentClicked(appointment.id))
        } label: {
            HStack(spacing: 12) {
                ScheduleBox {
                    Text(date.day)
                        .font(OtoGynTypography.dateDay)
                        .foregroundStyle(OtoGynTheme.primary)
                        .lineLimit(1)
                    if !date.month.isEmpty {
                        Text(date.month)
                            .font(OtoGynTypography.dateMonth)
                            .foregroundStyle(OtoGynTheme.primary)
                            .lineLimit(1)
                    }
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(appointment.patientName)
                        .font(OtoGynTypography.rowTitle)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Text(appointment.serviceName)
                    .font(OtoGynTypography.rowSecondary)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                timeAndStatus(for: appointment)
            }
            .padding(12)
            .frame(minHeight: 48)
            .background(OtoGynTheme.card)
            .clipShape(shape)
            .overlay(shape.stroke(OtoGynTheme.tonalSurface, lineWidth: 1))
            .shadow(color: .black.opacity(0.05), radius: 2, y: 1)
            .contentShape(shape)
        }
        .buttonStyle(.plain)
    }

    /// The right column of a card: start time above the status chip, both centered.
    private func timeAndStatus(for appointment: Appointment) -> some View {
        VStack(spacing: 6) {
            if let time = AppointmentFormatting.listTime(
                status: appointment.status,
                timeLabel: appointment.timeLabel
            ) {
                HStack(spacing: 4) {
                    Image(systemName: "clock")
                        .font(OtoGynTypography.rowTime)
                        .foregroundStyle(OtoGynTheme.primary)
                        .accessibilityHidden(true)
                    Text(time)
                        .font(OtoGynTypography.rowTime)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                }
            }
            if appointment.isUrgent && appointment.status != .cancelled {
                UrgentBadge(fillsWidth: true)
            } else {
                AppointmentStatusBadge(
                    label: AppointmentFormatting.statusText(
                        appointment.status,
                        apiStatusLabel: appointment.statusLabel
                    ),
                    status: appointment.status.wire,
                    fillsWidth: true
                )
            }
        }
        .frame(width: min(statusColumnWidth, 150))
    }

    private func scrollToTop(_ proxy: ScrollViewProxy) {
        if let first = viewModel.state.appointments.first {
            proxy.scrollTo(first.id, anchor: .top)
        }
    }

    private func title(of filter: AppointmentFilter) -> String {
        switch filter {
        case .all: "Todas (\(viewModel.state.allTotal))"
        case .today: "Hoy"
        case .currentWeek: "Esta semana"
        case .lastWeek: "Semana pasada"
        case .currentMonth: "Este mes"
        case .lastMonth: "Mes pasado"
        }
    }

    private var search: Binding<String> {
        Binding(get: { viewModel.state.search }, set: { viewModel.onIntent(.searchChanged($0)) })
    }
}
