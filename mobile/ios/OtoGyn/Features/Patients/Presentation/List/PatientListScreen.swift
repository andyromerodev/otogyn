import SwiftUI

enum PatientRoute: Hashable {
    case detail(id: String, hasUrgentAppointment: Bool)
}

struct PatientListScreen: View {
    @State private var viewModel: PatientListViewModel
    @State private var path: [PatientRoute] = []
    @State private var isCreating = false
    private let makeDetailViewModel: (String, Bool) -> PatientDetailViewModel
    private let makeFormViewModel: (String?) -> PatientFormViewModel

    init(
        viewModel: PatientListViewModel,
        makeDetailViewModel: @escaping (String, Bool) -> PatientDetailViewModel,
        makeFormViewModel: @escaping (String?) -> PatientFormViewModel
    ) {
        _viewModel = State(initialValue: viewModel)
        self.makeDetailViewModel = makeDetailViewModel
        self.makeFormViewModel = makeFormViewModel
    }

    /// Only from the list: a second quick tap does not stack another screen.
    static func push(_ route: PatientRoute, onto path: inout [PatientRoute]) {
        guard path.isEmpty else { return }
        path.append(route)
    }

    var body: some View {
        NavigationStack(path: $path) {
            ZStack(alignment: .bottomTrailing) {
                VStack(spacing: 0) {
                    SearchField(prompt: "Nombre o seguimiento...", text: search)
                        .padding(.horizontal, 16)
                        .padding(.top, 8)
                    filters
                    list
                }
                PrimaryExtendedFab(title: "Registrar paciente") {
                    viewModel.onIntent(.createClicked)
                }
                .padding(16)
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Pacientes")
            .hidesTabRootTitle()
            .navigationDestination(for: PatientRoute.self) { route in
                switch route {
                case let .detail(id, hasUrgentAppointment):
                    PatientDetailScreen(
                        viewModel: makeDetailViewModel(id, hasUrgentAppointment),
                        makeFormViewModel: { makeFormViewModel(id) },
                        onSaved: { viewModel.onIntent(.refresh) }
                    )
                }
            }
        }
        .fullScreenCover(isPresented: $isCreating) {
            PatientFormScreen(viewModel: makeFormViewModel(nil)) {
                viewModel.onIntent(.refresh)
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
                    guard !isCreating else { continue }
                    let patient = viewModel.state.patients.first { $0.id == id }
                    Self.push(
                        .detail(id: id, hasUrgentAppointment: patient?.hasUrgentAppointment ?? false),
                        onto: &path
                    )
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
                ForEach(PatientFilter.allCases, id: \.self) { filter in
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
                    LoadingSkeleton(variant: .patientList)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 8)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                ScrollView {
                    LazyVStack(spacing: 0) {
                        if viewModel.state.patients.isEmpty {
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
                                Array(viewModel.state.patients.enumerated()),
                                id: \.element.id
                            ) { pair in
                                row(
                                    for: pair.element,
                                    corners: GroupedRowLayout.corners(
                                        index: pair.offset,
                                        count: viewModel.state.patients.count
                                    )
                                )
                                .padding(.bottom, pair.offset == viewModel.state.patients.count - 1 ? 0 : 3)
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
            Text("No hay pacientes para mostrar.")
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
                .id("\(viewModel.state.patients.count)-\(viewModel.state.isLoading)")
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

    private func row(for patient: Patient, corners: GroupedRowCorners) -> some View {
        Button {
            viewModel.onIntent(.patientClicked(patient.id))
        } label: {
            HStack(spacing: 12) {
                InitialsAvatar(name: patient.fullName)
                VStack(alignment: .leading, spacing: 2) {
                    Text(patient.fullName)
                        .font(OtoGynTypography.rowTitle)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Text(patient.phone)
                        .font(OtoGynTypography.rowSecondary)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if patient.isUrgent || patient.hasUrgentAppointment {
                    UrgentBadge()
                }
            }
            .padding(.vertical, 12)
            .padding(.horizontal, 14)
            .frame(minHeight: 48)
            .background(OtoGynTheme.card)
            .clipShape(corners.shape)
            .contentShape(corners.shape)
        }
        .buttonStyle(.plain)
    }

    private func scrollToTop(_ proxy: ScrollViewProxy) {
        if let first = viewModel.state.patients.first {
            proxy.scrollTo(first.id, anchor: .top)
        }
    }

    private func title(of filter: PatientFilter) -> String {
        switch filter {
        case .all: "Todos (\(viewModel.state.allTotal))"
        case .today: "Hoy"
        case .urgent: "Urgentes"
        case .followUp: "Seguimiento"
        }
    }

    private var search: Binding<String> {
        Binding(get: { viewModel.state.search }, set: { viewModel.onIntent(.searchChanged($0)) })
    }
}
