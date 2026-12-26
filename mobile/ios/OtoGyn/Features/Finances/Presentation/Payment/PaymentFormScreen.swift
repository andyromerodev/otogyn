import SwiftUI

/// Presented as a full screen cover: the only way out is "Cancelar", which confirms unsaved changes.
struct PaymentFormScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var viewModel: PaymentFormViewModel
    @State private var isConfirmingDiscard = false
    private let onSaved: () -> Void

    init(viewModel: PaymentFormViewModel, onSaved: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSaved = onSaved
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                ScreenTopBar(
                    title: "Registrar pago",
                    systemImage: "xmark",
                    accessibilityLabel: "Cancelar",
                    isEnabled: !viewModel.state.isSaving
                ) {
                    leave()
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)

                form
            }
            .background(OtoGynTheme.background)
            .toolbar(.hidden, for: .navigationBar)
            .alert("¿Descartar los cambios?", isPresented: $isConfirmingDiscard) {
                Button("Descartar", role: .destructive) { dismiss() }
                Button("Seguir editando", role: .cancel) {}
            }
            .sheet(isPresented: patientPickerPresented) {
                patientPicker
            }
            .interactiveDismissDisabled(viewModel.state.isSaving)
        }
        .otoGynTheme()
        .onChange(of: viewModel.state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .saved:
                    onSaved()
                    dismiss()
                }
            }
        }
    }

    private func leave() {
        if viewModel.state.isSaving { return }
        if viewModel.hasUnsavedChanges {
            isConfirmingDiscard = true
        } else {
            dismiss()
        }
    }

    private var form: some View {
        ScrollView {
            VStack(spacing: 12) {
                FormField(label: "Concepto", text: binding(\.concept) { .conceptChanged($0) })

                FormField(
                    label: "Monto (S/)",
                    text: binding(\.amount) { .amountChanged($0) },
                    keyboardType: .decimalPad
                )
                .autocorrectionDisabled()

                methodSection

                DatePickerField(
                    label: "Fecha de pago",
                    date: viewModel.state.date,
                    value: AppointmentFormatting.dateDisplay(viewModel.state.date)
                ) {
                    viewModel.onIntent(.dateSelected($0))
                }

                patientSection

                FormField(
                    label: "Notas",
                    placeholder: "Opcional",
                    text: binding(\.notes) { .notesChanged($0) },
                    axis: .vertical
                )
                .autocorrectionDisabled()

                if let error = viewModel.state.error {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(OtoGynTheme.error)
                        .multilineTextAlignment(.center)
                }

                PrimaryButton(
                    title: viewModel.state.isSaving ? "Guardando..." : "Guardar pago",
                    isEnabled: !viewModel.state.isSaving
                ) {
                    viewModel.onIntent(.save)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 16)
            .padding(.bottom, 24)
            .disabled(viewModel.state.isSaving)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var methodSection: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Método")
                .font(OtoGynTypography.fieldLabel)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityAddTraits(.isHeader)
            // Chips scroll sideways, so "Transferencia" is never broken.
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(PaymentMethod.allCases, id: \.self) { method in
                        OtoGynFilterChip(
                            label: FinanceFormatting.methodLabel(method),
                            isSelected: viewModel.state.method == method
                        ) {
                            viewModel.onIntent(.methodChanged(method))
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var patientSection: some View {
        VStack(alignment: .leading, spacing: 0) {
            FormPickerField(
                label: "Paciente",
                value: viewModel.state.patientId == nil ? "Opcional" : viewModel.state.patientName,
                isPlaceholder: viewModel.state.patientId == nil,
                systemImage: "chevron.down"
            ) {
                viewModel.onIntent(.patientPickerOpened)
            }
            if viewModel.state.patientId != nil {
                Button("Quitar paciente") {
                    viewModel.onIntent(.patientCleared)
                }
                .font(.subheadline.weight(.bold))
                .frame(minHeight: 44)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var patientPickerPresented: Binding<Bool> {
        Binding(
            get: { viewModel.state.isPatientPickerOpen },
            set: { presented in
                if !presented {
                    viewModel.onIntent(.patientPickerClosed)
                }
            }
        )
    }

    private var patientPicker: some View {
        PickerDialog(
            title: "Seleccionar paciente",
            searchLabel: "Buscar paciente por nombre",
            search: binding(\.patientSearch) { .patientSearchChanged($0) },
            isLoading: viewModel.state.isLoadingPatients,
            error: viewModel.state.patientsError,
            emptyMessage: "No se encontraron pacientes con ese nombre.",
            options: viewModel.state.patientOptions,
            optionKey: \.id,
            optionLabel: { $0.fullName },
            onOptionSelected: { viewModel.onIntent(.patientSelected($0)) },
            onRetry: { viewModel.onIntent(.patientPickerOpened) },
            onDismiss: { viewModel.onIntent(.patientPickerClosed) }
        )
    }

    private func binding<Value>(
        _ keyPath: KeyPath<PaymentFormState, Value>,
        _ intent: @escaping (Value) -> PaymentFormIntent
    ) -> Binding<Value> {
        Binding(get: { viewModel.state[keyPath: keyPath] }, set: { viewModel.onIntent(intent($0)) })
    }
}
