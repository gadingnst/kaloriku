package dev.gading.kaloriku.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Dates and times as the screens show them. The Indonesian names are written out here, so they read the same on
 * every phone whatever locale data it carries.
 */
object Days {
  private val dayNames = mapOf(
    DayOfWeek.MONDAY to "Senin", DayOfWeek.TUESDAY to "Selasa", DayOfWeek.WEDNESDAY to "Rabu",
    DayOfWeek.THURSDAY to "Kamis", DayOfWeek.FRIDAY to "Jumat", DayOfWeek.SATURDAY to "Sabtu",
    DayOfWeek.SUNDAY to "Minggu",
  )
  private val monthNames = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember",
  )

  fun dayName(date: LocalDate): String = dayNames.getValue(date.dayOfWeek)

  /** Sen, Sel, Rab, ... under the bars of the week chart. */
  fun shortDayName(date: LocalDate): String = dayName(date).take(3)

  fun monthName(date: LocalDate): String = monthNames[date.monthValue - 1]

  /** "Jumat, 18 Desember" */
  fun pretty(date: LocalDate): String = "${dayName(date)}, ${date.dayOfMonth} ${monthName(date)}"

  /** "12–18 Desember", or "28 November – 4 Desember" across two months. */
  fun range(from: LocalDate, to: LocalDate): String =
    if (from.month == to.month && from.year == to.year) "${from.dayOfMonth}–${to.dayOfMonth} ${monthName(to)}"
    else "${from.dayOfMonth} ${monthName(from)} – ${to.dayOfMonth} ${monthName(to)}"

  /** "07.12" */
  fun time(epochMillis: Long, zone: ZoneId): String {
    val time = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
    return "%02d.%02d".format(time.hour, time.minute)
  }
}

/** Which meal of the day a scan counts as, from the hour it was saved. */
enum class MealType(val label: String) {
  BREAKFAST("Sarapan"),
  LUNCH("Makan siang"),
  SNACK("Camilan"),
  DINNER("Makan malam");

  companion object {
    fun atHour(hour: Int): MealType = when (hour) {
      in 4..9 -> BREAKFAST
      in 10..14 -> LUNCH
      in 18..21 -> DINNER
      else -> SNACK
    }

    fun at(epochMillis: Long, zone: ZoneId): MealType = atHour(Instant.ofEpochMilli(epochMillis).atZone(zone).hour)
  }
}
