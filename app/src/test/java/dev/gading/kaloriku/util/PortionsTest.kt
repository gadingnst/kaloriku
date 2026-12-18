package dev.gading.kaloriku.util

import dev.gading.kaloriku.llm.FoodItem
import org.junit.Assert.assertEquals
import org.junit.Test

/** The portion math of the Result screen, on the plate of the mockup. */
class PortionsTest {
  private fun food(name: String, kcal: Int, p: Double, c: Double, f: Double) =
    FoodItem(name, description = "", tags = emptyList(), portion = "", kcal = kcal, proteinG = p, carbsG = c, fatG = f)

  private val plate = listOf(
    PortionedItem(food("Nasi goreng", 450, 10.0, 60.0, 18.0)),
    PortionedItem(food("Telur mata sapi", 90, 6.5, 0.5, 7.0)),
    PortionedItem(food("Kerupuk", 90, 1.0, 10.0, 5.0)),
    PortionedItem(food("Lalapan", 25, 1.0, 5.0, 0.2)),
    PortionedItem(food("Sambal", 10, 0.0, 1.0, 0.5)),
  )

  @Test
  fun `one portion of everything gives the mockup's totals`() {
    val totals = Portions.totals(plate)

    assertEquals(665, totals.kcal)
    assertEquals(18.5, totals.proteinG, 1e-9)
    assertEquals(76.5, totals.carbsG, 1e-9)
    assertEquals(30.7, totals.fatG, 1e-9)
  }

  @Test
  fun `a step is half a portion`() {
    assertEquals(1.5, Portions.increase(1.0), 0.0)
    assertEquals(0.5, Portions.decrease(1.0), 0.0)
  }

  @Test
  fun `steps stop at no portion and at three`() {
    assertEquals(0.0, Portions.decrease(0.0), 0.0)
    assertEquals(0.0, Portions.decrease(0.5), 0.0)
    assertEquals(3.0, Portions.increase(3.0), 0.0)
    assertEquals(3.0, Portions.increase(2.5), 0.0)
  }

  @Test
  fun `the multiplier scales an item's kcal and macros`() {
    val rice = plate[0].copy(multiplier = 1.5)

    assertEquals(675, rice.kcal)
    assertEquals(15.0, rice.proteinG, 1e-9)
    assertEquals(90.0, rice.carbsG, 1e-9)
    assertEquals(27.0, rice.fatG, 1e-9)
  }

  @Test
  fun `half a kcal rounds up`() {
    assertEquals(13, plate[3].copy(multiplier = 0.5).kcal)
    assertEquals(5, plate[4].copy(multiplier = 0.5).kcal)
  }

  @Test
  fun `the total is the sum of the kcal shown per item`() {
    // 25 x 0.5 shows 13 and 45 x 0.5 shows 23: the total is 36, though 35 unrounded.
    val items = listOf(
      PortionedItem(food("Lalapan", 25, 0.0, 0.0, 0.0), multiplier = 0.5),
      PortionedItem(food("Tempe", 45, 0.0, 0.0, 0.0), multiplier = 0.5),
    )

    assertEquals(36, Portions.totals(items).kcal)
  }

  @Test
  fun `changing one portion changes the totals by that item only`() {
    val changed = plate.toMutableList().also { it[0] = it[0].copy(multiplier = 2.0); it[2] = it[2].copy(multiplier = 0.0) }

    val totals = Portions.totals(changed)

    assertEquals(665 + 450 - 90, totals.kcal)
    assertEquals(18.5 + 10.0 - 1.0, totals.proteinG, 1e-9)
    assertEquals(76.5 + 60.0 - 10.0, totals.carbsG, 1e-9)
    assertEquals(30.7 + 18.0 - 5.0, totals.fatG, 1e-9)
  }

  @Test
  fun `an empty plate totals zero`() {
    assertEquals(Totals(0, 0.0, 0.0, 0.0), Portions.totals(emptyList()))
  }
}
