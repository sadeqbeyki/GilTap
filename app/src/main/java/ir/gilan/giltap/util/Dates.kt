package ir.gilan.giltap.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Compact Jalali date for history rows; falls back to Gregorian if ICU is unavailable. */
object Dates {

    fun jalaliDateTime(millis: Long): String {
        val p = PersianText
        return runCatching {
            val cal = android.icu.util.Calendar.getInstance(
                android.icu.util.ULocale("fa_IR@calendar=persian")
            )
            cal.timeInMillis = millis
            val year = cal.get(android.icu.util.Calendar.YEAR)
            val month = cal.get(android.icu.util.Calendar.MONTH) + 1
            val day = cal.get(android.icu.util.Calendar.DAY_OF_MONTH)
            val hour = cal.get(android.icu.util.Calendar.HOUR_OF_DAY)
            val minute = cal.get(android.icu.util.Calendar.MINUTE)
            val raw = String.format(
                Locale.US,
                "%04d/%02d/%02d · %02d:%02d",
                year, month, day, hour, minute,
            )
            p.toPersianDigits(raw)
        }.getOrElse {
            val raw = SimpleDateFormat("yyyy/MM/dd · HH:mm", Locale.US).format(Date(millis))
            p.toPersianDigits(raw)
        }
    }
}
