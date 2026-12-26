package com.tamayoclinic.otogyn.features.forms.domain

import com.tamayoclinic.otogyn.features.forms.FakeFormsRepository
import com.tamayoclinic.otogyn.features.forms.FormListCall
import com.tamayoclinic.otogyn.features.forms.domain.model.FormFilter
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPreEvaluationFormsUseCase
import com.tamayoclinic.otogyn.features.forms.domain.usecase.ListPresurgicalFormsUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FormsUseCasesTest {
    private val repository = FakeFormsRepository()

    @Test
    fun lists_trimAndCapTheSearchAtTheServerLimit() = runBlocking {
        ListPreEvaluationFormsUseCase(repository)("  ana  ", FormFilter.All, 1)
        ListPresurgicalFormsUseCase(repository)("a".repeat(130), FormFilter.Reviewed, 2)

        assertEquals(listOf(FormListCall("ana", FormFilter.All, 1)), repository.preEvaluationCalls)
        assertEquals(
            listOf(FormListCall("a".repeat(120), FormFilter.Reviewed, 2)),
            repository.presurgicalCalls,
        )
    }
}
