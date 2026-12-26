import SwiftUI

/// Filled pill search field used at the top of the Citas and Pacientes lists.
/// `.searchable` needs the navigation bar, which tab roots hide.
struct SearchField: View {
    let prompt: String
    @Binding var text: String

    var body: some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(OtoGynTheme.textSecondary)
                .accessibilityHidden(true)
            TextField("", text: $text, prompt: Text(prompt).foregroundStyle(OtoGynTheme.textSecondary))
                .font(OtoGynTypography.searchText)
                .submitLabel(.search)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .accessibilityLabel(prompt)
            if !text.isEmpty {
                Button {
                    text = ""
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(OtoGynTheme.textSecondary)
                        .frame(minWidth: 44, minHeight: 44)
                }
                .accessibilityLabel("Borrar búsqueda")
            }
        }
        .frame(minHeight: 56)
        .padding(.leading, 16)
        .padding(.trailing, text.isEmpty ? 16 : 4)
        .background(OtoGynTheme.completedTile)
        .clipShape(Capsule())
    }
}
