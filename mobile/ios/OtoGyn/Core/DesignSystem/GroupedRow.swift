import SwiftUI

struct GroupedRowCorners: Equatable, Sendable {
    let top: Int
    let bottom: Int

    var shape: UnevenRoundedRectangle {
        UnevenRoundedRectangle(
            topLeadingRadius: CGFloat(top),
            bottomLeadingRadius: CGFloat(bottom),
            bottomTrailingRadius: CGFloat(bottom),
            topTrailingRadius: CGFloat(top),
            style: .continuous
        )
    }
}

enum GroupedRowLayout {
    /// Group corners: 24 on the outer edges of the group and 6 between rows.
    static func corners(index: Int, count: Int) -> GroupedRowCorners {
        GroupedRowCorners(
            top: index == 0 ? 24 : 6,
            bottom: index == count - 1 ? 24 : 6
        )
    }
}
