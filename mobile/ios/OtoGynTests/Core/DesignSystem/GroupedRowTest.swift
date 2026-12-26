import Testing

@testable import OtoGyn

struct GroupedRowTest {
    @Test
    func cornersRoundTheOuterEdgesOfTheGroup() {
        #expect(GroupedRowLayout.corners(index: 0, count: 1) == GroupedRowCorners(top: 24, bottom: 24))
        #expect(GroupedRowLayout.corners(index: 0, count: 3) == GroupedRowCorners(top: 24, bottom: 6))
        #expect(GroupedRowLayout.corners(index: 1, count: 3) == GroupedRowCorners(top: 6, bottom: 6))
        #expect(GroupedRowLayout.corners(index: 2, count: 3) == GroupedRowCorners(top: 6, bottom: 24))
    }
}
