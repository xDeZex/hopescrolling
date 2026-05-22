package com.hopescrolling.data.article

import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Locale

fun parsePubDate(pubDate: String?): Instant {
    if (pubDate == null) return Instant.EPOCH
    // Try ISO 8601
    runCatching { return Instant.parse(pubDate) }
    // Try RFC 822 / RSS common variants. Named zones (zzz) require lenient parsing; numeric
    // offsets (Z) work with strict. For the zzz path we validate field ranges separately.
    val rfc822Formats = listOf(
        "EEE, dd MMM yyyy HH:mm:ss Z",
        "EEE, dd MMM yyyy HH:mm:ss zzz",
        "dd MMM yyyy HH:mm:ss Z",
        "dd MMM yyyy HH:mm:ss zzz",
    )
    for (fmt in rfc822Formats) {
        runCatching {
            val sdf = SimpleDateFormat(fmt, Locale.ENGLISH)
            val isNamedZone = fmt.endsWith("zzz")
            if (isNamedZone) {
                // Lenient parsing is required to accept named timezones like "GMT".
                // To reject field overflow (e.g. "32 Jan"), re-parse the date/time portion
                // using a strict formatter with a fixed offset so overflow throws ParseException.
                val parsed = sdf.parse(pubDate)!!
                // Anchor on the seconds clock to isolate the date-time portion, so multi-word
                // timezone names (e.g. "Eastern Standard Time") are fully stripped.
                // Then drop any leading "EEE, " day-of-week: mismatches are common in feeds.
                val dateTimePart = pubDate
                    .replace(Regex("(\\d{2}:\\d{2}:\\d{2}).*$"), "$1")
                    .replace(Regex("^[A-Za-z]+,\\s*"), "")
                val strictSdf = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.ENGLISH)
                    .also { it.isLenient = false }
                strictSdf.parse(dateTimePart) // throws ParseException if fields overflow
                return parsed.toInstant()
            } else {
                sdf.isLenient = false
                return sdf.parse(pubDate)!!.toInstant()
            }
        }
    }
    return Instant.EPOCH
}
