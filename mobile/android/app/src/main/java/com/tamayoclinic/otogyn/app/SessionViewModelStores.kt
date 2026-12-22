package com.tamayoclinic.otogyn.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner

/**
 * Holds the ViewModels of the current scope (signed in or signed out) across configuration changes.
 * Entering another scope clears them, so nobody sees what the previous user left behind.
 */
class SessionViewModelStores : ViewModel() {
    private var currentScope: String? = null
    private var currentOwner = newOwner()

    fun ownerFor(scope: String): ViewModelStoreOwner {
        if (scope != currentScope) {
            currentOwner.viewModelStore.clear()
            currentOwner = newOwner()
            currentScope = scope
        }
        return currentOwner
    }

    override fun onCleared() {
        currentOwner.viewModelStore.clear()
    }

    private fun newOwner() = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
}
