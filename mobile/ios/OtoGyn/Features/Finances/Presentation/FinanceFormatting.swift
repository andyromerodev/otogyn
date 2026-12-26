import SwiftUI

enum FinanceLayout {
    /// From this text size the amount goes under the titles, so no word is cut in two.
    static func stacksAmount(for size: DynamicTypeSize) -> Bool {
        size >= .xxxLarge
    }
}

enum FinanceFormatting {
    private static let monthNames = [
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    ]
    private static let shortMonthNames = [
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic",
    ]

    /// "S/ 1,234.50" on every device locale.
    static func money(_ value: Double) -> String {
        let cents = Int((abs(value) * 100).rounded())
        var digits = String(cents / 100)
        var groups: [String] = []
        while digits.count > 3 {
            groups.insert(String(digits.suffix(3)), at: 0)
            digits.removeLast(3)
        }
        groups.insert(digits, at: 0)
        let remainder = cents % 100
        let decimals = remainder < 10 ? "0\(remainder)" : "\(remainder)"
        let sign = value < 0 && cents > 0 ? "- " : ""
        return "\(sign)S/ \(groups.joined(separator: ",")).\(decimals)"
    }

    static func movementAmount(_ movement: Movement) -> String {
        let sign = movement.kind == .expense ? "-" : "+"
        return "\(sign) \(money(abs(movement.amount)))"
    }

    static func delta(balance: Double, previousBalance: Double, previousMonthKey: String) -> String {
        let difference = balance - previousBalance
        let text = money(difference)
        let signed = text.hasPrefix("- ") ? text : "+ \(text)"
        return "\(signed) vs \(monthName(previousMonthKey).lowercased())"
    }

    /// The Spanish name of a `yyyy-MM` month.
    static func monthName(_ monthKey: String) -> String {
        let parts = monthKey.split(separator: "-")
        guard parts.count == 2, let month = Int(parts[1]), (1...12).contains(month) else { return monthKey }
        return monthNames[month - 1]
    }

    static func methodLabel(_ method: PaymentMethod) -> String {
        switch method {
        case .cash: "Efectivo"
        case .card: "Tarjeta"
        case .transfer: "Transferencia"
        }
    }

    static func movementTitle(_ movement: Movement) -> String {
        if case let .payment(patientName, _) = movement.kind, let patientName {
            return patientName
        }
        return movement.description
    }

    static func movementSubtitle(_ movement: Movement) -> String {
        switch movement.kind {
        case let .payment(patientName, method):
            patientName == nil
                ? "\(methodLabel(method)) · \(shortDate(movement.date))"
                : "\(movement.description) · \(methodLabel(method))"
        case .expense:
            "Gasto · \(shortDate(movement.date))"
        }
    }

    /// The typed amount, with "," or "." as the decimal separator and up to two decimals.
    static func parseAmount(_ text: String) -> Double? {
        let value = text.trimmingCharacters(in: .whitespacesAndNewlines)
            .replacingOccurrences(of: ",", with: ".")
        guard value.wholeMatch(of: /[0-9]+(\.[0-9]{0,2})?|\.[0-9]{1,2}/) != nil else { return nil }
        return Double(value)
    }

    /// An amount as the form field takes it: "150.50".
    static func amountText(_ value: Double) -> String {
        String(format: "%.2f", locale: Locale(identifier: "en_US_POSIX"), value)
    }

    /// The `yyyy-MM-dd` day of an instant in Lima.
    static func limaDay(_ date: Date) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Lima")!
        return DatePickerField.day(from: date, calendar: calendar) ?? ""
    }

    /// "1 dic", in Lima time.
    private static func shortDate(_ date: Date) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Lima")!
        let parts = calendar.dateComponents([.day, .month], from: date)
        return "\(parts.day ?? 1) \(shortMonthNames[(parts.month ?? 1) - 1])"
    }
}
