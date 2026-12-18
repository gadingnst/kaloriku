package dev.gading.kaloriku.util

import dev.gading.kaloriku.data.DayTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DaysTest {
  private val jakarta = ZoneId.of("Asia/Jakarta")
  private val friday = LocalDate.of(2026, 12, 18)

  private fun millis(hour: Int, minute: Int) = LocalDateTime.of(2026, 12, 18, hour, minute).atZone(jakarta).toInstant().toEpochMilli()

  @Test
  fun `dates read in Indonesian`() {
    assertEquals("Jumat, 18 Desember", Days.pretty(friday))
    assertEquals("Minggu, 1 Maret", Days.pretty(LocalDate.of(2026, 3, 1)))
    assertEquals("Jum", Days.shortDayName(friday))
    assertEquals(listOf("Sab", "Min", "Sen", "Sel", "Rab", "Kam", "Jum"), (6 downTo 0).map { Days.shortDayName(friday.minusDays(it.toLong())) })
  }

  @Test
  fun `a range names the month once, or both across months`() {
    assertEquals("12–18 Desember", Days.range(LocalDate.of(2026, 12, 12), friday))
    assertEquals("28 November – 4 Desember", Days.range(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 4)))
  }

  @Test
  fun `times use a dot and two digits`() {
    assertEquals("07.12", Days.time(millis(7, 12), jakarta))
    assertEquals("19.05", Days.time(millis(19, 5), jakarta))
  }

  @Test
  fun `the hour decides the meal`() {
    assertEquals(MealType.BREAKFAST, MealType.at(millis(7, 12), jakarta))
    assertEquals(MealType.LUNCH, MealType.at(millis(12, 40), jakarta))
    assertEquals(MealType.SNACK, MealType.at(millis(15, 5), jakarta))
    assertEquals(MealType.DINNER, MealType.at(millis(19, 5), jakarta))
    assertEquals(MealType.SNACK, MealType.atHour(23))
    assertEquals(MealType.SNACK, MealType.atHour(2))
    assertEquals("Makan siang", MealType.LUNCH.label)
  }

  @Test
  fun `the week is the last seven days ending today`() {
    // The seven totals of the mockup's History screen.
    val kcals = listOf(1850, 2240, 1920, 1760, 2130, 1980, 1245)
    val totals = kcals.mapIndexed { index, kcal -> DayTotal(friday.minusDays(6L - index).toString(), kcal, 3) }

    val week = Week.of(friday, totals, targetKcal = 2000)

    assertEquals(LocalDate.of(2026, 12, 12), week.from)
    assertEquals(friday, week.to)
    assertEquals(kcals, week.bars.map { it.kcal })
    assertEquals(listOf(false, true, false, false, true, false, false), week.bars.map { it.over })
    assertEquals(listOf(false, false, false, false, false, false, true), week.bars.map { it.isToday })
    assertEquals(1875, week.averageKcal)
    // The tallest day would be 2.240, but the scale keeps room above the target: 2.400.
    assertEquals(2240 / 2400f, week.bars[1].fraction, 1e-6f)
  }

  @Test
  fun `days without a log are empty bars and stay out of the average`() {
    val week = Week.of(friday, listOf(DayTotal("2026-12-17", 3000, 4), DayTotal("2026-12-18", 1000, 1)), targetKcal = 2000)

    assertEquals(listOf(0, 0, 0, 0, 0, 3000, 1000), week.bars.map { it.kcal })
    assertEquals(2000, week.averageKcal)
    assertEquals(1f, week.bars[5].fraction, 1e-6f)
    assertEquals(0f, week.bars[0].fraction, 0f)
  }

  @Test
  fun `an empty week has no average`() {
    val week = Week.of(friday, emptyList(), targetKcal = 2000)

    assertNull(week.averageKcal)
    assertEquals(7, week.bars.size)
  }

  @Test
  fun `numbers read in Indonesian`() {
    assertEquals("1.245", Format.int(1245))
    assertEquals("665", Format.int(665))
    assertEquals("18,5", Format.decimal(18.5))
    assertEquals("60", Format.decimal(60.0))
    assertEquals("0,2", Format.decimal(0.15))
    assertEquals("1.250,3", Format.decimal(1250.25))
    assertEquals("1×", Format.multiplier(1.0))
    assertEquals("1,5×", Format.multiplier(1.5))
  }
}
