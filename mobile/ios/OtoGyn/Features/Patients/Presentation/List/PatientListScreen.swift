import SwiftUI

private enum PatientRoute: Hashable {
    case detail(String)
    case create
}

struct PatientListScreen: View {
    @State private var viewModel: PatientListViewModel
    @State private var path: [PatientRoute] = []

    init(viewModel: PatientListViewModel) {
        _viewModel = State(initialValue: viewModel)
    }

    var body: some View {
        NavigationStack(path: $path) {
            VStack(spacing: 0) {
                filters
                list
            }
            .safeAreaInset(edge: .bottom) {
                PrimaryButton(title: "Registrar paciente") {
                    viewModel.onIntent(.createClicked)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Pacientes")
            .searchable(
                text: search,
                placement: .navigationBarDrawer(displayMode: .always),
                prompt: "Nombre o seguimiento..."
            )
            .autocorrectionDisabled()
            .textInputAutocapitalization(.never)
            // Placeholders until task 9.
            .navigationDestination(for: PatientRoute.self) { route in
                switch route {
                case .detail:
                    placeholder(title: "Detalle del paciente")
                case .create:
                    placeholder(title: "Registrar paciente")
                }
            }
        }
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: path) { old, new in
            // Back from the detail or the registration: the data may have changed.
            if new.isEmpty, !old.isEmpty {
                viewModel.onIntent(.refresh)
            }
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
                    path.append(.detail(id))
                case .openCreate:
                    path.append(.create)
                }
            }
        }
    }

    private var filters: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(PatientFilter.allCases, id: \.self) { filter in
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
            List {
                if viewModel.state.patients.isEmpty {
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

                    ForEach(viewModel.state.patients) { patient in
                        row(for: patient)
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
                .id("\(viewModel.state.patients.count)-\(viewModel.state.isLoading)")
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

    private func row(for patient: Patient) -> some View {
        Button {
            viewModel.onIntent(.patientClicked(patient.id))
        } label: {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(patient.fullName)
                        .font(.headline)
                    Text(patient.phone)
                        .font(.subheadline)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                Spacer()
                if patient.isUrgent || patient.hasUrgentAppointment {
                    Text("Urgente")
                        .font(.caption.weight(.semibold))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .foregroundStyle(.white)
                        .background(OtoGynTheme.error)
                        .clipShape(Capsule())
                }
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .listRowBackground(Color.clear)
    }

    private func placeholder(title: String) -> some View {
        Text("Próximamente")
            .navigationTitle(title)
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
