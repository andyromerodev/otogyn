import SwiftUI

/// "Registrar gasto" or "Editar gasto", presented like the payment form: the only way out is "Cancelar".
struct ExpenseFormScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var viewModel: ExpenseFormViewModel
    @State private var isConfirmingDiscard = false
    private let onSaved: () -> Void

    init(viewModel: ExpenseFormViewModel, onSaved: @escaping () -> Void) {
        _viewModel = State(initialValue: viewModel)
        self.onSaved = onSaved
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                ScreenTopBar(
                    title: viewModel.isEditing ? "Editar gasto" : "Registrar gasto",
                    systemImage: "xmark",
                    accessibilityLabel: "Cancelar",
                    isEnabled: !viewModel.state.isBusy
                ) {
                    leave()
                }
                .padding(.horizontal, 16)
                .padding(.top, 8)

                form
            }
            .background(OtoGynTheme.background)
            .toolbar(.hidden, for: .navigationBar)
            .alert("¿Descartar los cambios?", isPresented: $isConfirmingDiscard) {
                Button("Descartar", role: .destructive) { dismiss() }
                Button("Seguir editando", role: .cancel) {}
            }
            .sheet(isPresented: categoryPickerPresented) {
                categoryPicker
            }
            .interactiveDismissDisabled(viewModel.state.isBusy)
        }
        .otoGynTheme()
        .onChange(of: viewModel.state.error) { _, error in
            // VoiceOver does not read a text that just appears.
            if let error {
                AccessibilityNotification.Announcement(error).post()
            }
        }
        .onChange(of: viewModel.pendingEffects.count, initial: true) {
            for effect in viewModel.consumeEffects() {
                switch effect {
                case .saved, .deleted:
                    onSaved()
                    dismiss()
                }
            }
        }
    }

    private func leave() {
        if viewModel.state.isBusy { return }
        if viewModel.hasUnsavedChanges {
            isConfirmingDiscard = true
        } else {
            dismiss()
        }
    }

    private var form: some View {
        ScrollView {
            VStack(spacing: 12) {
                FormField(label: "Descripción", text: binding(\.description) { .descriptionChanged($0) })

                FormPickerField(
                    label: "Categoría",
                    value: viewModel.state.categoryName.isEmpty
                        ? "Selecciona una categoría"
                        : viewModel.state.categoryName,
                    isPlaceholder: viewModel.state.categoryName.isEmpty,
                    systemImage: "chevron.down"
                ) {
                    viewModel.onIntent(.categoryPickerOpened)
                }

                FormField(
                    label: "Monto (S/)",
                    text: binding(\.amount) { .amountChanged($0) },
                    keyboardType: .decimalPad
                )
                .autocorrectionDisabled()

                DatePickerField(
                    label: "Fecha del gasto",
                    date: viewModel.state.date,
                    value: AppointmentFormatting.dateDisplay(viewModel.state.date)
                ) {
                    viewModel.onIntent(.dateSelected($0))
                }

                FormField(
                    label: "Notas",
                    placeholder: "Opcional",
                    text: binding(\.notes) { .notesChanged($0) },
                    axis: .vertical
                )
                .autocorrectionDisabled()

                if let error = viewModel.state.error {
                    Text(error)
                        .font(.footnote)
                        .foregroundStyle(OtoGynTheme.error)
                        .multilineTextAlignment(.center)
                }

                PrimaryButton(
                    title: viewModel.state.isSaving ? "Guardando..." : saveTitle,
                    isEnabled: !viewModel.state.isBusy
                ) {
                    viewModel.onIntent(.save)
                }

                if viewModel.isEditing {
                    FinanceDeleteButton(
                        confirmationTitle: "¿Eliminar este gasto?",
                        isDeleting: viewModel.state.isDeleting
                    ) {
                        viewModel.onIntent(.delete)
                    }
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 16)
            .padding(.bottom, 24)
            .disabled(viewModel.state.isBusy)
        }
        .scrollDismissesKeyboard(.interactively)
    }

    private var saveTitle: String {
        viewModel.isEditing ? "Guardar cambios" : "Guardar gasto"
    }

    private var categoryPickerPresented: Binding<Bool> {
        Binding(
            get: { viewModel.state.isCategoryPickerOpen },
            set: { presented in
                if !presented {
                    viewModel.onIntent(.categoryPickerClosed)
                }
            }
        )
    }

    private var categoryPicker: some View {
        PickerDialog(
            title: "Seleccionar categoría",
            searchLabel: "Buscar categoría",
            search: binding(\.categorySearch) { .categorySearchChanged($0) },
            isLoading: viewModel.state.isLoadingCategories,
            error: viewModel.state.categoriesError,
            emptyMessage: "No se encontraron categorías.",
            options: viewModel.state.visibleCategories,
            optionKey: \.id,
            optionLabel: { $0.name },
            onOptionSelected: { viewModel.onIntent(.categorySelected($0)) },
            onRetry: { viewModel.onIntent(.categoryPickerOpened) },
            onDismiss: { viewModel.onIntent(.categoryPickerClosed) }
        )
    }

    private func binding<Value>(
        _ keyPath: KeyPath<ExpenseFormState, Value>,
        _ intent: @escaping (Value) -> ExpenseFormIntent
    ) -> Binding<Value> {
        Binding(get: { viewModel.state[keyPath: keyPath] }, set: { viewModel.onIntent(intent($0)) })
    }
}
