import SwiftUI

private let appointmentStatuses: [AppointmentStatus] = [
    .scheduled,
    .confirmed,
    .checkedIn,
    .inProgress,
    .completed,
    .noShow,
]

enum AppointmentDetailLayout {
    /// Actions stay side by side unless accessibility text sizes need a full row each.
    static func actionColumns(for dynamicTypeSize: DynamicTypeSize) -> Int {
        dynamicTypeSize.isAccessibilitySize ? 1 : 2
    }
}

struct AppointmentDetailScreen: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var viewModel: AppointmentDetailViewModel
    @State private var isEditing = false
    private let makeFormViewModel: () -> AppointmentFormViewModel
    private let onAppointmentChanged: () -> Void

    init(
        viewModel: AppointmentDetailViewModel,
        makeFormViewModel: @escaping () -> AppointmentFormViewModel,
        onAppointmentChanged: @escaping () -> Void
    ) {
        _viewModel = State(initialValue: viewModel)
        self.makeFormViewModel = makeFormViewModel
        self.onAppointmentChanged = onAppointmentChanged
    }

    var body: some View {
        VStack(spacing: 0) {
            ScreenTopBar(
                title: "Detalle de cita",
                systemImage: "arrow.left",
                accessibilityLabel: "Volver",
                isEnabled: viewModel.state.canNavigateBack
            ) {
                dismiss()
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)

            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if let error = viewModel.state.error {
                        ErrorView(message: error) {
                            viewModel.onIntent(.load)
                        }
                    }

                    if let appointment = viewModel.state.appointment {
                        details(of: appointment)
                    } else if viewModel.state.showSkeleton {
                        LoadingSkeleton(variant: .appointmentDetail)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 16)
                .padding(.bottom, 24)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .background(OtoGynTheme.background)
        .toolbar(.hidden, for: .navigationBar)
        // Re-tapping the active tab pops to root; hide the tab bar so it cannot skip the back block.
        .toolbar(viewModel.state.isSaving ? .hidden : .visible, for: .tabBar)
        .fullScreenCover(isPresented: $isEditing) {
            AppointmentFormScreen(viewModel: makeFormViewModel()) {
                viewModel.onIntent(.load)
                onAppointmentChanged()
            }
        }
        .task {
            viewModel.onIntent(.load)
        }
        .onChange(of: viewModel.state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .appointmentChanged:
                    onAppointmentChanged()
                case .openEdit:
                    isEditing = true
                }
            }
        }
        .alert("¿Cancelar la cita?", isPresented: cancelConfirmation) {
            Button("Volver", role: .cancel) {
                viewModel.onIntent(.cancelDismissed)
            }
            Button("Sí, cancelar", role: .destructive) {
                viewModel.onIntent(.cancelConfirmed)
            }
        } message: {
            Text("La cita se marcará como cancelada.")
        }
    }

    private var cancelConfirmation: Binding<Bool> {
        Binding(
            get: { viewModel.state.showCancelConfirmation },
            set: { presented in
                if !presented {
                    viewModel.onIntent(.cancelDismissed)
                }
            }
        )
    }

    @ViewBuilder
    private func details(of appointment: AppointmentDetail) -> some View {
        AppointmentDetailHero(appointment: appointment)
        DetailGroup(items: detailItems(of: appointment))
        if viewModel.state.canModify {
            actions(for: appointment)
        }
    }

    private func detailItems(of appointment: AppointmentDetail) -> [DetailItem] {
        let statusText = statusText(of: appointment)
        let statusItem: DetailItem
        if AppointmentStatusBadge.tone(for: appointment.status.wire) == .error {
            statusItem = DetailItem(
                label: "Estado",
                value: statusText,
                badge: DetailBadge(label: statusText, status: appointment.status.wire)
            )
        } else {
            statusItem = DetailItem(label: "Estado", value: statusText)
        }
        return [
            DetailItem(label: "Servicio", value: appointment.serviceName),
            DetailItem(label: "Fecha", value: AppointmentFormatting.dateLabel(appointment.startAt)),
            DetailItem(
                label: "Horario",
                value: AppointmentFormatting.timeRangeLabel(appointment.timeLabel)
            ),
            statusItem,
            DetailItem(label: "Motivo breve", value: appointment.reason),
            DetailItem(label: "Notas administrativas", value: appointment.notes),
            DetailItem(
                label: "Precio acordado",
                value: appointment.agreedPrice.map { AppointmentFormatting.priceLabel($0) }
            ),
        ]
    }

    @ViewBuilder
    private func actions(for appointment: AppointmentDetail) -> some View {
        let isSaving = viewModel.state.isSaving
        let stacked = AppointmentDetailLayout.actionColumns(for: dynamicTypeSize) == 1
        let status = statusText(of: appointment)
        VStack(spacing: 12) {
            if stacked {
                VStack(spacing: 8) {
                    editButton(isEnabled: !isSaving)
                    statusPicker(appointment, statusText: status, isEnabled: !isSaving)
                }
            } else {
                HStack(spacing: 8) {
                    editButton(isEnabled: !isSaving)
                        .frame(maxWidth: .infinity)
                    statusPicker(appointment, statusText: status, isEnabled: !isSaving)
                        .frame(maxWidth: .infinity)
                }
            }
            cancelButton(isEnabled: !isSaving)
        }
    }

    private func editButton(isEnabled: Bool) -> some View {
        Button {
            viewModel.onIntent(.editClicked)
        } label: {
            Text("Editar")
                .font(OtoGynTypography.buttonLabel)
                .foregroundStyle(.white)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, minHeight: 56)
                .background(OtoGynTheme.primary)
                .clipShape(Capsule())
                .contentShape(Capsule())
                .opacity(isEnabled ? 1 : 0.5)
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
    }

    private func statusPicker(
        _ appointment: AppointmentDetail,
        statusText: String,
        isEnabled: Bool
    ) -> some View {
        Menu {
            ForEach(appointmentStatuses, id: \.self) { status in
                Button(AppointmentFormatting.statusLabel(status)) {
                    viewModel.onIntent(.statusSelected(status))
                }
                .disabled(status == appointment.status || !isEnabled)
            }
        } label: {
            HStack(spacing: 4) {
                Text("Cambiar estado")
                    .font(OtoGynTypography.buttonLabel)
                    .foregroundStyle(OtoGynTheme.onPrimaryContainer)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "chevron.down")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(OtoGynTheme.onPrimaryContainer)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: 56)
            .background(OtoGynTheme.primarySoft)
            .clipShape(Capsule())
            .contentShape(Capsule())
            .opacity(isEnabled ? 1 : 0.5)
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
        .accessibilityLabel("Cambiar estado")
        .accessibilityValue(statusText)
    }

    private func cancelButton(isEnabled: Bool) -> some View {
        Button(role: .destructive) {
            viewModel.onIntent(.cancelClicked)
        } label: {
            Text("Cancelar cita")
                .font(OtoGynTypography.buttonLabel)
                .foregroundStyle(OtoGynTheme.error)
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .frame(maxWidth: .infinity, minHeight: 56)
                .background(OtoGynTheme.urgentTile)
                .clipShape(Capsule())
                .contentShape(Capsule())
                .opacity(isEnabled ? 1 : 0.5)
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
    }

    private func statusText(of appointment: AppointmentDetail) -> String {
        AppointmentFormatting.statusText(appointment.status, apiStatusLabel: appointment.statusLabel)
    }
}

private struct AppointmentDetailHero: View {
    let appointment: AppointmentDetail
    @ScaledMetric(relativeTo: .largeTitle) private var nameSize: CGFloat = 32

    private let shape = UnevenRoundedRectangle(
        topLeadingRadius: 44,
        bottomLeadingRadius: 12,
        bottomTrailingRadius: 44,
        topTrailingRadius: 44,
        style: .continuous
    )

    var body: some View {
        ZStack(alignment: .topTrailing) {
            OtoGynTheme.primary
            SoftStarShape()
                .fill(Color.white.opacity(0.12))
                .frame(width: 130, height: 130)
                .offset(x: 16, y: -18)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 8) {
                    AppointmentStatusBadge(
                        label: AppointmentFormatting.statusText(
                            appointment.status,
                            apiStatusLabel: appointment.statusLabel
                        ),
                        status: appointment.status.wire
                    )
                    if appointment.isUrgent {
                        UrgentBadge()
                    }
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(appointment.patientName)
                        .font(.system(size: nameSize, weight: .heavy))
                        .foregroundStyle(.white)
                        .fixedSize(horizontal: false, vertical: true)
                        .textSelection(.enabled)
                    Text(
                        AppointmentFormatting.listSubtitle(
                            serviceName: appointment.serviceName,
                            timeLabel: appointment.timeLabel
                        )
                    )
                    .font(OtoGynTypography.detailSubtitle)
                    .foregroundStyle(OtoGynTheme.primarySoft)
                    .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.vertical, 24)
            .padding(.horizontal, 24)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .clipShape(shape)
    }
}
