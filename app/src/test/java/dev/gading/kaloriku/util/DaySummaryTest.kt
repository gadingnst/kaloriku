package dev.gading.kaloriku.util

import dev.gading.kaloriku.data.Meal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DaySummaryTest {
  private fun meal(kcal: Int, p: Double, c: Double, f: Double) = Meal(
    title = "x", photoPath = null, day = "2026-12-18", createdAt = 0, kcal = kcal, proteinG = p, carbsG = c, fatG = f,
    confidence = "medium",
  )

  // The three meals of the mockup's Today screen.
  private val meals = listOf(meal(372, 18.0, 52.0, 10.0), meal(728, 30.0, 84.0, 30.0), meal(145, 3.0, 22.0, 5.0))

  @Test
  fun `sums the day against the target`() {
    val summary = DaySummary.of(meals, targetKcal = 2000)

    assertEquals(1245, summary.totalKcal)
    assertEquals(51.0, summary.proteinG, 1e-9)
    assertEquals(158.0, summary.carbsG, 1e-9)
    assertEquals(45.0, summary.fatG, 1e-9)
    assertEquals(755, summary.differenceKcal)
    assertEquals(62, summary.percent)
    assertFalse(summary.overTarget)
  }

  @Test
  fun `past the target the ring stays full and the difference is how far past`() {
    val summary = DaySummary.of(meals, targetKcal = 1000)

    assertTrue(summary.overTarget)
    assertEquals(245, summary.differenceKcal)
    assertEquals(100, summary.percent)
  }

  @Test
  fun `exactly on target is not over it`() {
    val summary = DaySummary.of(meals, targetKcal = 1245)

    assertFalse(summary.overTarget)
    assertEquals(0, summary.differenceKcal)
    assertEquals(100, summary.percent)
  }

  @Test
  fun `an empty day is zero`() {
    val summary = DaySummary.of(emptyList(), targetKcal = 2000)

    assertEquals(0, summary.totalKcal)
    assertEquals(0, summary.percent)
    assertEquals(2000, summary.differenceKcal)
  }

  @Test
  fun `macro targets follow the kcal target, rounded to 5 g`() {
    assertEquals(MacroTargets(proteinG = 90, carbsG = 250, fatG = 65), MacroTargets.of(2000))
    assertEquals(MacroTargets(proteinG = 75, carbsG = 215, fatG = 55), MacroTargets.of(1700))
    assertEquals(MacroTargets(proteinG = 110, carbsG = 300, fatG = 80), MacroTargets.of(2400))
  }

  @Test
  fun `percent is capped and safe without a target`() {
    assertEquals(58, DaySummary.percentOf(52.0, 90))
    assertEquals(100, DaySummary.percentOf(500.0, 90))
    assertEquals(0, DaySummary.percentOf(10.0, 0))
  }
}
