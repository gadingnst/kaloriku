package dev.gading.kaloriku.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
  @Query("SELECT * FROM food_entries WHERE day = :day ORDER BY createdAt DESC")
  fun observeDay(day: String): Flow<List<FoodEntry>>

  @Query("SELECT * FROM food_entries WHERE id = :id")
  fun observeById(id: Long): Flow<FoodEntry?>

  @Query(
    "SELECT day, SUM(kcal) AS totalKcal, COUNT(*) AS itemCount FROM food_entries " +
      "GROUP BY day ORDER BY day DESC"
  )
  fun observeDayTotals(): Flow<List<DayTotal>>

  @Insert
  suspend fun insertAll(entries: List<FoodEntry>): List<Long>

  @Insert
  suspend fun insert(entry: FoodEntry): Long

  @Update
  suspend fun update(entry: FoodEntry)

  @Delete
  suspend fun delete(entry: FoodEntry)
}
