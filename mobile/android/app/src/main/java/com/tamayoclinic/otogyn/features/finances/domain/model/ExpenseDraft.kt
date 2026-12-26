package com.tamayoclinic.otogyn.features.finances.domain.model

data class ExpenseDraft(
    val description: String,
    /** Null when what was typed is not an amount. */
    val amount: Double?,
    /** Null leaves the stored category as it is. */
    val categoryId: String?,
    /** Lima `yyyy-MM-dd` day of the expense. */
    val spentOn: String,
    val notes: String?,
)
