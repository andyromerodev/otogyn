package com.tamayoclinic.otogyn.core.session

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Carries the session expiry from the network threads to the app root, which is its only collector. */
class SessionManager {
    private val channel = Channel<Unit>(Channel.CONFLATED)

    /** An expiry notified before anyone collects is kept. */
    val expired: Flow<Unit> = channel.receiveAsFlow()

    /** Safe to call from any thread. */
    fun notifyExpired() {
        channel.trySend(Unit)
    }
}
