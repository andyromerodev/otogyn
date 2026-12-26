import SwiftUI

struct PresurgicalDetailScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var viewModel: PresurgicalDetailViewModel
    @State private var openedPatient: String?
    private let patientDestination: (String) -> AnyView
    private let onChanged: () -> Void

    init(
        viewModel: PresurgicalDetailViewModel,
        patientDestination: @escaping (String) -> AnyView,
        onChanged: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.patientDestination = patientDestination
        self.onChanged = onChanged
    }

    private var state: PresurgicalDetailState { viewModel.state }

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Fichas prequirúrgicas",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver",
                isEnabled: !state.isMarking
            ) {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            content
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        .navigationDestination(item: $openedPatient, destination: patientDestination)
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: state.actionError) { _, error in
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .changed:
                    onChanged()
                case let .openPatient(id):
                    openedPatient = id
                }
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        if let form = state.form {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    header(form)
                    ForEach(FormsFormatting.presurgicalSections(form), id: \.title) { section in
                        FormsSectionView(section: section)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 24)
            }
        } else if let error = state.error {
            ErrorView(message: error) {
                viewModel.onIntent(.load)
            }
            Spacer()
        } else {
            ScrollView {
                LoadingSkeleton(variant: .patientDetail)
                    .padding(.horizontal, 16)
            }
        }
    }

    private func header(_ form: PresurgicalForm) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(form.fullName)
                .font(OtoGynTypography.sectionTitle)
            Text("\(form.proposedProcedure) · recibida \(FormsFormatting.longDateTime(form.createdAt))")
                .font(OtoGynTypography.detailSubtitle)
                .foregroundStyle(OtoGynTheme.textSecondary)
            FormsStatusBadge(
                label: FormsFormatting.presurgicalStatus(form.status),
                isWarning: form.status == "pending_review"
            )
            if form.patientId != nil {
                Button("Ver paciente vinculado") {
                    viewModel.onIntent(.patientClicked)
                }
                .frame(minHeight: 44)
            } else {
                Text("Sin paciente vinculado")
                    .font(OtoGynTypography.body)
                    .foregroundStyle(OtoGynTheme.textSecondary)
            }
            if form.status == "pending_review" {
                PrimaryButton(
                    title: state.isMarking ? "Guardando..." : "Marcar como revisada",
                    isEnabled: !state.isMarking
                ) {
                    viewModel.onIntent(.reviewClicked)
                }
            }
            if let error = state.actionError {
                Text(error)
                    .font(OtoGynTypography.body)
                    .foregroundStyle(OtoGynTheme.error)
            }
        }
    }
}
