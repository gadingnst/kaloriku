package dev.gading.kaloriku.data

import dev.gading.kaloriku.llm.Confidence
import dev.gading.kaloriku.util.PortionedItem
import dev.gading.kaloriku.util.Portions
import timber.log.Timber
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** The daily log: what the screens read and write, on top of the DAO. */
class MealLog(private val dao: MealDao, private val clock: Clock) {
  fun today(): LocalDate = LocalDate.now(clock)

  fun observeDay(day: LocalDate): Flow<List<Meal>> = dao.observeDay(day.toString())

  fun observeBefore(day: LocalDate): Flow<List<Meal>> = dao.observeBefore(day.toString())

  fun observeMeal(id: Long): Flow<MealWithItems?> = dao.observeMeal(id)

  fun observeDayTotals(from: LocalDate): Flow<List<DayTotal>> = dao.observeDayTotals(from.toString())

  suspend fun delete(id: Long) = dao.delete(id)

  /**
   * Saves what the Result screen shows as one meal of today. Items stepped down to no portion are left out;
   * returns null when nothing is left to save.
   */
  suspend fun save(items: List<PortionedItem>, confidence: Confidence, photoPath: String?): Long? {
    val eaten = items.filter { it.multiplier > 0 }
    if (eaten.isEmpty()) return null
    val totals = Portions.totals(eaten)
    val meal = Meal(
      title = title(eaten.map { it.item.name }),
      photoPath = photoPath,
      day = today().toString(),
      createdAt = clock.millis(),
      kcal = totals.kcal,
      proteinG = totals.proteinG,
      carbsG = totals.carbsG,
      fatG = totals.fatG,
      confidence = confidence.wire,
    )
    val rows = eaten.map {
      MealItem(
        mealId = 0,
        name = it.item.name,
        description = it.item.description,
        tags = it.item.tags,
        portion = it.item.portion,
        multiplier = it.multiplier,
        kcal = it.kcal,
        proteinG = it.proteinG,
        carbsG = it.carbsG,
        fatG = it.fatG,
      )
    }
    return dao.save(meal, rows).also { Timber.i("Saved meal %d: %s, %d kcal, %d items", it, meal.title, meal.kcal, rows.size) }
  }

  companion object {
    /** "Nasi goreng + telur mata sapi + kerupuk": the first name as written, the rest in lower case. */
    fun title(names: List<String>): String =
      names.mapIndexed { index, name -> if (index == 0) name else name.replaceFirstChar { it.lowercase() } }
        .joinToString(" + ")
  }
}
