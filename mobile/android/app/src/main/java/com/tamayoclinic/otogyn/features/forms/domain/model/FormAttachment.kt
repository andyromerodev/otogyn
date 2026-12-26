package com.tamayoclinic.otogyn.features.forms.domain.model

/** A file the patient sent with a form. It is held in memory only while it is shown. */
class FormAttachment(val contentType: String, val bytes: ByteArray)
