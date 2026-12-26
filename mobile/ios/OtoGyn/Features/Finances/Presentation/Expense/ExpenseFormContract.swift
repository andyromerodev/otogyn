import Foundation

struct ExpenseFormState: Equatable {
    var description = ""
    var categoryId: String? = nil
    var categoryName = ""
    var amount = ""
    /// Lima local day, `yyyy-MM-dd`.
    var date = ""
    var notes = ""
    var isCategoryPickerOpen = false
    var categorySearch = ""
    var categories: [ExpenseCategory] = []
    var isLoadingCategories = false
    var categoriesError: String? = nil
    var isSaving = false
    var isDeleting = false
    var error: String? = nil

    /// Blocks a second submit and leaving the form.
    var isBusy: Bool {
        isSaving || isDeleting
    }

    /// The loaded categories that match the search, ignoring case and accents.
    var visibleCategories: [ExpenseCategory] {
        let search = categorySearch.trimmingCharacters(in: .whitespaces)
        guard !search.isEmpty else { return categories }
        return categories.filter {
            $0.name.range(of: search, options: [.caseInsensitive, .diacriticInsensitive]) != nil
        }
    }
}

enum ExpenseFormIntent: Equatable {
    case descriptionChanged(String)
    case amountChanged(String)
    case dateSelected(String)
    case notesChanged(String)
    case categoryPickerOpened
    case categoryPickerClosed
    case categorySearchChanged(String)
    case categorySelected(ExpenseCategory)
    case save
    /// Already confirmed by the user.
    case delete
}

enum ExpenseFormEffect: Equatable {
    case saved
    case deleted
}
