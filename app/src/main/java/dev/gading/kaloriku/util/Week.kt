package dev.gading.kaloriku.util

import dev.gading.kaloriku.data.DayTotal
import java.time.LocalDate
import kotlin.math.roundToInt

/** One bar of the history chart. */
data class WeekBar(
  val date: LocalDate,
  val kcal: Int,
  val over: Boolean,
  val isToday: Boolean,
  /** 0..1 of the chart's height. */
  val fraction: Float,
)

/** The last seven days up to today, as the History screen draws them. */
data class Week(val bars: List<WeekBar>, val averageKcal: Int?) {
  val from: LocalDate get() = bars.first().date
  val to: LocalDate get() = bars.last().date

  companion object {
    const val DAYS = 7

    fun firstDay(today: LocalDate): LocalDate = today.minusDays(DAYS - 1L)

    /**
     * The tallest bar fills the chart, and the target sits at five sixths of it when no day went past that, so a day
     * on target never looks like a full one. The average counts only days with something logged.
     */
    fun of(today: LocalDate, totals: List<DayTotal>, targetKcal: Int): Week {
      val byDay = totals.associate { it.day to it.totalKcal }
      val days = (0 until DAYS).map { firstDay(today).plusDays(it.toLong()) }
      val kcals = days.map { byDay[it.toString()] ?: 0 }
      val scale = maxOf(kcals.max().toDouble(), targetKcal * 1.2).coerceAtLeast(1.0)
      val logged = kcals.filter { it > 0 }
      return Week(
        bars = days.zip(kcals) { date, kcal ->
          WeekBar(date, kcal, over = kcal > targetKcal, isToday = date == today, fraction = (kcal / scale).toFloat())
        },
        averageKcal = if (logged.isEmpty()) null else logged.average().roundToInt(),
      )
    }
  }
}
