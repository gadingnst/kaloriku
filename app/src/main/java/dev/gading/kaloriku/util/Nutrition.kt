package dev.gading.kaloriku.util

import dev.gading.kaloriku.data.FoodEntry
import kotlin.math.roundToInt

/** Totals of a day's entries against the target. */
data class DaySummary(
  val totalKcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
  val targetKcal: Int,
) {
  val remainingKcal: Int get() = targetKcal - totalKcal
  val overTarget: Boolean get() = totalKcal > targetKcal
  /** 0..100, capped, for the progress indicator. */
  val percent: Int get() = if (targetKcal <= 0) 0 else ((totalKcal * 100.0) / targetKcal).roundToInt().coerceIn(0, 100)

  companion object {
    fun of(entries: List<FoodEntry>, targetKcal: Int) = DaySummary(
      totalKcal = entries.sumOf { it.kcal },
      proteinG = entries.sumOf { it.proteinG },
      carbsG = entries.sumOf { it.carbsG },
      fatG = entries.sumOf { it.fatG },
      targetKcal = targetKcal,
    )
  }
}

fun Double.grams(): String = if (this % 1.0 == 0.0) "${toInt()} g" else String.format(java.util.Locale.US, "%.1f g", this)
