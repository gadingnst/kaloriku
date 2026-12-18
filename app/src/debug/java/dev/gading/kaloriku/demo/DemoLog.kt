package dev.gading.kaloriku.demo

import android.content.Context
import dev.gading.kaloriku.data.Meal
import dev.gading.kaloriku.data.MealDao
import dev.gading.kaloriku.data.MealItem
import dev.gading.kaloriku.data.MealLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * A week of meals for the debug build, made from real food photos (Wikimedia Commons, credits in docs/CREDITS.md)
 * that went through the app's own analyzer and Nougate: assets/demo/meals.json is that output, placed on the
 * last seven days. Only the debug build carries it; the release build's DemoLog does nothing.
 */
object DemoLog {
  @Serializable
  private class DemoFile(val meals: List<DemoMeal>)

  @Serializable
  private class DemoMeal(val daysAgo: Long, val time: String, val photo: String, val confidence: String, val items: List<DemoItem>)

  @Serializable
  private class DemoItem(
    val name: String,
    val description: String,
    val tags: List<String>,
    val portion: String,
    val kcal: Int,
    @SerialName("protein_g") val proteinG: Double,
    @SerialName("carbs_g") val carbsG: Double,
    @SerialName("fat_g") val fatG: Double,
  )

  private const val PHOTO_PREFIX = "demo-"
  private const val GAP_MILLIS = 20 * 60 * 1000L
  private val json = Json { ignoreUnknownKeys = true }

  /** Empties the log and fills it with the demo week, today being the clock's today. */
  suspend fun replaceLog(context: Context, dao: MealDao, clock: Clock) = withContext(Dispatchers.IO) {
    val demo = json.decodeFromString(DemoFile.serializer(), context.assets.open("demo/meals.json").use { it.reader().readText() })
    dao.deleteAll()
    val dir = File(context.filesDir, "photos").apply { mkdirs() }
    dir.listFiles { f -> f.name.startsWith(PHOTO_PREFIX) }?.forEach { it.delete() }

    val today = LocalDate.now(clock)
    val now = clock.millis()
    val todays = demo.meals.filter { it.daysAgo == 0L }
    for (meal in demo.meals) {
      val photo = File(dir, PHOTO_PREFIX + meal.photo)
      context.assets.open("demo/photos/${meal.photo}").use { input -> photo.outputStream().use { input.copyTo(it) } }
      val day = today.minusDays(meal.daysAgo)
      val planned = ZonedDateTime.of(day, LocalTime.parse(meal.time), clock.zone).toInstant().toEpochMilli()
      dao.save(meal.toMeal(day, createdAt(meal, planned, todays, now, day, clock), photo.absolutePath), meal.toItems())
    }
    Timber.i("Demo week loaded: %d meals", demo.meals.size)
  }

  /** A meal of today planned later than now is moved to just before now, keeping the order of today's meals. */
  private fun createdAt(meal: DemoMeal, planned: Long, todays: List<DemoMeal>, now: Long, day: LocalDate, clock: Clock): Long {
    if (meal.daysAgo != 0L) return planned
    val after = todays.size - 1 - todays.indexOf(meal)
    val startOfDay = day.atStartOfDay(clock.zone).toInstant().toEpochMilli()
    return minOf(planned, now - GAP_MILLIS * (after + 1)).coerceAtLeast(startOfDay + 60_000L * todays.indexOf(meal))
  }

  private fun DemoMeal.toMeal(day: LocalDate, createdAt: Long, photoPath: String) = Meal(
    title = MealLog.title(items.map { it.name }),
    photoPath = photoPath,
    day = day.toString(),
    createdAt = createdAt,
    kcal = items.sumOf { it.kcal },
    proteinG = items.sumOf { it.proteinG },
    carbsG = items.sumOf { it.carbsG },
    fatG = items.sumOf { it.fatG },
    confidence = confidence,
  )

  private fun DemoMeal.toItems() = items.map {
    MealItem(
      mealId = 0, name = it.name, description = it.description, tags = it.tags, portion = it.portion,
      multiplier = 1.0, kcal = it.kcal, proteinG = it.proteinG, carbsG = it.carbsG, fatG = it.fatG,
    )
  }
}
