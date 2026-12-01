package org.hogwarts.android.feature.assignments.ui

import java.time.Instant
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * A due date or hand-in time as the reader's school clock shows it: the school's zone (not the
 * phone's), the Gregorian calendar in Arabic too (the web once printed these in Hijri), the app's
 * language for month and weekday names.
 */
internal fun formatDateTime(instant: Instant, zone: ZoneId, locale: Locale): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withChronology(IsoChronology.INSTANCE)
        .withLocale(locale)
        .withZone(zone)
        .format(instant)

/** LTR isolate for digits that must hold their order inside Arabic text. */
internal fun ltr(text: String): String = "\u2066$text\u2069"

/** 20 → "20", 7.5 → "7.5": no trailing ".0" on whole points. */
internal fun formatPoints(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.1f", value)
