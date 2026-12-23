protocol PatientRepository: Sendable {
    func list(search: String, filter: PatientFilter, page: Int) async throws -> PatientPage
    func detail(id: String) async throws -> Patient
    func create(_ input: PatientInput) async throws -> Patient
    func update(id: String, _ input: PatientInput) async throws -> Patient
}
