import SwiftUI

enum LoadingSkeletonVariant {
    case patientList
    case patientDetail
    case patientForm
    case dashboard
    case appointmentList
    case appointmentDetail
    case appointmentForm
    case appointmentSlots
    case calendar
    case calendarDay
}

/// Placeholder shaped like the screen content while its data is loading.
struct LoadingSkeleton: View {
    let variant: LoadingSkeletonVariant
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isPulsing = false

    var body: some View {
        content
            .opacity(reduceMotion ? 1 : (isPulsing ? 0.45 : 1))
            .animation(
                reduceMotion ? nil : .easeInOut(duration: 0.9).repeatForever(autoreverses: true),
                value: isPulsing
            )
            .onAppear {
                if !reduceMotion {
                    isPulsing = true
                }
                AccessibilityNotification.Announcement("Cargando").post()
            }
            .onChange(of: reduceMotion) { _, reduced in
                isPulsing = !reduced
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Cargando")
    }

    @ViewBuilder
    private var content: some View {
        switch variant {
        case .patientList:
            PatientListSkeleton()
        case .patientDetail:
            PatientDetailSkeleton()
        case .patientForm:
            PatientFormSkeleton()
        case .dashboard:
            DashboardSkeleton()
        case .appointmentList:
            PatientListSkeleton()
        case .appointmentDetail:
            PatientDetailSkeleton()
        case .appointmentForm:
            AppointmentFormSkeleton()
        case .appointmentSlots:
            AppointmentSlotsSkeleton()
        case .calendar:
            CalendarSkeleton()
        case .calendarDay:
            CalendarDaySkeleton()
        }
    }
}

private struct CalendarSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(spacing: 10) {
                HStack {
                    SkeletonBlock(width: 48, height: 38, cornerRadius: 14)
                    Spacer()
                    SkeletonBlock(width: 140, height: 24, cornerRadius: 8)
                    Spacer()
                    SkeletonBlock(width: 48, height: 38, cornerRadius: 14)
                }
                HStack(spacing: 4) {
                    ForEach(0..<7, id: \.self) { _ in
                        SkeletonBlock(height: 14)
                    }
                }
                ForEach(0..<5, id: \.self) { _ in
                    HStack(spacing: 4) {
                        ForEach(0..<7, id: \.self) { _ in
                            SkeletonBlock(height: 44, cornerRadius: 14)
                        }
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .background(OtoGynTheme.card)
            .clipShape(RoundedRectangle(cornerRadius: 32, style: .continuous))
            SkeletonBlock(width: 180, height: 20)
            CalendarDaySkeleton()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct CalendarDaySkeleton: View {
    var body: some View {
        VStack(spacing: 3) {
            ForEach(0..<3, id: \.self) { index in
                HStack(spacing: 12) {
                    SkeletonBlock(width: 56, height: 48, cornerRadius: 16)
                    VStack(alignment: .leading, spacing: 6) {
                        SkeletonBlock(
                            width: index % 2 == 0 ? 180 : 150,
                            height: 16
                        )
                        SkeletonBlock(width: 110, height: 13)
                    }
                    Spacer()
                    SkeletonBlock(width: 72, height: 22, cornerRadius: 11)
                }
                .padding(.vertical, 12)
                .padding(.horizontal, 14)
                .background(OtoGynTheme.card)
                .clipShape(GroupedRowLayout.corners(index: index, count: 3).shape)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct AppointmentFormSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            ForEach(0..<4, id: \.self) { index in
                VStack(alignment: .leading, spacing: 6) {
                    SkeletonBlock(width: 100, height: 14)
                    SkeletonBlock(height: index == 3 ? 88 : 44, cornerRadius: 10)
                }
            }
            AppointmentSlotsSkeleton()
            VStack(alignment: .leading, spacing: 6) {
                SkeletonBlock(width: 100, height: 14)
                SkeletonBlock(height: 44, cornerRadius: 10)
            }
            VStack(alignment: .leading, spacing: 6) {
                SkeletonBlock(width: 130, height: 14)
                SkeletonBlock(height: 88, cornerRadius: 10)
            }
            HStack(spacing: 12) {
                SkeletonBlock(width: 24, height: 24, cornerRadius: 4)
                SkeletonBlock(width: 170, height: 16)
            }
            .frame(minHeight: 44)
            SkeletonBlock(height: 44, cornerRadius: 12)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct AppointmentSlotsSkeleton: View {
    var body: some View {
        VStack(spacing: 8) {
            ForEach(0..<2, id: \.self) { _ in
                HStack(spacing: 8) {
                    ForEach(0..<3, id: \.self) { _ in
                        SkeletonBlock(height: 44, cornerRadius: 8)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct SkeletonBlock: View {
    var width: CGFloat? = nil
    let height: CGFloat
    var cornerRadius: CGFloat = 4

    @ViewBuilder
    var body: some View {
        if let width {
            RoundedRectangle(cornerRadius: cornerRadius)
                .fill(OtoGynTheme.primarySoft)
                .frame(width: width, height: height)
        } else {
            RoundedRectangle(cornerRadius: cornerRadius)
                .fill(OtoGynTheme.primarySoft)
                .frame(maxWidth: .infinity)
                .frame(height: height)
        }
    }
}

private struct PatientListSkeleton: View {
    var body: some View {
        VStack(spacing: 3) {
            ForEach(0..<6, id: \.self) { index in
                HStack(spacing: 12) {
                    SkeletonBlock(width: 56, height: 48, cornerRadius: 16)
                    VStack(alignment: .leading, spacing: 6) {
                        SkeletonBlock(width: index % 2 == 0 ? 160 : 132, height: 16)
                        SkeletonBlock(width: 96, height: 13)
                    }
                    Spacer()
                    if index == 0 {
                        SkeletonBlock(width: 72, height: 22, cornerRadius: 11)
                    }
                }
                .padding(.vertical, 12)
                .padding(.horizontal, 14)
                .background(OtoGynTheme.card)
                .clipShape(GroupedRowLayout.corners(index: index, count: 6).shape)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct PatientDetailSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            SkeletonBlock(width: 64, height: 22, cornerRadius: 11)
            ForEach(0..<6, id: \.self) { index in
                VStack(alignment: .leading, spacing: 4) {
                    SkeletonBlock(width: 110, height: 14)
                    SkeletonBlock(width: index % 2 == 0 ? 210 : 150, height: 17)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct PatientFormSkeleton: View {
    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            ForEach(0..<6, id: \.self) { index in
                VStack(alignment: .leading, spacing: 6) {
                    SkeletonBlock(width: 100, height: 14)
                    SkeletonBlock(height: index == 5 ? 88 : 44, cornerRadius: 10)
                }
            }
            HStack(spacing: 12) {
                SkeletonBlock(width: 24, height: 24, cornerRadius: 4)
                SkeletonBlock(width: 200, height: 16)
            }
            .frame(minHeight: 44)
            SkeletonBlock(height: 44, cornerRadius: 12)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct DashboardSkeleton: View {
    var body: some View {
        VStack(spacing: 8) {
            UnevenRoundedRectangle(
                topLeadingRadius: 44,
                bottomLeadingRadius: 12,
                bottomTrailingRadius: 44,
                topTrailingRadius: 44,
                style: .continuous
            )
            .fill(OtoGynTheme.primarySoft)
            .frame(height: 176)
            ForEach(0..<2, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(0..<2, id: \.self) { column in
                        metricShape(row * 2 + column)
                            .fill(OtoGynTheme.primarySoft)
                            .frame(height: 88)
                    }
                }
            }
            HStack {
                SkeletonBlock(width: 132, height: 24)
                Spacer()
                SkeletonBlock(width: 72, height: 16)
            }
            VStack(spacing: 3) {
                ForEach(0..<3, id: \.self) { index in
                    rowSkeleton(index)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func metricShape(_ index: Int) -> UnevenRoundedRectangle {
        let inner: CGFloat = 10
        let outer: CGFloat = 28
        return UnevenRoundedRectangle(
            topLeadingRadius: index == 0 ? outer : inner,
            bottomLeadingRadius: index == 2 ? outer : inner,
            bottomTrailingRadius: index == 3 ? outer : inner,
            topTrailingRadius: index == 1 ? outer : inner,
            style: .continuous
        )
    }

    private func rowShape(_ index: Int) -> UnevenRoundedRectangle {
        let top: CGFloat = index == 0 ? 24 : 6
        let bottom: CGFloat = index == 2 ? 24 : 6
        return UnevenRoundedRectangle(
            topLeadingRadius: top,
            bottomLeadingRadius: bottom,
            bottomTrailingRadius: bottom,
            topTrailingRadius: top,
            style: .continuous
        )
    }

    private func rowSkeleton(_ index: Int) -> some View {
        HStack(spacing: 12) {
            SkeletonBlock(width: 56, height: 48, cornerRadius: 16)
            VStack(alignment: .leading, spacing: 6) {
                SkeletonBlock(width: index % 2 == 0 ? 150 : 120, height: 16)
                SkeletonBlock(width: 100, height: 13)
            }
            Spacer()
            SkeletonBlock(width: 72, height: 22, cornerRadius: 11)
        }
        .padding(.vertical, 12)
        .padding(.horizontal, 14)
        .background(OtoGynTheme.card)
        .clipShape(rowShape(index))
    }
}
