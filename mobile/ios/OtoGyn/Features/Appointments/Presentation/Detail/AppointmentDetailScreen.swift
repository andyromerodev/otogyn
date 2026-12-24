import SwiftUI

private let appointmentStatuses: [AppointmentStatus] = [
    .scheduled,
    .confirmed,
    .checkedIn,
    .inProgress,
    .completed,
    .noShow,
]

struct AppointmentDetailScreen: View {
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
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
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
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(OtoGynTheme.background)
        .navigationTitle("Detalle de cita")
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(!viewModel.state.canNavigateBack)
        // Re-tapping the active tab pops to root; hide the tab bar so it cannot skip the back block.
        .toolbar(viewModel.state.isSaving ? .hidden : .visible, for: .tabBar)
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                if viewModel.state.canEdit {
                    Button("Editar") {
                        viewModel.onIntent(.editClicked)
                    }
                    .disabled(viewModel.state.isSaving)
                }
            }
        }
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
        if appointment.isUrgent {
            Text("Urgente")
                .font(.caption.weight(.semibold))
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .foregroundStyle(.white)
                .background(OtoGynTheme.error)
                .clipShape(Capsule())
        }
        Text(appointment.patientName)
            .font(.title2.weight(.bold))
            .foregroundStyle(OtoGynTheme.textPrimary)
            .textSelection(.enabled)
        field("Servicio", appointment.serviceName)
        field("Fecha", AppointmentFormatting.dateLabel(appointment.startAt))
        field("Horario", appointment.timeLabel)
        if AppointmentStatusBadge.tone(for: appointment.status.wire) == .error {
            VStack(alignment: .leading, spacing: 4) {
                Text("Estado")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(OtoGynTheme.textSecondary)
                AppointmentStatusBadge(
                    label: statusText(of: appointment),
                    status: appointment.status.wire
                )
            }
            .accessibilityElement(children: .combine)
        } else {
            field("Estado", statusText(of: appointment))
        }
        field("Motivo breve", appointment.reason)
        field("Notas administrativas", appointment.notes)
        field("Precio acordado", AppointmentFormatting.priceLabel(appointment.agreedPrice))
        if viewModel.state.canModify {
            statusPicker(appointment)
            Button(role: .destructive) {
                viewModel.onIntent(.cancelClicked)
            } label: {
                Text("Cancelar cita")
                    .font(.headline)
                    .frame(maxWidth: .infinity, minHeight: 44)
                    .foregroundStyle(.white)
                    .background(OtoGynTheme.error)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .contentShape(RoundedRectangle(cornerRadius: 12))
            }
            .disabled(viewModel.state.isSaving)
            .opacity(viewModel.state.isSaving ? 0.5 : 1)
        }
    }

    private func statusPicker(_ appointment: AppointmentDetail) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Cambiar estado")
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textSecondary)
            Menu {
                ForEach(appointmentStatuses, id: \.self) { status in
                    Button(AppointmentFormatting.statusLabel(status)) {
                        viewModel.onIntent(.statusSelected(status))
                    }
                    .disabled(status == appointment.status || viewModel.state.isSaving)
                }
            } label: {
                HStack {
                    Text(statusText(of: appointment))
                        .foregroundStyle(OtoGynTheme.textPrimary)
                    Spacer()
                    Image(systemName: "chevron.down")
                        .foregroundStyle(OtoGynTheme.textSecondary)
                }
                .padding(.horizontal, 12)
                .frame(minHeight: 44)
                .background(Color.white)
                .overlay {
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(OtoGynTheme.primary.opacity(0.5), lineWidth: 1)
                }
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .contentShape(Rectangle())
            }
            .disabled(viewModel.state.isSaving)
            .accessibilityLabel("Cambiar estado")
            .accessibilityValue(statusText(of: appointment))
        }
    }

    private func statusText(of appointment: AppointmentDetail) -> String {
        AppointmentFormatting.statusText(appointment.status, apiStatusLabel: appointment.statusLabel)
    }

    private func field(_ label: String, _ value: String?) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(OtoGynTheme.textSecondary)
            Text(value ?? "No registrado")
                .font(.body)
                .textSelection(.enabled)
        }
        .accessibilityElement(children: .combine)
    }
}
