import SwiftUI

struct PreEvaluationListScreen: View {
    let viewModel: PreEvaluationListViewModel
    let onOpenDetail: (String) -> Void

    var body: some View {
        VStack(spacing: 8) {
            Text(FormsFormatting.preEvaluationSubtitle(viewModel.state.allTotal))
                .font(OtoGynTypography.rowSecondary)
                .foregroundStyle(OtoGynTheme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 16)
            SearchField(prompt: "Nombre, telefono o email...", text: search)
                .padding(.horizontal, 16)
            FormsFilterBar(selected: viewModel.state.filter, title: title) {
                viewModel.onIntent(.filterSelected($0))
            }
            messages
            FormsListContent(
                state: viewModel.state,
                emptyMessage: viewModel.state.allTotal == 0
                    ? "Aun no se ha recibido ningun formulario."
                    : "No se encontraron formularios con estos filtros.",
                onRetry: { viewModel.onIntent(viewModel.state.items.isEmpty ? .load : .refresh) },
                onRefresh: {
                    viewModel.onIntent(.refresh)
                    await viewModel.loadTask?.value
                },
                onLoadMore: { viewModel.onIntent(.loadMore) },
                row: row
            )
        }
        .alert("¿Eliminar paciente de pre-evaluación?", isPresented: deletePresented) {
            Button("Eliminar", role: .destructive) { viewModel.onIntent(.deleteConfirmed) }
            Button("Cancelar", role: .cancel) { viewModel.onIntent(.deleteDismissed) }
        } message: {
            let name = viewModel.state.pendingDelete?.fullName ?? "este paciente"
            Text("¿Estás seguro de que deseas eliminar la pre-evaluación de \(name)? Esta acción no se puede deshacer.")
        }
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case let .openDetail(id):
                    onOpenDetail(id)
                }
            }
        }
    }

    @ViewBuilder
    private var messages: some View {
        if let notice = viewModel.state.notice {
            message(notice, color: OtoGynTheme.primary)
        }
        if let error = viewModel.state.actionError {
            message(error, color: OtoGynTheme.error)
        }
    }

    private func message(_ text: String, color: Color) -> some View {
        Text(text)
            .font(OtoGynTypography.rowSecondary)
            .foregroundStyle(color)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 16)
            .onAppear { AccessibilityNotification.Announcement(text).post() }
    }

    private func row(_ form: PreEvaluationForm, corners: GroupedRowCorners) -> some View {
        HStack(spacing: 0) {
            Button {
                viewModel.onIntent(.formClicked(form.id))
            } label: {
                HStack(spacing: 12) {
                    InitialsAvatar(name: form.fullName)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(form.fullName)
                            .font(OtoGynTypography.rowTitle)
                            .foregroundStyle(OtoGynTheme.textPrimary)
                        Text("\(form.phone) · \(FormsFormatting.shortDay(form.createdAt))")
                            .font(OtoGynTypography.rowSecondary)
                            .foregroundStyle(OtoGynTheme.textSecondary)
                        FormsStatusBadge(
                            label: FormsFormatting.listStatus(form.status),
                            isWarning: form.status == "pending_review"
                        )
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.vertical, 12)
                .padding(.leading, 14)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            Button {
                viewModel.onIntent(.deleteClicked(form))
            } label: {
                Image(systemName: "trash")
                    .foregroundStyle(OtoGynTheme.error)
                    .frame(width: 48, height: 48)
            }
            .buttonStyle(.plain)
            .disabled(viewModel.state.isDeleting)
            .accessibilityLabel("Eliminar paciente")
        }
        .background(OtoGynTheme.card)
        .clipShape(corners.shape)
    }

    private func title(of filter: FormsFilter) -> String {
        switch filter {
        case .all: "Todas"
        case .pendingReview: "Pendientes"
        case .reviewed: "Revisadas"
        }
    }

    private var search: Binding<String> {
        Binding(get: { viewModel.state.search }, set: { viewModel.onIntent(.searchChanged($0)) })
    }

    private var deletePresented: Binding<Bool> {
        Binding(
            get: { viewModel.state.pendingDelete != nil && !viewModel.state.isDeleting },
            // The buttons send the intent; dismissing only happens through them.
            set: { _ in }
        )
    }
}
