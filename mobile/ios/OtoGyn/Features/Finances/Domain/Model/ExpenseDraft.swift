struct ExpenseDraft: Equatable, Sendable {
    let description: String
    /// Nil keeps the current category.
    let categoryId: String?
    let amount: Double
    /// Lima local day, `yyyy-MM-dd`.
    let spentOn: String
    let notes: String?
}
