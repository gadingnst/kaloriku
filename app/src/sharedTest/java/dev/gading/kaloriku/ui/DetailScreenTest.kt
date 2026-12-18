package dev.gading.kaloriku.ui

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gading.kaloriku.R
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** One logged meal: what it holds, sharing it (an implicit intent) and deleting it. */
@RunWith(AndroidJUnit4::class)
class DetailScreenTest {
  private val app = AppRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(app).around(IntentsRule())

  private fun logPlate(): Long = app.logMeal(
    "Nasi goreng + telur mata sapi", 765, p = 21.75, c = 90.5, f = 34.0, hour = 12, minute = 40,
    items = listOf(
      app.item("Nasi goreng", 675, 15.0, 90.0, 27.0, description = "Nasi yang digoreng dengan minyak.", tags = listOf("Karbo tinggi"), portion = "1 piring", multiplier = 1.5),
      app.item("Telur mata sapi", 90, 6.75, 0.5, 7.0, description = "Telur ayam goreng.", tags = listOf("Sumber protein"), portion = "1 butir"),
    ),
  )

  private fun launch(id: Long) = ActivityScenario.launch<DetailActivity>(DetailActivity.intent(app.context, id))

  @Test
  fun showsTheMealAndItsFoods() {
    launch(logPlate()).use {
      eventually { onView(withId(R.id.mealTitle)).check(matches(withText("Nasi goreng + telur mata sapi"))) }
      onView(withId(R.id.mealSub)).check(matches(withText("Makan siang · 12.40 · Jumat, 18 Desember")))
      onView(withId(R.id.total)).check(matches(withText("765 kkal")))
      onView(withId(R.id.totalMacros)).check(matches(withText("P 21,8 g · K 90,5 g · L 34 g")))
      onView(inRow("Nasi goreng", R.id.portion)).check(matches(withText("1,5× · 1 piring")))
      onView(inRow("Nasi goreng", R.id.kcal)).check(matches(withText("675 kkal")))
      onView(withText("Karbo tinggi")).check(matches(isDisplayed()))
      onView(inRow("Telur mata sapi", R.id.portion)).perform(scrollIntoView()).check(matches(withText("1 butir")))
      onView(withText("Sumber protein")).check(matches(isDisplayed()))
      onView(inRow("Telur mata sapi", R.id.stepper)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
  }

  /**
   * The chooser is matched by the text intent it carries, not by its action: MIUI turns ACTION_CHOOSER into its own
   * miui.intent.action.MIUI_CHOOSER on the way out.
   */
  private val shareChooser = hasExtra(equalTo(Intent.EXTRA_INTENT), hasAction(Intent.ACTION_SEND))

  @Test
  fun sharingSendsTheMealAsText() {
    launch(logPlate()).use {
      intending(shareChooser).respondWith(ActivityResult(Activity.RESULT_OK, null))
      eventually { onView(withId(R.id.mealTitle)).check(matches(withText("Nasi goreng + telur mata sapi"))) }

      onView(withId(R.id.action)).perform(click())

      intended(
        allOf(
          anyOf(hasAction(Intent.ACTION_CHOOSER), hasAction("miui.intent.action.MIUI_CHOOSER")),
          hasExtra(
            equalTo(Intent.EXTRA_INTENT),
            allOf(
              hasAction(Intent.ACTION_SEND),
              hasType("text/plain"),
              hasExtra(equalTo(Intent.EXTRA_TEXT), allOf(containsString("Nasi goreng + telur mata sapi"), containsString("Total 765 kkal"), containsString("• Telur mata sapi: 90 kkal"))),
            ),
          ),
        )
      )
    }
  }

  @Test
  fun deletingAsksFirstThenRemovesTheMeal() {
    launch(logPlate()).use { scenario ->
      eventually { onView(withId(R.id.delete)).perform(scrollIntoView(), click()) }

      onView(withText("Hapus catatan ini?")).inRoot(isDialog()).check(matches(isDisplayed()))
      onView(withId(android.R.id.button2)).inRoot(isDialog()).perform(click())
      assertEquals(1, app.meals().size)

      onView(withId(R.id.delete)).perform(scrollIntoView(), click())
      onView(withId(android.R.id.button1)).inRoot(isDialog()).perform(click())

      eventually { assertTrue(app.meals().isEmpty()) }
      eventually { assertTrue("the screen closes", scenario.isClosed()) }
    }
  }

  @Test
  fun aMealThatIsGoneClosesTheScreen() {
    launch(4242).use { scenario ->
      eventually { assertTrue("the screen closes", scenario.isClosed()) }
    }
  }
}
