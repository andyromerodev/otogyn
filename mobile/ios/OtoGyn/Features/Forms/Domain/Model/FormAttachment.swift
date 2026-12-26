import Foundation

/// A downloaded attachment. It only lives in memory, so nothing medical reaches the disk.
struct FormAttachment: Equatable, Sendable {
    enum Kind: Equatable, Sendable {
        case image
        case pdf
        case unsupported
    }

    let data: Data
    let contentType: String

    var kind: Kind {
        let type = contentType.split(separator: ";").first.map {
            $0.trimmingCharacters(in: .whitespaces).lowercased()
        } ?? ""
        if type == "application/pdf" { return .pdf }
        return type.hasPrefix("image/") ? .image : .unsupported
    }
}
