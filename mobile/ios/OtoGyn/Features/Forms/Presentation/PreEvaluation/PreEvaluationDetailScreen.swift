import PDFKit
import SwiftUI

struct PreEvaluationDetailScreen: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var viewModel: PreEvaluationDetailViewModel
    @State private var openedPatient: String?
    private let patientDestination: (String) -> AnyView
    private let onChanged: () -> Void
    private let onPatientCreated: () -> Void

    init(
        viewModel: PreEvaluationDetailViewModel,
        patientDestination: @escaping (String) -> AnyView,
        onChanged: @escaping () -> Void,
        onPatientCreated: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.patientDestination = patientDestination
        self.onChanged = onChanged
        self.onPatientCreated = onPatientCreated
    }

    private var state: PreEvaluationDetailState { viewModel.state }

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Pre-evaluación médica",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver",
                isEnabled: !state.isBusy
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
        .sheet(isPresented: pickerPresented) {
            picker
        }
        .fullScreenCover(isPresented: attachmentPresented) {
            if let attachment = state.attachment {
                AttachmentViewer(attachment: attachment) {
                    viewModel.onIntent(.attachmentClosed)
                }
            }
        }
        .alert(confirmationTitle, isPresented: confirmationPresented, presenting: state.confirmation) { confirmation in
            Button("Cancelar", role: .cancel) { viewModel.onIntent(.confirmationDismissed) }
            Button(
                confirmation == .delete ? "Eliminar" : "Crear paciente",
                role: confirmation == .delete ? .destructive : nil
            ) {
                viewModel.onIntent(.confirmed(confirmation))
            }
        } message: { confirmation in
            Text(confirmationMessage(confirmation))
        }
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
                case .patientCreated:
                    onPatientCreated()
                case .deleted:
                    onChanged()
                    dismiss()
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
                    if !form.understandsVirtualConditions {
                        virtualWarning
                    }
                    ForEach(FormsFormatting.preEvaluationSections(form), id: \.title) { section in
                        FormsSectionView(section: section) {
                            extra(for: section, form: form)
                        }
                    }
                    actions(form)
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

    private func header(_ form: PreEvaluationForm) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(form.fullName)
                .font(OtoGynTypography.sectionTitle)
            Text("Enviado el \(FormsFormatting.longDateTime(form.createdAt))")
                .font(OtoGynTypography.detailSubtitle)
                .foregroundStyle(OtoGynTheme.textSecondary)
        }
    }

    private var virtualWarning: some View {
        Text("⚠️ **Atención:** El paciente indicó en el formulario que NO comprende las condiciones de la atención virtual. Se recomienda contactarlo antes de la cita para orientarle y confirmar si requiere consulta presencial.")
            .font(OtoGynTypography.body)
            .foregroundStyle(OtoGynTheme.onUrgentTile)
            .padding(14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(OtoGynTheme.urgentTile)
            .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }

    /// The WhatsApp link goes with section 1 and the files with section 3.
    @ViewBuilder
    private func extra(for section: FormsSection, form: PreEvaluationForm) -> some View {
        if section.title.hasPrefix("1."), let url = FormsFormatting.whatsAppURL(phone: form.phone) {
            Button("Abrir WhatsApp ↗") { openURL(url) }
                .frame(minHeight: 44)
        }
        if section.title.hasPrefix("3.") {
            attachments(form)
        }
    }

    private func attachments(_ form: PreEvaluationForm) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Archivos adjuntos (exámenes, recetas, informes)")
                .font(OtoGynTypography.detailLabel)
                .foregroundStyle(OtoGynTheme.primary)
            if form.attachmentKeys.isEmpty {
                Text("No se adjuntaron archivos.")
                    .font(OtoGynTypography.detailValue)
                    .foregroundStyle(OtoGynTheme.textSecondary)
            }
            ForEach(Array(form.attachmentKeys.enumerated()), id: \.element) { index, key in
                Button {
                    viewModel.onIntent(.attachmentClicked(key))
                } label: {
                    HStack(spacing: 12) {
                        Image(systemName: "doc.text")
                            .accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Documento / Examen #\(index + 1)")
                                .font(OtoGynTypography.rowTitle)
                            Text("Clic para abrir o descargar")
                                .font(OtoGynTypography.rowSecondary)
                                .foregroundStyle(OtoGynTheme.textSecondary)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        if state.openingAttachmentKey == key {
                            ProgressView()
                        } else {
                            Text("Ver archivo ↗")
                                .font(OtoGynTypography.chip)
                                .foregroundStyle(OtoGynTheme.primary)
                        }
                    }
                    .padding(14)
                    .background(OtoGynTheme.card)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .disabled(state.openingAttachmentKey != nil)
            }
        }
    }

    private func actions(_ form: PreEvaluationForm) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            FormsStatusBadge(
                label: FormsFormatting.detailStatus(form.status),
                isWarning: form.status == "pending_review"
            )
            if form.patientId != nil {
                Text("Vinculado a")
                    .font(OtoGynTypography.detailLabel)
                    .foregroundStyle(OtoGynTheme.primary)
                Button(state.patientName ?? FormsFormatting.empty) {
                    viewModel.onIntent(.patientClicked)
                }
                .font(OtoGynTypography.rowTitle)
                .frame(minHeight: 44)
            } else {
                Text("Este formulario aún no está vinculado a ningún paciente.")
                    .font(OtoGynTypography.body)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                PrimaryButton(title: "Vincular a paciente existente", isEnabled: !state.isBusy) {
                    viewModel.onIntent(.linkClicked)
                }
                tonalButton(
                    "Crear paciente desde este formulario",
                    color: OtoGynTheme.primary,
                    background: OtoGynTheme.tonalSurface
                ) {
                    viewModel.onIntent(.createPatientClicked)
                }
            }
            Divider()
            tonalButton("Eliminar pre-evaluación", color: OtoGynTheme.error, background: OtoGynTheme.errorSoft) {
                viewModel.onIntent(.deleteClicked)
            }
            if state.isBusy {
                ProgressView().frame(maxWidth: .infinity)
            }
            if let error = state.actionError {
                Text(error)
                    .font(OtoGynTypography.body)
                    .foregroundStyle(OtoGynTheme.error)
            }
        }
    }

    private func tonalButton(
        _ title: String, color: Color, background: Color, action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Text(title)
                .font(OtoGynTypography.buttonLabel)
                .multilineTextAlignment(.center)
                .foregroundStyle(color)
                .padding(.horizontal, 16)
                .frame(maxWidth: .infinity, minHeight: 56)
                .background(background)
                .clipShape(Capsule())
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .disabled(state.isBusy)
        .opacity(state.isBusy ? 0.5 : 1)
    }

    private var picker: some View {
        PickerDialog(
            title: "Vincular a paciente existente",
            searchLabel: "Buscar por nombre...",
            search: Binding(
                get: { state.patientSearch },
                set: { viewModel.onIntent(.patientSearchChanged($0)) }
            ),
            isLoading: state.isLoadingPatients,
            error: state.patientsError,
            emptyMessage: "No se encontraron pacientes.",
            options: state.patientOptions,
            optionKey: \.id,
            optionLabel: { $0.fullName },
            onOptionSelected: { viewModel.onIntent(.patientSelected($0)) },
            onRetry: { viewModel.onIntent(.patientSearchRetried) },
            onDismiss: { viewModel.onIntent(.pickerClosed) }
        )
    }

    private var confirmationTitle: String {
        state.confirmation == .delete ? "¿Eliminar paciente de pre-evaluación?" : "Crear paciente"
    }

    private func confirmationMessage(_ confirmation: PreEvaluationConfirmation) -> String {
        switch confirmation {
        case .createPatient:
            "Se creará un nuevo paciente con el nombre, fecha de nacimiento, teléfono y email de este formulario. ¿Deseas continuar?"
        case .delete:
            "¿Estás seguro de que deseas eliminar la pre-evaluación de \(state.form?.fullName ?? "este paciente")? Esta acción no se puede deshacer."
        }
    }

    private var confirmationPresented: Binding<Bool> {
        // The buttons send the intent; dismissing only happens through them.
        Binding(get: { state.confirmation != nil }, set: { _ in })
    }

    private var pickerPresented: Binding<Bool> {
        Binding(
            get: { state.isPickerOpen },
            set: { if !$0 { viewModel.onIntent(.pickerClosed) } }
        )
    }

    private var attachmentPresented: Binding<Bool> {
        Binding(
            get: { state.attachment != nil },
            set: { if !$0 { viewModel.onIntent(.attachmentClosed) } }
        )
    }
}

/// Renders from memory and offers no export, so the file never leaves the app.
private struct AttachmentViewer: View {
    let attachment: FormAttachment
    let onClose: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(title: "Archivo adjunto", systemImage: "xmark", accessibilityLabel: "Cerrar", action: onClose)
                .padding(16)
            if attachment.kind == .pdf {
                PdfView(data: attachment.data)
            } else if let image = UIImage(data: attachment.data) {
                ScrollView([.horizontal, .vertical]) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFit()
                        .containerRelativeFrame([.horizontal, .vertical])
                }
            } else {
                Text("No se pudo abrir el archivo.")
                Spacer()
            }
        }
        .otoGynTheme()
    }
}

private struct PdfView: UIViewRepresentable {
    let data: Data

    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.autoScales = true
        view.document = PDFDocument(data: data)
        return view
    }

    func updateUIView(_ view: PDFView, context: Context) {}
}
