package dev.gading.kaloriku.ui

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.isInternal
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gading.kaloriku.R
import dev.gading.kaloriku.data.Settings
import org.hamcrest.Matchers.allOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** Today: the ring, the macro bars and the list of today's meals, against the log in the database. */
@RunWith(AndroidJUnit4::class)
class TodayScreenTest {
  private val app = AppRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(app).around(IntentsRule())

  private fun launch() = ActivityScenario.launch(MainActivity::class.java)

  /** Internal screens are recorded but not opened, so each test stays on the screen it checks. */
  private fun stubInternalScreens() = intending(isInternal()).respondWith(ActivityResult(Activity.RESULT_OK, null))

  @Test
  fun emptyDayShowsTheEmptyStateAndTheWholeTarget() {
    launch().use {
      eventually {
        onView(withText("Jumat, 18 Desember")).check(matches(isDisplayed()))
        onView(withText("Belum ada makanan hari ini")).check(matches(isDisplayed()))
      }
      onView(withId(R.id.totalKcal)).check(matches(withText("0")))
      onView(withId(R.id.ofTarget)).check(matches(withText("dari 2.000\nkkal")))
      onView(withId(R.id.remaining)).check(matches(withText("Sisa 2.000 kkal lagi untuk hari ini.")))
      onView(withId(R.id.mealCount)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
  }

  @Test
  fun mealsOfTodayAddUpAgainstTheTarget() {
    app.logMeal("Bubur ayam + cakwe", 372, p = 18.0, c = 52.0, f = 10.0, hour = 7, minute = 12)
    app.logMeal("Nasi padang rendang + sayur nangka", 728, p = 30.0, c = 84.0, f = 30.0, hour = 12, minute = 40)
    app.logMeal("Es kopi susu gula aren", 145, p = 3.0, c = 22.0, f = 5.0, hour = 15, minute = 5)
    // Yesterday's meal does not count today.
    app.logMeal("Gado-gado lontong", 710, day = TestTime.today.minusDays(1))

    launch().use {
      eventually { onView(withId(R.id.totalKcal)).check(matches(withText("1.245"))) }
      onView(withId(R.id.remaining)).check(matches(withText("Sisa 755 kkal lagi untuk hari ini.")))
      onView(withId(R.id.mealCount)).check(matches(withText("3 kali")))
      onView(withId(R.id.ring)).check(matches(withContentDescription("1.245 dari 2.000 kkal")))
      onView(allOf(withId(R.id.value), isDescendantOfA(withId(R.id.protein)))).check(matches(withText("51 / 90 g")))
      onView(allOf(withId(R.id.value), isDescendantOfA(withId(R.id.carbs)))).check(matches(withText("158 / 250 g")))
      onView(allOf(withId(R.id.value), isDescendantOfA(withId(R.id.fat)))).check(matches(withText("45 / 65 g")))
      onView(withText("Bubur ayam + cakwe")).check(matches(isDisplayed()))
      onView(withText("Sarapan · 07.12")).check(matches(isDisplayed()))
      onView(withText("Makan siang · 12.40")).check(matches(isDisplayed()))
      onView(withText("Camilan · 15.05")).check(matches(isDisplayed()))
      onView(withText("Gado-gado lontong")).check(doesNotExist())
    }
  }

  @Test
  fun pastTheTargetSaysByHowMuch() {
    Settings(app.context).dailyTargetKcal = 1000
    app.logMeal("Nasi padang rendang + sayur nangka", 1240)

    launch().use {
      eventually { onView(withId(R.id.remaining)).check(matches(withText("Lewat target 240 kkal hari ini."))) }
      onView(withId(R.id.ofTarget)).check(matches(withText("dari 1.000\nkkal")))
    }
  }

  @Test
  fun tappingAMealOpensItsDetail() {
    val id = app.logMeal("Bubur ayam + cakwe", 372, hour = 7)

    launch().use {
      stubInternalScreens()
      eventually { onView(withText("Bubur ayam + cakwe")).perform(click()) }
      intended(allOf(hasComponent(DetailActivity::class.java.name), hasExtra(DetailActivity.EXTRA_MEAL_ID, id)))
    }
  }

  @Test
  fun theCameraButtonsAndTheTabsOpenTheirScreens() {
    launch().use {
      stubInternalScreens()
      onView(withId(R.id.scan)).perform(click())
      onView(withId(R.id.navScan)).perform(click())
      intended(hasComponent(CaptureActivity::class.java.name), androidx.test.espresso.intent.VerificationModes.times(2))

      onView(withId(R.id.navHistory)).perform(click())
      intended(hasComponent(HistoryActivity::class.java.name))

      onView(withId(R.id.settings)).perform(click())
      intended(hasComponent(SettingsActivity::class.java.name))
    }
  }

  @Test
  fun theGreetingUsesTheNameFromSettings() {
    launch().use {
      eventually { onView(withId(R.id.greeting)).check(matches(withText("Halo 👋"))) }
    }
    ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
      onView(withId(R.id.name)).perform(replaceText("Rina"))
      onView(withId(R.id.save)).perform(click())
      eventually { assertTrue("the settings screen closes", scenario.isClosed()) }
    }
    launch().use {
      eventually { onView(withId(R.id.greeting)).check(matches(withText("Halo, Rina 👋"))) }
    }
  }

  @Test
  fun aNewTargetShowsWhenComingBackFromSettings() {
    launch().use { scenario ->
      eventually { onView(withId(R.id.ofTarget)).check(matches(withText("dari 2.000\nkkal"))) }
      Settings(app.context).dailyTargetKcal = 2400
      // Leaving the screen and coming back, as a trip to Settings does.
      scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
      scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
      eventually { onView(withId(R.id.ofTarget)).check(matches(withText("dari 2.400\nkkal"))) }
      onView(allOf(withId(R.id.value), isDescendantOfA(withId(R.id.protein)))).check(matches(withText("0 / 110 g")))
    }
  }
}
