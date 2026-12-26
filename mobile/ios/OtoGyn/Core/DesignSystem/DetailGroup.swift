import SwiftUI

struct DetailBadge: Equatable, Sendable {
    let label: String
    let status: String?
}

struct DetailItem: Identifiable {
    let label: String
    let value: String?
    var badge: DetailBadge? = nil

    var id: String { label }
}

/// Grouped detail rows shared by the appointment and patient detail screens.
struct DetailGroup: View {
    let items: [DetailItem]

    var body: some View {
        VStack(spacing: 3) {
            ForEach(Array(items.enumerated()), id: \.element.id) { index, item in
                row(item, index: index)
            }
        }
    }

    private func row(_ item: DetailItem, index: Int) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(item.label)
                .font(OtoGynTypography.detailLabel)
                .foregroundStyle(OtoGynTheme.primary)
            if let badge = item.badge {
                AppointmentStatusBadge(label: badge.label, status: badge.status)
            } else {
                Text(item.value ?? "No registrado")
                    .font(OtoGynTypography.detailValue)
                    .foregroundStyle(
                        item.value == nil ? OtoGynTheme.textSecondary : OtoGynTheme.textPrimary
                    )
                    .textSelection(.enabled)
            }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(OtoGynTheme.card)
        .clipShape(GroupedRowLayout.corners(index: index, count: items.count).shape)
        .accessibilityElement(children: .combine)
    }
}
