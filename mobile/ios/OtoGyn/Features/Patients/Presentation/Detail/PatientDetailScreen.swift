import SwiftUI

struct PatientDetailScreen: View {
    @State private var viewModel: PatientDetailViewModel
    @State private var isEditing = false
    private let makeFormViewModel: () -> PatientFormViewModel
    private let onSaved: () -> Void

    init(
        viewModel: PatientDetailViewModel,
        makeFormViewModel: @escaping () -> PatientFormViewModel,
        onSaved: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.makeFormViewModel = makeFormViewModel
        self.onSaved = onSaved
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if let error = viewModel.state.error {
                    ErrorView(message: error) {
                        viewModel.onIntent(.load)
                    }
                }

                if let patient = viewModel.state.patient {
                    details(of: patient)
                } else if viewModel.state.showSkeleton {
                    LoadingSkeleton(variant: .patientDetail)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(OtoGynTheme.background)
        .navigationTitle("Detalle del paciente")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button("Editar") {
                    viewModel.onIntent(.editClicked)
                }
                .disabled(viewModel.state.patient == nil)
            }
        }
        .fullScreenCover(isPresented: $isEditing) {
            PatientFormScreen(viewModel: makeFormViewModel()) {
                viewModel.onIntent(.load)
                onSaved()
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
                case .openEdit:
                    isEditing = true
                }
            }
        }
    }

    @ViewBuilder
    private func details(of patient: Patient) -> some View {
        if patient.isUrgent || patient.hasUrgentAppointment {
            Text("Urgente")
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .foregroundStyle(.white)
                .background(OtoGynTheme.error)
                .clipShape(Capsule())
        }
        field("Nombre completo", patient.fullName)
        field("Teléfono", patient.phone)
        field("Email", patient.email)
        field("Fecha de nacimiento", patient.birthDate?.displayText)
        field("Documento", patient.documentId)
        field("Notas administrativas", patient.administrativeNotes)
    }

    private func field(_ label: String, _ value: String?) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textSecondary)
            Text(value ?? "No registrado")
                .font(.body)
                .textSelection(.enabled)
        }
        .accessibilityElement(children: .combine)
    }
}
