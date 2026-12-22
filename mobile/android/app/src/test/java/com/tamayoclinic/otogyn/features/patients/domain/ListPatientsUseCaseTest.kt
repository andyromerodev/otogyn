package com.tamayoclinic.otogyn.features.patients.domain

import com.tamayoclinic.otogyn.features.patients.FakePatientListRepository
import com.tamayoclinic.otogyn.features.patients.domain.model.PatientFilter
import com.tamayoclinic.otogyn.features.patients.domain.usecase.ListPatientsUseCase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ListPatientsUseCaseTest {
    private val repository = FakePatientListRepository()
    private val listPatients = ListPatientsUseCase(repository)

    private suspend fun searched(text: String): String {
        listPatients(text, PatientFilter.All, 1)
        return repository.calls.last().search
    }

    @Test
    fun search_isTrimmedAndCapped() = runTest {
        assertEquals("ana", searched("  ana \n"))
        assertEquals("", searched("   "))
        assertEquals("a".repeat(120), searched("  " + "a".repeat(130)))
        // A surrogate pair across the limit is dropped whole, not split.
        assertEquals("a".repeat(119), searched("a".repeat(119) + "😀b"))
        // A pair that ends exactly at the limit stays.
        assertEquals("a".repeat(118) + "😀", searched("a".repeat(118) + "😀b"))
    }
}
