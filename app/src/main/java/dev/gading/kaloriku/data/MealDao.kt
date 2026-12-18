package dev.gading.kaloriku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class MealDao {
  @Query("SELECT * FROM meals WHERE day = :day ORDER BY createdAt ASC")
  abstract fun observeDay(day: String): Flow<List<Meal>>

  /** Every meal logged before [day], newest day first, for the history's day cards. */
  @Query("SELECT * FROM meals WHERE day < :day ORDER BY day DESC, createdAt ASC")
  abstract fun observeBefore(day: String): Flow<List<Meal>>

  @Transaction
  @Query("SELECT * FROM meals WHERE id = :id")
  abstract fun observeMeal(id: Long): Flow<MealWithItems?>

  @Query(
    "SELECT day, SUM(kcal) AS totalKcal, COUNT(*) AS mealCount FROM meals " +
      "WHERE day >= :fromDay GROUP BY day ORDER BY day ASC"
  )
  abstract fun observeDayTotals(fromDay: String): Flow<List<DayTotal>>

  @Query("SELECT * FROM meals ORDER BY createdAt ASC")
  abstract suspend fun allMeals(): List<Meal>

  @Query("SELECT * FROM meal_items WHERE mealId = :mealId ORDER BY id ASC")
  abstract suspend fun itemsOf(mealId: Long): List<MealItem>

  @Insert
  protected abstract suspend fun insertMeal(meal: Meal): Long

  @Insert
  protected abstract suspend fun insertItems(items: List<MealItem>)

  /** Saves a meal with its items in one transaction and returns the meal's id. */
  @Transaction
  open suspend fun save(meal: Meal, items: List<MealItem>): Long {
    val id = insertMeal(meal)
    insertItems(items.map { it.copy(mealId = id) })
    return id
  }

  /** Empties the log; the items go with their meals (foreign key cascade). */
  @Query("DELETE FROM meals")
  abstract suspend fun deleteAll()

  /** Its items go with it (foreign key cascade). */
  @Query("DELETE FROM meals WHERE id = :id")
  abstract suspend fun delete(id: Long)
}
