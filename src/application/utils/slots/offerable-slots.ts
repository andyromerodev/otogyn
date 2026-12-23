interface SlotLike {
  startsAt: string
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
    return startMs > nowMs || (keepStartMs !== undefined && startMs === keepStartMs)
  })
}
