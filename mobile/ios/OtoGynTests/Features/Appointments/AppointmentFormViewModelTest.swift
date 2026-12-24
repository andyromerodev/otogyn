import Foundation
import Testing

@testable import OtoGyn

@MainActor
private let formPatient = FakeAppointmentRepository.patientOption()
@MainActor
private let formService = FakeAppointmentRepository.service()
@MainActor
private let formOtherService = FakeAppointmentRepository.service(
    id: "s2", name: "Control", defaultDurationMinutes: 45, price: 80.0
)
@MainActor
private let slotMorning = FakeAppointmentRepository.slot(
    startsAt: "2026-06-19T14:00:00.000Z", endsAt: "2026-06-19T14:30:00.000Z"
)
@MainActor
private let slotNoon = FakeAppointmentRepository.slot(
    startsAt: "2026-06-19T17:00:00.000Z", endsAt: "2026-06-19T17:30:00.000Z"
)
@MainActor
private let slotLaterDay = FakeAppointmentRepository.slot(
    startsAt: "2026-06-20T17:00:00.000Z", endsAt: "2026-06-20T17:30:00.000Z"
)
@MainActor
private let editAppointment = FakeAppointmentRepository.detail(
    isUrgent: true,
    agreedPrice: 150.5,
    professionalId: "d1",
    startAt: "2026-06-19T15:30:00.000Z"
)
@MainActor
private let inactiveService = FakeAppointmentRepository.service(
    id: "s-inactive", name: "Servicio inactivo", isActive: false
)
private let offlineMessage = "Sin conexión. Revisa tu internet e inténtalo de nuevo."

@MainActor
struct AppointmentFormViewModelTest {
    private let repository = FakeAppointmentRepository()

    private func makeViewModel(
        appointmentId: String? = nil,
        initialDate: String = "2026-06-19",
        sleep: @escaping AppointmentFormViewModel.Sleep = { try await Task.sleep(for: $0) }
    ) -> AppointmentFormViewModel {
        AppointmentFormViewModel(
            appointmentId: appointmentId,
            getAppointment: GetAppointmentUseCase(repository: repository),
            saveAppointment: SaveAppointmentUseCase(repository: repository),
            listPatientOptions: ListPatientOptionsUseCase(repository: repository),
            listServices: ListServicesUseCase(repository: repository),
            getAvailableSlots: GetAvailableSlotsUseCase(repository: repository),
            initialDate: initialDate,
            sleep: sleep
        )
    }

    private func settle(_ viewModel: AppointmentFormViewModel) async {
        await viewModel.loadTask?.value
        await viewModel.slotsTask?.value
        await viewModel.patientSearchTask?.value
        await viewModel.serviceSearchTask?.value
        await viewModel.saveTask?.value
    }

    private func send(_ intents: [AppointmentFormIntent], to viewModel: AppointmentFormViewModel) async {
        for intent in intents {
            viewModel.onIntent(intent)
            await settle(viewModel)
        }
    }

    private func load(_ viewModel: AppointmentFormViewModel) async {
        viewModel.onIntent(.load)
        await settle(viewModel)
    }

    private func save(_ viewModel: AppointmentFormViewModel) async {
        viewModel.onIntent(.save)
        await viewModel.saveTask?.value
        // A rejected save may start a slots reload after the save task body.
        await viewModel.slotsTask?.value
    }

    private func readyForm() async -> AppointmentFormViewModel {
        repository.onAvailableSlots = { _ in [slotMorning] }
        let viewModel = makeViewModel()
        await send(
            [
                .patientSelected(formPatient),
                .serviceSelected(formService),
                .slotSelected(slotMorning.startsAt),
            ],
            to: viewModel
        )
        return viewModel
    }

    @Test
    func requiresPatientServiceAndStart() async {
        let viewModel = makeViewModel()

        await save(viewModel)
        #expect(viewModel.state.error == "Debes elegir un paciente.")
        #expect(repository.created.isEmpty)

        await send([.patientSelected(formPatient)], to: viewModel)
        await save(viewModel)
        #expect(viewModel.state.error == "Debes elegir un servicio.")
        #expect(repository.created.isEmpty)

        await send([.serviceSelected(formService)], to: viewModel)
        await save(viewModel)
        #expect(viewModel.state.error == "Debes elegir una fecha y un horario disponible.")
        #expect(repository.created.isEmpty)

        await send([.slotSelected(slotMorning.startsAt)], to: viewModel)
        await save(viewModel)
        #expect(repository.created.count == 1)
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func changingServiceOrDateReloadsSlotsAndClearsSelection() async {
        repository.onAvailableSlots = { call in
            call.date == "2026-06-19" ? [slotMorning, slotNoon] : [slotLaterDay]
        }
        let viewModel = makeViewModel()
        await send([.serviceSelected(formService)], to: viewModel)

        #expect(repository.slotCalls == [SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: nil)])
        #expect(viewModel.state.slots == [slotMorning, slotNoon])

        await send([.slotSelected(slotMorning.startsAt)], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == slotMorning.startsAt)

        await send([.dateSelected("2026-06-20")], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == nil)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s1", date: "2026-06-20", excludeId: nil))
        #expect(viewModel.state.slots == [slotLaterDay])

        await send([.slotSelected(slotLaterDay.startsAt), .serviceSelected(formOtherService)], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == nil)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s2", date: "2026-06-20", excludeId: nil))
        #expect(repository.slotCalls.count == 3)
    }

    @Test
    func editKeepsPriceAndProfessional() async {
        repository.onDetail = { _ in editAppointment }
        let viewModel = makeViewModel(appointmentId: "a1")

        await load(viewModel)
        #expect(viewModel.state.agreedPrice == "150.5")
        #expect(viewModel.state.date == "2026-06-19")

        await send([.notesChanged("Nota editada")], to: viewModel)
        await save(viewModel)

        #expect(repository.updated == [
            AppointmentUpdate(
                id: "a1",
                draft: AppointmentDraft(
                    patientId: "p1",
                    serviceId: "s1",
                    agreedPrice: 150.5,
                    professionalId: "d1",
                    startAt: "2026-06-19T10:30",
                    isUrgent: true,
                    reason: "Motivo inventado",
                    notes: "Nota editada"
                )
            ),
        ])
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func editShowsCurrentTimeWhenItIsNotInTheSlots() async {
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [slotNoon] }
        let viewModel = makeViewModel(appointmentId: "a1")

        await load(viewModel)

        let state = viewModel.state
        #expect(state.selectedSlotStartsAt == editAppointment.startAt)
        #expect(state.currentTimeLabel == "Horario actual: 10:30")
        #expect(state.keepsCurrentTime)
        #expect(!state.slots.contains { $0.startsAt == editAppointment.startAt })
    }

    @Test
    func editDoesNotShowEmptySlotsMessageWhileKeepingCurrentTime() async {
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [] }
        let viewModel = makeViewModel(appointmentId: "a1")

        await load(viewModel)

        let state = viewModel.state
        #expect(state.slots.isEmpty)
        #expect(state.currentTimeLabel == "Horario actual: 10:30")
        #expect(state.keepsCurrentTime)
        #expect(state.emptySlotsMessage == nil)
    }

    @Test
    func currentTimeLabelIncludesTheDateWhenSelectedDateDiffers() async {
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)

        await send([.dateSelected("2026-06-20")], to: viewModel)

        let state = viewModel.state
        #expect(state.selectedSlotStartsAt == nil)
        #expect(!state.keepsCurrentTime)
        #expect(state.currentTimeLabel == "Horario actual: 19/06/2026 10:30")
        #expect(state.emptySlotsMessage == "No hay horarios disponibles para la fecha seleccionada.")
    }

    @Test
    func editExcludesItselfFromSlots() async {
        repository.onDetail = { _ in editAppointment }
        let viewModel = makeViewModel(appointmentId: "a1")

        await load(viewModel)
        #expect(
            repository.slotCalls == [
                SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: "a1"),
            ]
        )

        await send([.dateSelected("2026-06-20")], to: viewModel)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s1", date: "2026-06-20", excludeId: "a1"))
    }

    @Test
    func priceMustBePositive() async {
        let viewModel = await readyForm()

        await send([.priceChanged("0")], to: viewModel)
        await save(viewModel)
        #expect(viewModel.state.error == "El precio debe ser mayor a cero.")
        #expect(repository.created.isEmpty)

        await send([.priceChanged("-5")], to: viewModel)
        await save(viewModel)
        #expect(viewModel.state.error == "El precio debe ser mayor a cero.")
        #expect(repository.created.isEmpty)

        await send([.priceChanged("150.5")], to: viewModel)
        await save(viewModel)
        #expect(repository.created.first?.agreedPrice == 150.5)
    }

    @Test
    func conflictKeepsFormAndShowsMessage() async {
        let message = "No puede existir una cita que choque con otra cita activa."
        repository.onCreate = { _ in throw AppError.validation(message) }
        let viewModel = await readyForm()
        await send(
            [.reasonChanged("Motivo inventado"), .notesChanged("Nota inventada")],
            to: viewModel
        )
        await save(viewModel)

        let state = viewModel.state
        #expect(state.error == message)
        #expect(state.patientId == "p1")
        #expect(state.serviceId == "s1")
        #expect(state.selectedSlotStartsAt == slotMorning.startsAt)
        #expect(state.reason == "Motivo inventado")
        #expect(state.notes == "Nota inventada")
        #expect(!state.isSaving)
        #expect(viewModel.hasUnsavedChanges)
        #expect(viewModel.consumeEffects().isEmpty)
        #expect(repository.slotCalls.count == 2)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: nil))

        repository.onCreate = { _ in }
        await save(viewModel)
        #expect(repository.created.count == 2)
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func conflictReloadsSlotsAndClearsSelectionWhenItIsGone() async {
        let currentSlot = FakeAppointmentRepository.slot(
            startsAt: editAppointment.startAt, endsAt: editAppointment.endAt
        )
        let message = "La franja seleccionada no esta disponible."
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [currentSlot, slotNoon] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        await send([.slotSelected(slotNoon.startsAt), .notesChanged("Nota editada")], to: viewModel)
        #expect(repository.slotCalls.count == 1)

        repository.onAvailableSlots = { _ in [currentSlot] }
        repository.onUpdate = { _, _ in throw AppError.validation(message) }
        await save(viewModel)

        let state = viewModel.state
        #expect(repository.slotCalls == [
            SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: "a1"),
            SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: "a1"),
        ])
        #expect(state.error == message)
        #expect(state.slots == [currentSlot])
        #expect(state.selectedSlotStartsAt == nil)
        #expect(state.patientId == "p1")
        #expect(state.serviceId == "s1")
        #expect(state.agreedPrice == "150.5")
        #expect(state.notes == "Nota editada")
        #expect(!state.isSaving)
        #expect(viewModel.hasUnsavedChanges)
        #expect(viewModel.consumeEffects().isEmpty)
    }

    @Test
    func rejectedSaveKeepsCurrentTimeSelected() async {
        let currentSlot = FakeAppointmentRepository.slot(
            startsAt: editAppointment.startAt, endsAt: editAppointment.endAt
        )
        let message = "La franja seleccionada no esta disponible."
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [currentSlot] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        await send([.notesChanged("Nota editada")], to: viewModel)

        repository.onAvailableSlots = { _ in [slotNoon] }
        repository.onUpdate = { _, _ in throw AppError.validation(message) }
        await save(viewModel)

        let state = viewModel.state
        #expect(state.error == message)
        #expect(state.slots == [slotNoon])
        #expect(state.selectedSlotStartsAt == editAppointment.startAt)
        #expect(state.keepsCurrentTime)
        #expect(state.notes == "Nota editada")
    }

    @Test
    func tappingCurrentTimeSelectsItAgain() async {
        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in [slotNoon] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        await send([.slotSelected(slotNoon.startsAt)], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == slotNoon.startsAt)
        #expect(!viewModel.state.keepsCurrentTime)

        await send([.currentTimeSelected], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == editAppointment.startAt)
        #expect(viewModel.state.keepsCurrentTime)

        await send([.dateSelected("2026-06-20")], to: viewModel)
        #expect(viewModel.state.selectedSlotStartsAt == nil)
        await send([.currentTimeSelected], to: viewModel)
        #expect(viewModel.state.date == "2026-06-19")
        #expect(viewModel.state.selectedSlotStartsAt == editAppointment.startAt)
        #expect(viewModel.state.keepsCurrentTime)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s1", date: "2026-06-19", excludeId: "a1"))
    }

    @Test
    func startIsSentInLimaTime() async {
        let previous = NSTimeZone.default
        NSTimeZone.default = TimeZone(identifier: "America/New_York")!
        defer { NSTimeZone.default = previous }

        let limaSlot = FakeAppointmentRepository.slot(
            startsAt: "2026-06-19T15:30:00.000Z", endsAt: "2026-06-19T16:00:00.000Z"
        )
        repository.onAvailableSlots = { _ in [limaSlot] }
        let viewModel = makeViewModel()
        await send(
            [
                .patientSelected(formPatient),
                .serviceSelected(formService),
                .slotSelected(limaSlot.startsAt),
            ],
            to: viewModel
        )
        await save(viewModel)
        #expect(repository.created.first?.startAt == "2026-06-19T10:30")

        repository.onDetail = { _ in editAppointment }
        repository.onAvailableSlots = { _ in
            [FakeAppointmentRepository.slot(
                startsAt: "2026-06-19T15:30:00.000Z", endsAt: "2026-06-19T16:00:00.000Z"
            )]
        }
        let edit = makeViewModel(appointmentId: "a1")
        await load(edit)
        await save(edit)
        #expect(edit.state.date == "2026-06-19")
        #expect(repository.updated.last?.draft.startAt == "2026-06-19T10:30")
    }

    @Test
    func showsSkeletonWhileLoadingAppointmentToEdit() async {
        let held = HeldDetail()
        repository.onDetail = { _ in try await held.hold() }
        let viewModel = makeViewModel(appointmentId: "a1")

        viewModel.onIntent(.load)
        #expect(viewModel.state.showSkeleton)
        await eventually { held.continuation != nil }
        held.answer(editAppointment)
        await settle(viewModel)

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.isReady)
    }

    @Test
    func hidesSkeletonForNewAppointment() async {
        let viewModel = makeViewModel()

        await load(viewModel)

        #expect(!viewModel.state.showSkeleton)
        #expect(viewModel.state.isReady)
    }

    @Test
    func loadFailureBlocksSaveAndAllowsRetry() async {
        repository.onDetail = { _ in throw AppError.network }
        let viewModel = makeViewModel(appointmentId: "a1")

        await load(viewModel)
        await save(viewModel)

        #expect(!viewModel.state.isReady)
        #expect(viewModel.state.error == offlineMessage)
        #expect(repository.updated.isEmpty)
        #expect(repository.created.isEmpty)

        repository.onDetail = { _ in editAppointment }
        await load(viewModel)

        #expect(viewModel.state.isReady)
        #expect(viewModel.state.error == nil)
        #expect(!viewModel.state.showSkeleton)
    }

    @Test
    func slotsShowLoadingWhileLoading() async {
        let held = HeldSlots()
        repository.onAvailableSlots = { _ in await held.hold() }
        let viewModel = makeViewModel()

        viewModel.onIntent(.serviceSelected(formService))
        await eventually { held.continuation != nil }
        #expect(viewModel.state.isLoadingSlots)
        #expect(viewModel.state.slots.isEmpty)

        held.answer([slotMorning])
        await viewModel.slotsTask?.value
        #expect(!viewModel.state.isLoadingSlots)
        #expect(viewModel.state.slots == [slotMorning])
    }

    @Test
    func staleSlotsResponseIsIgnored() async {
        let held = HeldSlots()
        repository.onAvailableSlots = { call in
            call.date == "2026-06-19" ? await held.hold() : [slotNoon]
        }
        let viewModel = makeViewModel()

        viewModel.onIntent(.serviceSelected(formService))
        await eventually { held.continuation != nil }
        let staleTask = viewModel.slotsTask
        #expect(repository.slotCalls.count == 1)

        viewModel.onIntent(.dateSelected("2026-06-20"))
        await viewModel.slotsTask?.value
        #expect(repository.slotCalls.count == 2)
        #expect(repository.slotCalls.last == SlotCall(serviceId: "s1", date: "2026-06-20", excludeId: nil))
        #expect(viewModel.state.slots == [slotNoon])

        held.answer([slotMorning])
        await staleTask?.value
        #expect(viewModel.state.slots == [slotNoon])
        #expect(viewModel.state.date == "2026-06-20")
        #expect(!viewModel.state.isLoadingSlots)
    }

    @Test
    func selectingServiceDefaultsPrice() async {
        repository.onListServices = { _ in [formService, formOtherService] }
        let viewModel = makeViewModel()

        await send([.servicePickerOpened], to: viewModel)
        await send([.serviceSelected(formService)], to: viewModel)
        #expect(viewModel.state.agreedPrice == "120")

        await send([.serviceSelected(formOtherService)], to: viewModel)
        #expect(viewModel.state.agreedPrice == "80")

        await send([.priceChanged("90"), .serviceSelected(formService)], to: viewModel)
        #expect(viewModel.state.agreedPrice == "90")
    }

    @Test
    func hasChangesOnlyWhenAFieldDiffers() async {
        let newForm = makeViewModel()
        #expect(!newForm.hasUnsavedChanges)
        await send([.urgentChanged(true)], to: newForm)
        #expect(newForm.hasUnsavedChanges)
        await send([.urgentChanged(false)], to: newForm)
        #expect(!newForm.hasUnsavedChanges)

        repository.onDetail = { _ in editAppointment }
        let edit = makeViewModel(appointmentId: "a1")
        await load(edit)
        #expect(!edit.hasUnsavedChanges)
        await send([.notesChanged("Otra nota")], to: edit)
        #expect(edit.hasUnsavedChanges)
        await send([.notesChanged("Nota inventada")], to: edit)
        #expect(!edit.hasUnsavedChanges)
    }

    @Test
    func saveTwiceSavesOnce() async {
        let held = HeldAction()
        repository.onCreate = { _ in await held.hold() }
        let viewModel = await readyForm()

        viewModel.onIntent(.save)
        #expect(viewModel.state.isSaving)
        viewModel.onIntent(.save)
        await eventually { held.continuation != nil }
        held.release()
        await viewModel.saveTask?.value
        await save(viewModel)

        #expect(repository.created.count == 1)
        #expect(viewModel.state.isSaving)
        #expect(viewModel.consumeEffects() == [.saved])
    }

    @Test
    func fieldChangesWhileSavingIgnored() async {
        let held = HeldAction()
        repository.onCreate = { _ in await held.hold() }
        let viewModel = await readyForm()
        viewModel.onIntent(.save)
        let saving = viewModel.state

        viewModel.onIntent(.patientSelected(FakeAppointmentRepository.patientOption(id: "p2")))
        viewModel.onIntent(.serviceSelected(formOtherService))
        viewModel.onIntent(.priceChanged("999"))
        viewModel.onIntent(.dateSelected("2026-06-20"))
        viewModel.onIntent(.slotSelected(slotNoon.startsAt))
        viewModel.onIntent(.urgentChanged(true))
        viewModel.onIntent(.reasonChanged("Otro"))
        viewModel.onIntent(.notesChanged("Otra nota"))

        #expect(viewModel.state == saving)
        await eventually { held.continuation != nil }
        held.release()
        await viewModel.saveTask?.value
    }

    @Test
    func inactiveServicesAreNotOffered() async {
        repository.onListServices = { _ in [formService, inactiveService] }
        let viewModel = makeViewModel()

        await send([.servicePickerOpened], to: viewModel)

        #expect(viewModel.state.isServicePickerOpen)
        #expect(viewModel.state.serviceOptions == [formService])
    }

    @Test
    func editKeepsInactiveCurrentServiceVisible() async {
        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(
                serviceName: "Servicio inactivo",
                serviceId: "s-inactive"
            )
        }
        repository.onListServices = { _ in [inactiveService, formService] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        #expect(viewModel.state.serviceId == "s-inactive")
        #expect(viewModel.state.serviceName == "Servicio inactivo")

        await send([.servicePickerOpened], to: viewModel)

        #expect(viewModel.state.serviceOptions == [formService])
        #expect(viewModel.state.serviceId == "s-inactive")
        #expect(viewModel.state.serviceName == "Servicio inactivo")
    }

    @Test
    func editWithInactiveServiceUpdatesDefaultPriceWhenSwitchingService() async {
        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(
                serviceName: "Servicio inactivo",
                agreedPrice: 120.0,
                serviceId: "s-inactive"
            )
        }
        repository.onListServices = { _ in [inactiveService, formService, formOtherService] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        await send([.servicePickerOpened], to: viewModel)
        #expect(viewModel.state.serviceOptions == [formService, formOtherService])

        await send([.serviceSelected(formOtherService)], to: viewModel)

        #expect(viewModel.state.serviceId == "s2")
        #expect(viewModel.state.agreedPrice == "80")
    }

    @Test
    func editWithInactiveServiceKeepsCustomPriceWhenSwitchingService() async {
        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(
                serviceName: "Servicio inactivo",
                agreedPrice: 150.5,
                serviceId: "s-inactive"
            )
        }
        repository.onListServices = { _ in [inactiveService, formService, formOtherService] }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)
        await send([.servicePickerOpened], to: viewModel)

        await send([.serviceSelected(formOtherService)], to: viewModel)

        #expect(viewModel.state.serviceId == "s2")
        #expect(viewModel.state.agreedPrice == "150.5")
    }

    @Test
    func searchingBeforeTheFirstServiceLoadStillUpdatesTheDefaultPrice() async {
        repository.onDetail = { _ in
            FakeAppointmentRepository.detail(agreedPrice: 120.0, serviceId: "s1")
        }
        repository.onListServices = { search in
            [formService, formOtherService].filter { search.isEmpty || $0.name.contains(search) }
        }
        let viewModel = makeViewModel(appointmentId: "a1")
        await load(viewModel)

        viewModel.onIntent(.servicePickerOpened)
        await send([.serviceSearchChanged("Control")], to: viewModel)
        await send([.serviceSelected(formOtherService)], to: viewModel)

        #expect(viewModel.state.agreedPrice == "80")
    }

    @Test
    func patientPickerSearchesByDebouncedQuery() async {
        let sleeper = ControlledSleeper()
        repository.onListPatients = { search in
            [FakeAppointmentRepository.patientOption(id: "p-\(search.isEmpty ? "all" : search)")]
        }
        let viewModel = makeViewModel(sleep: { try await sleeper.sleep($0) })

        await send([.patientPickerOpened], to: viewModel)
        #expect(viewModel.state.isPatientPickerOpen)
        #expect(repository.patientSearches == [""])

        viewModel.onIntent(.patientSearchChanged("an"))
        await eventually { sleeper.durations.count == 1 }
        #expect(repository.patientSearches.count == 1)

        sleeper.wakeAll()
        await viewModel.patientSearchTask?.value
        #expect(repository.patientSearches == ["", "an"])
        #expect(viewModel.state.patientOptions.map(\.id) == ["p-an"])

        await send([.patientSelected(formPatient)], to: viewModel)
        #expect(!viewModel.state.isPatientPickerOpen)
        #expect(viewModel.state.patientId == "p1")
        #expect(viewModel.state.patientName == "Paciente Ficticio")
    }
}

@MainActor
private final class HeldDetail {
    var continuation: CheckedContinuation<AppointmentDetail, Error>?

    func hold() async throws -> AppointmentDetail {
        try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
        }
    }

    func answer(_ detail: AppointmentDetail) {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume(returning: detail)
    }
}

@MainActor
private final class HeldSlots {
    var continuation: CheckedContinuation<[Slot], Never>?

    func hold() async -> [Slot] {
        await withCheckedContinuation { continuation in
            self.continuation = continuation
        }
    }

    func answer(_ slots: [Slot]) {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume(returning: slots)
    }
}

@MainActor
private final class HeldAction {
    var continuation: CheckedContinuation<Void, Never>?

    func hold() async {
        await withCheckedContinuation { continuation in
            self.continuation = continuation
        }
    }

    func release() {
        let continuation = self.continuation
        self.continuation = nil
        continuation?.resume()
    }
}

@MainActor
private final class ControlledSleeper {
    private(set) var durations: [Duration] = []
    private var sleeping: [CheckedContinuation<Void, Never>] = []

    func sleep(_ duration: Duration) async throws {
        await withCheckedContinuation { continuation in
            durations.append(duration)
            sleeping.append(continuation)
        }
        try Task.checkCancellation()
    }

    func wakeAll() {
        let woken = sleeping
        sleeping = []
        woken.forEach { $0.resume() }
    }
}

@MainActor
private func eventually(_ condition: () -> Bool) async {
    for _ in 0..<2000 where !condition() {
        try? await Task.sleep(for: .milliseconds(1))
    }
    #expect(condition())
}
