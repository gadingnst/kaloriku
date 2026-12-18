package dev.gading.kaloriku.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isSelected
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gading.kaloriku.R
import dev.gading.kaloriku.data.Settings
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Settings: the name for the greeting, and the daily target, typed or chosen by goal, refused outside 1.000–5.000. */
@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
  @get:Rule
  val app = AppRule()

  private val settings get() = Settings(app.context)

  @Test
  fun showsTheCurrentTargetAndItsGoal() {
    ActivityScenario.launch(SettingsActivity::class.java).use {
      onView(withId(R.id.kcal)).check(matches(withText("2000")))
      onView(withId(R.id.goalKeep)).check(matches(isSelected()))
      onView(withId(R.id.goalLose)).check(matches(not(isSelected())))
      onView(withId(R.id.kcalError)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
  }

  @Test
  fun choosingAGoalFillsTheTargetAndSaves() {
    ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
      onView(withId(R.id.goalLose)).perform(click())

      onView(withId(R.id.kcal)).check(matches(withText("1700")))
      onView(withId(R.id.goalLose)).check(matches(isSelected()))
      onView(withId(R.id.goalKeep)).check(matches(not(isSelected())))

      onView(withId(R.id.save)).perform(click())

      eventually { assertTrue("the screen closes", scenario.isClosed()) }
      assertEquals(1700, settings.dailyTargetKcal)
    }
  }

  @Test
  fun aTypedTargetSavesAndMatchesNoGoal() {
    ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
      onView(withId(R.id.kcal)).perform(replaceText("2.150"))
      onView(withId(R.id.goalKeep)).check(matches(not(isSelected())))

      onView(withId(R.id.save)).perform(click())

      eventually { assertTrue("the screen closes", scenario.isClosed()) }
      assertEquals(2150, settings.dailyTargetKcal)
    }
  }

  @Test
  fun aSavedNameIsTrimmedAndShownBackNextTime() {
    ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
      onView(withId(R.id.name)).check(matches(withText("")))
      onView(withId(R.id.name)).perform(replaceText("  Rina  "))
      onView(withId(R.id.save)).perform(click())

      eventually { assertTrue("the screen closes", scenario.isClosed()) }
      assertEquals("Rina", settings.nickname)
    }
    ActivityScenario.launch(SettingsActivity::class.java).use {
      onView(withId(R.id.name)).check(matches(withText("Rina")))
    }
  }

  @Test
  fun aRefusedTargetDoesNotSaveTheName() {
    ActivityScenario.launch(SettingsActivity::class.java).use {
      onView(withId(R.id.name)).perform(replaceText("Rina"))
      onView(withId(R.id.kcal)).perform(replaceText("999"))
      onView(withId(R.id.save)).perform(click())

      assertEquals("", settings.nickname)
    }
  }

  @Test
  fun aTargetOutsideTheRangeIsRefused() {
    ActivityScenario.launch(SettingsActivity::class.java).use { scenario ->
      for (input in listOf("999", "5001", "", "abc")) {
        onView(withId(R.id.kcal)).perform(replaceText(input))
        onView(withId(R.id.save)).perform(click())
        onView(withText("Isi angka antara 1.000 dan 5.000.")).check(matches(isDisplayed()))
      }
      assertFalse("a refused target keeps the screen open", scenario.isClosed())
      assertEquals(Settings(app.context).dailyTargetKcal, 2000)

      // Typing again clears the error.
      onView(withId(R.id.kcal)).perform(replaceText("2400"))
      onView(withId(R.id.kcalError)).check(matches(withEffectiveVisibility(Visibility.GONE)))
      onView(withId(R.id.goalGain)).check(matches(isSelected()))
    }
  }
}
