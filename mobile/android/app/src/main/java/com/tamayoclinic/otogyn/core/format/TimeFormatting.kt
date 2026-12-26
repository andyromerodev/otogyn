package com.tamayoclinic.otogyn.core.format

private val TwelveHourTime = Regex(
    """(\d{1,2}):(\d{2})[\s\u00A0\u202F]*([ap])\.?[\s\u00A0\u202F]*m\.?""",
    RegexOption.IGNORE_CASE,
)

/** Rewrites every "03:00 p. m." inside a label as "15:00", which leaves more room for text. */
fun toTwentyFourHour(label: String): String = TwelveHourTime.replace(label) { match ->
    val (hour, minute, period) = match.destructured
    val offset = if (period.equals("p", ignoreCase = true)) 12 else 0
    "${(hour.toInt() % 12 + offset).toString().padStart(2, '0')}:$minute"
}
