package org.hogwarts.android.feature.podcast.ui

import android.content.res.Resources
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import org.hogwarts.android.feature.podcast.R
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * The radio's words for time. Elapsed time uses Android `plurals` so Arabic gets its dual and
 * few/many forms («منذ يومين», «منذ ٣ أيام», «منذ ١١ يومًا»); past a month it prints the date.
 * Mirrors `podcast/format.ts`.
 */
internal object PodcastFormat {

    private const val DATE_AFTER_DAYS = 30

    private fun digits(resources: Resources): NumberFormat {
        val locale = resources.configuration.locales[0]
        val tag = if (locale.language == "ar") "ar-u-nu-arab" else locale.toLanguageTag()
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag(tag)).apply { isGroupingUsed = false }
    }

    fun relativeTime(resources: Resources, instant: Instant?, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        if (instant == null) return ""
        val elapsed = Duration.between(instant, now).coerceAtLeast(Duration.ZERO)
        val minutes = elapsed.toMinutes().toInt()
        val hours = elapsed.toHours().toInt()
        val days = elapsed.toDays().toInt()
        val nf = digits(resources)
        return when {
            minutes < 1 -> resources.getString(R.string.podcast_ago_now)
            minutes < 60 -> resources.getQuantityString(R.plurals.podcast_ago_minutes, minutes, nf.format(minutes))
            hours < 24 -> resources.getQuantityString(R.plurals.podcast_ago_hours, hours, nf.format(hours))
            days < DATE_AFTER_DAYS -> resources.getQuantityString(R.plurals.podcast_ago_days, days, nf.format(days))
            else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(resources.configuration.locales[0])
                .format(instant.atZone(zone))
        }
    }

    /** "3h 53m" · «٣ س ٥٣ د». Under an hour: minutes; under a minute: seconds. */
    fun duration(resources: Resources, totalSec: Int): String {
        val nf = digits(resources)
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = sec % 3600 / 60
        val hs = resources.getString(R.string.podcast_hours_short)
        val ms = resources.getString(R.string.podcast_minutes_short)
        return when {
            h > 0 && m > 0 -> "${nf.format(h)} $hs ${nf.format(m)} $ms"
            h > 0 -> "${nf.format(h)} $hs"
            m > 0 -> "${nf.format(m)} $ms"
            else -> "${nf.format(sec)} ${resources.getString(R.string.podcast_seconds_short)}"
        }
    }

    /** "12:05" · "1:02:03" for the seek bar — Latin digits, like a clock. */
    fun clock(totalSec: Long): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = sec % 3600 / 60
        val s = sec % 60
        val mm = if (h > 0) m.toString().padStart(2, '0') else m.toString()
        return (if (h > 0) "$h:" else "") + "$mm:${s.toString().padStart(2, '0')}"
    }

    /** `https://<school>.balqalam.com/<lang>/podcast/<path>`; the bare host when no school is set. */
    fun webUrl(school: String, lang: String, path: String): String {
        val host = if (school.isBlank()) "balqalam.com" else "$school.balqalam.com"
        return "https://$host/$lang/podcast/$path"
    }

    /** The show's `#rrggbb` accent; a calm brown when the server sent nothing usable. */
    fun accent(hex: String): Color =
        runCatching { Color(hex.toColorInt()) }.getOrDefault(Color(0xFF6B4A2F))
}
