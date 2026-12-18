package dev.gading.kaloriku.util

import dev.gading.kaloriku.llm.FoodItem
import kotlin.math.roundToInt

/** A detected food with the portion multiplier the person chose on the Result screen. */
data class PortionedItem(val item: FoodItem, val multiplier: Double = 1.0) {
  val kcal: Int get() = (item.kcal * multiplier).roundToInt()
  val proteinG: Double get() = item.proteinG * multiplier
  val carbsG: Double get() = item.carbsG * multiplier
  val fatG: Double get() = item.fatG * multiplier
}

data class Totals(val kcal: Int, val proteinG: Double, val carbsG: Double, val fatG: Double)

/** The portion math of the Result screen: half-portion steps between none and three portions. */
object Portions {
  const val STEP = 0.5
  const val MIN = 0.0
  const val MAX = 3.0

  fun increase(multiplier: Double): Double = (multiplier + STEP).coerceAtMost(MAX)

  fun decrease(multiplier: Double): Double = (multiplier - STEP).coerceAtLeast(MIN)

  /** The total kcal is the sum of the kcal shown per item, so the list always adds up to the total. */
  fun totals(items: List<PortionedItem>): Totals = Totals(
    kcal = items.sumOf { it.kcal },
    proteinG = items.sumOf { it.proteinG },
    carbsG = items.sumOf { it.carbsG },
    fatG = items.sumOf { it.fatG },
  )
}
