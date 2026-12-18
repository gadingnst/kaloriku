package dev.gading.kaloriku.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.view.View
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withParent
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import dev.gading.kaloriku.R
import dev.gading.kaloriku.ServiceLocator
import dev.gading.kaloriku.data.AppDatabase
import dev.gading.kaloriku.data.Meal
import dev.gading.kaloriku.data.MealItem
import dev.gading.kaloriku.data.Settings
import dev.gading.kaloriku.llm.Analysis
import dev.gading.kaloriku.llm.Confidence
import dev.gading.kaloriku.llm.FoodAnalyzer
import dev.gading.kaloriku.llm.FoodItem
import kotlinx.coroutines.runBlocking
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.junit.rules.ExternalResource
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicInteger

/** Friday 18 December 2026, 12.40 in Jakarta: the day of the mockup. */
object TestTime {
  val zone: ZoneId = ZoneId.of("Asia/Jakarta")
  val now: ZonedDateTime = ZonedDateTime.of(2026, 12, 18, 12, 40, 0, 0, zone)
  val clock: Clock = Clock.fixed(now.toInstant(), zone)
  val today: LocalDate = now.toLocalDate()
}

/** An analyzer that answers from a queue the test fills, without a network. */
class FakeAnalyzer : FoodAnalyzer {
  private val answers = ArrayDeque<suspend () -> Analysis>()
  private val callCount = AtomicInteger()
  val calls: Int get() = callCount.get()

  fun answer(vararg next: suspend () -> Analysis) = synchronized(answers) { answers.addAll(next) }

  override suspend fun analyze(jpeg: ByteArray): Analysis {
    callCount.incrementAndGet()
    val next = synchronized(answers) { answers.removeFirstOrNull() } ?: error("The test queued no answer")
    return next()
  }
}

/**
 * Each test starts on an empty in-memory log, the default target, a fixed clock and a fake analyzer, on the JVM
 * (Robolectric) and on a phone alike. The app's own database on a phone is not touched.
 */
class AppRule : ExternalResource() {
  val context: Context get() = ApplicationProvider.getApplicationContext()
  lateinit var db: AppDatabase
  val analyzer = FakeAnalyzer()

  override fun before() {
    db = AppDatabase.inMemory(context)
    ServiceLocator.override(db, analyzer, TestTime.clock)
    Settings(context).clear()
  }

  override fun after() {
    ServiceLocator.reset()
    Settings(context).clear()
  }

  /** Logs a meal of one food at [hour]:[minute] on [day]. Returns its id. */
  fun logMeal(
    title: String, kcal: Int, p: Double = 10.0, c: Double = 20.0, f: Double = 5.0,
    day: LocalDate = TestTime.today, hour: Int = 12, minute: Int = 0,
    items: List<MealItem> = listOf(item(title, kcal, p, c, f)),
  ): Long = runBlocking {
    val createdAt = day.atTime(hour, minute).atZone(TestTime.zone).toInstant().toEpochMilli()
    val meal = Meal(
      title = title, photoPath = null, day = day.toString(), createdAt = createdAt,
      kcal = kcal, proteinG = p, carbsG = c, fatG = f, confidence = "medium",
    )
    db.mealDao().save(meal, items)
  }

  fun item(
    name: String, kcal: Int, p: Double, c: Double, f: Double,
    description: String = "", tags: List<String> = emptyList(), portion: String = "1 porsi", multiplier: Double = 1.0,
  ) = MealItem(
    mealId = 0, name = name, description = description, tags = tags, portion = portion, multiplier = multiplier,
    kcal = kcal, proteinG = p, carbsG = c, fatG = f,
  )

  fun meals(): List<Meal> = runBlocking { db.mealDao().allMeals() }

  /** A small real JPEG in the app's cache, standing in for a photo. */
  fun photo(): File {
    val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888)
    Canvas(bitmap).drawColor(Color.rgb(230, 160, 60))
    val file = File.createTempFile("test-photo", ".jpg", context.cacheDir)
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    return file
  }
}

/** The plate of the mockup's Result screen: 665 kkal, P 18,5 · K 76,5 · L 30,7 g. */
object Plates {
  private fun food(name: String, kcal: Int, p: Double, c: Double, f: Double, description: String, tags: List<String>, portion: String) =
    FoodItem(name, description, tags, portion, kcal, p, c, f)

  val nasiGoreng = food(
    "Nasi goreng", 450, 10.0, 60.0, 18.0,
    "Nasi yang digoreng dengan minyak, kecap, dan bumbu. Sebagian besar kalorinya dari karbohidrat nasi.",
    listOf("Karbo tinggi", "Digoreng"), "±250 g (1 piring)",
  )
  val telur = food("Telur mata sapi", 90, 6.5, 0.5, 7.0, "Telur ayam goreng dengan kuning utuh.", listOf("Sumber protein"), "1 butir")
  val kerupuk = food("Kerupuk", 90, 1.0, 10.0, 5.0, "Kerupuk udang goreng.", listOf("Rendah gizi"), "4–5 keping (±20 g)")
  val lalapan = food("Lalapan", 25, 1.0, 5.0, 0.2, "Timun, wortel dan selada segar.", listOf("Serat", "Rendah kalori"), "±50 g")
  val sambal = food("Sambal", 10, 0.0, 1.0, 0.5, "Cabai ulek dengan sedikit minyak dan garam.", listOf("Garam"), "1 sdt")

  val mockup = Analysis(listOf(nasiGoreng, telur, kerupuk, lalapan, sambal), totalKcal = 665, confidence = Confidence.MEDIUM)
}

/**
 * Retries [check] until it passes or [timeoutMs] runs out. Room and the photo import work on background threads
 * Espresso does not watch, so a screen fed by them is checked this way.
 */
fun eventually(timeoutMs: Long = 5_000, check: () -> Unit) {
  val deadline = System.nanoTime() + timeoutMs * 1_000_000
  while (true) {
    try {
      InstrumentationRegistry.getInstrumentation().waitForIdleSync()
      check()
      return
    } catch (e: Throwable) {
      if (System.nanoTime() > deadline) throw e
      Thread.sleep(50)
    }
  }
}

/**
 * True once the scenario's activity has finished. On a phone a finished activity reaches DESTROYED; on the JVM
 * (Robolectric) it stays RESUMED with isFinishing set, so both are accepted.
 */
fun <A : Activity> ActivityScenario<A>.isClosed(): Boolean {
  if (state == Lifecycle.State.DESTROYED) return true
  var finishing = false
  onActivity { finishing = it.isFinishing }
  return finishing
}

/** Scrolls the NestedScrollView around a view until the view is on screen (Espresso's scrollTo() does not know it). */
fun scrollIntoView(): ViewAction = object : ViewAction {
  override fun getConstraints(): Matcher<View> = isDescendantOfA(isAssignableFrom(NestedScrollView::class.java))

  override fun getDescription() = "scroll the view into the screen"

  override fun perform(uiController: UiController, view: View) {
    view.requestRectangleOnScreen(Rect(0, 0, view.width, view.height), true)
    uiController.loopMainThreadUntilIdle()
  }
}

/** The row of the Result or Detail list that shows the food [name]. */
fun detectedRow(name: String): Matcher<View> = allOf(withParent(withId(R.id.items)), hasDescendant(allOf(withId(R.id.name), withText(name))))

/** A view with [id] inside the row of the food [name]. */
fun inRow(name: String, id: Int): Matcher<View> = allOf(withId(id), isDescendantOfA(detectedRow(name)))
