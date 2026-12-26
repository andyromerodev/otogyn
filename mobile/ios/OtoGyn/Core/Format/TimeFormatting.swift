import Foundation

enum TimeFormatting {
    /// Rewrites every "03:00 p. m." inside a label as "15:00", which leaves more room for text.
    static func toTwentyFourHour(_ label: String) -> String {
        let pattern = #"(?i)(\d{1,2}):(\d{2})[\s\x{00A0}\x{202F}]*([ap])\.?[\s\x{00A0}\x{202F}]*m\.?"#
        guard let regex = try? NSRegularExpression(pattern: pattern) else { return label }
        var result = label
        // Replaced from the end so earlier ranges stay valid.
        for match in regex.matches(in: label, range: NSRange(label.startIndex..., in: label)).reversed() {
            guard
                let whole = Range(match.range, in: result),
                let hourRange = Range(match.range(at: 1), in: label),
                let minuteRange = Range(match.range(at: 2), in: label),
                let periodRange = Range(match.range(at: 3), in: label),
                let hour = Int(label[hourRange])
            else { continue }
            let offset = label[periodRange].lowercased() == "p" ? 12 : 0
            let time = String(format: "%02d:%@", hour % 12 + offset, String(label[minuteRange]))
            result.replaceSubrange(whole, with: time)
        }
        return result
    }
}
