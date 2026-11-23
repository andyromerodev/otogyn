import { describe, expect, it } from 'vitest'
import {
  PRESURGICAL_FORM_PUBLIC_URL,
  presurgicalShareMessage,
  presurgicalWhatsAppShareUrl,
} from './presurgical-form-labels'

describe('presurgical share helpers', () => {
  it('includes the public form link in the patient message', () => {
    expect(presurgicalShareMessage()).toContain(PRESURGICAL_FORM_PUBLIC_URL)
  })

  it('builds a WhatsApp link with the encoded message and no fixed recipient', () => {
    const url = presurgicalWhatsAppShareUrl()

    expect(url.startsWith('https://wa.me/?text=')).toBe(true)
    expect(decodeURIComponent(url.split('?text=')[1]!)).toBe(presurgicalShareMessage())
  })
})
