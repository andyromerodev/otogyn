package com.tamayoclinic.otogyn.core.session

/** Implementations synchronize on their own instance, so callers can make compound operations atomic. */
interface TokenStorage {
    fun read(): String?
    fun save(token: String)
    fun clear()
}
