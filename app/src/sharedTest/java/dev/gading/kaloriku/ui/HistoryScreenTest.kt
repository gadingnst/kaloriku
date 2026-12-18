package dev.gading.kaloriku.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gading.kaloriku.R
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** History: seven bars against the target and a card per earlier day. */
@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
  @get:Rule
  val app = AppRule()

  private val yesterday = TestTime.today.minusDays(1)

  private fun dayCard(date: String) = allOf(withId(R.id.header), hasDescendant(withText(date)))

  private fun inDayCard(date: String, id: Int) = allOf(withId(id), isDescendantOfA(dayCard(date)))

  @Test
  fun anEmptyLogSaysSo() {
    ActivityScenario.launch(HistoryActivity::class.java).use {
      eventually { onView(withText("Belum ada riwayat")).check(matches(isDisplayed())) }
      onView(withId(R.id.range)).check(matches(withText("12–18 Desember")))
      onView(withId(R.id.average)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
  }

  @Test
  fun theWeekAndTheDaysAddUp() {
    app.logMeal("Roti bakar cokelat keju", 380, p = 9.0, c = 52.0, f = 14.0, day = yesterday, hour = 7, minute = 30)
    app.logMeal("Ayam geprek + nasi + es teh", 890, p = 38.0, c = 110.0, f = 32.0, day = yesterday, hour = 12, minute = 15)
    app.logMeal("Gado-gado lontong", 710, p = 22.0, c = 78.0, f = 30.0, day = yesterday, hour = 19, minute = 5)
    app.logMeal("Nasi padang ayam pop", 2130, day = TestTime.today.minusDays(2), hour = 13)
    app.logMeal("Bubur ayam + cakwe", 500, hour = 7)

    ActivityScenario.launch(HistoryActivity::class.java).use {
      eventually { onView(withId(R.id.average)).check(matches(withText("rata-rata 1.537 kkal"))) }
      onView(withId(R.id.legendUnder)).check(matches(withText("Di bawah target 2.000")))
      onView(withContentDescription("Kamis: 1.980 kkal")).check(matches(isDisplayed()))
      onView(withContentDescription("Rabu: 2.130 kkal")).check(matches(isDisplayed()))
      onView(withContentDescription("Sabtu: 0 kkal")).check(matches(isDisplayed()))
      onView(withContentDescription("Jumat (hari ini): 500 kkal")).check(matches(isDisplayed()))

      // Yesterday's card starts open with its meals; today's meal is not a history card.
      onView(inDayCard("Kamis, 17 Desember", R.id.total)).check(matches(withText("1.980 kkal")))
      onView(withText("Roti bakar cokelat keju")).check(matches(isDisplayed()))
      onView(withText("Sarapan · 07.30")).check(matches(isDisplayed()))
      onView(withText("P 9 · K 52 · L 14 g")).check(matches(isDisplayed()))
      onView(withText("Makan malam · 19.05")).check(matches(isDisplayed()))
      // The day before starts closed, with its summary.
      onView(inDayCard("Rabu, 16 Desember", R.id.summary)).check(matches(withText("1 kali makan · lewat target 130 kkal")))
    }
  }

  @Test
  fun tappingADayClosesAndOpensIt() {
    app.logMeal("Roti bakar cokelat keju", 380, day = yesterday, hour = 7)
    app.logMeal("Ayam geprek + nasi + es teh", 890, day = yesterday, hour = 12)

    ActivityScenario.launch(HistoryActivity::class.java).use {
      eventually { onView(withText("Roti bakar cokelat keju")).check(matches(isDisplayed())) }

      onView(dayCard("Kamis, 17 Desember")).perform(click())

      eventually { onView(inDayCard("Kamis, 17 Desember", R.id.summary)).check(matches(withText("2 kali makan · 730 kkal di bawah target"))) }
      onView(withText("Roti bakar cokelat keju")).check(androidx.test.espresso.assertion.ViewAssertions.doesNotExist())

      onView(dayCard("Kamis, 17 Desember")).perform(click())

      eventually { onView(withText("Roti bakar cokelat keju")).check(matches(isDisplayed())) }
    }
  }

  @Test
  fun theDebugBuildCanFillTheDemoWeek() {
    ActivityScenario.launch(HistoryActivity::class.java).use {
      eventually { onView(withId(R.id.seedSamples)).check(matches(isDisplayed())) }

      onView(withId(R.id.seedSamples)).perform(click())

      eventually { onView(inDayCard("Kamis, 17 Desember", R.id.total)).check(matches(withText("1.704 kkal"))) }
      onView(withId(R.id.empty)).check(matches(withEffectiveVisibility(Visibility.GONE)))
      val meals = app.meals()
      assertEquals(23, meals.size)
      assertEquals(7, meals.map { it.day }.toSet().size)
      // Every meal keeps its photo, copied into the app's own storage.
      assertTrue(meals.all { meal -> meal.photoPath?.let { java.io.File(it).isFile } == true })
      // Today's meals are never later than now.
      assertTrue(meals.filter { it.day == TestTime.today.toString() }.all { it.createdAt <= TestTime.clock.millis() })
    }
  }

  @Test
  fun theTodayTabGoesBack() {
    ActivityScenario.launch(HistoryActivity::class.java).use { scenario ->
      onView(withId(R.id.navToday)).perform(click())

      eventually { assertTrue("the screen closes", scenario.isClosed()) }
    }
  }
}
