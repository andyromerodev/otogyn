import SwiftUI

private struct AppointmentStatusOption: Identifiable {
    let status: AppointmentStatus
    let label: String

    var id: AppointmentStatus { status }
}

private let appointmentStatusOptions: [AppointmentStatusOption] = [
    AppointmentStatusOption(status: .scheduled, label: "Programada"),
    AppointmentStatusOption(status: .confirmed, label: "Confirmada"),
    AppointmentStatusOption(status: .checkedIn, label: "En sala"),
    AppointmentStatusOption(status: .inProgress, label: "En consulta"),
    AppointmentStatusOption(status: .completed, label: "Completada"),
    AppointmentStatusOption(status: .noShow, label: "No asistio"),
]

struct AppointmentDetailScreen: View {
    @State private var viewModel: AppointmentDetailViewModel
    private let onAppointmentChanged: () -> Void

    init(viewModel: AppointmentDetailViewModel, onAppointmentChanged: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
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
        field("Estado", appointment.statusLabel)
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
                ForEach(appointmentStatusOptions) { option in
                    Button(option.label) {
                        viewModel.onIntent(.statusSelected(option.status))
                    }
                    .disabled(option.status == appointment.status || viewModel.state.isSaving)
                }
            } label: {
                HStack {
                    Text(appointment.statusLabel)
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
            .accessibilityValue(appointment.statusLabel)
        }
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
