package org.hogwarts.android.feature.magazine.ui

import android.content.res.Resources
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import org.hogwarts.android.feature.magazine.R
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The magazine's words for numbers, time and links. Mirrors `magazine/format.ts`. */
internal object MagazineFormat {

    private const val DATE_AFTER_DAYS = 30

    /** Arabic-Indic digits in Arabic, Latin otherwise; no grouping. */
    fun number(resources: Resources, value: Int): String {
        val locale = resources.configuration.locales[0]
        val tag = if (locale.language == "ar") "ar-u-nu-arab" else locale.toLanguageTag()
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag(tag)).apply { isGroupingUsed = false }.format(value)
    }

    fun relativeTime(resources: Resources, instant: Instant?, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        if (instant == null) return ""
        val elapsed = Duration.between(instant, now).coerceAtLeast(Duration.ZERO)
        val minutes = elapsed.toMinutes().toInt()
        val hours = elapsed.toHours().toInt()
        val days = elapsed.toDays().toInt()
        return when {
            minutes < 1 -> resources.getString(R.string.magazine_ago_now)
            minutes < 60 -> resources.getQuantityString(R.plurals.magazine_ago_minutes, minutes, number(resources, minutes))
            hours < 24 -> resources.getQuantityString(R.plurals.magazine_ago_hours, hours, number(resources, hours))
            days < DATE_AFTER_DAYS -> resources.getQuantityString(R.plurals.magazine_ago_days, days, number(resources, days))
            else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(resources.configuration.locales[0])
                .format(instant.atZone(zone))
        }
    }

    /** `https://<school>.balqalam.com/<lang>/magazine/<path>`; the bare host when no school is set. */
    fun webUrl(school: String, lang: String, path: String): String {
        val host = if (school.isBlank()) "balqalam.com" else "$school.balqalam.com"
        return "https://$host/$lang/magazine/$path"
    }

    /** The issue's `#rrggbb` accent; a calm brown when the server sent nothing usable. */
    fun accent(hex: String): Color =
        runCatching { Color(hex.toColorInt()) }.getOrDefault(Color(0xFF6B4A2F))
}

/** The three stat tiles of the school's own magazine: yellow, blue, green (content palette, not theme). */
internal object MagazineTones {
    val Yellow = Color(0xFFFFE066)
    val Blue = Color(0xFF6CCBFF)
    val Green = Color(0xFFA7E05A)
    val OnTile = Color(0xFF1B1B1B)
}
