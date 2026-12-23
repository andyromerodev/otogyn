import SwiftUI

/// Presented as a full screen cover: the only way out is "Cancelar", which confirms unsaved changes.
struct AppointmentFormScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var viewModel: AppointmentFormViewModel
    @State private var isConfirmingDiscard = false
    @State private var isPickingDate = false
    @State private var pickedDate: Date?
    private let onSaved: () -> Void

    init(viewModel: AppointmentFormViewModel, onSaved: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSaved = onSaved
    }

    private var isEditing: Bool {
        viewModel.state.isEditing
    }

    var body: some View {
        NavigationStack {
            content
                .background(OtoGynTheme.background)
                .navigationTitle(isEditing ? "Editar cita" : "Nueva cita")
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
                .sheet(isPresented: datePickerPresented) {
                    datePicker
                }
                .sheet(isPresented: patientPickerPresented) {
                    patientPicker
                }
                .sheet(isPresented: servicePickerPresented) {
                    servicePicker
                }
                .interactiveDismissDisabled(viewModel.state.isSaving)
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
                LoadingSkeleton(variant: .appointmentForm)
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
                pickerField(
                    title: "Paciente",
                    value: viewModel.state.patientName.isEmpty
                        ? "Selecciona un paciente"
                        : viewModel.state.patientName,
                    icon: "person"
                ) {
                    viewModel.onIntent(.patientPickerOpened)
                }

                pickerField(
                    title: "Servicio",
                    value: viewModel.state.serviceName.isEmpty
                        ? "Selecciona un servicio"
                        : viewModel.state.serviceName,
                    icon: "list.bullet"
                ) {
                    viewModel.onIntent(.servicePickerOpened)
                }

                FormField(
                    label: "Precio acordado (MXN)",
                    text: binding(\.agreedPrice) { .priceChanged($0) },
                    keyboardType: .decimalPad
                )
                .autocorrectionDisabled()

                pickerField(
                    title: "Fecha",
                    value: viewModel.state.date.isEmpty
                        ? "Seleccionar fecha"
                        : AppointmentFormatting.dateDisplay(viewModel.state.date),
                    icon: "calendar"
                ) {
                    pickedDate = date(from: viewModel.state.date, calendar: localCalendar)
                    isPickingDate = true
                }

                slotsSection

                Toggle("Marcar como urgente", isOn: binding(\.isUrgent) { .urgentChanged($0) })
                    .frame(minHeight: 44)

                FormField(label: "Motivo breve", text: binding(\.reason) { .reasonChanged($0) })
                    .autocorrectionDisabled()

                FormField(
                    label: "Notas administrativas",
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
        return isEditing ? "Guardar cambios" : "Registrar cita"
    }

    private func pickerField(
        title: String,
        value: String,
        icon: String,
        action: @escaping () -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityHidden(true)
            Button(action: action) {
                HStack {
                    Text(value)
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Spacer()
                    Image(systemName: icon)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                .padding(.horizontal, 12)
                .frame(minHeight: 44)
                .background(Color.white)
                .overlay {
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(OtoGynTheme.primary.opacity(0.5), lineWidth: 1)
                }
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .contentShape(RoundedRectangle(cornerRadius: 10))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(title)
            .accessibilityValue(value)
        }
    }

    @ViewBuilder
    private var slotsSection: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Horario")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textPrimary)

            if let currentTime = viewModel.state.currentTimeLabel {
                Button {
                    viewModel.onIntent(.currentTimeSelected)
                } label: {
                    Text(currentTime)
                        .font(.body)
                        .foregroundStyle(OtoGynTheme.primary)
                        .frame(minHeight: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }

            if viewModel.state.serviceId.isEmpty {
                Text("Primero elige un servicio para ver horarios.")
                    .font(.body)
                    .foregroundStyle(OtoGynTheme.textSecondary)
            } else if viewModel.state.isLoadingSlots {
                LoadingSkeleton(variant: .appointmentSlots)
            } else if let slotsError = viewModel.state.slotsError {
                VStack(spacing: 8) {
                    Text(slotsError)
                        .font(.footnote)
                        .foregroundStyle(OtoGynTheme.error)
                        .multilineTextAlignment(.center)
                    Button("Reintentar") {
                        viewModel.onIntent(.retrySlots)
                    }
                    .frame(minHeight: 44)
                }
                .frame(maxWidth: .infinity)
            } else if viewModel.state.slots.isEmpty {
                if let message = viewModel.state.emptySlotsMessage {
                    Text(message)
                        .font(.body)
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
            } else {
                LazyVGrid(
                    columns: [GridItem(.adaptive(minimum: 88), spacing: 8)],
                    spacing: 8
                ) {
                    ForEach(viewModel.state.slots, id: \.startsAt) { slot in
                        slotButton(slot)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func slotButton(_ slot: Slot) -> some View {
        let isSelected = viewModel.state.selectedSlotStartsAt == slot.startsAt
        return Button {
            viewModel.onIntent(.slotSelected(slot.startsAt))
        } label: {
            Text(AppointmentFormatting.slotTimeLabel(slot.startsAt))
                .font(.subheadline.weight(.semibold))
                .frame(maxWidth: .infinity, minHeight: 44)
                .foregroundStyle(isSelected ? Color.white : OtoGynTheme.textPrimary)
                .background(isSelected ? OtoGynTheme.primary : OtoGynTheme.primarySoft)
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .contentShape(RoundedRectangle(cornerRadius: 10))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private var datePickerPresented: Binding<Bool> {
        Binding(
            get: { isPickingDate },
            set: { presented in
                if !presented {
                    isPickingDate = false
                }
            }
        )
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

    private var servicePickerPresented: Binding<Bool> {
        Binding(
            get: { viewModel.state.isServicePickerOpen },
            set: { presented in
                if !presented {
                    viewModel.onIntent(.servicePickerClosed)
                }
            }
        )
    }

    private var localCalendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .current
        return calendar
    }

    private func date(from value: String, calendar: Calendar) -> Date? {
        let parts = value.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.count == 3,
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2])
        else { return nil }
        return calendar.date(from: DateComponents(year: year, month: month, day: day, hour: 12))
    }

    /// The date changes only with "Aceptar".
    private var datePicker: some View {
        NavigationStack {
            DatePicker("Fecha", selection: pickerSelection, displayedComponents: .date)
                .datePickerStyle(.wheel)
                .labelsHidden()
                .environment(\.calendar, localCalendar)
                .environment(\.timeZone, localCalendar.timeZone)
                .environment(\.locale, Locale(identifier: "es_PE"))
                .navigationTitle("Fecha")
                .navigationBarTitleDisplayMode(.inline)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancelar") { isPickingDate = false }
                    }
                    ToolbarItem(placement: .confirmationAction) {
                        Button("Aceptar") {
                            if let intent = AppointmentFormIntent.accepting(pickedDate, calendar: localCalendar) {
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

    private var patientPicker: some View {
        NavigationStack {
            VStack(spacing: 12) {
                FormField(
                    label: "Buscar paciente por nombre",
                    text: binding(\.patientSearch) { .patientSearchChanged($0) }
                )
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .padding(.horizontal, 16)
                .padding(.top, 12)

                patientOptionsList
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Seleccionar paciente")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cerrar") { viewModel.onIntent(.patientPickerClosed) }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }

    @ViewBuilder
    private var patientOptionsList: some View {
        if viewModel.state.isLoadingPatients {
            LoadingView()
                .frame(maxWidth: .infinity)
        } else if let error = viewModel.state.patientsError {
            VStack(spacing: 8) {
                Text(error)
                    .font(.footnote)
                    .foregroundStyle(OtoGynTheme.error)
                    .multilineTextAlignment(.center)
                Button("Reintentar") {
                    viewModel.onIntent(.patientPickerOpened)
                }
                .frame(minHeight: 44)
            }
            .padding(16)
        } else if viewModel.state.patientOptions.isEmpty {
            Text("No se encontraron pacientes con ese nombre.")
                .foregroundStyle(OtoGynTheme.textSecondary)
                .padding(16)
                .frame(maxWidth: .infinity)
        } else {
            List(viewModel.state.patientOptions, id: \.id) { option in
                Button {
                    viewModel.onIntent(.patientSelected(option))
                } label: {
                    Text(option.fullName)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .listRowBackground(Color.clear)
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
        }
    }

    private var servicePicker: some View {
        NavigationStack {
            VStack(spacing: 12) {
                FormField(
                    label: "Buscar servicio por nombre",
                    text: binding(\.serviceSearch) { .serviceSearchChanged($0) }
                )
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .padding(.horizontal, 16)
                .padding(.top, 12)

                serviceOptionsList
            }
            .background(OtoGynTheme.background)
            .navigationTitle("Seleccionar servicio")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cerrar") { viewModel.onIntent(.servicePickerClosed) }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }

    @ViewBuilder
    private var serviceOptionsList: some View {
        if viewModel.state.isLoadingServices {
            LoadingView()
                .frame(maxWidth: .infinity)
        } else if let error = viewModel.state.servicesError {
            VStack(spacing: 8) {
                Text(error)
                    .font(.footnote)
                    .foregroundStyle(OtoGynTheme.error)
                    .multilineTextAlignment(.center)
                Button("Reintentar") {
                    viewModel.onIntent(.servicePickerOpened)
                }
                .frame(minHeight: 44)
            }
            .padding(16)
        } else if viewModel.state.serviceOptions.isEmpty {
            Text("No se encontraron servicios con ese nombre.")
                .foregroundStyle(OtoGynTheme.textSecondary)
                .padding(16)
                .frame(maxWidth: .infinity)
        } else {
            List(viewModel.state.serviceOptions, id: \.id) { service in
                Button {
                    viewModel.onIntent(.serviceSelected(service))
                } label: {
                    Text("\(service.name) · \(service.defaultDurationMinutes) min")
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .listRowBackground(Color.clear)
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
        }
    }

    private func binding<Value>(
        _ keyPath: KeyPath<AppointmentFormState, Value>,
        _ intent: @escaping (Value) -> AppointmentFormIntent
    ) -> Binding<Value> {
        Binding(get: { viewModel.state[keyPath: keyPath] }, set: { viewModel.onIntent(intent($0)) })
    }
}
