import SwiftUI

/// The grouped list of payments and expenses.
struct MovementRows: View {
    let movements: [Movement]
    let onSelect: (Movement) -> Void

    var body: some View {
        LazyVStack(spacing: 3) {
            ForEach(Array(movements.enumerated()), id: \.element.id) { pair in
                Button {
                    onSelect(pair.element)
                } label: {
                    MovementRow(
                        movement: pair.element,
                        corners: GroupedRowLayout.corners(index: pair.offset, count: movements.count)
                    )
                }
                .buttonStyle(.plain)
            }
        }
    }
}

struct MovementRow: View {
    let movement: Movement
    let corners: GroupedRowCorners

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var isExpense: Bool {
        movement.kind == .expense
    }

    var body: some View {
        let stacks = FinanceLayout.stacksAmount(for: dynamicTypeSize)
        HStack(spacing: 12) {
            Image(systemName: isExpense ? "arrow.up" : "arrow.down")
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(isExpense ? OtoGynTheme.onUrgentTile : OtoGynTheme.primary)
                .frame(width: 48, height: 48)
                .background(isExpense ? OtoGynTheme.urgentTile : OtoGynTheme.primarySoft)
                .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(FinanceFormatting.movementTitle(movement))
                    .font(OtoGynTypography.rowTitle)
                    .foregroundStyle(OtoGynTheme.textPrimary)
                    .fixedSize(horizontal: false, vertical: true)
                Text(FinanceFormatting.movementSubtitle(movement))
                    .font(OtoGynTypography.rowSecondary)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                    .fixedSize(horizontal: false, vertical: true)
                if stacks {
                    amount
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if !stacks {
                amount.layoutPriority(1)
            }
        }
        .padding(.vertical, 12)
        .padding(.horizontal, 14)
        .background(OtoGynTheme.card)
        .clipShape(corners.shape)
        .accessibilityElement(children: .combine)
    }

    private var amount: some View {
        Text(FinanceFormatting.movementAmount(movement))
            .font(OtoGynTypography.rowTitle.weight(.bold))
            .foregroundStyle(isExpense ? OtoGynTheme.error : OtoGynTheme.primary)
            .lineLimit(1)
            .minimumScaleFactor(0.6)
    }
}
