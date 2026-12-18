package dev.gading.kaloriku.ui

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtraWithKey
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.espresso.intent.matcher.IntentMatchers.isInternal
import androidx.test.espresso.intent.rule.IntentsRule
import androidx.test.espresso.matcher.ViewMatchers.Visibility
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.isEnabled
import androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gading.kaloriku.R
import dev.gading.kaloriku.llm.Analysis
import dev.gading.kaloriku.llm.AnalysisException
import dev.gading.kaloriku.llm.Confidence
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.io.File

/** A scan: a photo from the gallery, the analysis (loading, failure, no food), the portions, and saving it. */
@RunWith(AndroidJUnit4::class)
class ScanFlowTest {
  private val app = AppRule()

  @get:Rule
  val rules: RuleChain = RuleChain.outerRule(app).around(IntentsRule())

  private fun launchResult() = ActivityScenario.launch<ResultActivity>(ResultActivity.intent(app.context, app.photo().absolutePath))

  private fun stubInternalScreens() = intending(isInternal()).respondWith(ActivityResult(Activity.RESULT_OK, null))

  @Test
  fun aPhotoFromTheGalleryGoesToTheAnalysis() {
    val picked = app.photo()
    ActivityScenario.launch(CaptureActivity::class.java).use {
      // Without the camera permission the viewfinder explains itself instead of staying black.
      onView(withText("Kamera belum aktif")).check(matches(isDisplayed()))
      // The gallery is another app: answer its implicit intent with a photo, and keep the Result screen closed.
      intending(hasAction(Intent.ACTION_GET_CONTENT)).respondWith(ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(picked))))
      stubInternalScreens()

      onView(withId(R.id.pick)).perform(click())

      intended(allOf(hasAction(Intent.ACTION_GET_CONTENT), hasType("image/*")))
      eventually(timeoutMs = 10_000) { intended(allOf(hasComponent(ResultActivity::class.java.name), hasExtraWithKey(ResultActivity.EXTRA_PHOTO))) }
    }
  }

  @Test
  fun theLoadingStateShowsWhileTheModelWorks() {
    val gate = CompletableDeferred<Analysis>()
    app.analyzer.answer({ gate.await() })

    launchResult().use {
      eventually { onView(withText("AI lagi ngenalin makananmu…")).check(matches(isDisplayed())) }
      onView(withId(R.id.title)).check(matches(withText("Menganalisis")))

      gate.complete(Plates.mockup)

      eventually { onView(withText("Terdeteksi di piring")).check(matches(isDisplayed())) }
      onView(withId(R.id.title)).check(matches(withText("Hasil")))
      onView(withId(R.id.loading)).check(matches(withEffectiveVisibility(Visibility.GONE)))
    }
  }

  @Test
  fun eachFoodShowsItsDescriptionTagsMacrosAndPortion() {
    app.analyzer.answer({ Plates.mockup })

    launchResult().use {
      eventually { onView(withId(R.id.total)).check(matches(withText("665 kkal"))) }
      onView(withId(R.id.confidence)).check(matches(withText("Keyakinan: sedang")))
      onView(withId(R.id.totalMacros)).check(matches(withText("P 18,5 g · K 76,5 g · L 30,7 g")))

      onView(inRow("Nasi goreng", R.id.kcal)).check(matches(withText("450 kkal")))
      onView(inRow("Nasi goreng", R.id.description)).check(matches(withText(Plates.nasiGoreng.description)))
      onView(inRow("Nasi goreng", R.id.protein)).check(matches(withText("P 10 g")))
      onView(inRow("Nasi goreng", R.id.carbs)).check(matches(withText("K 60 g")))
      onView(inRow("Nasi goreng", R.id.fat)).check(matches(withText("L 18 g")))
      onView(inRow("Nasi goreng", R.id.portion)).check(matches(withText("±250 g (1 piring)")))
      onView(withText("Karbo tinggi")).check(matches(isDisplayed()))
      onView(inRow("Telur mata sapi", R.id.protein)).check(matches(withText("P 6,5 g")))
      onView(withText("Sumber protein")).perform(scrollIntoView()).check(matches(isDisplayed()))
      onView(inRow("Lalapan", R.id.fat)).check(matches(withText("L 0,2 g")))
      onView(withText("Rendah kalori")).perform(scrollIntoView()).check(matches(isDisplayed()))
      onView(inRow("Sambal", R.id.multiplier)).perform(scrollIntoView()).check(matches(withText("1×")))
    }
  }

  @Test
  fun theStepperChangesAnItemAndTheTotalsByHalfPortions() {
    app.analyzer.answer({ Plates.mockup })

    launchResult().use {
      eventually { onView(withId(R.id.total)).check(matches(withText("665 kkal"))) }

      onView(inRow("Nasi goreng", R.id.plus)).perform(scrollIntoView(), click())

      onView(inRow("Nasi goreng", R.id.multiplier)).check(matches(withText("1,5×")))
      onView(inRow("Nasi goreng", R.id.kcal)).check(matches(withText("675 kkal")))
      onView(inRow("Nasi goreng", R.id.protein)).check(matches(withText("P 15 g")))
      onView(inRow("Nasi goreng", R.id.carbs)).check(matches(withText("K 90 g")))
      onView(inRow("Nasi goreng", R.id.fat)).check(matches(withText("L 27 g")))
      onView(withId(R.id.total)).check(matches(withText("890 kkal")))
      onView(withId(R.id.totalMacros)).check(matches(withText("P 23,5 g · K 106,5 g · L 39,7 g")))

      onView(inRow("Sambal", R.id.minus)).perform(scrollIntoView(), click())
      onView(inRow("Sambal", R.id.minus)).perform(click())

      onView(inRow("Sambal", R.id.multiplier)).check(matches(withText("0×")))
      onView(inRow("Sambal", R.id.kcal)).check(matches(withText("0 kkal")))
      onView(inRow("Sambal", R.id.minus)).check(matches(not(isEnabled())))
      onView(withId(R.id.total)).check(matches(withText("880 kkal")))
    }
  }

  @Test
  fun stepsStopAtThreePortions() {
    app.analyzer.answer({ Analysis(listOf(Plates.telur), 90, Confidence.HIGH) })

    launchResult().use {
      eventually { onView(inRow("Telur mata sapi", R.id.plus)).check(matches(isDisplayed())) }
      repeat(4) { onView(inRow("Telur mata sapi", R.id.plus)).perform(click()) }

      onView(inRow("Telur mata sapi", R.id.multiplier)).check(matches(withText("3×")))
      onView(inRow("Telur mata sapi", R.id.plus)).check(matches(not(isEnabled())))
      onView(withId(R.id.total)).check(matches(withText("270 kkal")))
      onView(withId(R.id.confidence)).check(matches(withText("Keyakinan: tinggi")))
    }
  }

  @Test
  fun savingLogsThePlateWithoutTheFoodsSetToZero() {
    app.analyzer.answer({ Plates.mockup })

    launchResult().use {
      stubInternalScreens()
      eventually { onView(withId(R.id.total)).check(matches(withText("665 kkal"))) }
      onView(inRow("Sambal", R.id.minus)).perform(scrollIntoView(), click())
      onView(inRow("Sambal", R.id.minus)).perform(click())
      onView(inRow("Nasi goreng", R.id.plus)).perform(scrollIntoView(), click())

      onView(withId(R.id.save)).perform(scrollIntoView(), click())

      eventually { intended(hasComponent(MainActivity::class.java.name)) }
      val meal = app.meals().single()
      assertEquals("Nasi goreng + telur mata sapi + kerupuk + lalapan", meal.title)
      assertEquals(880, meal.kcal)
      assertEquals(TestTime.today.toString(), meal.day)
      assertEquals(23.5, meal.proteinG, 1e-9)
      assertEquals("medium", meal.confidence)
      assertTrue("the photo is kept with the meal", File(meal.photoPath!!).exists())
      val items = runBlocking { app.db.mealDao().itemsOf(meal.id) }
      assertEquals(listOf("Nasi goreng", "Telur mata sapi", "Kerupuk", "Lalapan"), items.map { it.name })
      assertEquals(1.5, items[0].multiplier, 0.0)
      assertEquals(675, items[0].kcal)
      assertEquals(listOf("Karbo tinggi", "Digoreng"), items[0].tags)
      assertEquals(Plates.nasiGoreng.description, items[0].description)
    }
  }

  @Test
  fun nothingIsSavedWhenEveryPortionIsZero() {
    app.analyzer.answer({ Analysis(listOf(Plates.sambal), 10, Confidence.LOW) })

    launchResult().use {
      eventually { onView(inRow("Sambal", R.id.minus)).check(matches(isDisplayed())) }
      onView(inRow("Sambal", R.id.minus)).perform(click())
      onView(inRow("Sambal", R.id.minus)).perform(click())

      onView(withId(R.id.save)).perform(scrollIntoView(), click())

      eventually { onView(withText("Semua porsi masih 0×. Tambah porsi dulu sebelum menyimpan.")).check(matches(isDisplayed())) }
      assertTrue(app.meals().isEmpty())
    }
  }

  @Test
  fun aFailedAnalysisSaysWhyAndCanBeRetried() {
    app.analyzer.answer(
      { throw AnalysisException("Tidak bisa menghubungi server. Pastikan HP di jaringan yang sama.") },
      { Plates.mockup },
    )

    launchResult().use {
      eventually { onView(withText("Analisis gagal")).check(matches(isDisplayed())) }
      onView(withText("Tidak bisa menghubungi server. Pastikan HP di jaringan yang sama.")).check(matches(isDisplayed()))
      onView(withId(R.id.result)).check(matches(withEffectiveVisibility(Visibility.GONE)))

      onView(withId(R.id.retry)).perform(click())

      eventually { onView(withText("Terdeteksi di piring")).check(matches(isDisplayed())) }
      onView(withId(R.id.problem)).check(matches(withEffectiveVisibility(Visibility.GONE)))
      assertEquals(2, app.analyzer.calls)
    }
  }

  @Test
  fun aPhotoWithoutFoodSaysSoAndOffersANewPhoto() {
    app.analyzer.answer({ Analysis(emptyList(), 0, Confidence.LOW) })

    launchResult().use { scenario ->
      eventually { onView(withText("Tidak ada makanan terdeteksi")).check(matches(isDisplayed())) }
      onView(withId(R.id.retry)).check(matches(withEffectiveVisibility(Visibility.GONE)))

      onView(withId(R.id.retakeProblem)).perform(click())

      eventually { assertTrue("the screen closes", scenario.isClosed()) }
    }
  }
}
