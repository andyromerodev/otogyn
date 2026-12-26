import SwiftUI

private enum FormsTab: CaseIterable {
    case preEvaluations
    case presurgical

    var title: String {
        switch self {
        case .preEvaluations: "Pre-evaluaciones"
        case .presurgical: "Prequirúrgicas"
        }
    }
}

struct FormsScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var tab: FormsTab = .preEvaluations
    @State private var preEvaluations: PreEvaluationListViewModel
    @State private var presurgical: PresurgicalListViewModel
    @State private var openedPreEvaluation: String?
    @State private var openedPresurgical: String?
    private let container: FormsContainer
    private let patientDestination: (String) -> AnyView
    private let onPatientCreated: () -> Void

    init(
        container: FormsContainer,
        patientDestination: @escaping (String) -> AnyView,
        onPatientCreated: @escaping () -> Void
    ) {
        self.container = container
        self.patientDestination = patientDestination
        self.onPatientCreated = onPatientCreated
        _preEvaluations = State(initialValue: container.makePreEvaluationListViewModel())
        _presurgical = State(initialValue: container.makePresurgicalListViewModel())
    }

    var body: some View {
        VStack(spacing: 8) {
            ScreenTopBar(title: "Formularios", systemImage: "arrow.left", accessibilityLabel: "Volver") {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)

            Picker("Formularios", selection: $tab) {
                ForEach(FormsTab.allCases, id: \.self) { tab in
                    Text(tab.title).tag(tab)
                }
            }
            .pickerStyle(.segmented)
            .padding(.horizontal, 16)

            switch tab {
            case .preEvaluations:
                PreEvaluationListScreen(viewModel: preEvaluations) { id in
                    // A second quick tap does not open another detail.
                    guard openedPreEvaluation == nil else { return }
                    openedPreEvaluation = id
                }
            case .presurgical:
                PresurgicalListScreen(viewModel: presurgical) { id in
                    guard openedPresurgical == nil else { return }
                    openedPresurgical = id
                }
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        .navigationDestination(item: $openedPreEvaluation) { id in
            PreEvaluationDetailScreen(
                viewModel: container.makePreEvaluationDetailViewModel(formId: id),
                patientDestination: patientDestination,
                onChanged: { preEvaluations.onIntent(.formsChanged) },
                onPatientCreated: onPatientCreated
            )
        }
        .navigationDestination(item: $openedPresurgical) { id in
            PresurgicalDetailScreen(
                viewModel: container.makePresurgicalDetailViewModel(formId: id),
                patientDestination: patientDestination,
                onChanged: { presurgical.onIntent(.formsChanged) }
            )
        }
    }
}

// MARK: - Shared pieces

/// Skeleton, empty, error and paging of both lists, like the other app lists.
struct FormsListContent<Item: Equatable & Sendable & Identifiable, Row: View>: View where Item.ID == String {
    let state: FormsListState<Item>
    let emptyMessage: String
    let onRetry: () -> Void
    let onRefresh: () async -> Void
    let onLoadMore: () -> Void
    @ViewBuilder let row: (Item, GroupedRowCorners) -> Row

    var body: some View {
        ScrollView {
            if state.showSkeleton {
                LoadingSkeleton(variant: .patientList)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
            } else {
                LazyVStack(spacing: 3) {
                    if state.items.isEmpty {
                        empty.padding(.vertical, 24)
                    } else {
                        if let error = state.error {
                            ErrorView(message: error, onRetry: onRetry)
                        }
                        ForEach(Array(state.items.enumerated()), id: \.element.id) { pair in
                            row(pair.element, GroupedRowLayout.corners(index: pair.offset, count: state.items.count))
                        }
                        if state.canLoadMore {
                            nextPage
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .scrollDismissesKeyboard(.immediately)
        .refreshable { await onRefresh() }
        .onChange(of: state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
    }

    @ViewBuilder
    private var empty: some View {
        if state.isLoading {
            LoadingView().frame(maxWidth: .infinity)
        } else if let error = state.error {
            ErrorView(message: error, onRetry: onRetry)
        } else {
            Text(emptyMessage)
                .font(OtoGynTypography.emptyState)
                .foregroundStyle(OtoGynTheme.textSecondary)
                .frame(maxWidth: .infinity)
        }
    }

    /// Loads by itself when reached. After a failure it waits for a tap.
    @ViewBuilder
    private var nextPage: some View {
        if state.error == nil {
            ProgressView()
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .id("\(state.items.count)-\(state.isLoading)")
                .onAppear(perform: onLoadMore)
        } else {
            Button("Cargar más", action: onLoadMore)
                .frame(maxWidth: .infinity, minHeight: 44)
        }
    }
}

struct FormsFilterBar: View {
    let selected: FormsFilter
    let title: (FormsFilter) -> String
    let onSelect: (FormsFilter) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(FormsFilter.allCases, id: \.self) { filter in
                    OtoGynFilterChip(label: title(filter), isSelected: selected == filter) {
                        onSelect(filter)
                    }
                }
            }
            .padding(.horizontal, 16)
        }
    }
}

struct FormsStatusBadge: View {
    let label: String
    var isWarning = false

    var body: some View {
        Text(label)
            .font(OtoGynTypography.badge)
            .foregroundStyle(isWarning ? OtoGynTheme.onPendingTile : OtoGynTheme.onPrimaryContainer)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(isWarning ? OtoGynTheme.pendingTile : OtoGynTheme.primarySoft)
            .clipShape(Capsule())
    }
}

/// A titled group of label and value rows, shaped like the other detail screens.
struct FormsSectionView<Extra: View>: View {
    let section: FormsSection
    @ViewBuilder var extra: () -> Extra

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(section.title)
                .font(OtoGynTypography.dayHeading)
                .foregroundStyle(OtoGynTheme.textPrimary)
                .accessibilityAddTraits(.isHeader)
            VStack(spacing: 3) {
                ForEach(Array(section.rows.enumerated()), id: \.offset) { pair in
                    card(index: pair.offset, count: section.rows.count) {
                        Text(pair.element.label)
                            .font(OtoGynTypography.detailLabel)
                            .foregroundStyle(OtoGynTheme.primary)
                        Text(pair.element.value)
                            .font(OtoGynTypography.detailValue)
                            .foregroundStyle(pair.element.alert ? OtoGynTheme.error : OtoGynTheme.textPrimary)
                    }
                }
            }
            if !section.items.isEmpty {
                VStack(spacing: 3) {
                    ForEach(Array(section.items.enumerated()), id: \.offset) { pair in
                        card(index: pair.offset, count: section.items.count) {
                            Text(pair.element.title)
                                .font(OtoGynTypography.rowTitle)
                            ForEach(Array(pair.element.lines.enumerated()), id: \.offset) { line in
                                Text(line.element)
                                    .font(OtoGynTypography.rowSecondary)
                                    .foregroundStyle(OtoGynTheme.textSecondary)
                            }
                        }
                    }
                }
            }
            extra()
        }
    }

    private func card<Content: View>(index: Int, count: Int, @ViewBuilder content: () -> Content) -> some View {
        VStack(alignment: .leading, spacing: 2, content: content)
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(OtoGynTheme.card)
            .clipShape(GroupedRowLayout.corners(index: index, count: count).shape)
            .accessibilityElement(children: .combine)
    }
}

extension FormsSectionView where Extra == EmptyView {
    init(section: FormsSection) {
        self.init(section: section) { EmptyView() }
    }
}
