interface SlotLike {
  startsAt: string
}

// A start is offerable only when strictly after now; at or before now is rejected.
export function isOfferableStart(startMs: number, nowMs: number): boolean {
  return startMs > nowMs
}

// Drops slots that already started. keepStartAt lets an edit form retain the
// current start of the appointment being rescheduled, even when it is in the past.
export function filterOfferableSlots<T extends SlotLike>(
  slots: T[],
  now: Date,
  keepStartAt?: Date,
): T[] {
  const nowMs = now.getTime()
  const keepStartMs = keepStartAt?.getTime()

  return slots.filter((slot) => {
    const startMs = new Date(slot.startsAt).getTime()
    return isOfferableStart(startMs, nowMs) || (keepStartMs !== undefined && startMs === keepStartMs)
  })
}
