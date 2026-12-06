package app.swipegallery.domain.format

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** All user-visible number, size and date formatting in one place. */
object Formatters {
    private const val BYTES_PER_MB = 1_000_000.0
    private const val BYTES_PER_GB = 1_000_000_000.0
    private const val NBSP = ' '
    private const val SMALL_MB = 10.0

    /** "0 МБ", "3,2 МБ", "186 МБ", "2,4 ГБ" (decimal units, like the system). */
    fun size(bytes: Long, megabytes: String, gigabytes: String, locale: Locale = Locale.getDefault()): String {
        val value = maxOf(0L, bytes).toDouble()
        if (value >= BYTES_PER_GB) return "${number(value / BYTES_PER_GB, 1, locale)}$NBSP$gigabytes"
        val mb = value / BYTES_PER_MB
        val digits = if (mb > 0 && mb < SMALL_MB) 1 else 0
        return "${number(mb, digits, locale)}$NBSP$megabytes"
    }

    /** "2 652" with the locale's grouping. */
    fun count(value: Int, locale: Locale = Locale.getDefault()): String = number(value.toDouble(), 0, locale)

    /** "9 ноября 2026, 18:42" / "November 9, 2026, 18:42". */
    fun dateTime(millis: Long, locale: Locale = Locale.getDefault()): String {
        val pattern = DateFormat.getBestDateTimePattern(locale, "dMMMMyHHmm")
        return SimpleDateFormat(pattern, locale).format(Date(millis))
    }

    /** "0:24", "1:12". */
    fun duration(millis: Long): String {
        val total = (maxOf(0L, millis) + 500) / 1000
        return "%d:%02d".format(Locale.ROOT, total / 60, total % 60)
    }

    /** "1 minute, 12 seconds" for screen readers. */
    fun spokenDuration(millis: Long, locale: Locale = Locale.getDefault()): String {
        val total = (maxOf(0L, millis) + 500) / 1000
        val parts = buildList {
            if (total >= 60) add(Measure(total / 60, MeasureUnit.MINUTE))
            if (total % 60 > 0 || total < 60) add(Measure(total % 60, MeasureUnit.SECOND))
        }
        return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).formatMeasures(*parts.toTypedArray())
    }

    private fun number(value: Double, fractionDigits: Int, locale: Locale): String = NumberFormat.getNumberInstance(locale).run {
        minimumFractionDigits = fractionDigits
        maximumFractionDigits = fractionDigits
        format(value)
    }
}
