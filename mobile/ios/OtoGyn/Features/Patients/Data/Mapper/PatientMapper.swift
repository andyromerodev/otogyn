enum PatientMapper {
    static func toDomain(_ dto: PatientDto) throws -> Patient {
        Patient(
            id: dto.id,
            fullName: dto.fullName,
            phone: dto.phone,
            email: dto.email,
            birthDate: try dto.birthDate.map(birthDate),
            documentId: dto.documentId,
            administrativeNotes: dto.administrativeNotes,
            isUrgent: dto.isUrgent,
            hasUrgentAppointment: dto.hasUrgentAppointment ?? false
        )
    }

    static func toDomain(_ dto: PatientPageDto) throws -> PatientPage {
        PatientPage(
            items: try dto.items.map { try toDomain($0) },
            total: dto.total,
            allTotal: dto.allTotal,
            page: dto.page,
            totalPages: dto.totalPages
        )
    }

    static func toRequest(_ input: PatientInput) -> PatientRequestDto {
        PatientRequestDto(
            fullName: input.fullName,
            phone: input.phone,
            email: input.email,
            birthDate: input.birthDate.map(text),
            documentId: input.documentId,
            administrativeNotes: input.administrativeNotes,
            isUrgent: input.isUrgent
        )
    }

    /// Only an existing day written as `yyyy-MM-dd`. Anything else is a broken contract.
    private static func birthDate(_ value: String) throws -> BirthDate {
        let parts = value.split(separator: "-", omittingEmptySubsequences: false)
        guard parts.map(\.count) == [4, 2, 2],
              parts.allSatisfy({ $0.allSatisfy { ("0"..."9").contains($0) } }),
              let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]),
              (1...12).contains(month), (1...days(in: month, of: year)).contains(day)
        else { throw AppError.server }
        return BirthDate(year: year, month: month, day: day)
    }

    private static func days(in month: Int, of year: Int) -> Int {
        switch month {
        case 2: year % 4 == 0 && (year % 100 != 0 || year % 400 == 0) ? 29 : 28
        case 4, 6, 9, 11: 30
        default: 31
        }
    }

    private static func text(_ date: BirthDate) -> String {
        "\(padded(date.year, 4))-\(padded(date.month, 2))-\(padded(date.day, 2))"
    }

    // Not `String(format:)`: this one never depends on the device locale.
    private static func padded(_ value: Int, _ width: Int) -> String {
        let digits = String(value)
        return String(repeating: "0", count: max(0, width - digits.count)) + digits
    }
}
