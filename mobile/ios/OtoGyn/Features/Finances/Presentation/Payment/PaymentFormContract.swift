struct PaymentFormState: Equatable {
    var concept = ""
    var amount = ""
    var method = PaymentMethod.cash
    /// Lima local day, `yyyy-MM-dd`.
    var date = ""
    var patientId: String? = nil
    var patientName = ""
    var notes = ""
    var isPatientPickerOpen = false
    var patientSearch = ""
    var patientOptions: [PatientOption] = []
    var isLoadingPatients = false
    var patientsError: String? = nil
    var isSaving = false
    var isDeleting = false
    var error: String? = nil

    /// Blocks a second submit and leaving the form.
    var isBusy: Bool {
        isSaving || isDeleting
    }
}

enum PaymentFormIntent: Equatable {
    case conceptChanged(String)
    case amountChanged(String)
    case methodChanged(PaymentMethod)
    case dateSelected(String)
    case notesChanged(String)
    case patientPickerOpened
    case patientPickerClosed
    case patientSearchChanged(String)
    case patientSelected(PatientOption)
    case patientCleared
    case save
    /// Already confirmed by the user.
    case delete
}

enum PaymentFormEffect: Equatable {
    case saved
    case deleted
}
