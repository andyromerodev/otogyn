package com.tamayoclinic.otogyn.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class SessionViewModelStoresTest {
    class Probe : ViewModel() {
        var cleared = 0
        public override fun onCleared() {
            cleared++
        }
    }

    private val stores = SessionViewModelStores()

    private fun ViewModelStoreOwner.probe(): Probe =
        ViewModelProvider.create(this, viewModelFactory { initializer { Probe() } })[Probe::class]

    @Test
    fun sameScope_keepsViewModels() {
        val first = stores.ownerFor("signedIn").probe()

        assertSame(first, stores.ownerFor("signedIn").probe())
        assertEquals(0, first.cleared)
    }

    @Test
    fun newScope_clearsThePreviousViewModels() {
        val signedIn = stores.ownerFor("signedIn").probe()

        val signedOut = stores.ownerFor("signedOut").probe()

        assertEquals(1, signedIn.cleared)
        assertNotSame(signedIn, stores.ownerFor("signedIn").probe())
        assertEquals(1, signedOut.cleared)
    }
}
