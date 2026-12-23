import SwiftUI

enum AppointmentRoute: Hashable {
    case detail(id: String)
}

struct AppointmentListScreen: View {
    @State private var viewModel: AppointmentListViewModel
    @State private var path: [AppointmentRoute] = []
    @State private var isCreating = false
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
            VStack(spacing: 0) {
                filters
                list
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Citas")
            .searchable(
                text: search,
                placement: .navigationBarDrawer(displayMode: .always),
                prompt: "Buscar por paciente, servicio, motivo o notas"
            )
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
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
            .safeAreaInset(edge: .bottom) {
                PrimaryButton(title: "Nueva cita") {
                    viewModel.onIntent(.createClicked)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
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
                    let isSelected = viewModel.state.filter == filter
                    Button {
                        viewModel.onIntent(.filterSelected(filter))
                    } label: {
                        Text(title(of: filter))
                            .font(.subheadline.weight(.semibold))
                            .padding(.horizontal, 14)
                            .frame(minHeight: 44)
                            .foregroundStyle(isSelected ? Color.white : OtoGynTheme.textPrimary)
                            .background(isSelected ? OtoGynTheme.primary : OtoGynTheme.primarySoft)
                            .clipShape(Capsule())
                    }
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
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
                List {
                    if viewModel.state.appointments.isEmpty {
                        emptyContent
                            .listRowBackground(Color.clear)
                            .listRowSeparator(.hidden)
                    } else {
                        if let error = viewModel.state.error {
                            ErrorView(message: error) {
                                viewModel.onIntent(.refresh)
                            }
                            .listRowBackground(Color.clear)
                        }

                        ForEach(viewModel.state.appointments) { appointment in
                            row(for: appointment)
                        }

                        if viewModel.state.canLoadMore {
                            nextPage
                        }
                    }
                }
                .listStyle(.plain)
                .scrollContentBackground(.hidden)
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
                .listRowBackground(Color.clear)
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
            .listRowBackground(Color.clear)
        }
    }

    private func row(for appointment: Appointment) -> some View {
        Button {
            viewModel.onIntent(.appointmentClicked(appointment.id))
        } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text(appointment.patientName)
                    .font(.headline)
                Text(
                    AppointmentFormatting.listSubtitle(
                        serviceName: appointment.serviceName,
                        startAt: appointment.startAt,
                        timeLabel: appointment.timeLabel
                    )
                )
                .font(.subheadline)
                .foregroundStyle(OtoGynTheme.textSecondary)
                HStack(spacing: 8) {
                    if appointment.isUrgent {
                        Text("Urgente")
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .foregroundStyle(.white)
                            .background(OtoGynTheme.error)
                            .clipShape(Capsule())
                    }
                    Text(
                        AppointmentFormatting.statusText(
                            appointment.status,
                            apiStatusLabel: appointment.statusLabel
                        )
                    )
                    .font(.caption.weight(.semibold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .foregroundStyle(OtoGynTheme.primary)
                        .background(OtoGynTheme.primarySoft)
                        .clipShape(Capsule())
                }
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .listRowBackground(Color.clear)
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
