import SwiftUI
import UIKit

struct PresurgicalListScreen: View {
    @Environment(\.openURL) private var openURL
    let viewModel: PresurgicalListViewModel
    let onOpenDetail: (String) -> Void

    var body: some View {
        VStack(spacing: 8) {
            Text("Fichas prequirúrgicas · \(FormsFormatting.presurgicalSubtitle(viewModel.state.allTotal))")
                .font(OtoGynTypography.rowSecondary)
                .foregroundStyle(OtoGynTheme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 16)
            share
            SearchField(prompt: "Nombre, DNI, teléfono o procedimiento...", text: search)
                .padding(.horizontal, 16)
            FormsFilterBar(selected: viewModel.state.filter, title: title) {
                viewModel.onIntent(.filterSelected($0))
            }
            FormsListContent(
                state: viewModel.state,
                emptyMessage: "No hay fichas para mostrar.",
                onRetry: { viewModel.onIntent(viewModel.state.items.isEmpty ? .load : .refresh) },
                onRefresh: {
                    viewModel.onIntent(.refresh)
                    await viewModel.loadTask?.value
                },
                onLoadMore: { viewModel.onIntent(.loadMore) },
                row: row
            )
        }
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case let .openDetail(id):
                    onOpenDetail(id)
                case let .copyLink(link):
                    UIPasteboard.general.string = link
                    AccessibilityNotification.Announcement("Enlace copiado").post()
                case .openShare:
                    openURL(FormsFormatting.presurgicalWhatsAppShareURL)
                }
            }
        }
    }

    private var share: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Formulario para el paciente")
                .font(OtoGynTypography.rowTitle)
            Text(FormsFormatting.presurgicalPublicURL)
                .font(OtoGynTypography.rowSecondary)
                .foregroundStyle(OtoGynTheme.textSecondary)
            HStack(spacing: 8) {
                OtoGynFilterChip(
                    label: viewModel.state.linkCopied ? "Enlace copiado" : "Copiar enlace",
                    isSelected: false
                ) {
                    viewModel.onIntent(.copyLinkClicked)
                }
                OtoGynFilterChip(label: "Enviar por WhatsApp", isSelected: true) {
                    viewModel.onIntent(.shareClicked)
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(OtoGynTheme.card)
        .clipShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .padding(.horizontal, 16)
    }

    private func row(_ form: PresurgicalForm, corners: GroupedRowCorners) -> some View {
        let alerts = FormsFormatting.alertCount(form.answers)
        return Button {
            viewModel.onIntent(.formClicked(form.id))
        } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text(form.fullName)
                    .font(OtoGynTypography.rowTitle)
                    .foregroundStyle(OtoGynTheme.textPrimary)
                Text("\(form.proposedProcedure) · DNI/CE \(form.documentId)")
                    .font(OtoGynTypography.rowSecondary)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                Text(FormsFormatting.mediumDateTime(form.createdAt))
                    .font(OtoGynTypography.rowSecondary)
                    .foregroundStyle(OtoGynTheme.textSecondary)
                HStack(spacing: 6) {
                    if alerts > 0 {
                        FormsStatusBadge(label: FormsFormatting.alertLabel(alerts), isWarning: true)
                    }
                    FormsStatusBadge(
                        label: FormsFormatting.presurgicalStatus(form.status),
                        isWarning: form.status == "pending_review"
                    )
                }
            }
            .padding(.vertical, 12)
            .padding(.horizontal, 14)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(OtoGynTheme.card)
            .clipShape(corners.shape)
            .contentShape(corners.shape)
        }
        .buttonStyle(.plain)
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
}
