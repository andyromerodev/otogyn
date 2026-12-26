// Over HTTP/2 the status line has no text, so `error.statusMessage` arrives empty
// on the deployed site: what the server said is in the response body.
export const serverErrorMessage = (error: unknown): string | undefined => {
  const failure = error as {
    statusMessage?: string
    data?: { statusMessage?: string, message?: string }
  } | null | undefined
  const data = failure?.data
  // `message` keeps the accents; "Server Error" is only a placeholder.
  const body = data?.message === 'Server Error' ? undefined : data?.message

  return body || data?.statusMessage || failure?.statusMessage || undefined
}

export const resolveServerErrorMessage = (error: unknown, fallback: string): string =>
  serverErrorMessage(error) ?? fallback
