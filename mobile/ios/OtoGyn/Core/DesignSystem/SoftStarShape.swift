import SwiftUI

/// A nine-point soft star used as the hero decoration.
struct SoftStarShape: Shape {
    var points = 9
    var innerRatio: CGFloat = 0.72

    func path(in rect: CGRect) -> Path {
        let center = CGPoint(x: rect.midX, y: rect.midY)
        let outerRadius = min(rect.width, rect.height) / 2
        let innerRadius = outerRadius * innerRatio
        let count = points * 2
        let vertices = (0..<count).map { index -> CGPoint in
            let radius = index % 2 == 0 ? outerRadius : innerRadius
            let angle = -CGFloat.pi / 2 + CGFloat(index) * .pi / CGFloat(points)
            return CGPoint(
                x: center.x + radius * cos(angle),
                y: center.y + radius * sin(angle)
            )
        }
        let midpoints = (0..<count).map { index -> CGPoint in
            let current = vertices[index]
            let next = vertices[(index + 1) % count]
            return CGPoint(x: (current.x + next.x) / 2, y: (current.y + next.y) / 2)
        }
        var path = Path()
        path.move(to: midpoints[count - 1])
        for index in 0..<count {
            path.addQuadCurve(to: midpoints[index], control: vertices[index])
        }
        path.closeSubpath()
        return path
    }
}
