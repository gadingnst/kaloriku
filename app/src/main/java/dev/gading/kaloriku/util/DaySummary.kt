package dev.gading.kaloriku.util

import dev.gading.kaloriku.data.Meal
import kotlin.math.roundToInt

/** Daily macro targets derived from the kcal target: 18% protein, 50% carbs, 30% fat, rounded to 5 g. */
data class MacroTargets(val proteinG: Int, val carbsG: Int, val fatG: Int) {
  companion object {
    fun of(targetKcal: Int) = MacroTargets(
      proteinG = roundTo5(targetKcal * 0.18 / 4),
      carbsG = roundTo5(targetKcal * 0.50 / 4),
      fatG = roundTo5(targetKcal * 0.30 / 9),
    )

    private fun roundTo5(grams: Double): Int = (grams / 5).roundToInt() * 5
  }
}

/** Totals of a day's meals against the target, for the Today screen. */
data class DaySummary(
  val totalKcal: Int,
  val proteinG: Double,
  val carbsG: Double,
  val fatG: Double,
  val targetKcal: Int,
) {
  val macroTargets: MacroTargets get() = MacroTargets.of(targetKcal)
  val overTarget: Boolean get() = totalKcal > targetKcal
  /** Kcal left under the target, or how far past it when [overTarget]. Never negative. */
  val differenceKcal: Int get() = kotlin.math.abs(targetKcal - totalKcal)
  /** 0..100, capped, for the ring. */
  val percent: Int get() = percentOf(totalKcal.toDouble(), targetKcal)

  companion object {
    fun of(meals: List<Meal>, targetKcal: Int) = DaySummary(
      totalKcal = meals.sumOf { it.kcal },
      proteinG = meals.sumOf { it.proteinG },
      carbsG = meals.sumOf { it.carbsG },
      fatG = meals.sumOf { it.fatG },
      targetKcal = targetKcal,
    )

    fun percentOf(value: Double, target: Int): Int =
      if (target <= 0) 0 else (value * 100.0 / target).roundToInt().coerceIn(0, 100)
  }
}
