import SwiftUI

struct PatientDetailScreen: View {
    @Environment(\.dismiss) private var dismiss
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
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Detalle del paciente",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver"
            ) {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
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
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 24)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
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
        PatientDetailHero(patient: patient)
        DetailGroup(
            items: [
                DetailItem(label: "Teléfono", value: patient.phone),
                DetailItem(label: "Email", value: patient.email),
                DetailItem(label: "Fecha de nacimiento", value: patient.birthDate?.displayText),
                DetailItem(label: "Documento", value: patient.documentId),
                DetailItem(label: "Notas administrativas", value: patient.administrativeNotes),
            ]
        )
        PrimaryButton(title: "Editar") {
            viewModel.onIntent(.editClicked)
        }
    }
}

private struct PatientDetailHero: View {
    let patient: Patient
    @ScaledMetric(relativeTo: .largeTitle) private var nameSize: CGFloat = 32

    private let shape = UnevenRoundedRectangle(
        topLeadingRadius: 44,
        bottomLeadingRadius: 12,
        bottomTrailingRadius: 44,
        topTrailingRadius: 44,
        style: .continuous
    )

    private var isUrgent: Bool {
        patient.isUrgent || patient.hasUrgentAppointment
    }

    var body: some View {
        ZStack(alignment: .topTrailing) {
            OtoGynTheme.primary
            SoftStarShape()
                .fill(Color.white.opacity(0.12))
                .frame(width: 130, height: 130)
                .offset(x: 16, y: -18)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 12) {
                if isUrgent {
                    UrgentBadge()
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(patient.fullName)
                        .font(.system(size: nameSize, weight: .heavy))
                        .foregroundStyle(.white)
                        .fixedSize(horizontal: false, vertical: true)
                        .textSelection(.enabled)
                    Text(patient.phone)
                        .font(OtoGynTypography.detailSubtitle)
                        .foregroundStyle(OtoGynTheme.primarySoft)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.vertical, 24)
            .padding(.horizontal, 24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .clipShape(shape)
    }
}
