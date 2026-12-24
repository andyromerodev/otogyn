import Foundation

/// Creates an appointment when `appointmentId` is nil and edits that appointment otherwise.
/// The professional is not shown in the form and travels as it was loaded.
@MainActor
final class AppointmentFormViewModel: MviViewModel<AppointmentFormState, AppointmentFormIntent, AppointmentFormEffect> {
    typealias Sleep = @Sendable (Duration) async throws -> Void

    private static let searchDelay = Duration.milliseconds(300)
    private static let invalidPriceError = "Ingresa un precio válido."

    private struct FormValues: Equatable {
        let patientId: String
        let serviceId: String
        let agreedPrice: String
        let date: String
        let selectedSlotStartsAt: String?
        let isUrgent: Bool
        let reason: String
        let notes: String
    }

    private struct ServicePrice {
        let value: Double?
    }

    private let appointmentId: String?
    private let getAppointment: GetAppointmentUseCase
    private let saveAppointment: SaveAppointmentUseCase
    private let listPatientOptions: ListPatientOptionsUseCase
    private let listServices: ListServicesUseCase
    private let getAvailableSlots: GetAvailableSlotsUseCase
    private let sleep: Sleep

    /// The professional is not part of the form, but the API replaces the whole record.
    private var professionalId: String? = nil
    private var servicePrices: [String: ServicePrice] = [:]
    /// The fields as loaded, or the initial blank form for a new appointment.
    private var original: FormValues

    private(set) var loadTask: Task<Void, Never>?
    private(set) var slotsTask: Task<Void, Never>?
    private(set) var saveTask: Task<Void, Never>?
    private(set) var patientSearchTask: Task<Void, Never>?
    private(set) var serviceSearchTask: Task<Void, Never>?

    init(
        appointmentId: String? = nil,
        getAppointment: GetAppointmentUseCase,
        saveAppointment: SaveAppointmentUseCase,
        listPatientOptions: ListPatientOptionsUseCase,
        listServices: ListServicesUseCase,
        getAvailableSlots: GetAvailableSlotsUseCase,
        initialDate: String = AppointmentFormatting.todayInLima(),
        sleep: @escaping Sleep = { try await Task.sleep(for: $0) }
    ) {
        self.appointmentId = appointmentId
        self.getAppointment = getAppointment
        self.saveAppointment = saveAppointment
        self.listPatientOptions = listPatientOptions
        self.listServices = listServices
        self.getAvailableSlots = getAvailableSlots
        self.sleep = sleep
        let initial = AppointmentFormState(
            appointmentId: appointmentId,
            date: appointmentId == nil ? initialDate : "",
            isReady: appointmentId == nil
        )
        original = Self.values(of: initial)
        super.init(initialState: initial)
    }

    var hasUnsavedChanges: Bool {
        Self.values(of: state) != original
    }

    override func onIntent(_ intent: AppointmentFormIntent) {
        // What is being saved is what stays on screen.
        if state.isSaving { return }
        switch intent {
        case .load:
            load()
        case .patientPickerOpened:
            openPatientPicker()
        case .patientPickerClosed:
            closePatientPicker()
        case let .patientSearchChanged(value):
            searchPatients(value)
        case let .patientSelected(patient):
            selectPatient(patient)
        case .servicePickerOpened:
            openServicePicker()
        case .servicePickerClosed:
            closeServicePicker()
        case let .serviceSearchChanged(value):
            searchServices(value)
        case let .serviceSelected(service):
            selectService(service)
        case let .priceChanged(value):
            edit { $0.agreedPrice = value }
        case let .dateSelected(value):
            selectDate(value)
        case let .slotSelected(startsAt):
            selectSlot(startsAt)
        case .currentTimeSelected:
            selectCurrentTime()
        case let .urgentChanged(value):
            edit { $0.isUrgent = value }
        case let .reasonChanged(value):
            edit { $0.reason = value }
        case let .notesChanged(value):
            edit { $0.notes = value }
        case .retrySlots:
            loadSlots()
        case .save:
            save()
        }
    }

    private func edit(_ change: (inout AppointmentFormState) -> Void) {
        setState { change(&$0) }
    }

    private func load() {
        guard let appointmentId = state.appointmentId, !state.isReady, !state.isLoading else { return }
        setState {
            $0.isLoading = true
            $0.error = nil
        }
        // Not retained while waiting, so signing out releases the draft.
        loadTask = Task { [weak self, getAppointment, appointmentId] in
            do {
                let appointment = try await getAppointment(id: appointmentId)
                guard !Task.isCancelled else { return }
                self?.fill(with: appointment)
                self?.loadSlots()
            } catch {
                guard !Task.isCancelled else { return }
                self?.setState {
                    $0.isLoading = false
                    $0.error = AppointmentErrorMessage.of(error)
                }
            }
        }
    }

    private func fill(with appointment: AppointmentDetail) {
        let localStartAt = AppointmentFormatting.limaDateTime(appointment.startAt)
        let date = localStartAt.map { String($0.prefix(10)) } ?? ""
        professionalId = appointment.professionalId
        setState {
            $0.patientId = appointment.patientId
            $0.patientName = appointment.patientName
            $0.serviceId = appointment.serviceId
            $0.serviceName = appointment.serviceName
            $0.agreedPrice = AppointmentFormatting.priceInput(appointment.agreedPrice)
            $0.date = date
            $0.selectedSlotStartsAt = localStartAt == nil ? nil : appointment.startAt
            $0.currentStartsAt = localStartAt == nil ? nil : appointment.startAt
            $0.isUrgent = appointment.isUrgent
            $0.reason = appointment.reason ?? ""
            $0.notes = appointment.notes ?? ""
            $0.isLoading = false
            $0.isReady = true
            $0.error = nil
        }
        original = Self.values(of: state)
    }

    private func selectPatient(_ patient: PatientOption) {
        patientSearchTask?.cancel()
        setState {
            $0.patientId = patient.id
            $0.patientName = patient.fullName
            $0.isPatientPickerOpen = false
            $0.patientSearch = ""
            $0.patientOptions = []
            $0.isLoadingPatients = false
            $0.patientsError = nil
        }
    }

    private func openPatientPicker() {
        patientSearchTask?.cancel()
        setState {
            $0.isPatientPickerOpen = true
            $0.patientSearch = ""
            $0.patientOptions = []
            $0.isLoadingPatients = true
            $0.patientsError = nil
        }
        patientSearchTask = Task { [weak self, listPatientOptions] in
            do {
                let result = try await listPatientOptions(search: "")
                guard !Task.isCancelled else { return }
                self?.showPatients(result, for: "")
            } catch {
                guard !Task.isCancelled else { return }
                self?.failPatients(error, for: "")
            }
        }
    }

    private func closePatientPicker() {
        patientSearchTask?.cancel()
        setState {
            $0.isPatientPickerOpen = false
            $0.patientSearch = ""
            $0.patientOptions = []
            $0.isLoadingPatients = false
            $0.patientsError = nil
        }
    }

    private func searchPatients(_ value: String) {
        guard value != state.patientSearch else { return }
        patientSearchTask?.cancel()
        setState {
            $0.patientSearch = value
            $0.isLoadingPatients = true
            $0.patientsError = nil
        }
        patientSearchTask = Task { [weak self, listPatientOptions, sleep] in
            do {
                try await sleep(Self.searchDelay)
                let result = try await listPatientOptions(search: value)
                guard !Task.isCancelled else { return }
                self?.showPatients(result, for: value)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failPatients(error, for: value)
            }
        }
    }

    private func showPatients(_ result: [PatientOption], for query: String) {
        guard state.isPatientPickerOpen, state.patientSearch == query else { return }
        setState {
            $0.patientOptions = result
            $0.isLoadingPatients = false
            $0.patientsError = nil
        }
    }

    private func failPatients(_ error: Error, for query: String) {
        guard state.isPatientPickerOpen, state.patientSearch == query else { return }
        setState {
            $0.patientOptions = []
            $0.isLoadingPatients = false
            $0.patientsError = AppointmentErrorMessage.of(error)
        }
    }

    private func selectService(_ service: Service) {
        servicePrices[service.id] = ServicePrice(value: service.price)
        let current = state
        guard service.id != current.serviceId else {
            closeServicePicker()
            return
        }
        let previousPrice = servicePrices[current.serviceId]?.value
        let currentPrice = Self.parsePrice(current.agreedPrice)
        let nextPrice: String
        if current.agreedPrice.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ||
            (previousPrice != nil && currentPrice == previousPrice)
        {
            nextPrice = AppointmentFormatting.priceInput(service.price)
        } else {
            nextPrice = current.agreedPrice
        }
        setState {
            $0.serviceId = service.id
            $0.serviceName = service.name
            $0.agreedPrice = nextPrice
            $0.selectedSlotStartsAt = nil
            $0.isServicePickerOpen = false
            $0.serviceSearch = ""
            $0.serviceOptions = []
            $0.isLoadingServices = false
            $0.servicesError = nil
        }
        loadSlots()
    }

    private func openServicePicker() {
        serviceSearchTask?.cancel()
        setState {
            $0.isServicePickerOpen = true
            $0.serviceSearch = ""
            $0.serviceOptions = []
            $0.isLoadingServices = true
            $0.servicesError = nil
        }
        serviceSearchTask = Task { [weak self, listServices] in
            do {
                // Include inactive services so an edited appointment keeps its current service's
                // default price cached for comparison; only active services are shown as options.
                let result = try await listServices(search: "", includeInactive: true)
                guard !Task.isCancelled else { return }
                self?.showServices(result, for: "")
            } catch {
                guard !Task.isCancelled else { return }
                self?.failServices(error, for: "")
            }
        }
    }

    private func closeServicePicker() {
        serviceSearchTask?.cancel()
        setState {
            $0.isServicePickerOpen = false
            $0.serviceSearch = ""
            $0.serviceOptions = []
            $0.isLoadingServices = false
            $0.servicesError = nil
        }
    }

    private func searchServices(_ value: String) {
        guard value != state.serviceSearch else { return }
        serviceSearchTask?.cancel()
        setState {
            $0.serviceSearch = value
            $0.isLoadingServices = true
            $0.servicesError = nil
        }
        serviceSearchTask = Task { [weak self, listServices, sleep] in
            do {
                try await sleep(Self.searchDelay)
                // A search can cancel the first, unfiltered load, and its results may not include
                // the current service. Without that price it looks like a custom one.
                if !value.isEmpty, self?.isMissingCurrentServicePrice == true {
                    let all = try await listServices(search: "", includeInactive: true)
                    self?.cachePrices(all)
                }
                let result = try await listServices(search: value, includeInactive: true)
                guard !Task.isCancelled else { return }
                self?.showServices(result, for: value)
            } catch {
                guard !Task.isCancelled else { return }
                self?.failServices(error, for: value)
            }
        }
    }

    private var isMissingCurrentServicePrice: Bool {
        !state.serviceId.isEmpty && servicePrices[state.serviceId] == nil
    }

    private func cachePrices(_ services: [Service]) {
        for service in services {
            servicePrices[service.id] = ServicePrice(value: service.price)
        }
    }

    private func showServices(_ result: [Service], for query: String) {
        guard state.isServicePickerOpen, state.serviceSearch == query else { return }
        cachePrices(result)
        setState {
            $0.serviceOptions = result.filter(\.isActive)
            $0.isLoadingServices = false
            $0.servicesError = nil
        }
    }

    private func failServices(_ error: Error, for query: String) {
        guard state.isServicePickerOpen, state.serviceSearch == query else { return }
        setState {
            $0.serviceOptions = []
            $0.isLoadingServices = false
            $0.servicesError = AppointmentErrorMessage.of(error)
        }
    }

    private func selectDate(_ value: String) {
        guard value != state.date else { return }
        edit {
            $0.date = value
            $0.selectedSlotStartsAt = nil
        }
        loadSlots()
    }

    private func selectSlot(_ startsAt: String) {
        guard !startsAt.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return }
        edit { $0.selectedSlotStartsAt = startsAt }
    }

    private func selectCurrentTime() {
        guard let startsAt = state.currentStartsAt,
              let localStartAt = AppointmentFormatting.limaDateTime(startsAt)
        else { return }
        let date = String(localStartAt.prefix(10))
        let changedDate = date != state.date
        edit {
            $0.date = date
            $0.selectedSlotStartsAt = startsAt
        }
        if changedDate {
            loadSlots()
        }
    }

    private func loadSlots(clearSelectionIfMissing: Bool = false) {
        let current = state
        let serviceId = current.serviceId
        let date = current.date
        guard !serviceId.isEmpty, !date.isEmpty else {
            slotsTask?.cancel()
            setState {
                $0.slots = []
                $0.isLoadingSlots = false
                $0.slotsError = nil
            }
            return
        }
        slotsTask?.cancel()
        setState {
            $0.isLoadingSlots = true
            $0.slots = []
            $0.slotsError = nil
        }
        let excludeId = state.appointmentId
        slotsTask = Task { [weak self, getAvailableSlots] in
            do {
                let slots = try await getAvailableSlots(
                    serviceId: serviceId, date: date, excludeId: excludeId
                )
                guard !Task.isCancelled else { return }
                self?.showSlots(
                    slots,
                    serviceId: serviceId,
                    date: date,
                    clearSelectionIfMissing: clearSelectionIfMissing
                )
            } catch {
                guard !Task.isCancelled else { return }
                self?.failSlots(error, serviceId: serviceId, date: date)
            }
        }
    }

    private func showSlots(
        _ slots: [Slot],
        serviceId: String,
        date: String,
        clearSelectionIfMissing: Bool
    ) {
        guard state.serviceId == serviceId, state.date == date else { return }
        setState {
            $0.slots = slots
            // The saved start time stays selected even when the grid no longer offers it.
            if clearSelectionIfMissing, let selected = $0.selectedSlotStartsAt,
               selected != $0.currentStartsAt,
               !slots.contains(where: { $0.startsAt == selected })
            {
                $0.selectedSlotStartsAt = nil
            }
            $0.isLoadingSlots = false
            $0.slotsError = nil
        }
    }

    private func failSlots(_ error: Error, serviceId: String, date: String) {
        guard state.serviceId == serviceId, state.date == date else { return }
        setState {
            $0.slots = []
            $0.isLoadingSlots = false
            $0.slotsError = AppointmentErrorMessage.of(error)
        }
    }

    /// `isSaving` stays on after a success, so nothing is sent twice while the screen closes.
    private func save() {
        guard state.isReady, !state.isSaving else { return }
        let priceText = state.agreedPrice.trimmingCharacters(in: .whitespacesAndNewlines)
        let price: Double?
        if priceText.isEmpty {
            price = nil
        } else {
            guard let parsed = Self.parsePrice(priceText), parsed.isFinite else {
                setState { $0.error = Self.invalidPriceError }
                return
            }
            price = parsed
        }
        let draft = AppointmentDraft(
            patientId: state.patientId,
            serviceId: state.serviceId,
            agreedPrice: price,
            professionalId: professionalId,
            startAt: state.selectedSlotStartsAt.flatMap(AppointmentFormatting.limaDateTime) ?? "",
            isUrgent: state.isUrgent,
            reason: state.reason,
            notes: state.notes
        )
        let valid: AppointmentDraft
        do {
            valid = try saveAppointment.validated(draft)
        } catch {
            setState { $0.error = AppointmentErrorMessage.of(error) }
            return
        }
        setState {
            $0.isSaving = true
            $0.error = nil
        }
        let appointmentId = state.appointmentId
        saveTask = Task { [weak self, saveAppointment] in
            do {
                try await saveAppointment(id: appointmentId, draft: valid)
                guard !Task.isCancelled else { return }
                self?.sendEffect(.saved)
            } catch {
                guard !Task.isCancelled else { return }
                self?.handleSaveFailure(error)
            }
        }
    }

    private func handleSaveFailure(_ error: Error) {
        setState {
            $0.isSaving = false
            $0.error = AppointmentErrorMessage.of(error)
        }
        if let appError = error as? AppError, case .validation = appError {
            // A rejected slot may have just been taken: show the slots as they are now.
            loadSlots(clearSelectionIfMissing: true)
        }
    }

    private static func parsePrice(_ text: String) -> Double? {
        let normalized = text.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        return Double(normalized)
    }

    private static func values(of state: AppointmentFormState) -> FormValues {
        FormValues(
            patientId: state.patientId,
            serviceId: state.serviceId,
            agreedPrice: state.agreedPrice,
            date: state.date,
            selectedSlotStartsAt: state.selectedSlotStartsAt,
            isUrgent: state.isUrgent,
            reason: state.reason,
            notes: state.notes
        )
    }
}
