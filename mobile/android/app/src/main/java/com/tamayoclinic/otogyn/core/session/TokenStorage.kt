package com.tamayoclinic.otogyn.core.session

interface TokenStorage {
    fun read(): String?
    fun save(token: String)
    fun clear()
}
