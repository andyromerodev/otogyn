import SwiftUI

/// Presented as a full screen cover: the only way out is "Cancelar", which confirms unsaved changes.
struct PatientFormScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var viewModel: PatientFormViewModel
    @State private var isConfirmingDiscard = false
    @State private var isPickingDate = false
    /// `nil` until there is a date, saved or chosen in the picker.
    @State private var pickedDate: Date?
    private let onSaved: () -> Void

    init(viewModel: PatientFormViewModel, onSaved: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSaved = onSaved
    }

    /// Shared by the picker and the conversion.
    private var calendar: Calendar {
        BirthDate.calendar(timeZone: .current)
    }

    private var isEditing: Bool {
        viewModel.state.patientId != nil
    }

    var body: some View {
        NavigationStack {
            content
                .background(OtoGynTheme.background)
                .navigationTitle(isEditing ? "Editar paciente" : "Registrar paciente")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancelar") {
                            if viewModel.hasUnsavedChanges {
                                isConfirmingDiscard = true
                            } else {
                                dismiss()
                            }
                        }
                        // Leaving now would lose the result of the save.
                        .disabled(viewModel.state.isSaving)
                    }
                }
                .alert("¿Descartar los cambios?", isPresented: $isConfirmingDiscard) {
                    Button("Descartar", role: .destructive) { dismiss() }
                    Button("Seguir editando", role: .cancel) {}
                }
                .sheet(isPresented: $isPickingDate) {
                    datePicker
                }
        }
        .otoGynTheme()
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
                case .saved:
                    onSaved()
                    dismiss()
                }
            }
        }
    }

    @ViewBuilder
    private var content: some View {
        if viewModel.state.isReady {
            form
        } else if viewModel.state.showSkeleton {
            ScrollView {
                LoadingSkeleton(variant: .patientForm)
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        } else if let error = viewModel.state.error {
            ErrorView(message: error) {
                viewModel.onIntent(.load)
            }
            .frame(maxHeight: .infinity)
        }
    }

    private var form: some View {
        ScrollView {
            VStack(spacing: 16) {
                FormField(label: "Nombre completo", text: binding(\.fullName) { .fullNameChanged($0) })
                    .textContentType(.name)
                    .textInputAutocapitalization(.words)
                    .autocorrectionDisabled()

                FormField(label: "Teléfono", text: binding(\.phone) { .phoneChanged($0) }, keyboardType: .phonePad)

                FormField(label: "Email", text: binding(\.email) { .emailChanged($0) }, keyboardType: .emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

                birthDateField

                FormField(label: "Documento", text: binding(\.documentId) { .documentIdChanged($0) })
                    .autocorrectionDisabled()

                FormField(
                    label: "Notas administrativas",
                    text: binding(\.administrativeNotes) { .notesChanged($0) },
                    axis: .vertical
                )
                .autocorrectionDisabled()

                Toggle("Marcar paciente como urgente", isOn: binding(\.isUrgent) { .urgentChanged($0) })
                    .frame(minHeight: 44)

                if let error = viewModel.state.error {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(OtoGynTheme.error)
                        .multilineTextAlignment(.center)
                }

                PrimaryButton(title: saveTitle, isEnabled: !viewModel.state.isSaving) {
                    viewModel.onIntent(.save)
                }
            }
            .padding(16)
            .disabled(viewModel.state.isSaving)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var saveTitle: String {
        if viewModel.state.isSaving {
            return "Guardando..."
        }
        return isEditing ? "Guardar cambios" : "Registrar paciente"
    }

    private var birthDateField: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Fecha de nacimiento")
                .font(.subheadline.weight(.semibold))

            HStack {
                Button(viewModel.state.birthDate?.displayText ?? "Seleccionar fecha") {
                    pickedDate = viewModel.state.birthDate?.date(in: calendar)
                    isPickingDate = true
                }
                .frame(minHeight: 44)
                .accessibilityLabel("Fecha de nacimiento")
                .accessibilityValue(viewModel.state.birthDate?.displayText ?? "Seleccionar fecha")

                Spacer()

                if viewModel.state.birthDate != nil {
                    Button("Borrar fecha") {
                        viewModel.onIntent(.birthDateChanged(nil))
                    }
                    .frame(minHeight: 44)
                }
            }
        }
    }

    /// The date changes only with "Aceptar".
    private var datePicker: some View {
        NavigationStack {
            DatePicker("Fecha de nacimiento", selection: pickerSelection, displayedComponents: .date)
                .datePickerStyle(.wheel)
                .labelsHidden()
                .environment(\.calendar, calendar)
                .environment(\.timeZone, calendar.timeZone)
                .environment(\.locale, Locale(identifier: "es_PE"))
                .navigationTitle("Fecha de nacimiento")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancelar") { isPickingDate = false }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Aceptar") {
                            if let intent = PatientFormIntent.accepting(pickedDate, calendar: calendar) {
                                viewModel.onIntent(intent)
                            }
                            isPickingDate = false
                        }
                    }
                }
        }
        .presentationDetents([.medium])
    }

    /// The wheel shows today without a date, but only a choice counts.
    private var pickerSelection: Binding<Date> {
        Binding(get: { pickedDate ?? Date() }, set: { pickedDate = $0 })
    }

    private func binding<Value>(
        _ keyPath: KeyPath<PatientFormState, Value>,
        _ intent: @escaping (Value) -> PatientFormIntent
    ) -> Binding<Value> {
        Binding(get: { viewModel.state[keyPath: keyPath] }, set: { viewModel.onIntent(intent($0)) })
    }
}
