import SwiftUI

/// A sheet to search and pick one option; the caller presents it.
struct PickerDialog<Option>: View {
    let title: String
    let searchLabel: String
    @Binding var search: String
    let isLoading: Bool
    let error: String?
    let emptyMessage: String
    let options: [Option]
    let optionKey: KeyPath<Option, String>
    let optionLabel: (Option) -> String
    let onOptionSelected: (Option) -> Void
    let onRetry: () -> Void
    let onDismiss: () -> Void

    var body: some View {
        NavigationStack {
            VStack(spacing: 12) {
                FormField(label: searchLabel, text: $search)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                    .padding(.horizontal, 16)
                    .padding(.top, 12)

                optionsList
            }
            .background(OtoGynTheme.background)
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cerrar", action: onDismiss)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }

    @ViewBuilder
    private var optionsList: some View {
        if isLoading {
            LoadingView()
                .frame(maxWidth: .infinity)
        } else if let error {
            VStack(spacing: 8) {
                Text(error)
                    .font(.footnote)
                    .foregroundStyle(OtoGynTheme.error)
                    .multilineTextAlignment(.center)
                Button("Reintentar", action: onRetry)
                    .frame(minHeight: 44)
            }
            .padding(16)
        } else if options.isEmpty {
            Text(emptyMessage)
                .foregroundStyle(OtoGynTheme.textSecondary)
                .padding(16)
                .frame(maxWidth: .infinity)
        } else {
            List(options, id: optionKey) { option in
                Button {
                    onOptionSelected(option)
                } label: {
                    Text(optionLabel(option))
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: 44)
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .listRowBackground(Color.clear)
            }
            .listStyle(.plain)
            .scrollContentBackground(.hidden)
        }
    }
}
